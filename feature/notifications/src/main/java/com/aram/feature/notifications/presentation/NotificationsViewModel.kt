package com.aram.feature.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aram.core.domain.repository.NotificationRepository
import com.aram.core.model.AppNotification
import com.aram.core.model.NotificationKind
import com.aram.core.model.NotificationTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class NotificationFilter { ALL, UNREAD }

data class NotificationRowUi(
    val id: String,
    val kind: NotificationKind,
    val title: String,
    val body: String,
    val timeLabel: String,
    val actionLabel: String,
    val target: NotificationTarget,
    val read: Boolean,
)

data class NotificationGroupUi(
    val label: String,
    val rows: List<NotificationRowUi>,
)

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val filter: NotificationFilter = NotificationFilter.ALL,
    val unreadCount: Int = 0,
    val groups: List<NotificationGroupUi> = emptyList(),
) {
    val isEmpty: Boolean get() = groups.isEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: NotificationRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private val filter = MutableStateFlow(NotificationFilter.ALL)

    init {
        viewModelScope.launch {
            combine(repository.observeNotifications(), filter) { rows, active ->
                buildState(rows, active)
            }
                .catch { emit(buildState(emptyList(), filter.value)) }
                .collect { state -> _uiState.value = state }
        }
    }

    fun setFilter(value: NotificationFilter) {
        filter.value = value
    }

    fun markAllRead() {
        viewModelScope.launch { repository.markAllRead() }
    }

    fun markRead(notification: NotificationRowUi) {
        viewModelScope.launch { repository.markRead(notification.id) }
    }

    private fun buildState(
        rows: List<AppNotification>,
        active: NotificationFilter,
    ): NotificationsUiState {
        val today = LocalDate.now(clock)
        val visible = when (active) {
            NotificationFilter.ALL -> rows
            NotificationFilter.UNREAD -> rows.filterNot(AppNotification::read)
        }
        val groups = visible
            .groupBy { dayLabel(it.occurredAtMillis, today) }
            .map { (label, dayRows) ->
                NotificationGroupUi(label = label, rows = dayRows.map { it.toRow(today) })
            }
        return NotificationsUiState(
            isLoading = false,
            filter = active,
            unreadCount = rows.count { !it.read },
            groups = groups,
        )
    }

    private fun dayLabel(occurredAtMillis: Long, today: LocalDate): String {
        val date = Instant.ofEpochMilli(occurredAtMillis).atZone(clock.zone).toLocalDate()
        return when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date > today.minusDays(7) -> DAY_FORMAT.format(date)
            else -> DATE_FORMAT.format(date)
        }
    }

    private fun AppNotification.toRow(today: LocalDate): NotificationRowUi {
        val occurred = Instant.ofEpochMilli(occurredAtMillis).atZone(clock.zone)
        val date = occurred.toLocalDate()
        val timeLabel = when {
            date == today -> {
                val elapsed = Duration.between(occurred.toInstant(), clock.instant())
                when {
                    elapsed.toMinutes() < 1 -> "Just now"
                    elapsed.toHours() < 1 -> "${elapsed.toMinutes()} minutes ago"
                    else -> "${elapsed.toHours()} hours ago"
                }
            }
            date == today.minusDays(1) -> "Yesterday · ${TIME_FORMAT.format(occurred)}"
            else -> DATE_TIME_FORMAT.format(occurred)
        }
        val actionLabel = when (kind) {
            NotificationKind.BUDGET_ALERT -> "Review budget"
            NotificationKind.WEEKLY_RECAP -> "See breakdown"
            NotificationKind.SYNC_RESULT -> "View activity"
        }
        return NotificationRowUi(
            id = id,
            kind = kind,
            title = title,
            body = body,
            timeLabel = timeLabel,
            actionLabel = actionLabel,
            target = target,
            read = read,
        )
    }

    private companion object {
        val DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.US)
        val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        val DATE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d · HH:mm", Locale.US)
    }
}
