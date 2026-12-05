package com.cashman.core.domain.usecase

import com.cashman.core.domain.repository.LedgerLookup
import com.cashman.core.domain.repository.TransactionRepository
import com.cashman.core.domain.transaction.TransactionDraft
import com.cashman.core.domain.transaction.TransactionValidation
import com.cashman.core.domain.transaction.TransactionValidator
import com.cashman.core.domain.transaction.TransactionWriteResult
import com.cashman.core.model.Outcome

class UpdateTransaction(
    private val repository: TransactionRepository,
    private val lookup: LedgerLookup,
) {

    suspend operator fun invoke(id: String, draft: TransactionDraft): TransactionWriteResult {
        val account = when (val result = lookup.account(draft.accountId)) {
            is Outcome.Failure -> return TransactionWriteResult.Failed(result.error)
            is Outcome.Success -> result.value
        }
        val category = draft.categoryId?.let { categoryId ->
            when (val result = lookup.category(categoryId)) {
                is Outcome.Failure -> return TransactionWriteResult.Failed(result.error)
                is Outcome.Success -> result.value
            }
        }

        when (val validation = TransactionValidator.validate(draft, account, category)) {
            TransactionValidation.Valid -> Unit
            is TransactionValidation.Invalid ->
                return TransactionWriteResult.Invalid(validation.problems)
        }

        return when (val result = repository.update(id, draft)) {
            is Outcome.Success -> TransactionWriteResult.Success(result.value)
            is Outcome.Failure -> TransactionWriteResult.Failed(result.error)
        }
    }
}
