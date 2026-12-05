package com.cashman.core.domain.goal

/**
 * A goal as entered by the user. The currency is fixed at creation: recorded
 * contributions share it, so editing it later would reinterpret old money.
 */
data class GoalDraft(
    val name: String,
    val targetMinor: Long,
    val currencyCode: String,
    val deadlineEpochDay: Long? = null,
    val accountId: String? = null,
    val colorArgb: Int = 0,
    val iconKey: String = "goal",
)

/**
 * One deposit toward a goal. [currencyCode] must match the goal's currency;
 * it is carried explicitly so a confused caller cannot silently mix units.
 */
data class ContributionDraft(
    val amountMinor: Long,
    val currencyCode: String,
    val contributedAt: Long,
    val note: String? = null,
)
