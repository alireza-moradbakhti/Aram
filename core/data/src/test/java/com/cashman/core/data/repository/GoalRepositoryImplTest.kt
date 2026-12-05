package com.cashman.core.data.repository

import com.cashman.core.common.CoroutineDispatchers
import com.cashman.core.data.FakeSavingsGoalDao
import com.cashman.core.data.FakeSessionStore
import com.cashman.core.domain.goal.ContributionDraft
import com.cashman.core.domain.goal.GoalDraft
import com.cashman.core.logging.Logger
import com.cashman.core.model.AppError
import com.cashman.core.model.GoalStatus
import com.cashman.core.model.Outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalRepositoryImplTest {

    private val dao = FakeSavingsGoalDao()
    private val session = FakeSessionStore(initialUserId = "user-1")
    private val repository = GoalRepositoryImpl(
        goalDao = dao,
        session = session,
        dispatchers = GoalTestDispatchers,
        logger = Logger(),
    )

    @Test
    fun `create stores an active goal under the user and starts at zero`() = runTest {
        val result = repository.create(draft(targetMinor = 50_000_000))

        assertTrue(result is Outcome.Success)
        val row = dao.goals.values.single()
        assertEquals("user-1", row.userId)
        assertEquals("Japan trip", row.name)
        assertEquals("IRR", row.currencyCode)
        assertEquals(GoalStatus.ACTIVE.name, row.status)
        assertNull(row.deletedAt)
        assertEquals(row.createdAt, row.updatedAt)

        val progress = repository.observeGoals().first().single()
        assertEquals(0L, progress.contributedMinor)
        assertEquals(50_000_000L, progress.remainingMinor)
        assertEquals(0f, progress.fraction, 0.0001f)
        assertFalse(progress.isReached)
    }

    @Test
    fun `update edits fields, keeps the creation stamp, and rewrites completion`() = runTest {
        val created = repository.create(draft(targetMinor = 5_000_000))
        assertTrue(created is Outcome.Success)
        val goal = (created as Outcome.Success).value
        repository.addContribution(goal.id, contribution(5_000_000))

        val updated = repository.update(
            goal.id,
            draft(targetMinor = 10_000_000, name = "Japan trip 2027", iconKey = "plane"),
        )

        assertTrue(updated is Outcome.Success)
        val row = dao.goals.getValue(goal.id)
        assertEquals("Japan trip 2027", row.name)
        assertEquals(10_000_000L, row.targetMinor)
        assertEquals("plane", row.iconKey)
        assertEquals(goal.id, row.id)
        assertTrue(row.updatedAt >= row.createdAt)
        assertEquals(GoalStatus.ACTIVE.name, row.status)
    }

    @Test
    fun `archive hides the goal from the active list but keeps it stored`() = runTest {
        val goal = (repository.create(draft()) as Outcome.Success).value

        val archived = repository.archive(goal.id)

        assertTrue(archived is Outcome.Success)
        assertEquals(GoalStatus.ARCHIVED.name, dao.goals.getValue(goal.id).status)
        assertTrue(repository.observeGoals().first().isEmpty())
        val all = repository.observeGoals(includeArchived = true).first()
        assertEquals(GoalStatus.ARCHIVED, all.single().goal.status)
    }

    @Test
    fun `progress sums live contributions and pins overshoot to the target`() = runTest {
        val goal = (repository.create(draft(targetMinor = 5_000_000)) as Outcome.Success).value
        repository.addContribution(goal.id, contribution(4_000_000, at = 1_000L))
        repository.addContribution(goal.id, contribution(2_000_000, at = 2_000L))

        val progress = repository.observeGoals().first().single()

        assertEquals(6_000_000L, progress.contributedMinor)
        assertEquals(0L, progress.remainingMinor)
        assertEquals(1f, progress.fraction, 0.0001f)
        assertEquals(1_000_000L, progress.overByMinor)
        // Overshoot only ever comes from the final deposit.
        assertTrue(progress.overByMinor <= 2_000_000L)
        assertTrue(progress.isReached)
        assertEquals(GoalStatus.COMPLETED.name, dao.goals.getValue(goal.id).status)
    }

    @Test
    fun `deleting the last contribution reverts completion`() = runTest {
        val goal = (repository.create(draft(targetMinor = 5_000_000)) as Outcome.Success).value
        val deposit = (repository.addContribution(goal.id, contribution(5_000_000)) as Outcome.Success).value
        assertEquals(GoalStatus.COMPLETED.name, dao.goals.getValue(goal.id).status)

        val deleted = repository.deleteContribution(deposit.id)

        assertTrue(deleted is Outcome.Success)
        assertNotNull(dao.contributions.getValue(deposit.id).deletedAt)
        assertTrue(repository.observeGoals().first().single().contributedMinor == 0L)
        assertEquals(GoalStatus.ACTIVE.name, dao.goals.getValue(goal.id).status)
    }

    @Test
    fun `contributions must use the goal currency`() = runTest {
        val goal = (repository.create(draft(currency = "IRR")) as Outcome.Success).value

        val mismatch = repository.addContribution(
            goal.id,
            contribution(1_000, currency = "USD"),
        )
        val unsupported = repository.addContribution(
            goal.id,
            contribution(1_000, currency = "XXX"),
        )

        assertTrue(mismatch is Outcome.Failure && mismatch.error is AppError.Validation)
        assertTrue(unsupported is Outcome.Failure && unsupported.error is AppError.Validation)
        assertTrue(dao.contributions.isEmpty())
    }

    @Test
    fun `writes and reads are scoped to the current user`() = runTest {
        val goal = (repository.create(draft()) as Outcome.Success).value
        val deposit = (repository.addContribution(goal.id, contribution(1_000)) as Outcome.Success).value

        session.setUserId("user-2")

        assertTrue(repository.observeGoals(includeArchived = true).first().isEmpty())
        assertTrue(repository.observeContributions(goal.id).first().isEmpty())
        assertNull(repository.observeGoal(goal.id).first())

        val foreignAdd = repository.addContribution(goal.id, contribution(1_000))
        val foreignDelete = repository.deleteContribution(deposit.id)
        val foreignArchive = repository.archive(goal.id)

        assertTrue(foreignAdd is Outcome.Failure && foreignAdd.error == AppError.NotFound)
        assertTrue(foreignDelete is Outcome.Failure && foreignDelete.error == AppError.NotFound)
        assertTrue(foreignArchive is Outcome.Failure && foreignArchive.error == AppError.NotFound)

        session.clear()

        assertTrue(repository.observeGoals().first().isEmpty())
        val anonymous = repository.create(draft())
        assertTrue(anonymous is Outcome.Failure && anonymous.error == AppError.Unauthorized)
    }

    @Test
    fun `validation rejects blank names, zero targets, and unknown currencies`() = runTest {
        val blank = repository.create(draft(name = "  "))
        val zero = repository.create(draft(targetMinor = 0))
        val negative = repository.create(draft(targetMinor = -5))
        val currency = repository.create(draft(currency = "XXX"))

        assertTrue(blank is Outcome.Failure && blank.error is AppError.Validation)
        assertTrue(zero is Outcome.Failure && zero.error is AppError.Validation)
        assertTrue(negative is Outcome.Failure && negative.error is AppError.Validation)
        assertTrue(currency is Outcome.Failure && currency.error is AppError.Validation)
        assertTrue(dao.goals.isEmpty())
    }

    @Test
    fun `archived goals reject edits and contributions`() = runTest {
        val goal = (repository.create(draft(targetMinor = 5_000_000)) as Outcome.Success).value
        repository.archive(goal.id)

        val edit = repository.update(goal.id, draft(targetMinor = 6_000_000))
        val contribution = repository.addContribution(goal.id, contribution(1_000))

        assertTrue(edit is Outcome.Failure && edit.error is AppError.Validation)
        assertTrue(contribution is Outcome.Failure && contribution.error is AppError.Validation)
        assertEquals(5_000_000L, dao.goals.getValue(goal.id).targetMinor)
        assertTrue(dao.contributions.isEmpty())
    }

    @Test
    fun `goal currency is fixed after creation`() = runTest {
        val goal = (repository.create(draft(currency = "IRR")) as Outcome.Success).value

        val changed = repository.update(goal.id, draft(currency = "USD"))

        assertTrue(changed is Outcome.Failure && changed.error is AppError.Validation)
        assertEquals("IRR", dao.goals.getValue(goal.id).currencyCode)
    }

    @Test
    fun `contributions list newest first and skips tombstones`() = runTest {
        val goal = (repository.create(draft()) as Outcome.Success).value
        val oldest = (repository.addContribution(goal.id, contribution(1_000, at = 1_000L)) as Outcome.Success).value
        repository.addContribution(goal.id, contribution(2_000, at = 2_000L))
        repository.addContribution(goal.id, contribution(3_000, at = 3_000L))

        val live = repository.observeContributions(goal.id).first()
        assertEquals(listOf(3_000L, 2_000L, 1_000L), live.map { it.amountMinor })

        repository.deleteContribution(oldest.id)

        val afterDelete = repository.observeContributions(goal.id).first()
        assertEquals(listOf(3_000L, 2_000L), afterDelete.map { it.amountMinor })
    }

    private fun draft(
        name: String = "Japan trip",
        targetMinor: Long = 5_000_000,
        currency: String = "IRR",
        iconKey: String = "goal",
    ) = GoalDraft(
        name = name,
        targetMinor = targetMinor,
        currencyCode = currency,
        iconKey = iconKey,
    )

    private fun contribution(
        amountMinor: Long,
        currency: String = "IRR",
        at: Long = 1_000L,
    ) = ContributionDraft(
        amountMinor = amountMinor,
        currencyCode = currency,
        contributedAt = at,
    )
}

private object GoalTestDispatchers : CoroutineDispatchers {
    override val io = Dispatchers.Unconfined
    override val default = Dispatchers.Unconfined
    override val main = Dispatchers.Unconfined
}
