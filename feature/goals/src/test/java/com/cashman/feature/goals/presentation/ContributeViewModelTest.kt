package com.cashman.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import com.cashman.core.designsystem.state.SubmitState
import com.cashman.core.model.AppError
import com.cashman.core.model.Outcome
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.progress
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
class ContributeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-12-05T10:15:30Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `valid contribution uses the clock timestamp and the goal currency`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress())
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("2000000")
        viewModel.onNoteChange("  Skipped a taxi  ")
        viewModel.onAdd()
        advanceUntilIdle()

        val (goalId, draft) = repository.contributions.single()
        assertEquals("goal-1", goalId)
        assertEquals(2_000_000L, draft.amountMinor)
        assertEquals("IRR", draft.currencyCode)
        assertEquals(clock.millis(), draft.contributedAt)
        assertEquals("Skipped a taxi", draft.note)
        assertTrue(viewModel.uiState.value.saved)
        assertEquals(SubmitState.Idle, viewModel.uiState.value.submitState)
    }

    @Test
    fun `blank or zero amounts are blocked before reaching the repository`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress())
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAdd()
        assertEquals("Enter an amount above zero.", viewModel.uiState.value.amountError)

        viewModel.onAmountChange("0")
        viewModel.onAdd()
        assertEquals("Enter an amount above zero.", viewModel.uiState.value.amountError)

        viewModel.onAmountChange("12a")
        viewModel.onAdd()
        assertEquals("Enter a valid amount.", viewModel.uiState.value.amountError)

        assertTrue(repository.contributions.isEmpty())
        assertFalse(viewModel.uiState.value.saved)
    }

    @Test
    fun `fraction digits above the goal currency are rejected`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(
            progress(goal = sampleGoal(currencyCode = "USD")),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("12.345")
        viewModel.onAdd()
        advanceUntilIdle()

        assertEquals("Use at most 2 decimal places.", viewModel.uiState.value.amountError)
        assertTrue(repository.contributions.isEmpty())
    }

    @Test
    fun `failure keeps entered amount and note`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress()).apply {
            contributeResult = Outcome.Failure(AppError.Offline)
        }
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("500000")
        viewModel.onNoteChange("Week 3")
        viewModel.onAdd()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.submitState is SubmitState.Failed)
        assertEquals("500000", state.amountInput)
        assertEquals("Week 3", state.note)
        assertFalse(state.saved)
        assertTrue(state.canAdd)
    }

    @Test
    fun `blank note is stored as null and long notes are capped`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress())
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("1000")
        viewModel.onNoteChange("   ")
        viewModel.onAdd()
        advanceUntilIdle()

        viewModel.onNoteChange("x".repeat(120))
        assertEquals(80, viewModel.uiState.value.note.length)
        assertNull(repository.contributions.single().second.note)
    }

    @Test
    fun `crossing the target celebrates once with the full saved total`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress(contributedMinor = 14_600_000))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("25400000")
        viewModel.onAdd()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.justCompleted)
        assertTrue(state.saved)
        assertEquals(40_000_000L, state.totalSavedMinor)
        assertEquals(40_000_000L, state.targetMinor)
        assertEquals(1, repository.contributions.size)
    }

    @Test
    fun `a goal that was already reached does not celebrate again`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress(contributedMinor = 40_000_000))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("1000")
        viewModel.onAdd()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.saved)
        assertFalse(state.justCompleted)
    }

    @Test
    fun `keep it closes the sheet`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress(contributedMinor = 39_000_000))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("1000000")
        viewModel.onAdd()
        advanceUntilIdle()
        viewModel.onKeepIt()

        assertTrue(viewModel.uiState.value.justCompleted)
        assertTrue(viewModel.uiState.value.closed)
    }

    @Test
    fun `archive persists through the repository and closes`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress(contributedMinor = 39_000_000))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("1000000")
        viewModel.onAdd()
        advanceUntilIdle()
        viewModel.onArchive()
        advanceUntilIdle()

        assertEquals(listOf("goal-1"), repository.archived)
        assertTrue(viewModel.uiState.value.closed)
    }

    @Test
    fun `archive failure keeps the sheet open`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress(contributedMinor = 39_000_000)).apply {
            archiveResult = Outcome.Failure(AppError.Offline)
        }
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("1000000")
        viewModel.onAdd()
        advanceUntilIdle()
        viewModel.onArchive()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.archiveState is SubmitState.Failed)
        assertFalse(state.closed)
    }

    @Test
    fun `missing goal disables the sheet`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeGoalRepository(initial = null))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.notFound)
        assertFalse(state.loading)
        assertFalse(state.canAdd)
    }

    @Test
    fun `remaining amount comes from the goal progress`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeGoalRepository(progress(contributedMinor = 14_600_000)))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Laptop fund", state.goalName)
        assertEquals(25_400_000L, state.remainingMinor)
        assertNotNull(state.currency)
        assertEquals("IRR", state.currency.isoCode)
    }

    private fun viewModel(repository: FakeGoalRepository) = ContributeViewModel(
        repository = repository,
        clock = clock,
        savedStateHandle = SavedStateHandle(mapOf(GOAL_ID_ARG to "goal-1")),
    )
}
