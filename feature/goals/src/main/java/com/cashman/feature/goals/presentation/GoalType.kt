package com.cashman.feature.goals.presentation

import androidx.compose.ui.graphics.vector.ImageVector
import com.cashman.core.designsystem.icon.CashmanIcons

/** Goal type chips from the design: the icon doubles as the stored icon key. */
internal enum class GoalType(
    val label: String,
    val iconKey: String,
    val icon: ImageVector,
) {
    LAPTOP("Laptop", "laptop", CashmanIcons.laptop),
    PHONE("Phone", "phone", CashmanIcons.phone),
    TRIP("Trip", "trip", CashmanIcons.plane),
    SAFETY("Safety", "shield", CashmanIcons.shield),
    ;

    companion object {
        fun fromKey(key: String): GoalType = entries.firstOrNull { it.iconKey == key } ?: LAPTOP
    }
}
