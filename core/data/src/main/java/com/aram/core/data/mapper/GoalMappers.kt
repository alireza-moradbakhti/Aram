package com.aram.core.data.mapper

import com.aram.core.database.entity.GoalContributionEntity
import com.aram.core.database.entity.SavingsGoalEntity
import com.aram.core.model.GoalContribution
import com.aram.core.model.GoalStatus
import com.aram.core.model.SavingsGoal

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
