package com.cashman.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import com.cashman.core.model.GoalStatus
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.progress
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.sampleContribution
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.sampleGoal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `detail reports amounts, pace, and month groups newest first`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress(contributedMinor = 14_600_000))
        repository.emitContributions(
            "goal-1",
            listOf(
                contribution("c1", 2_000_000, "2026-12-03T10:00:00Z", "Week 1"),
                contribution("c2", 1_800_000, "2026-11-25T10:00:00Z", null),
            ),
        )

        val viewModel = viewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.loading)
        assertEquals("Laptop fund", state.name)
        assertEquals(14_600_000L, state.savedMinor)
        assertEquals(40_000_000L, state.targetMinor)
        assertEquals(25_400_000L, state.remainingMinor)
        assertEquals(37, state.percent)
        assertEquals(7_300_000L, state.weeklyAverageMinor)
        assertNotNull(state.projectedLabel)
        assertTrue(state.hasHistory)

        assertEquals(2, state.groups.size)
        assertEquals("December", state.groups[0].monthLabel)
        assertEquals("Week 1", state.groups[0].rows[0].title)
        assertEquals("Thu 3 Dec", state.groups[0].rows[0].subtitle)
        assertEquals("November", state.groups[1].monthLabel)
        assertEquals("Contribution", state.groups[1].rows[0].title)
        assertEquals("Wed 25 Nov", state.groups[1].rows[0].subtitle)
    }

    @Test
    fun `a completed goal reports reached with no remaining`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(
            progress(
                contributedMinor = 40_000_000,
                goal = sampleGoal(status = GoalStatus.COMPLETED),
            ),
        )

        val viewModel = viewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isCompleted)
        assertEquals(0L, state.remainingMinor)
        assertEquals(100, state.percent)
        assertEquals(1f, state.fraction)
        assertFalse(state.hasHistory)
    }

    @Test
    fun `a goal without contributions has no history and no pace`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeGoalRepository(progress(contributedMinor = 0)))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.hasHistory)
        assertNull(state.projectedLabel)
        assertEquals(0L, state.weeklyAverageMinor)
    }

    @Test
    fun `missing goal is reported as not found`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeGoalRepository(initial = null))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.notFound)
        assertFalse(state.loading)
    }

    private fun viewModel(repository: FakeGoalRepository) = GoalDetailViewModel(
        repository = repository,
        clock = clock,
        savedStateHandle = SavedStateHandle(mapOf(GOAL_ID_ARG to "goal-1")),
    )

    private fun contribution(
        id: String,
        amountMinor: Long,
        instant: String,
        note: String?,
    ) = sampleContribution(
        id = id,
        goalId = "goal-1",
        amountMinor = amountMinor,
        contributedAt = Instant.parse(instant).toEpochMilli(),
        note = note,
    )
}
