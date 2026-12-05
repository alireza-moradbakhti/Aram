package com.cashman.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import com.cashman.core.designsystem.state.SubmitState
import com.cashman.core.model.AppError
import com.cashman.core.model.Outcome
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.progress
import com.cashman.feature.goals.presentation.FakeGoalRepository.Companion.sampleGoal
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalEditorViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `create sends a trimmed draft with the selected type and deadline`() = runTest(dispatcher) {
        val repository = FakeGoalRepository()
        val viewModel = GoalEditorViewModel(repository, SavedStateHandle())

        viewModel.onNameChange("  New laptop  ")
        viewModel.onTargetChange("20000000")
        viewModel.onDeadlineChange(20_431L)
        viewModel.onIconChange("phone")
        viewModel.onSave()
        advanceUntilIdle()

        val draft = repository.created.single()
        assertEquals("New laptop", draft.name)
        assertEquals(20_000_000L, draft.targetMinor)
        assertEquals("IRR", draft.currencyCode)
        assertEquals(20_431L, draft.deadlineEpochDay)
        assertEquals("phone", draft.iconKey)
        assertTrue(viewModel.uiState.value.saved)
    }

    @Test
    fun `edit prefills the goal and leaves contributions untouched`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(
            progress(
                contributedMinor = 14_600_000,
                goal = sampleGoal(
                    name = "Laptop fund",
                    targetMinor = 40_000_000,
                    deadlineEpochDay = 20_431L,
                    iconKey = "trip",
                ),
            ),
        )
        val viewModel = GoalEditorViewModel(
            repository,
            SavedStateHandle(mapOf(GOAL_ID_ARG to "goal-1")),
        )
        advanceUntilIdle()

        val prefilled = viewModel.uiState.value
        assertEquals("Laptop fund", prefilled.name)
        assertEquals("40000000", prefilled.targetInput)
        assertEquals(20_431L, prefilled.deadlineEpochDay)
        assertEquals("trip", prefilled.iconKey)
        assertTrue(prefilled.isEditing)

        viewModel.onNameChange("Laptop fund II")
        viewModel.onSave()
        advanceUntilIdle()

        val (id, draft) = repository.updated.single()
        assertEquals("goal-1", id)
        assertEquals("Laptop fund II", draft.name)
        assertEquals(40_000_000L, draft.targetMinor)
        assertTrue(repository.contributions.isEmpty())
    }

    @Test
    fun `blank name and zero target block the save`() = runTest(dispatcher) {
        val repository = FakeGoalRepository()
        val viewModel = GoalEditorViewModel(repository, SavedStateHandle())

        viewModel.onSave()
        assertEquals("Give the goal a name.", viewModel.uiState.value.nameError)

        viewModel.onNameChange("Trip")
        viewModel.onSave()
        assertEquals("Enter a target above zero.", viewModel.uiState.value.targetError)

        assertTrue(repository.created.isEmpty())
    }

    @Test
    fun `edit keeps the goal currency when the target is formatted with decimals`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(
            progress(
                goal = sampleGoal(currencyCode = "USD", targetMinor = 12_550L),
            ),
        )
        val viewModel = GoalEditorViewModel(
            repository,
            SavedStateHandle(mapOf(GOAL_ID_ARG to "goal-1")),
        )
        advanceUntilIdle()

        assertEquals("125.5", viewModel.uiState.value.targetInput)

        viewModel.onSave()
        advanceUntilIdle()

        val draft = repository.updated.single().second
        assertEquals("USD", draft.currencyCode)
        assertEquals(12_550L, draft.targetMinor)
    }

    @Test
    fun `failure keeps the entered values`() = runTest(dispatcher) {
        val repository = FakeGoalRepository().apply {
            createResult = Outcome.Failure(AppError.Storage())
        }
        val viewModel = GoalEditorViewModel(repository, SavedStateHandle())

        viewModel.onNameChange("Bike")
        viewModel.onTargetChange("9000000")
        viewModel.onSave()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.submitState is SubmitState.Failed)
        assertEquals("Bike", state.name)
        assertEquals("9000000", state.targetInput)
        assertFalse(state.saved)
        assertTrue(state.canSave)
    }

    @Test
    fun `validation errors from the repository land on the matching field`() = runTest(dispatcher) {
        val repository = FakeGoalRepository().apply {
            createResult = Outcome.Failure(
                AppError.Validation(mapOf("target" to "Target is too large.")),
            )
        }
        val viewModel = GoalEditorViewModel(repository, SavedStateHandle())

        viewModel.onNameChange("House")
        viewModel.onTargetChange("5000000")
        viewModel.onSave()
        advanceUntilIdle()

        assertEquals("Target is too large.", viewModel.uiState.value.targetError)
        assertTrue(viewModel.uiState.value.submitState is SubmitState.Failed)
    }

    @Test
    fun `archive asks the repository and flags the sheet`() = runTest(dispatcher) {
        val repository = FakeGoalRepository(progress())
        val viewModel = GoalEditorViewModel(
            repository,
            SavedStateHandle(mapOf(GOAL_ID_ARG to "goal-1")),
        )
        advanceUntilIdle()

        viewModel.onArchive()
        advanceUntilIdle()

        assertEquals("goal-1", repository.archived.single())
        assertTrue(viewModel.uiState.value.archived)
    }

    @Test
    fun `missing goal is reported instead of an empty editor`() = runTest(dispatcher) {
        val viewModel = GoalEditorViewModel(
            FakeGoalRepository(initial = null),
            SavedStateHandle(mapOf(GOAL_ID_ARG to "goal-404")),
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notFound)
        assertFalse(viewModel.uiState.value.canSave)
    }
}
