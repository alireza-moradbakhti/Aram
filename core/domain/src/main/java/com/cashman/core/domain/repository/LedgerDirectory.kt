package com.cashman.core.domain.repository

import com.cashman.core.model.Account
import com.cashman.core.model.Category
import kotlinx.coroutines.flow.Flow

/**
 * Live, non-archived accounts and categories for pickers. Kept apart from
 * [LedgerLookup] so use cases resolve single rows without depending on lists.
 */
interface LedgerDirectory {

    fun observeAccounts(): Flow<List<Account>>

    fun observeCategories(): Flow<List<Category>>
}
