package com.cashman.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
class SharedComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `progress bar clamps the value and announces it`() {
        composeRule.setContent {
            CashmanTheme {
                ProgressBar(
                    progress = 1.4f,
                    contentDescription = "Over budget",
                    modifier = Modifier.testTag("bar"),
                )
            }
        }

        composeRule.onNodeWithTag("bar", useUnmergedTree = true)
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(1f, 0f..1f),
                ),
            )
        composeRule.onNodeWithContentDescription("Over budget").assertExists()
    }

    @Test
    fun `amount text applies the currency fraction digits and suffix`() {
        composeRule.setContent {
            CashmanTheme {
                AmountText(
                    amountMinor = 1_250L,
                    currencyCode = "USD",
                    showCurrency = true,
                )
            }
        }

        composeRule.onNodeWithText("12.50").assertExists()
        composeRule.onNodeWithText("USD").assertExists()
    }

    @Test
    fun `signed amount text keeps the minus sign`() {
        composeRule.setContent {
            CashmanTheme {
                AmountText(amountMinor = -320L, currencyCode = "USD", signed = true)
            }
        }

        composeRule.onNodeWithText("\u22123.20").assertExists()
    }

    @Test
    fun `section header shows its subtitle and runs the action`() {
        var clicked = 0
        composeRule.setContent {
            CashmanTheme {
                SectionHeader(
                    title = "Categories",
                    subtitle = "3 active",
                    action = "See all",
                    onAction = { clicked += 1 },
                )
            }
        }

        composeRule.onNodeWithText("Categories").assertExists()
        composeRule.onNodeWithText("3 active").assertExists()
        composeRule.onNodeWithText("See all").performClick()
        assertEquals(1, clicked)
    }
}
