package com.cashman.core.domain.usecase

import com.cashman.core.domain.transaction.FakeTransactionRepository
import com.cashman.core.model.AppError
import com.cashman.core.model.Outcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RestoreTransactionTest {

    @Test
    fun `delegates to restore`() = runTest {
        val repository = FakeTransactionRepository()
        val result = RestoreTransaction(repository)("tx-1")

        assertEquals(listOf("tx-1"), repository.restored)
        assertTrue(result is Outcome.Success)
    }

    @Test
    fun `propagates repository failures`() = runTest {
        val repository = FakeTransactionRepository().apply {
            restoreResult = Outcome.Failure(AppError.NotFound)
        }
        val result = RestoreTransaction(repository)("tx-1")

        assertEquals(AppError.NotFound, (result as Outcome.Failure).error)
    }
}