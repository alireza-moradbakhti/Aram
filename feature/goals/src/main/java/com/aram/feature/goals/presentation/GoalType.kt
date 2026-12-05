package com.aram.feature.goals.presentation

import androidx.compose.ui.graphics.vector.ImageVector
import com.aram.core.designsystem.icon.AramIcons

/** Goal type chips from the design: the icon doubles as the stored icon key. */
internal enum class GoalType(
    val label: String,
    val iconKey: String,
    val icon: ImageVector,
) {
    LAPTOP("Laptop", "laptop", AramIcons.laptop),
    PHONE("Phone", "phone", AramIcons.phone),
    TRIP("Trip", "trip", AramIcons.plane),
    SAFETY("Safety", "shield", AramIcons.shield),
    ;

    companion object {
        fun fromKey(key: String): GoalType = entries.firstOrNull { it.iconKey == key } ?: LAPTOP
    }
}
