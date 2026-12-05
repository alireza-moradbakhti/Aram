package com.aram.core.model

/** Local notification categories. Push deep-links will map onto the same rows. */
enum class NotificationKind { BUDGET_ALERT, WEEKLY_RECAP, SYNC_RESULT }

/** Where the row's primary action sends the user. */
enum class NotificationTarget { BUDGETS, ACTIVITY }

data class AppNotification(
    val id: String,
    val kind: NotificationKind,
    val title: String,
    val body: String,
    val occurredAtMillis: Long,
    val target: NotificationTarget,
    val read: Boolean,
)
