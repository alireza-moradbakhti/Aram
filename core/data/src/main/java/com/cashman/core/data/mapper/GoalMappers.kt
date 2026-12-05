package com.cashman.core.data.mapper

import com.cashman.core.database.entity.GoalContributionEntity
import com.cashman.core.database.entity.SavingsGoalEntity
import com.cashman.core.model.GoalContribution
import com.cashman.core.model.GoalStatus
import com.cashman.core.model.SavingsGoal

internal fun SavingsGoalEntity.toModel(): SavingsGoal = SavingsGoal(
    id = id,
    name = name,
    targetMinor = targetMinor,
    currencyCode = currencyCode,
    deadlineEpochDay = deadlineEpochDay,
    status = runCatching { GoalStatus.valueOf(status) }.getOrDefault(GoalStatus.ACTIVE),
    accountId = accountId,
    colorArgb = colorArgb,
    iconKey = iconKey,
)

internal fun GoalContributionEntity.toModel(): GoalContribution = GoalContribution(
    id = id,
    goalId = goalId,
    amountMinor = amountMinor,
    contributedAt = contributedAt,
    note = note,
)
