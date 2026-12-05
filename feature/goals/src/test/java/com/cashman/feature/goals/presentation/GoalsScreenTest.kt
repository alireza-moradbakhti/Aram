package com.cashman.feature.goals.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cashman.core.designsystem.CashmanTheme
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
class GoalsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `active cards show amounts, deadline, and streak beside the hero`() {
        composeRule.setContent {
            Host(
                GoalsUiState(
                    loading = false,
                    activeGoals = listOf(card(streak = 4, deadline = "31 Jan")),
                    totalSavedMinor = 14_600_000L,
                    totalTargetMinor = 40_000_000L,
                    totalPercent = 37,
                    totalFraction = 0.365f,
                    bestStreakWeeks = 4,
                    onPaceCount = 1,
                ),
            )
        }

        composeRule.onNodeWithText("SAVED TOWARD GOALS").assertExists()
        composeRule.onNodeWithText("14,600,000 / 40,000,000").assertExists()
        composeRule.onNodeWithText("37% saved · due 31 Jan").assertExists()
        composeRule.onNodeWithText("4-week streak").assertExists()
        composeRule.onNodeWithText("Across 1 active goal").assertExists()
        composeRule.onNodeWithText("Best streak 4 weeks").assertExists()
        composeRule.onNodeWithText("37% of 40,000,000").assertExists()
        composeRule.onNodeWithText("1 goal on pace").assertExists()
    }

    @Test
    fun `a goal without a deadline shows the alternative`() {
        composeRule.setContent {
            Host(
                GoalsUiState(
                    loading = false,
                    activeGoals = listOf(card(streak = 0, deadline = null)),
                    totalSavedMinor = 14_600_000L,
                    totalTargetMinor = 40_000_000L,
                    totalPercent = 37,
                ),
            )
        }

        composeRule.onNodeWithText("37% saved · no target date").assertExists()
        composeRule.onNodeWithText("No streak yet").assertExists()
    }

    @Test
    fun `the empty state offers a create-goal call to action`() {
        var created = false
        composeRule.setContent {
            Host(GoalsUiState(loading = false), onCreateGoal = { created = true })
        }

        composeRule.onNodeWithText("No goals yet").assertExists()
        composeRule.onNodeWithText("Create a goal").performClick()
        assertTrue(created)
    }

    @Test
    fun `the completed tab lists reached goals with a done marker`() {
        composeRule.setContent {
            Host(
                GoalsUiState(
                    loading = false,
                    filter = GoalsFilter.Completed,
                    activeGoals = listOf(card(streak = 4, deadline = "31 Jan")),
                    completedGoals = listOf(
                        card(
                            id = "goal-2",
                            name = "Headphones",
                            savedMinor = 4_800_000L,
                            targetMinor = 4_800_000L,
                            fraction = 1f,
                            percent = 100,
                            streak = 0,
                            deadline = null,
                            completed = true,
                        ),
                    ),
                ),
            )
        }

        composeRule.onNodeWithText("Headphones").assertExists()
        composeRule.onNodeWithText("4,800,000 / 4,800,000").assertExists()
        composeRule.onNodeWithText("Done").assertExists()
        composeRule.onNodeWithText("1 goal").assertExists()
    }

    @Test
    fun `cards expose one spoken sentence and a progress value`() {
        composeRule.setContent {
            Host(
                GoalsUiState(
                    loading = false,
                    activeGoals = listOf(card(streak = 4, deadline = "31 Jan")),
                    totalSavedMinor = 14_600_000L,
                    totalTargetMinor = 40_000_000L,
                    totalPercent = 37,
                ),
            )
        }

        composeRule.onNodeWithContentDescription(
            "Laptop fund: 14,600,000 of 40,000,000 IRR, 37% saved, due 31 Jan, 4-week streak.",
        ).assertExists()
        composeRule.onNodeWithTag(goalCardTag("goal-1"))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    androidx.compose.ui.semantics.ProgressBarRangeInfo(0.365f, 0f..1f),
                ),
            )
    }

    private fun card(
        id: String = "goal-1",
        name: String = "Laptop fund",
        savedMinor: Long = 14_600_000L,
        targetMinor: Long = 40_000_000L,
        fraction: Float = 0.365f,
        percent: Int = 37,
        streak: Int = 4,
        deadline: String? = null,
        completed: Boolean = false,
    ) = GoalCardUi(
        id = id,
        name = name,
        savedMinor = savedMinor,
        targetMinor = targetMinor,
        fraction = fraction,
        percentSaved = percent,
        deadlineLabel = deadline,
        streakWeeks = streak,
        isCompleted = completed,
    )

    @Composable
    private fun Host(
        state: GoalsUiState,
        onCreateGoal: () -> Unit = {},
    ) {
        CashmanTheme {
            GoalsScreen(
                state = state,
                onCreateGoal = onCreateGoal,
                onOpenGoal = {},
                onSelectFilter = {},
            )
        }
    }
}
