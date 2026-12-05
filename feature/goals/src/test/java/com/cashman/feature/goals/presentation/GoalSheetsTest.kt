package com.cashman.feature.goals.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cashman.core.designsystem.CashmanTheme
import com.cashman.core.money.CurrencyCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h1000dp-xhdpi")
class GoalSheetsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `contribute sheet shows the goal, remaining amount, and blocks empty input`() {
        composeRule.setContent {
            HostContribute(
                state = ContributeUiState(
                    goalId = "goal-1",
                    loading = false,
                    goalName = "Laptop fund",
                    currency = CurrencyCode.IRR,
                    remainingMinor = 25_400_000L,
                ),
            )
        }

        composeRule.onNodeWithText("Add to Laptop fund").assertExists()
        composeRule.onNodeWithText("Needs 25,400,000 IRR").assertExists()
        composeRule.onNodeWithText("Counts today").assertExists()
        composeRule.onNodeWithText("Add to goal").assertIsNotEnabled()
    }

    @Test
    fun `contribute sheet enables the button and surfaces inline errors`() {
        composeRule.setContent {
            HostContribute(
                state = ContributeUiState(
                    goalId = "goal-1",
                    loading = false,
                    goalName = "Laptop fund",
                    amountInput = "12a",
                    amountError = "Enter a valid amount.",
                ),
            )
        }

        composeRule.onNodeWithText("Enter a valid amount.").assertExists()
        composeRule.onNodeWithText("Add to goal").assertIsEnabled()
    }

    @Test
    fun `goal reached celebration offers keep or archive`() {
        var kept = false
        var archived = false
        composeRule.setContent {
            CashmanTheme(darkTheme = true) {
                ContributeScreen(
                    state = ContributeUiState(
                        goalId = "goal-1",
                        loading = false,
                        goalName = "Laptop fund",
                        currency = CurrencyCode.IRR,
                        targetMinor = 40_000_000,
                        totalSavedMinor = 40_000_000,
                        saved = true,
                        justCompleted = true,
                    ),
                    onAmountChange = {},
                    onNoteChange = {},
                    onAdd = {},
                    onClose = {},
                    onKeepIt = { kept = true },
                    onArchive = { archived = true },
                )
            }
        }

        composeRule.onNodeWithText("Goal reached").assertExists()
        composeRule.onNodeWithText("Laptop fund is fully funded.").assertExists()
        composeRule.onNodeWithText("40,000,000").assertExists()

        composeRule.onNodeWithText("Keep it").performClick()
        composeRule.runOnIdle { assertTrue(kept) }

        composeRule.onNodeWithText("Archive goal").performClick()
        composeRule.runOnIdle { assertTrue(archived) }
    }

    @Test
    fun `contribute sheet reports a missing goal`() {
        composeRule.setContent {
            HostContribute(
                state = ContributeUiState(
                    goalId = "goal-1",
                    loading = false,
                    notFound = true,
                ),
            )
        }

        composeRule.onNodeWithText("This goal isn't available anymore.").assertExists()
    }

    @Test
    fun `goal editor create view has an empty deadline and type chips`() {
        var selectedType: String? = null
        composeRule.setContent {
            CashmanTheme(darkTheme = true) {
                GoalEditorScreen(
                    state = GoalEditorUiState(loading = false),
                    onNameChange = {},
                    onTargetChange = {},
                    onDeadlineChange = {},
                    onIconChange = { selectedType = it },
                    onSave = {},
                    onArchive = {},
                    onClose = {},
                )
            }
        }

        composeRule.onNodeWithText("New goal").assertExists()
        composeRule.onNodeWithText("Goal name").assertExists()
        composeRule.onNodeWithText("TARGET AMOUNT").assertExists()
        composeRule.onNodeWithText("Target date").assertExists()
        composeRule.onNodeWithText("None").assertExists()
        composeRule.onNodeWithText("Laptop").assertExists()
        composeRule.onNodeWithText("Phone").assertExists()
        composeRule.onNodeWithText("Trip").assertExists()
        composeRule.onNodeWithText("Safety").assertExists()
        composeRule.onNodeWithText("Create goal").assertIsNotEnabled()

        composeRule.onNodeWithText("Phone").performClick()
        composeRule.runOnIdle { assertEquals("phone", selectedType) }
    }

    @Test
    fun `goal editor edit view can archive with a confirmation`() {
        var archived = false
        composeRule.setContent {
            CashmanTheme(darkTheme = true) {
                GoalEditorScreen(
                    state = GoalEditorUiState(
                        goalId = "goal-1",
                        name = "Laptop fund",
                        targetInput = "40000000",
                        currency = CurrencyCode.IRR,
                    ),
                    onNameChange = {},
                    onTargetChange = {},
                    onDeadlineChange = {},
                    onIconChange = {},
                    onSave = {},
                    onArchive = { archived = true },
                    onClose = {},
                )
            }
        }

        composeRule.onNodeWithText("Edit goal").assertExists()
        composeRule.onNodeWithText("Save changes").assertIsEnabled()
        composeRule.onNodeWithText("40000000").assertExists()

        composeRule.onNodeWithText("Archive goal").performClick()
        composeRule.onNodeWithText("Archive this goal?").assertExists()

        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Archive this goal?").assertDoesNotExist()

        composeRule.onNodeWithText("Archive goal").performClick()
        composeRule.onNodeWithText("Archive").performClick()
        composeRule.runOnIdle { assertTrue(archived) }
    }

    @Test
    fun `goal editor shows field errors`() {
        composeRule.setContent {
            CashmanTheme(darkTheme = true) {
                GoalEditorScreen(
                    state = GoalEditorUiState(
                        loading = false,
                        nameError = "Give the goal a name.",
                        targetError = "Enter a target above zero.",
                    ),
                    onNameChange = {},
                    onTargetChange = {},
                    onDeadlineChange = {},
                    onIconChange = {},
                    onSave = {},
                    onArchive = {},
                    onClose = {},
                )
            }
        }

        composeRule.onNodeWithText("Give the goal a name.").assertExists()
        composeRule.onNodeWithText("Enter a target above zero.").assertExists()
    }

    @Composable
    private fun HostContribute(state: ContributeUiState) {
        CashmanTheme(darkTheme = true) {
            ContributeScreen(
                state = state,
                onAmountChange = {},
                onNoteChange = {},
                onAdd = {},
                onClose = {},
            )
        }
    }
}
