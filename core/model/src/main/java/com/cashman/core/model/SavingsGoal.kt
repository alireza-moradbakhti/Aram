package com.cashman.core.model

data class SavingsGoal(
    val id: String,
    val name: String,
    val targetMinor: Long,
    val currencyCode: String,
    val deadlineEpochDay: Long?,
    val status: GoalStatus,
    val accountId: String? = null,
    val colorArgb: Int = 0,
    val iconKey: String = "goal",
)

enum class GoalStatus {
    ACTIVE,
    COMPLETED,
    ARCHIVED,
}
