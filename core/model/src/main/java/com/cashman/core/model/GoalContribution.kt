package com.cashman.core.model

/** Money added toward a goal. Soft-deleted rows stay as sync tombstones. */
data class GoalContribution(
    val id: String,
    val goalId: String,
    val amountMinor: Long,
    val contributedAt: Long,
    val note: String?,
)
