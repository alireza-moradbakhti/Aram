package com.cashman.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cashman.core.domain.repository.LedgerDirectory
import com.cashman.core.domain.repository.TransactionRepository
import com.cashman.core.domain.safetospend.SafeToSpend
import com.cashman.core.domain.safetospend.SafeToSpendCalculator
import com.cashman.core.model.Account
import com.cashman.core.model.Category
import com.cashman.core.model.Transaction
import com.cashman.core.model.TransactionType
import com.cashman.core.money.CurrencyCode
import com.cashman.core.money.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecentTransactionUi(
    val id: String,
    val title: String,
    val meta: String,
    val categoryIconKey: String?,
    /** Signed for display: expenses and transfers are negative, income positive. */
    val amountMinor: Long,
    val fractionDigits: Int,
    val incoming: Boolean,
)

data class DonutUiState(
    val monthLabel: String = "",
    val totalMinor: Long = 0L,
    val fractionDigits: Int = 0,
    val slices: List<DonutSlice> = emptyList(),
) {
    val isEmpty: Boolean get() = slices.isEmpty()
}

data class DashboardUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val month: YearMonth? = null,
    val safeToSpend: SafeToSpend? = null,
    val spent: Money? = null,
    val saved: Money? = null,
    val previousSpent: Money? = null,
    val previousSaved: Money? = null,
    val isEmpty: Boolean = false,
    val recent: List<RecentTransactionUi> = emptyList(),
    val donut: DonutUiState = DonutUiState(),
    val trend: TrendUiState = TrendUiState(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val directory: LedgerDirectory,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val reload = MutableStateFlow(0)
    private val calculator = SafeToSpendCalculator(clock)

    init {
        viewModelScope.launch {
            reload.flatMapLatest { load() }.collect { state -> _uiState.value = state }
        }
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, hasError = false) }
        reload.value += 1
    }

    private fun load(): Flow<DashboardUiState> {
        val today = LocalDate.now(clock)
        val month = YearMonth.from(today)
        val zone = clock.zone
        fun startOf(month: YearMonth) = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

        // One bounded query covers the six-month trend, the current month and
        // the previous month; the recent slice stays its own five-row query so
        // the dashboard never loads the full ledger (AR-017/AR-018).
        val firstMonth = month.minusMonths((TREND_MONTHS - 1).toLong())
        return combine(
            repository.observeTransactions(startOf(firstMonth), startOf(month.plusMonths(1))),
            repository.observeRecent(RECENT_LIMIT),
            directory.observeCategories(),
            directory.observeAccounts(),
        ) { rows, recentRows, categories, accounts ->
            buildState(
                month = month,
                today = today,
                rows = rows,
                recentRows = recentRows,
                categories = categories,
                accounts = accounts,
            )
        }
            .onStart { emit(DashboardUiState(isLoading = true, month = month)) }
            .catch { emit(DashboardUiState(isLoading = false, hasError = true, month = month)) }
    }

    private fun buildState(
        month: YearMonth,
        today: LocalDate,
        rows: List<Transaction>,
        recentRows: List<Transaction>,
        categories: List<Category>,
        accounts: List<Account>,
    ): DashboardUiState {
        fun inMonth(month: YearMonth): List<Transaction> {
            val from = month.atDay(1).atStartOfDay(clock.zone).toInstant().toEpochMilli()
            val to = month.plusMonths(1).atDay(1).atStartOfDay(clock.zone).toInstant().toEpochMilli()
            return rows.filter { it.occurredAt in from until to }
        }

        val monthRows = inMonth(month)
        val previousRows = inMonth(month.minusMonths(1))

        val currency = displayCurrency(monthRows + previousRows, accounts)
        val current = monthRows.inCurrency(currency)
        val previous = previousRows.inCurrency(currency)

        val income = current.incomeTotal(currency)
        val spent = current.expenseTotal(currency)
        val previousIncome = previous.incomeTotal(currency)
        val previousSpent = previous.expenseTotal(currency)

        val categoriesById = categories.associateBy(Category::id)
        val accountsById = accounts.associateBy(Account::id)

        return DashboardUiState(
            isLoading = false,
            month = month,
            safeToSpend = calculator.calculate(
                month = month,
                income = income,
                spent = spent,
                plannedBudgets = Money.zero(currency),
                upcomingBills = Money.zero(currency),
            ),
            spent = spent,
            saved = income - spent,
            previousSpent = previousSpent.takeIf { it.amountMinor > 0 },
            previousSaved = (previousIncome - previousSpent).takeIf { previous.isNotEmpty() },
            isEmpty = current.isEmpty(),
            recent = recentRows.map { it.toRecent(categoriesById, accountsById, today) },
            donut = toDonutState(month, current, categoriesById, currency),
            trend = TrendUiState(
                buckets = buildMonthlyTrend(
                    rows = rows,
                    endMonth = month,
                    zone = clock.zone,
                    months = TREND_MONTHS,
                ),
            ),
        )
    }

    private fun toDonutState(
        month: YearMonth,
        rows: List<Transaction>,
        categories: Map<String, Category>,
        currency: CurrencyCode,
    ): DonutUiState {
        val spends = rows
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy(Transaction::categoryId)
            .mapNotNull { (categoryId, transactions) ->
                val amount = transactions.sumOf(Transaction::amountMinor)
                if (amount <= 0L) return@mapNotNull null
                val category = categoryId?.let(categories::get)
                CategorySpend(
                    categoryId = categoryId ?: UNCATEGORIZED,
                    label = category?.name ?: UNCATEGORIZED_LABEL,
                    colorArgb = category?.colorArgb ?: 0,
                    amountMinor = amount,
                )
            }
        return DonutUiState(
            monthLabel = MONTH_FORMAT.format(month),
            totalMinor = spends.sumOf(CategorySpend::amountMinor),
            fractionDigits = currency.fractionDigits,
            slices = buildDonutSlices(spends),
        )
    }

    private fun Transaction.toRecent(
        categories: Map<String, Category>,
        accounts: Map<String, Account>,
        today: LocalDate,
    ): RecentTransactionUi {
        val category = categoryId?.let(categories::get)
        val account = accounts[accountId]
        val incoming = type == TransactionType.INCOME
        val categoryLabel = category?.name ?: type.defaultLabel()
        val title = note?.takeIf { it.isNotBlank() } ?: categoryLabel
        val occurred = Instant.ofEpochMilli(occurredAt).atZone(clock.zone)
        val dateLabel = if (occurred.toLocalDate() == today) {
            TIME_FORMAT.format(occurred)
        } else {
            DATE_FORMAT.format(occurred)
        }
        val meta = listOfNotNull(
            categoryLabel.takeIf { it != title },
            dateLabel,
            account?.name?.takeIf { type == TransactionType.TRANSFER },
        ).joinToString(" · ")
        return RecentTransactionUi(
            id = id,
            title = title,
            meta = meta,
            categoryIconKey = category?.iconKey,
            amountMinor = if (incoming) amountMinor else -amountMinor,
            fractionDigits = isoCurrency()?.fractionDigits ?: 0,
            incoming = incoming,
        )
    }

    private fun TransactionType.defaultLabel(): String = when (this) {
        TransactionType.INCOME -> "Income"
        TransactionType.EXPENSE -> "Expense"
        TransactionType.TRANSFER -> "Transfer"
    }

    private fun List<Transaction>.inCurrency(currency: CurrencyCode) =
        filter { it.isoCurrency() == currency && it.type != TransactionType.TRANSFER }

    private fun List<Transaction>.incomeTotal(currency: CurrencyCode) =
        Money(filter { it.type == TransactionType.INCOME }.sumOf(Transaction::amountMinor), currency)

    private fun List<Transaction>.expenseTotal(currency: CurrencyCode) =
        Money(filter { it.type == TransactionType.EXPENSE }.sumOf(Transaction::amountMinor), currency)

    private fun Transaction.isoCurrency(): CurrencyCode? =
        CurrencyCode.entries.firstOrNull { it.isoCode.equals(currencyCode, ignoreCase = true) }

    private fun displayCurrency(rows: List<Transaction>, accounts: List<Account>): CurrencyCode {
        val dominant = rows
            .mapNotNull { it.isoCurrency() }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        return dominant
            ?: accounts.firstNotNullOfOrNull { account ->
                CurrencyCode.entries.firstOrNull {
                    it.isoCode.equals(account.currencyCode, ignoreCase = true)
                }
            }
            ?: CurrencyCode.IRR
    }

    private companion object {
        const val RECENT_LIMIT = 5
        const val TREND_MONTHS = 6
        const val UNCATEGORIZED = "uncategorized"
        const val UNCATEGORIZED_LABEL = "Other"
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val MONTH_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM", Locale.US)
    }
}
