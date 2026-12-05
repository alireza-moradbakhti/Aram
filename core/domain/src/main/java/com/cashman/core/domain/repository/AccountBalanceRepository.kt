package com.cashman.core.domain.repository

import com.cashman.core.model.AccountBalance
import kotlinx.coroutines.flow.Flow

/**
 * Derived, never-stored account balances. Emits null when the account is
 * unknown or the session is signed out.
 */
interface AccountBalanceRepository {

    fun observeBalance(accountId: String): Flow<AccountBalance?>
}