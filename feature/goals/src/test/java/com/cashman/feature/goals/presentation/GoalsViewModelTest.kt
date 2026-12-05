package com.cashman.feature.goals.presentation

import com.cashman.core.model.GoalContribution
import com.cashman.core.model.GoalStatus
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.progress
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.sampleContribution
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.sampleGoal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalsViewModelTest {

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
    fun `cards and hero totals come from repository progress`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeGoalRepository(progress()))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.loading)
        assertEquals(1, state.activeGoals.size)
        val card = state.activeGoals.single()
        assertEquals("Laptop fund", card.name)
        assertEquals(14_600_000L, card.savedMinor)
        assertEquals(40_000_000L, card.targetMinor)
        assertEquals(37, card.percentSaved)
        assertEquals(0.365f, card.fraction, 0.001f)
        assertEquals(14_600_000L, state.totalSavedMinor)
        assertEquals(40_000_000L, state.totalTargetMinor)
        assertEquals(37, state.totalPercent)
        assertEquals("IRR", state.currencyCode)
        assertEquals(0, state.fractionDigits)
    }

    @Test
    fun `completed goals move to their own tab and leave the totals`() = runTest(dispatcher) {
        val repository = FakeGoalRepository()
        repository.emitGoals(
            listOf(
                progress(),
                progress(
                    contributedMinor = 4_800_000L,
                    goal = sampleGoal(id = "goal-2", name = "Headphones", targetMinor = 4_800_000L)
                        .copy(status = GoalStatus.COMPLETED),
                ),
            ),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        var state = viewModel.uiState.value
        assertEquals(GoalsFilter.Active, state.filter)
        assertEquals(listOf("Laptop fund"), state.activeGoals.map { it.name })
        assertEquals(listOf("Headphones"), state.completedGoals.map { it.name })
        assertEquals(14_600_000L, state.totalSavedMinor)

        viewModel.onSelectFilter(GoalsFilter.Completed)
        state = viewModel.uiState.value
        assertEquals(GoalsFilter.Completed, state.filter)
        assertEquals(listOf("Headphones"), state.visibleGoals.map { it.name })
    }

    @Test
    fun `deadline renders a label and no deadline stays null`() = runTest(dispatcher) {
        val repository = FakeGoalRepository()
        repository.emitGoals(
            listOf(
                progress(goal = sampleGoal(deadlineEpochDay = LocalDate.of(2027, 1, 31).toEpochDay())),
                progress(contributedMinor = 0L, goal = sampleGoal(id = "goal-2", name = "Trip")),
            ),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        val cards = viewModel.uiState.value.activeGoals
        assertEquals("31 Jan", cards[0].deadlineLabel)
        assertNull(cards[1].deadlineLabel)
    }

    @Test
    fun `streaks come from the contribution flow`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress())
        repository.emitContributions(
            "goal-1",
            listOf(
                contribution("c1", "2026-12-02T10:00:00Z"),
                contribution("c2", "2026-11-25T10:00:00Z"),
                contribution("c3", "2026-10-01T10:00:00Z"),
            ),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.activeGoals.single().streakWeeks)
        assertEquals(2, state.bestStreakWeeks)
    }

    @Test
    fun `a passed deadline flags the hero as needing a push`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(
            progress(
                goal = sampleGoal(deadlineEpochDay = LocalDate.of(2026, 11, 1).toEpochDay()),
            ),
        )
        repository.emitContributions("goal-1", listOf(contribution("c1", "2026-12-02T10:00:00Z")))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.behindCount)
        assertEquals(0, state.onPaceCount)
    }

    @Test
    fun `a reachable deadline counts as on pace`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(
            progress(
                contributedMinor = 7_000_000L,
                goal = sampleGoal(
                    targetMinor = 10_000_000L,
                    deadlineEpochDay = LocalDate.of(2026, 12, 10).toEpochDay(),
                ),
            ),
        )
        repository.emitContributions("goal-1", listOf(contribution("c1", "2026-11-28T10:00:00Z")))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.onPaceCount)
        assertEquals(0, state.behindCount)
    }

    @Test
    fun `an empty repository is an empty state, not a loading screen`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeGoalRepository())
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.loading)
        assertTrue(state.isEmpty)
        assertEquals(0, state.bestStreakWeeks)
    }

    @Test
    fun `the dominant currency drives fraction digits`() = runTest(dispatcher) {
        val repository = FakeGoalRepository()
        repository.emitGoals(
            listOf(
                progress(
                    contributedMinor = 1_250L,
                    goal = sampleGoal(id = "g1", currencyCode = "USD", targetMinor = 2_500L),
                ),
                progress(
                    contributedMinor = 500L,
                    goal = sampleGoal(id = "g2", currencyCode = "USD", targetMinor = 1_000L),
                ),
                progress(contributedMinor = 1_000L, goal = sampleGoal(id = "g3")),
            ),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("USD", state.currencyCode)
        assertEquals(2, state.fractionDigits)
    }

    private fun contribution(id: String, instant: String): GoalContribution =
        sampleContribution(id = id, contributedAt = Instant.parse(instant).toEpochMilli())

    private fun viewModel(repository: FakeGoalRepository) = GoalsViewModel(repository, clock)
}
