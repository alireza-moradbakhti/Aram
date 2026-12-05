package com.cashman.core.data.mapper

import com.cashman.core.database.dao.AccountBalanceRow
import com.cashman.core.database.entity.AccountEntity
import com.cashman.core.database.entity.CategoryEntity
import com.cashman.core.database.entity.TransactionEntity
import com.cashman.core.model.Account
import com.cashman.core.model.AccountBalance
import com.cashman.core.model.AccountType
import com.cashman.core.model.Category
import com.cashman.core.model.CategoryKind
import com.cashman.core.model.Transaction
import com.cashman.core.model.TransactionType

internal fun TransactionEntity.toModel(): Transaction = Transaction(
    id = id,
    accountId = accountId,
    categoryId = categoryId,
    type = runCatching { TransactionType.valueOf(type) }
        .getOrDefault(TransactionType.EXPENSE),
    amountMinor = amountMinor,
    currencyCode = currencyCode,
    occurredAt = occurredAt,
    note = note,
    transferGroupId = transferGroupId,
    recurringRuleId = recurringRuleId,
    pendingPush = pendingPush,
)

internal fun AccountEntity.toModel(): Account = Account(
    id = id,
    name = name,
    type = runCatching { AccountType.valueOf(type) }
        .getOrDefault(AccountType.CASH),
    currencyCode = currencyCode,
    openingBalanceMinor = openingBalanceMinor,
    colorArgb = colorArgb,
    iconKey = iconKey,
    archived = archived,
)

internal fun CategoryEntity.toModel(): Category = Category(
    id = id,
    name = name,
    kind = runCatching { CategoryKind.valueOf(kind) }
        .getOrDefault(CategoryKind.EXPENSE),
    parentId = parentId,
    colorArgb = colorArgb,
    iconKey = iconKey,
    archived = archived,
)

internal fun AccountBalanceRow.toModel(): AccountBalance = AccountBalance(
    accountId = accountId,
    currencyCode = currencyCode,
    balanceMinor = balanceMinor,
)
