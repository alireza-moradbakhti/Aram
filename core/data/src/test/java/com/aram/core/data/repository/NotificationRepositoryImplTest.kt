package com.aram.core.data.repository

import com.aram.core.common.CoroutineDispatchers
import com.aram.core.data.FakeSyncMetadataStore
import com.aram.core.datastore.NotificationReadStore
import com.aram.core.datastore.SyncMetadata
import com.aram.core.domain.budget.BudgetDraft
import com.aram.core.domain.budget.BudgetProgress
import com.aram.core.domain.repository.BudgetRepository
import com.aram.core.domain.repository.TransactionRepository
import com.aram.core.domain.transaction.TransactionDraft
import com.aram.core.domain.transaction.TransactionFilter
import com.aram.core.domain.transaction.TransferDraft
import com.aram.core.logging.Logger
import com.aram.core.model.AppNotification
import com.aram.core.model.Budget
import com.aram.core.model.Category
import com.aram.core.model.CategoryKind
import com.aram.core.model.NotificationKind
import com.aram.core.model.NotificationTarget
import com.aram.core.model.Outcome
import com.aram.core.model.Transaction
import com.aram.core.model.TransactionType
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRepositoryImplTest {

    private val clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 11, 15)
    private val budgets = FakeBudgetRepository()
    private val transactions = FakeTransactionRepository()
    private val syncMetadata = FakeSyncMetadataStore()
    private val readStore = FakeReadStore()

    private val repository = NotificationRepositoryImpl(
        budgets = budgets,
        transactions = transactions,
        syncMetadata = syncMetadata,
        readStore = readStore,
        clock = clock,
        dispatchers = TestDispatchers,
        logger = Logger(),
    )

    @Test
    fun `budget at or above 80 percent becomes an alert with remaining amount`() = runTest {
        budgets.progress.value = listOf(progress(limit = 6_000_000, spent = 5_100_000))

        val row = repository.observeNotifications().first().single()

        assertEquals(NotificationKind.BUDGET_ALERT, row.kind)
        assertEquals("Groceries is at 85%", row.title)
        assertEquals("900,000 IRR left with 16 days to go.", row.body)
        assertEquals(NotificationTarget.BUDGETS, row.target)
        assertEquals("budget:b1:${periodStart()}:80", row.id)
    }

    @Test
    fun `budgets under 80 percent and without a limit are skipped`() = runTest {
        budgets.progress.value = listOf(
            progress(limit = 6_000_000, spent = 4_000_000),
            progress(limit = 0, spent = 1_000),
        )

        assertTrue(repository.observeNotifications().first().isEmpty())
    }

    @Test
    fun `exhausted budget reports the overage`() = runTest {
        budgets.progress.value = listOf(progress(limit = 6_000_000, spent = 6_500_000))

        val row = repository.observeNotifications().first().single()

        assertEquals("Groceries is over budget", row.title)
        assertEquals(
            "You've spent 6,500,000 IRR of 6,000,000 IRR — 500,000 IRR over.",
            row.body,
        )
        assertEquals("budget:b1:${periodStart()}:100", row.id)
    }

    @Test
    fun `weekly recap compares expenses against the previous seven days`() = runTest {
        transactions.rows.value = listOf(
            expense(amount = 1_000_000, at = "2026-11-05T10:00:00Z"),
            expense(amount = 500_000, at = "2026-11-12T10:00:00Z"),
            income(amount = 9_000_000, at = "2026-11-13T10:00:00Z"),
        )

        val row = repository.observeNotifications().first().single { it.kind == NotificationKind.WEEKLY_RECAP }

        assertEquals("Your weekly recap is ready", row.title)
        assertEquals("You spent 50% less than last week.", row.body)
        assertEquals("recap:${today.toEpochDay()}", row.id)
        assertEquals(NotificationTarget.ACTIVITY, row.target)
    }

    @Test
    fun `weekly recap is omitted without spending in the previous week`() = runTest {
        transactions.rows.value = listOf(expense(amount = 500_000, at = "2026-11-12T10:00:00Z"))

        assertTrue(repository.observeNotifications().first().isEmpty())
    }

    @Test
    fun `recent sync appears and stale sync is hidden`() = runTest {
        syncMetadata.value = SyncMetadata(
            lastSyncedAtMillis = clock.millis() - 60 * 60 * 1000,
            month = "2026-11",
        )

        val row = repository.observeNotifications().first().single()
        assertEquals(NotificationKind.SYNC_RESULT, row.kind)
        assertEquals("sync:${clock.millis() - 60 * 60 * 1000}", row.id)

        syncMetadata.value = SyncMetadata(
            lastSyncedAtMillis = clock.millis() - 8L * 24 * 60 * 60 * 1000,
            month = "2026-11",
        )
        assertTrue(repository.observeNotifications().first().isEmpty())
    }

    @Test
    fun `rows sort newest first and apply stored read state`() = runTest {
        budgets.progress.value = listOf(progress(limit = 6_000_000, spent = 5_100_000))
        syncMetadata.value = SyncMetadata(
            lastSyncedAtMillis = clock.millis() - 60 * 60 * 1000,
            month = "2026-11",
        )
        readStore.ids.value = setOf("sync:${clock.millis() - 60 * 60 * 1000}")

        val rows = repository.observeNotifications().first()

        assertEquals(NotificationKind.BUDGET_ALERT, rows[0].kind)
        assertEquals(NotificationKind.SYNC_RESULT, rows[1].kind)
        assertFalse(rows[0].read)
        assertTrue(rows[1].read)
    }

    @Test
    fun `markRead and markAllRead update the store`() = runTest {
        budgets.progress.value = listOf(progress(limit = 6_000_000, spent = 5_100_000))

        repository.markRead("custom-id")
        assertEquals(setOf("custom-id"), readStore.ids.value)

        repository.markAllRead()
        assertTrue("budget:b1:${periodStart()}:80" in readStore.ids.value)
    }

    @Test
    fun `broken source emits an empty feed instead of crashing`() = runTest {
        budgets.failure = IllegalStateException("db closed")

        assertTrue(repository.observeNotifications().first().isEmpty())
    }

    private fun periodStart(): Long = LocalDate.of(2026, 11, 1).toEpochDay()

    private fun progress(limit: Long, spent: Long) = BudgetProgress(
        budget = Budget(
            id = "b1",
            categoryId = "groceries",
            periodStartEpochDay = periodStart(),
            limitMinor = limit,
            currencyCode = "IRR",
        ),
        category = Category(
            id = "groceries",
            name = "Groceries",
            kind = CategoryKind.EXPENSE,
            parentId = null,
            colorArgb = 0,
            iconKey = "cart",
            archived = false,
        ),
        spentMinor = spent,
    )

    private fun expense(amount: Long, at: String) = transaction(amount, at, TransactionType.EXPENSE)

    private fun income(amount: Long, at: String) = transaction(amount, at, TransactionType.INCOME)

    private fun transaction(amount: Long, at: String, type: TransactionType) = Transaction(
        id = "t-$at-$type",
        accountId = "a1",
        categoryId = null,
        type = type,
        amountMinor = amount,
        currencyCode = "IRR",
        occurredAt = Instant.parse(at).toEpochMilli(),
        note = null,
        transferGroupId = null,
        recurringRuleId = null,
    )

    private class FakeBudgetRepository : BudgetRepository {
        val progress = MutableStateFlow<List<BudgetProgress>>(emptyList())
        var failure: Throwable? = null

        override fun observeProgress(month: YearMonth): Flow<List<BudgetProgress>> =
            failure?.let { error -> kotlinx.coroutines.flow.flow { throw error } } ?: progress

        override suspend fun upsert(draft: BudgetDraft): Outcome<Budget> =
            error("not used")

        override suspend fun delete(id: String): Outcome<Unit> = error("not used")
    }

    private class FakeTransactionRepository : TransactionRepository {
        val rows = MutableStateFlow<List<Transaction>>(emptyList())

        override fun observeTransactions(fromInclusive: Long, toExclusive: Long): Flow<List<Transaction>> =
            rows.map { list -> list.filter { it.occurredAt in fromInclusive until toExclusive } }

        override fun observeRecent(limit: Int): Flow<List<Transaction>> = flowOf(emptyList())

        override fun search(filter: TransactionFilter): Flow<List<Transaction>> = flowOf(emptyList())

        override fun observeTransaction(id: String): Flow<Transaction?> = flowOf(null)

        override suspend fun create(draft: TransactionDraft): Outcome<Transaction> = error("not used")

        override suspend fun createTransfer(draft: TransferDraft): Outcome<String> = error("not used")

        override suspend fun update(id: String, draft: TransactionDraft): Outcome<Transaction> = error("not used")

        override suspend fun softDelete(id: String): Outcome<Unit> = error("not used")

        override suspend fun restore(id: String): Outcome<Unit> = error("not used")
    }

    private class FakeReadStore : NotificationReadStore {
        val ids = MutableStateFlow<Set<String>>(emptySet())

        override fun observeReadIds(): Flow<Set<String>> = ids

        override suspend fun markRead(id: String) {
            ids.value += id
        }

        override suspend fun markAllRead(ids: Set<String>) {
            this.ids.value += ids
        }

        override suspend fun clear() {
            ids.value = emptySet()
        }
    }

    private object TestDispatchers : CoroutineDispatchers {
        override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined
        override val main = Dispatchers.Unconfined
    }
}
