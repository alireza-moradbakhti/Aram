package com.aram.feature.notifications.presentation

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
import com.aram.core.model.NotificationKind
import com.aram.core.model.NotificationTarget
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
class NotificationsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `grouped rows render titles bodies and day labels`() {
        composeRule.setContent { Host(state = contentState()) }

        composeRule.onNodeWithText("Today", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Dining out is at 88%", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("2 unread", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Review budget", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("See breakdown", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `mark all read appears with unread items and reports the tap`() {
        var marked = false
        composeRule.setContent { Host(state = contentState(), onMarkAllRead = { marked = true }) }

        composeRule.onNodeWithText("Mark all read").performClick()
        assertTrue(marked)
    }

    @Test
    fun `fully read feed hides mark all read and says all read`() {
        composeRule.setContent { Host(state = readState()) }

        composeRule.onAllNodesWithText("Mark all read").assertCountEquals(0)
        composeRule.onNodeWithText("All read", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `tapping a row opens its target and reports the row`() {
        var opened: NotificationRowUi? = null
        composeRule.setContent { Host(state = contentState(), onOpen = { opened = it }) }

        composeRule.onNodeWithText("You spent 6.4% less than last week.", useUnmergedTree = true)
            .performClick()

        assertEquals("recap", opened?.id)
        assertEquals(NotificationTarget.ACTIVITY, opened?.target)
    }

    @Test
    fun `filter pills report the chosen filter`() {
        val chosen = mutableListOf<NotificationFilter>()
        composeRule.setContent { Host(state = contentState(), onFilterChange = { chosen += it }) }

        composeRule.onNodeWithText("Unread").performClick()
        composeRule.onNodeWithText("All").performClick()

        assertEquals(listOf(NotificationFilter.UNREAD, NotificationFilter.ALL), chosen)
    }

    @Test
    fun `empty feed shows the caught-up copy and still offers quiet hours`() {
        var managed = false
        composeRule.setContent {
            Host(
                state = NotificationsUiState(isLoading = false),
                onManageQuietHours = { managed = true },
            )
        }

        composeRule.onNodeWithText("You're all caught up", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Manage").performScrollTo().performClick()
        assertTrue(managed)
    }

    @androidx.compose.runtime.Composable
    private fun Host(
        state: NotificationsUiState,
        onFilterChange: (NotificationFilter) -> Unit = {},
        onMarkAllRead: () -> Unit = {},
        onOpen: (NotificationRowUi) -> Unit = {},
        onManageQuietHours: () -> Unit = {},
    ) {
        AramTheme(darkTheme = true) {
            Box(Modifier.fillMaxSize()) {
                NotificationsScreen(
                    state = state,
                    onFilterChange = onFilterChange,
                    onMarkAllRead = onMarkAllRead,
                    onOpen = onOpen,
                    onManageQuietHours = onManageQuietHours,
                )
            }
        }
    }

    private fun contentState() = NotificationsUiState(
        isLoading = false,
        unreadCount = 2,
        groups = listOf(
            NotificationGroupUi(
                label = "Today",
                rows = listOf(
                    NotificationRowUi(
                        id = "budget",
                        kind = NotificationKind.BUDGET_ALERT,
                        title = "Dining out is at 88%",
                        body = "240,000 IRR left with 9 days to go.",
                        timeLabel = "18 minutes ago",
                        actionLabel = "Review budget",
                        target = NotificationTarget.BUDGETS,
                        read = false,
                    ),
                    NotificationRowUi(
                        id = "recap",
                        kind = NotificationKind.WEEKLY_RECAP,
                        title = "Your weekly recap is ready",
                        body = "You spent 6.4% less than last week.",
                        timeLabel = "2 hours ago",
                        actionLabel = "See breakdown",
                        target = NotificationTarget.ACTIVITY,
                        read = false,
                    ),
                ),
            ),
        ),
    )

    private fun readState() = contentState().copy(
        unreadCount = 0,
        groups = contentState().groups.map { group ->
            group.copy(rows = group.rows.map { it.copy(read = true) })
        },
    )
}
