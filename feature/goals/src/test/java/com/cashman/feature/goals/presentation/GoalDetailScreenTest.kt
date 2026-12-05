package com.cashman.feature.goals.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cashman.core.designsystem.CashmanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h1000dp-xhdpi")
class GoalDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `detail shows the arc amounts pace and history`() {
        composeRule.setContent {
            Host(
                state.copy(
                    groups = listOf(
                        GoalContributionGroupUi(
                            monthLabel = "December",
                            rows = listOf(
                                GoalContributionRowUi(
                                    id = "c1",
                                    title = "Skipped a taxi",
                                    subtitle = "Thu 3 Dec",
                                    amountMinor = 2_000_000,
                                ),
                            ),
                        ),
                    ),
                    hasHistory = true,
                ),
            )
        }

        composeRule.onNodeWithText("Laptop fund").assertExists()
        composeRule.onNodeWithText("of 40,000,000").assertExists()
        composeRule.onNodeWithText("25,400,000 to go").assertExists()
        composeRule.onNodeWithText("37% saved").assertExists()
        composeRule.onNodeWithText("4-week streak").assertExists()
        composeRule.onNodeWithText("≈ 2,000,000 / week").assertExists()
        composeRule.onNodeWithText("At this pace you'll hit the target by 18 Jan.").assertExists()
        composeRule.onNodeWithText("December").assertExists()
        composeRule.onNodeWithText("Skipped a taxi").assertExists()
        composeRule.onNodeWithText("Thu 3 Dec").assertExists()
        composeRule.onNodeWithText("+2,000,000").assertExists()
    }

    @Test
    fun `add money and edit wire to their actions`() {
        var added: String? = null
        var edited: String? = null
        composeRule.setContent {
            CashmanTheme {
                GoalDetailScreen(
                    state = state,
                    onAddMoney = { added = it },
                    onEdit = { edited = it },
                )
            }
        }

        composeRule.onNodeWithText("Add money").performClick()
        composeRule.onNodeWithContentDescription("Edit goal").performClick()
        composeRule.runOnIdle {
            assertEquals("goal-1", added)
            assertEquals("goal-1", edited)
        }
    }

    @Test
    fun `empty history offers the first contribution`() {
        composeRule.setContent {
            Host(state.copy(hasHistory = false))
        }

        composeRule.onNodeWithText("No contributions yet").assertExists()
        composeRule.onNodeWithText("Add money to start the streak.").assertExists()
    }

    @Test
    fun `a completed goal shows the reached insight`() {
        composeRule.setContent {
            Host(
                state.copy(
                    isCompleted = true,
                    savedMinor = 40_000_000,
                    remainingMinor = 0,
                    percent = 100,
                    fraction = 1f,
                ),
            )
        }

        composeRule.onNodeWithText("Completed").assertExists()
        composeRule.onNodeWithText("Target reached").assertExists()
        composeRule.onNodeWithText("Goal reached").assertExists()
        composeRule.onNodeWithText("This goal is fully funded. Keep contributing or archive it from the goals list.").assertExists()
    }

    @Test
    fun `a missing goal is reported`() {
        composeRule.setContent {
            Host(state.copy(goalId = "gone", loading = false, notFound = true))
        }

        composeRule.onNodeWithText("This goal isn't available anymore.").assertExists()
    }

    @Composable
    private fun Host(state: GoalDetailUiState) {
        CashmanTheme {
            GoalDetailScreen(state = state)
        }
    }

    private val state = GoalDetailUiState(
        goalId = "goal-1",
        loading = false,
        name = "Laptop fund",
        currencyCode = "IRR",
        fractionDigits = 0,
        savedMinor = 14_600_000,
        targetMinor = 40_000_000,
        remainingMinor = 25_400_000,
        fraction = 0.365f,
        percent = 37,
        streakWeeks = 4,
        weeklyAverageMinor = 2_000_000,
        projectedLabel = "18 Jan",
        onTrackForDeadline = true,
    )
}
