package com.cashman.core.domain.usecase

import com.cashman.core.domain.repository.TransactionRepository
import com.cashman.core.model.Outcome

class RestoreTransaction(
    private val repository: TransactionRepository,
) {

    suspend operator fun invoke(id: String): Outcome<Unit> = repository.restore(id)
}