package com.cashman.core.designsystem.icon

import org.junit.Assert.assertEquals
import org.junit.Test

class CashmanIconsTest {

    @Test
    fun `every icon parses into a 24 unit vector`() {
        val icons = listOf(
            CashmanIcons.home,
            CashmanIcons.activity,
            CashmanIcons.budgets,
            CashmanIcons.profile,
            CashmanIcons.add,
            CashmanIcons.close,
            CashmanIcons.check,
            CashmanIcons.chevronLeft,
            CashmanIcons.chevronRight,
            CashmanIcons.chevronDown,
            CashmanIcons.chevronUp,
            CashmanIcons.notifications,
            CashmanIcons.search,
            CashmanIcons.filter,
            CashmanIcons.cart,
            CashmanIcons.restaurant,
            CashmanIcons.cafe,
            CashmanIcons.car,
            CashmanIcons.musicNote,
            CashmanIcons.tune,
            CashmanIcons.shield,
            CashmanIcons.contrast,
            CashmanIcons.payments,
            CashmanIcons.card,
            CashmanIcons.calendar,
            CashmanIcons.download,
            CashmanIcons.key,
            CashmanIcons.edit,
            CashmanIcons.trash,
            CashmanIcons.logout,
            CashmanIcons.settings,
            CashmanIcons.bug,
            CashmanIcons.cloudOff,
            CashmanIcons.lock,
            CashmanIcons.receipt,
            CashmanIcons.shoppingBag,
            CashmanIcons.smile,
            CashmanIcons.star,
            CashmanIcons.target,
            CashmanIcons.arrowIn,
            CashmanIcons.trending,
            CashmanIcons.qr,
            CashmanIcons.wallet,
        )

        icons.forEach { icon ->
            assertEquals(24f, icon.defaultWidth.value, 0f)
            assertEquals(24f, icon.defaultHeight.value, 0f)
            assertEquals(24f, icon.viewportWidth, 0f)
            assertEquals(24f, icon.viewportHeight, 0f)
        }
    }
}
