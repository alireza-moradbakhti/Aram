package com.cashman.feature.dashboard.presentation

import com.cashman.core.domain.repository.LedgerDirectory
import com.cashman.core.domain.repository.TransactionRepository
import com.cashman.core.domain.transaction.TransactionDraft
import com.cashman.core.domain.transaction.TransactionFilter
import com.cashman.core.domain.transaction.TransferDraft
import com.cashman.core.model.Account
import com.cashman.core.model.AccountType
import com.cashman.core.model.Category
import com.cashman.core.model.CategoryKind
import com.cashman.core.model.Outcome
import com.cashman.core.model.Transaction
import com.cashman.core.model.TransactionType
import com.cashman.core.money.CurrencyCode
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeTransactionRepository()
    private val directory = FakeDirectory()
    private val clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = DashboardViewModel(repository, directory, clock)

    private fun nov(day: Int) = LocalDate.of(2026, 11, day)
        .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun oct(day: Int) = LocalDate.of(2026, 10, day)
        .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun at(year: Int, month: Int, day: Int, hour: Int = 0) =
        LocalDateTime.of(year, month, day, hour, 0)
            .toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun `starts in the loading state`() = runTest(dispatcher) {
        val viewModel = viewModel()

        assertTrue(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.hasError)
    }

    @Test
    fun `loads current month totals and previous month deltas`() = runTest(dispatcher) {
        repository.rows.value = listOf(
            transaction("e1", TransactionType.EXPENSE, 18_644_000, nov(3)),
            transaction("i1", TransactionType.INCOME, 45_000_000, nov(1)),
            transaction("t1", TransactionType.TRANSFER, -500_000, nov(4)),
            transaction("t2", TransactionType.TRANSFER, 500_000, nov(4)),
            transaction("e2", TransactionType.EXPENSE, 20_000_000, oct(5)),
            transaction("i2", TransactionType.INCOME, 40_000_000, oct(1)),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.hasError)
        assertEquals(YearMonth.of(2026, 11), state.month)
        assertEquals(18_644_000L, state.spent?.amountMinor)
        assertEquals(26_356_000L, state.saved?.amountMinor)
        assertEquals(26_356_000L, state.safeToSpend?.total?.amountMinor)
        assertEquals(16, state.safeToSpend?.daysRemaining)
        assertEquals(1_647_250L, state.safeToSpend?.dailyAmount?.amountMinor)
        assertEquals(20_000_000L, state.previousSpent?.amountMinor)
        assertEquals(20_000_000L, state.previousSaved?.amountMinor)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `an empty month reports the first-run state`() = runTest(dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEmpty)
        assertEquals(0L, state.spent?.amountMinor)
        assertEquals(0L, state.saved?.amountMinor)
        assertEquals(0L, state.safeToSpend?.dailyAmount?.amountMinor)
        assertNull(state.previousSpent)
        assertNull(state.previousSaved)
    }

    @Test
    fun `uses the transaction currency for formatting`() = runTest(dispatcher) {
        repository.rows.value = listOf(
            transaction("u1", TransactionType.EXPENSE, 1_850, nov(3), currency = "USD"),
            transaction("u2", TransactionType.INCOME, 5_000, nov(1), currency = "USD"),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(CurrencyCode.USD, viewModel.uiState.value.spent?.currency)
    }

    @Test
    fun `a repository failure surfaces as an error and retry recovers`() = runTest(dispatcher) {
        repository.failure = IllegalStateException("boom")
        val viewModel = viewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasError)
        assertFalse(viewModel.uiState.value.isLoading)

        repository.failure = null
        repository.rows.value = listOf(
            transaction("e1", TransactionType.EXPENSE, 1_000, nov(3)),
        )
        viewModel.retry()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasError)
        assertEquals(1_000L, viewModel.uiState.value.spent?.amountMinor)
    }

    @Test
    fun `recent rows map title, meta, icon and signed amount`() = runTest(dispatcher) {
        repository.rows.value = listOf(
            transaction(
                "e1", TransactionType.EXPENSE, 180_000, nov(15),
                note = "Lunch", categoryId = "food",
            ),
            transaction(
                "t1", TransactionType.TRANSFER, 500_000, nov(15),
                note = null,
            ),
            transaction(
                "i1", TransactionType.INCOME, 85_000_000, nov(14),
                note = null, categoryId = "salary",
            ),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        val recent = viewModel.uiState.value.recent
        assertEquals(listOf("e1", "t1", "i1"), recent.map { it.id })

        val lunch = recent[0]
        assertEquals("Lunch", lunch.title)
        assertEquals("Food & Drinks · 00:00", lunch.meta)
        assertEquals("food", lunch.categoryIconKey)
        assertEquals(-180_000L, lunch.amountMinor)
        assertFalse(lunch.incoming)

        val transfer = recent[1]
        assertEquals("Transfer", transfer.title)
        assertEquals("00:00 · Cash", transfer.meta)
        assertEquals(-500_000L, transfer.amountMinor)

        val salary = recent[2]
        assertEquals("Salary", salary.title)
        assertEquals("Nov 14", salary.meta)
        assertEquals(85_000_000L, salary.amountMinor)
        assertTrue(salary.incoming)
    }

    @Test
    fun `recent rows follow their own currency fraction digits`() = runTest(dispatcher) {
        repository.rows.value = listOf(
            transaction("usd", TransactionType.EXPENSE, 1_850, nov(15), currency = "USD"),
            transaction("irr", TransactionType.EXPENSE, 500_000, nov(15)),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.recent[0].fractionDigits)
        assertEquals(0, viewModel.uiState.value.recent[1].fractionDigits)
    }

    @Test
    fun `requests only the five-row recent slice`() = runTest(dispatcher) {
        viewModel()
        advanceUntilIdle()

        assertEquals(5, repository.lastRecentLimit)
    }

    @Test
    fun `donut groups current month expenses by category`() = runTest(dispatcher) {
        repository.rows.value = listOf(
            transaction("a", TransactionType.EXPENSE, 980_000, nov(5), categoryId = "food"),
            transaction("b", TransactionType.EXPENSE, 20_000, nov(6), categoryId = "food"),
            transaction("c", TransactionType.EXPENSE, 100_000, nov(7)),
            transaction("d", TransactionType.INCOME, 5_000_000, nov(10), categoryId = "salary"),
            transaction("e", TransactionType.EXPENSE, 999_999, oct(31), categoryId = "food"),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        val donut = viewModel.uiState.value.donut
        assertEquals("November", donut.monthLabel)
        assertEquals(1_100_000L, donut.totalMinor)
        assertEquals(0, donut.fractionDigits)
        assertFalse(donut.isEmpty)
        assertEquals(listOf("Food & Drinks", "Other"), donut.slices.map { it.label })
        assertEquals(listOf(1_000_000L, 100_000L), donut.slices.map { it.amountMinor })
        assertEquals(listOf(91, 9), donut.slices.map { it.percent })
        assertEquals(360.0, donut.slices.sumOf { it.sweepAngle.toDouble() }, 0.01)
    }

    @Test
    fun `empty month yields a zero donut without slices`() = runTest(dispatcher) {
        repository.rows.value = listOf(
            transaction("salary", TransactionType.INCOME, 5_000_000, nov(10), categoryId = "salary"),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        val donut = viewModel.uiState.value.donut
        assertTrue(donut.isEmpty)
        assertEquals(0L, donut.totalMinor)
        assertTrue(donut.slices.isEmpty())
    }

    @Test
    fun `trend buckets the last six months on the injected clock`() = runTest(dispatcher) {
        repository.rows.value = listOf(
            transaction("n1", TransactionType.EXPENSE, 300_000, at(2026, 11, 5, 9)),
            transaction("n2", TransactionType.INCOME, 5_000_000, at(2026, 11, 1, 8)),
            transaction("o1", TransactionType.EXPENSE, 900_000, at(2026, 10, 20, 12)),
            transaction("o2", TransactionType.TRANSFER, 700_000, at(2026, 10, 2, 12)),
            transaction("a1", TransactionType.EXPENSE, 123_000, at(2026, 4, 30, 12)),
        )
        val viewModel = viewModel()
        advanceUntilIdle()

        val trend = viewModel.uiState.value.trend
        assertEquals(
            listOf("Jun", "Jul", "Aug", "Sep", "Oct", "Nov"),
            trend.buckets.map { it.label },
        )
        assertEquals(
            listOf(0L, 0L, 0L, 0L, 900_000L, 300_000L),
            trend.buckets.map { it.expenseMinor },
        )
        assertEquals(
            listOf(0L, 0L, 0L, 0L, 0L, 5_000_000L),
            trend.buckets.map { it.incomeMinor },
        )
        assertFalse(trend.isEmpty)
    }

    @Test
    fun `empty history leaves every trend bucket at zero`() = runTest(dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(6, viewModel.uiState.value.trend.buckets.size)
        assertTrue(viewModel.uiState.value.trend.isEmpty)
    }

    @Test
    fun `repository is queried with the six-month half-open window`() = runTest(dispatcher) {
        viewModel()
        advanceUntilIdle()

        val expectedFrom = at(2026, 6, 1)
        val expectedTo = at(2026, 12, 1)
        assertEquals(expectedFrom, repository.lastFrom)
        assertEquals(expectedTo, repository.lastTo)
    }

    private fun transaction(
        id: String,
        type: TransactionType,
        amountMinor: Long,
        occurredAt: Long,
        currency: String = "IRR",
        note: String? = null,
        categoryId: String? = null,
    ) = Transaction(
        id = id,
        accountId = "cash",
        categoryId = categoryId,
        type = type,
        amountMinor = amountMinor,
        currencyCode = currency,
        occurredAt = occurredAt,
        note = note,
        transferGroupId = if (type == TransactionType.TRANSFER) "group-$id" else null,
        recurringRuleId = null,
    )

    private class FakeTransactionRepository : TransactionRepository {

        val rows = MutableStateFlow<List<Transaction>>(emptyList())
        var failure: Throwable? = null
        var lastRecentLimit: Int? = null
        var lastFrom: Long? = null
        var lastTo: Long? = null

        override fun observeTransactions(
            fromInclusive: Long,
            toExclusive: Long,
        ): Flow<List<Transaction>> {
            lastFrom = fromInclusive
            lastTo = toExclusive
            return rows.map { list ->
                failure?.let { throw it }
                list.filter { it.occurredAt in fromInclusive until toExclusive }
            }
        }

        override fun observeRecent(limit: Int): Flow<List<Transaction>> {
            lastRecentLimit = limit
            return rows.map { it.sortedByDescending(Transaction::occurredAt).take(limit) }
        }

        override fun observeTransaction(id: String): Flow<Transaction?> =
            rows.map { list -> list.firstOrNull { it.id == id } }

        override fun search(filter: TransactionFilter): Flow<List<Transaction>> =
            flowOf(emptyList())

        override suspend fun createTransfer(draft: TransferDraft): Outcome<String> =
            error("unused")

        override suspend fun create(draft: TransactionDraft): Outcome<Transaction> =
            error("unused")

        override suspend fun update(id: String, draft: TransactionDraft): Outcome<Transaction> =
            error("unused")

        override suspend fun softDelete(id: String): Outcome<Unit> = error("unused")

        override suspend fun restore(id: String): Outcome<Unit> = error("unused")
    }

    private class FakeDirectory : LedgerDirectory {

        private val accounts = MutableStateFlow(
            listOf(
                Account(
                    id = "cash",
                    name = "Cash",
                    type = AccountType.CASH,
                    currencyCode = "IRR",
                    openingBalanceMinor = 0,
                    colorArgb = 0xFF0E9F6E.toInt(),
                    iconKey = "wallet",
                    archived = false,
                ),
            ),
        )
        private val categories = MutableStateFlow(
            listOf(
                Category(
                    id = "food",
                    name = "Food & Drinks",
                    kind = CategoryKind.EXPENSE,
                    parentId = null,
                    colorArgb = 0,
                    iconKey = "food",
                    archived = false,
                ),
                Category(
                    id = "salary",
                    name = "Salary",
                    kind = CategoryKind.INCOME,
                    parentId = null,
                    colorArgb = 0,
                    iconKey = "salary",
                    archived = false,
                ),
            ),
        )

        override fun observeAccounts(): Flow<List<Account>> = accounts

        override fun observeCategories(): Flow<List<Category>> = categories
    }
}
