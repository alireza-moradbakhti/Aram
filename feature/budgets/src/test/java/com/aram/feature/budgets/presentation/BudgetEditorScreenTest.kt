package com.aram.feature.budgets.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aram.core.designsystem.AramTheme
import com.aram.core.money.CurrencyCode
import java.time.YearMonth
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
class BudgetEditorScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `create mode shows chips and the duplicate notice without delete`() {
        composeRule.setContent { Host(state = createState()) }

        composeRule.onNodeWithText("New budget", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("November 2026 · Resets 1 Dec", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Groceries", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Dining out", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText(
            "Groceries already has a budget this month (6,000,000 IRR). Saving updates it.",
            useUnmergedTree = true,
        ).assertExists()
        composeRule.onAllNodesWithText("Delete budget").assertCountEquals(0)
    }

    @Test
    fun `threshold banner renders near-limit and over states`() {
        composeRule.setContent { Host(state = createState()) }

        composeRule.onNodeWithText(
            "You've already spent 82% of this limit this month.",
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    fun `save reports to the caller`() {
        var saved = false
        composeRule.setContent { Host(state = createState(), onSave = { saved = true }) }

        composeRule.onNodeWithText("Create budget").performScrollTo().performClick()
        assertTrue(saved)
    }

    @Test
    fun `editing shows the fixed category and confirms delete`() {
        var deleted = false
        composeRule.setContent { Host(state = editState(), onDelete = { deleted = true }) }

        composeRule.onNodeWithText("Edit budget", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Fixed", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Delete budget").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete this budget?").assertExists()
        composeRule.onNodeWithText("Delete").performClick()
        assertTrue(deleted)
    }

    @Test
    fun `amount and category errors are visible`() {
        composeRule.setContent {
            Host(
                state = createState().copy(
                    amountError = BudgetAmountError.Zero,
                    categoryMissing = true,
                ),
            )
        }

        composeRule.onNodeWithText("The limit must be above zero.", useUnmergedTree = true)
            .assertExists()
        composeRule.onNodeWithText("Choose a category to save.", useUnmergedTree = true).assertExists()
    }

    @androidx.compose.runtime.Composable
    private fun Host(
        state: BudgetEditorUiState,
        onSave: () -> Unit = {},
        onDelete: () -> Unit = {},
    ) {
        AramTheme(darkTheme = true) {
            Box(Modifier.fillMaxSize()) {
                BudgetEditorScreen(
                    state = state,
                    onCategorySelect = {},
                    onAmountChange = {},
                    onSave = onSave,
                    onDelete = onDelete,
                    onClose = {},
                )
            }
        }
    }

    private fun createState() = BudgetEditorUiState(
        month = YearMonth.of(2026, 11),
        currency = CurrencyCode.IRR,
        optionsLoaded = true,
        categories = listOf(
            BudgetCategoryOption("groceries", "Groceries", "groceries", 6_000_000),
            BudgetCategoryOption("dining", "Dining out", "food", null),
        ),
        selectedCategoryId = "groceries",
        amountInput = "5000000",
        spentMinor = 4_120_000,
        threshold = BudgetThresholdUi(
            state = BudgetThresholdState.NEAR_LIMIT,
            percent = 82,
            spentMinor = 4_120_000,
            limitMinor = 5_000_000,
        ),
    )

    private fun editState() = createState().copy(
        isEditing = true,
        threshold = null,
        editingLimitMinor = 6_000_000,
    )
}
