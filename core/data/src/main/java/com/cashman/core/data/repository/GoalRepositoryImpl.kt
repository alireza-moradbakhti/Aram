package com.cashman.core.data.repository

import com.cashman.core.common.CoroutineDispatchers
import com.cashman.core.common.error.safeOutcome
import com.cashman.core.common.error.toAppError
import com.cashman.core.data.mapper.toModel
import com.cashman.core.database.dao.SavingsGoalDao
import com.cashman.core.database.entity.GoalContributionEntity
import com.cashman.core.database.entity.SavingsGoalEntity
import com.cashman.core.datastore.SessionStore
import com.cashman.core.domain.goal.ContributionDraft
import com.cashman.core.domain.goal.GoalDraft
import com.cashman.core.domain.goal.GoalProgress
import com.cashman.core.domain.repository.GoalRepository
import com.cashman.core.logging.Logger
import com.cashman.core.model.AppError
import com.cashman.core.model.GoalContribution
import com.cashman.core.model.GoalStatus
import com.cashman.core.model.Outcome
import com.cashman.core.model.SavingsGoal
import com.cashman.core.money.CurrencyCode
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class GoalRepositoryImpl @Inject constructor(
    private val goalDao: SavingsGoalDao,
    private val session: SessionStore,
    private val dispatchers: CoroutineDispatchers,
    private val logger: Logger,
) : GoalRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeGoals(includeArchived: Boolean): Flow<List<GoalProgress>> =
        session.userId
            .flatMapLatest { userId ->
                if (userId == null) {
                    flowOf(emptyList())
                } else {
                    val goals = if (includeArchived) {
                        goalDao.observeAllGoals(userId)
                    } else {
                        goalDao.observeActiveGoals(userId)
                    }
                    combine(goals, goalDao.observeTotals(userId)) { rows, totals ->
                        val byGoal = totals.associate { it.goalId to it.totalMinor }
                        rows.map { GoalProgress(it.toModel(), byGoal[it.id] ?: 0L) }
                    }
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                logger.e(COMPONENT, "observeGoals failed", e)
                emit(emptyList())
            }
            .flowOn(dispatchers.io)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeGoal(id: String): Flow<GoalProgress?> = session.userId
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(null)
            } else {
                combine(
                    goalDao.observeGoal(userId, id),
                    goalDao.observeContributedTotalForGoal(userId, id),
                ) { goal, total -> goal?.let { GoalProgress(it.toModel(), total) } }
            }
        }
        .catch { e ->
            if (e is CancellationException) throw e
            logger.e(COMPONENT, "observeGoal failed", e)
            emit(null)
        }
        .flowOn(dispatchers.io)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeContributions(goalId: String): Flow<List<GoalContribution>> =
        session.userId
            .flatMapLatest { userId ->
                if (userId == null) {
                    flowOf(emptyList())
                } else {
                    goalDao.observeContributions(userId, goalId)
                        .map { rows -> rows.map { it.toModel() } }
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                logger.e(COMPONENT, "observeContributions failed", e)
                emit(emptyList())
            }
            .flowOn(dispatchers.io)

    override suspend fun create(draft: GoalDraft): Outcome<SavingsGoal> {
        validate(draft)?.let { return Outcome.Failure(it) }
        val userId = when (val result = currentUserId()) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> return result
        }
        return safeOutcome(
            component = COMPONENT,
            operation = "create",
            logger = logger,
            mapError = { it.toStorageAwareError() },
        ) {
            withContext(dispatchers.io) {
                // Wall-clock time, not the injected clock: timestamps are audit data.
                val now = System.currentTimeMillis()
                val entity = SavingsGoalEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    name = draft.name.trim(),
                    targetMinor = draft.targetMinor,
                    currencyCode = currencyOf(draft.currencyCode),
                    deadlineEpochDay = draft.deadlineEpochDay,
                    accountId = draft.accountId?.takeIf { it.isNotBlank() },
                    colorArgb = draft.colorArgb,
                    iconKey = draft.iconKey.ifBlank { DEFAULT_ICON },
                    status = GoalStatus.ACTIVE.name,
                    createdAt = now,
                    updatedAt = now,
                    deletedAt = null,
                )
                goalDao.upsertGoal(entity)
                entity.toModel()
            }
        }
    }

    override suspend fun update(id: String, draft: GoalDraft): Outcome<SavingsGoal> {
        validate(draft)?.let { return Outcome.Failure(it) }
        val userId = when (val result = currentUserId()) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> return result
        }
        return safeOutcome(
            component = COMPONENT,
            operation = "update",
            logger = logger,
            mapError = { it.toStorageAwareError() },
        ) {
            withContext(dispatchers.io) {
                val existing = goalDao.findGoal(userId, id) ?: throw RowNotFound()
                if (existing.status == GoalStatus.ARCHIVED.name) throw ArchivedGoal()
                if (currencyOf(draft.currencyCode) != existing.currencyCode) throw CurrencyLocked()
                val total = goalDao.contributedTotal(userId, id)
                val now = System.currentTimeMillis()
                val updated = existing.copy(
                    name = draft.name.trim(),
                    targetMinor = draft.targetMinor,
                    deadlineEpochDay = draft.deadlineEpochDay,
                    accountId = draft.accountId?.takeIf { it.isNotBlank() },
                    colorArgb = draft.colorArgb,
                    iconKey = draft.iconKey.ifBlank { DEFAULT_ICON },
                    status = statusFor(total, draft.targetMinor).name,
                    updatedAt = now,
                )
                goalDao.upsertGoal(updated)
                updated.toModel()
            }
        }
    }

    override suspend fun archive(id: String): Outcome<Unit> {
        val userId = when (val result = currentUserId()) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> return result
        }
        return safeOutcome(
            component = COMPONENT,
            operation = "archive",
            logger = logger,
            mapError = { it.toStorageAwareError() },
        ) {
            withContext(dispatchers.io) {
                val existing = goalDao.findGoal(userId, id) ?: throw RowNotFound()
                if (existing.status != GoalStatus.ARCHIVED.name) {
                    val changed = goalDao.archive(userId, id, System.currentTimeMillis())
                    if (changed == 0) throw RowNotFound()
                }
            }
        }
    }

    override suspend fun addContribution(
        goalId: String,
        draft: ContributionDraft,
    ): Outcome<GoalContribution> {
        val userId = when (val result = currentUserId()) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> return result
        }
        return safeOutcome(
            component = COMPONENT,
            operation = "addContribution",
            logger = logger,
            mapError = { it.toStorageAwareError() },
        ) {
            withContext(dispatchers.io) {
                val goal = goalDao.findGoal(userId, goalId) ?: throw RowNotFound()
                if (goal.status == GoalStatus.ARCHIVED.name) throw ArchivedGoal()
                validateContribution(draft, goal.currencyCode)?.let { throw ValidationError(it) }
                val now = System.currentTimeMillis()
                val entity = GoalContributionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    goalId = goalId,
                    amountMinor = draft.amountMinor,
                    contributedAt = draft.contributedAt,
                    note = draft.note?.takeIf { it.isNotBlank() },
                    createdAt = now,
                    updatedAt = now,
                    deletedAt = null,
                )
                goalDao.upsertContribution(entity)
                refreshStatus(userId, goal, now)
                entity.toModel()
            }
        }
    }

    override suspend fun deleteContribution(id: String): Outcome<Unit> {
        val userId = when (val result = currentUserId()) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> return result
        }
        return safeOutcome(
            component = COMPONENT,
            operation = "deleteContribution",
            logger = logger,
            mapError = { it.toStorageAwareError() },
        ) {
            withContext(dispatchers.io) {
                val contribution = goalDao.findContribution(userId, id) ?: throw RowNotFound()
                val goal = goalDao.findGoal(userId, contribution.goalId) ?: throw RowNotFound()
                if (goal.status == GoalStatus.ARCHIVED.name) throw ArchivedGoal()
                val now = System.currentTimeMillis()
                val changed = goalDao.softDeleteContribution(userId, id, now)
                if (changed == 0) throw RowNotFound()
                refreshStatus(userId, goal, now)
            }
        }
    }

    /** Keeps just this field honest: the sum either clears the target or it does not. */
    private suspend fun refreshStatus(userId: String, goal: SavingsGoalEntity, now: Long) {
        val total = goalDao.contributedTotal(userId, goal.id)
        goalDao.updateStatus(userId, goal.id, statusFor(total, goal.targetMinor).name, now)
    }

    private fun statusFor(contributedMinor: Long, targetMinor: Long): GoalStatus =
        if (contributedMinor >= targetMinor) GoalStatus.COMPLETED else GoalStatus.ACTIVE

    private fun validate(draft: GoalDraft): AppError? = when {
        draft.name.isBlank() ->
            AppError.Validation(mapOf("name" to "Give the goal a name."))

        draft.targetMinor <= 0L ->
            AppError.Validation(mapOf("target" to "Enter a target above zero."))

        runCatching { CurrencyCode.fromIsoCode(draft.currencyCode) }.isFailure ->
            AppError.Validation(mapOf("currency" to "Unsupported currency."))

        else -> null
    }

    private fun validateContribution(draft: ContributionDraft, goalCurrency: String): AppError? =
        when {
            draft.amountMinor <= 0L ->
                AppError.Validation(mapOf("amount" to "Enter an amount above zero."))

            runCatching { CurrencyCode.fromIsoCode(draft.currencyCode) }.isFailure ->
                AppError.Validation(mapOf("currency" to "Unsupported currency."))

            CurrencyCode.fromIsoCode(draft.currencyCode).isoCode != goalCurrency ->
                AppError.Validation(mapOf("currency" to "Use the goal's currency."))

            else -> null
        }

    private fun currencyOf(isoCode: String): String = CurrencyCode.fromIsoCode(isoCode).isoCode

    private suspend fun currentUserId(): Outcome<String> = try {
        val userId = session.userId.first()
        if (userId == null) Outcome.Failure(AppError.Unauthorized) else Outcome.Success(userId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logger.e(COMPONENT, "session read failed", e)
        Outcome.Failure(AppError.Storage(e))
    }

    private fun Throwable.toStorageAwareError(): AppError = when (this) {
        is RowNotFound -> AppError.NotFound
        is ArchivedGoal -> AppError.Validation(mapOf("goal" to "This goal is archived."))
        is CurrencyLocked -> AppError.Validation(mapOf("currency" to "A goal's currency can't change."))
        is ValidationError -> appError
        else -> toAppError()
    }

    private class RowNotFound : IllegalStateException("Goal or contribution not found")

    private class ArchivedGoal : IllegalStateException("Archived goals are read-only")

    private class CurrencyLocked : IllegalStateException("Goal currency is fixed")

    private class ValidationError(val appError: AppError) : IllegalStateException()

    private companion object {
        const val COMPONENT = "GoalRepository"
        const val DEFAULT_ICON = "goal"
    }
}
