package com.cashman.core.domain.usecase

import com.cashman.core.domain.repository.TransactionRepository
import com.cashman.core.model.Transaction
import kotlinx.coroutines.flow.Flow

class ObserveTransactions(
    private val repository: TransactionRepository,
) {

    operator fun invoke(): Flow<List<Transaction>> = repository.observeTransactions()
}
