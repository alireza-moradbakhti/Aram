package com.cashman.core.data.mapper

import com.cashman.core.database.entity.UserEntity
import com.cashman.core.model.CalendarSystem
import com.cashman.core.model.UserProfile

internal fun UserEntity.toModel(): UserProfile = UserProfile(
    id = id,
    displayName = displayName,
    defaultCurrency = defaultCurrency,
    calendarSystem = runCatching { CalendarSystem.valueOf(calendarSystem) }
        .getOrDefault(CalendarSystem.GREGORIAN),
    createdAt = createdAt,
)
