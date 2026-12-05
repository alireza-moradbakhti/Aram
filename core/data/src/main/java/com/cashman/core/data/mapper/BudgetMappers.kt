package com.cashman.core.data.mapper

import com.cashman.core.database.entity.BudgetEntity
import com.cashman.core.model.Budget

internal fun BudgetEntity.toModel(): Budget = Budget(
    id = id,
    categoryId = categoryId,
    periodStartEpochDay = periodStartEpochDay,
    limitMinor = limitMinor,
    currencyCode = currencyCode,
)