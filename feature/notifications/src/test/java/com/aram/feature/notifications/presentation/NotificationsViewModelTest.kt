package com.aram.feature.notifications.presentation

import com.aram.core.domain.repository.NotificationRepository
import com.aram.core.model.AppNotification
import com.aram.core.model.NotificationKind
import com.aram.core.model.NotificationTarget
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
class NotificationsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `rows group by day with relative time labels and action copy`() = runTest(dispatcher) {
        val repository = FakeNotificationRepository(
            listOf(
                notification("b1", NotificationKind.BUDGET_ALERT, "2026-11-15T11:59:30Z"),
                notification("r1", NotificationKind.WEEKLY_RECAP, "2026-11-15T10:00:00Z"),
                notification("s1", NotificationKind.SYNC_RESULT, "2026-11-14T20:00:00Z"),
                notification("b2", NotificationKind.BUDGET_ALERT, "2026-11-10T09:00:00Z"),
                notification("r2", NotificationKind.WEEKLY_RECAP, "2026-10-30T09:00:00Z"),
            ),
        )
        val viewModel = NotificationsViewModel(repository, clock)

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("Today", "Yesterday", "Tuesday", "Oct 30"), state.groups.map { it.label })

        val today = state.groups.first().rows
        assertEquals("Just now", today[0].timeLabel)
        assertEquals("Review budget", today[0].actionLabel)
        assertEquals("2 hours ago", today[1].timeLabel)
        assertEquals("See breakdown", today[1].actionLabel)
        assertEquals("Yesterday · 20:00", state.groups[1].rows.single().timeLabel)
        assertEquals("View activity", state.groups[1].rows.single().actionLabel)
        assertEquals("Nov 10 · 09:00", state.groups[2].rows.single().timeLabel)
        assertEquals("Oct 30 · 09:00", state.groups[3].rows.single().timeLabel)
    }

    @Test
    fun `unread count covers all rows and the unread filter hides read ones`() = runTest(dispatcher) {
        val repository = FakeNotificationRepository(
            listOf(
                notification("b1", NotificationKind.BUDGET_ALERT, "2026-11-15T11:00:00Z", read = true),
                notification("r1", NotificationKind.WEEKLY_RECAP, "2026-11-15T10:00:00Z"),
            ),
        )
        val viewModel = NotificationsViewModel(repository, clock)

        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.unreadCount)
        assertEquals(2, viewModel.uiState.value.groups.single().rows.size)

        viewModel.setFilter(NotificationFilter.UNREAD)
        advanceUntilIdle()

        val filtered = viewModel.uiState.value
        assertEquals(NotificationFilter.UNREAD, filtered.filter)
        assertEquals(1, filtered.unreadCount)
        assertEquals(listOf("r1"), filtered.groups.single().rows.map { it.id })
    }

    @Test
    fun `empty feed reports empty only after loading`() = runTest(dispatcher) {
        val viewModel = NotificationsViewModel(FakeNotificationRepository(emptyList()), clock)

        assertTrue(viewModel.uiState.value.isLoading)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.isEmpty)
        assertEquals(0, viewModel.uiState.value.unreadCount)
    }

    @Test
    fun `mark actions delegate to the repository`() = runTest(dispatcher) {
        val repository = FakeNotificationRepository(
            listOf(notification("b1", NotificationKind.BUDGET_ALERT, "2026-11-15T11:00:00Z")),
        )
        val viewModel = NotificationsViewModel(repository, clock)
        advanceUntilIdle()

        viewModel.markRead(viewModel.uiState.value.groups.single().rows.single())
        advanceUntilIdle()
        assertEquals(listOf("b1"), repository.markedRead)

        viewModel.markAllRead()
        advanceUntilIdle()
        assertEquals(1, repository.markAllCount)
    }

    private fun notification(
        id: String,
        kind: NotificationKind,
        at: String,
        read: Boolean = false,
    ) = AppNotification(
        id = id,
        kind = kind,
        title = "Title $id",
        body = "Body $id",
        occurredAtMillis = Instant.parse(at).toEpochMilli(),
        target = if (kind == NotificationKind.BUDGET_ALERT) {
            NotificationTarget.BUDGETS
        } else {
            NotificationTarget.ACTIVITY
        },
        read = read,
    )

    private class FakeNotificationRepository(
        notifications: List<AppNotification>,
    ) : NotificationRepository {
        private val rows = MutableStateFlow(notifications)
        val markedRead = mutableListOf<String>()
        var markAllCount = 0

        override fun observeNotifications(): Flow<List<AppNotification>> = rows

        override suspend fun markRead(id: String) {
            markedRead += id
        }

        override suspend fun markAllRead() {
            markAllCount++
        }
    }
}
