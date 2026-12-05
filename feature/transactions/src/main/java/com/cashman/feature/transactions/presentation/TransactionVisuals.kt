package com.cashman.feature.transactions.presentation

import androidx.compose.ui.graphics.vector.ImageVector
import com.cashman.core.designsystem.icon.CashmanIcons
import com.cashman.core.model.TransactionType

internal fun categoryIcon(iconKey: String?): ImageVector = when (iconKey) {
    "wallet" -> CashmanIcons.wallet
    "food" -> CashmanIcons.cafe
    "groceries" -> CashmanIcons.cart
    "transport" -> CashmanIcons.car
    "home" -> CashmanIcons.home
    "utilities" -> CashmanIcons.receipt
    "shopping" -> CashmanIcons.shoppingBag
    "health" -> CashmanIcons.shield
    "fun" -> CashmanIcons.smile
    "subscriptions" -> CashmanIcons.musicNote
    "salary" -> CashmanIcons.arrowIn
    "freelance" -> CashmanIcons.trending
    else -> CashmanIcons.receipt
}

internal fun TransactionType.label(): String = when (this) {
    TransactionType.INCOME -> "Income"
    TransactionType.EXPENSE -> "Expense"
    TransactionType.TRANSFER -> "Transfer"
}
