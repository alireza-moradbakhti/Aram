package com.cashman.core.domain.goal

import com.cashman.core.model.GoalStatus
import com.cashman.core.model.SavingsGoal

/**
 * A goal with the sum of its live contributions. Overshoot is allowed but
 * only through the final contribution, so [fraction] pins at 1 and
 * [remainingMinor] clamps at 0 instead of exceeding the target.
 */
data class GoalProgress(
    val goal: SavingsGoal,
    val contributedMinor: Long,
) {
    val targetMinor: Long get() = goal.targetMinor

    val remainingMinor: Long get() = (goal.targetMinor - contributedMinor).coerceAtLeast(0L)

    val isReached: Boolean get() = contributedMinor >= goal.targetMinor

    val overByMinor: Long get() = (contributedMinor - goal.targetMinor).coerceAtLeast(0L)

    /** 0..1 for rings and bars. */
    val fraction: Float
        get() = if (goal.targetMinor <= 0L) {
            0f
        } else {
            (contributedMinor.toDouble() / goal.targetMinor.toDouble())
                .coerceIn(0.0, 1.0)
                .toFloat()
        }

    /** Completed but not archived; archive is terminal. */
    val isCompleted: Boolean get() = goal.status == GoalStatus.COMPLETED
}
