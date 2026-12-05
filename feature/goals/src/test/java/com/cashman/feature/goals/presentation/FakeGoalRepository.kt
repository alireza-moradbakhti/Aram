package com.cashman.feature.goals.presentation

import com.cashman.core.domain.goal.ContributionDraft
import com.cashman.core.domain.goal.GoalDraft
import com.cashman.core.domain.goal.GoalProgress
import com.cashman.core.domain.repository.GoalRepository
import com.cashman.core.model.GoalContribution
import com.cashman.core.model.GoalStatus
import com.cashman.core.model.Outcome
import com.cashman.core.model.SavingsGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGoalRepository(initial: GoalProgress? = null) : GoalRepository {

    val created = mutableListOf<GoalDraft>()
    val updated = mutableListOf<Pair<String, GoalDraft>>()
    val contributions = mutableListOf<Pair<String, ContributionDraft>>()
    val archived = mutableListOf<String>()

    var createResult: Outcome<SavingsGoal> = Outcome.Success(sampleGoal())
    var updateResult: Outcome<SavingsGoal> = Outcome.Success(sampleGoal())
    var archiveResult: Outcome<Unit> = Outcome.Success(Unit)
    var contributeResult: Outcome<GoalContribution> = Outcome.Success(sampleContribution())

    private val goalFlow = MutableStateFlow(initial)
    private val goalsFlow = MutableStateFlow(initial?.let(::listOf) ?: emptyList())
    private val contributionsFlows = mutableMapOf<String, MutableStateFlow<List<GoalContribution>>>()

    fun emit(progress: GoalProgress?) {
        goalFlow.value = progress
        goalsFlow.value = progress?.let(::listOf) ?: emptyList()
    }

    fun emitGoals(goals: List<GoalProgress>) {
        goalsFlow.value = goals
    }

    fun emitContributions(goalId: String, contributions: List<GoalContribution>) {
        contributionsFlowOf(goalId).value = contributions
    }

    override fun observeGoals(includeArchived: Boolean): Flow<List<GoalProgress>> = goalsFlow

    override fun observeGoal(id: String): Flow<GoalProgress?> = goalFlow

    override fun observeContributions(goalId: String): Flow<List<GoalContribution>> =
        contributionsFlowOf(goalId)

    private fun contributionsFlowOf(goalId: String): MutableStateFlow<List<GoalContribution>> =
        contributionsFlows.getOrPut(goalId) { MutableStateFlow(emptyList()) }

    override suspend fun create(draft: GoalDraft): Outcome<SavingsGoal> {
        created += draft
        return createResult
    }

    override suspend fun update(id: String, draft: GoalDraft): Outcome<SavingsGoal> {
        updated += id to draft
        return updateResult
    }

    override suspend fun archive(id: String): Outcome<Unit> {
        archived += id
        return archiveResult
    }

    override suspend fun addContribution(
        goalId: String,
        draft: ContributionDraft,
    ): Outcome<GoalContribution> {
        contributions += goalId to draft
        return contributeResult
    }

    override suspend fun deleteContribution(id: String): Outcome<Unit> {
        contributionsFlows.values.forEach { flow ->
            flow.value = flow.value.filterNot { it.id == id }
        }
        return Outcome.Success(Unit)
    }

    companion object {
        fun sampleGoal(
            id: String = "goal-1",
            name: String = "Laptop fund",
            targetMinor: Long = 40_000_000,
            currencyCode: String = "IRR",
            deadlineEpochDay: Long? = null,
            iconKey: String = "laptop",
            status: GoalStatus = GoalStatus.ACTIVE,
        ) = SavingsGoal(
            id = id,
            name = name,
            targetMinor = targetMinor,
            currencyCode = currencyCode,
            deadlineEpochDay = deadlineEpochDay,
            status = status,
            accountId = null,
            colorArgb = 0,
            iconKey = iconKey,
        )

        fun progress(
            contributedMinor: Long = 14_600_000,
            goal: SavingsGoal = sampleGoal(),
        ) = GoalProgress(goal = goal, contributedMinor = contributedMinor)

        fun sampleContribution(
            id: String = "contribution-1",
            goalId: String = "goal-1",
            amountMinor: Long = 2_000_000,
            contributedAt: Long = 1_000L,
            note: String? = null,
        ) = GoalContribution(
            id = id,
            goalId = goalId,
            amountMinor = amountMinor,
            contributedAt = contributedAt,
            note = note,
        )
    }
}
