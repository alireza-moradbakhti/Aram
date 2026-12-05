package com.aram.core.data.repository

import com.aram.core.common.CoroutineDispatchers
import com.aram.core.datastore.NotificationReadStore
import com.aram.core.datastore.SyncMetadataStore
import com.aram.core.domain.budget.BudgetProgress
import com.aram.core.domain.repository.BudgetRepository
import com.aram.core.domain.repository.NotificationRepository
import com.aram.core.domain.repository.TransactionRepository
import com.aram.core.logging.Logger
import com.aram.core.model.AppNotification
import com.aram.core.model.NotificationKind
import com.aram.core.model.NotificationTarget
import com.aram.core.model.Transaction
import com.aram.core.model.TransactionType
import com.aram.core.money.CurrencyCode
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * Derives the local notification feed from real ledger state:
 * budget thresholds for the current month, last-7-days vs the week before,
 * and the last successful sync. Read state is keyed by stable row ids.
 */
@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val budgets: BudgetRepository,
    private val transactions: TransactionRepository,
    private val syncMetadata: SyncMetadataStore,
    private val readStore: NotificationReadStore,
    private val clock: Clock,
    private val dispatchers: CoroutineDispatchers,
    private val logger: Logger,
) : NotificationRepository {

    override fun observeNotifications(): Flow<List<AppNotification>> {
        val today = LocalDate.now(clock)
        val month = YearMonth.from(today)
        val zone = clock.zone
        fun startOf(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

        val currentWeekFrom = startOf(today.minusDays(6))
        val currentWeekTo = startOf(today.plusDays(1))
        val previousWeekFrom = startOf(today.minusDays(13))

        val syncRow = flow {
            runCatching { syncMetadata.read() }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull()
                ?.let { emit(syncNotification(it.lastSyncedAtMillis)) }
                ?: emit(emptyList())
        }

        return combine(
            budgets.observeProgress(month),
            transactions.observeTransactions(previousWeekFrom, currentWeekTo),
            readStore.observeReadIds(),
            syncRow,
        ) { progress, rows, readIds, sync ->
            val notifications = buildList {
                addAll(progress.mapNotNull { it.toNotification(today, month) })
                weeklyRecap(rows, today, previousWeekFrom, currentWeekFrom)?.let(::add)
                addAll(sync)
            }
            notifications
                .sortedWith(
                    compareByDescending<AppNotification> { it.occurredAtMillis }
                        .thenBy { it.kind.ordinal },
                )
                .map { it.copy(read = it.id in readIds) }
        }
            .catch { e ->
                if (e is CancellationException) throw e
                logger.e(COMPONENT, "observeNotifications failed", e)
                emit(emptyList())
            }
            .flowOn(dispatchers.io)
    }

    override suspend fun markRead(id: String) {
        readStore.markRead(id)
    }

    override suspend fun markAllRead() {
        val ids = observeNotifications().first().map(AppNotification::id).toSet()
        readStore.markAllRead(ids)
    }

    private fun BudgetProgress.toNotification(
        today: LocalDate,
        month: YearMonth,
    ): AppNotification? {
        if (limitMinor <= 0L) return null
        val percent = (spentMinor.toDouble() * 100.0 / limitMinor.toDouble()).roundToInt()
        val currency = currencyOf()
        val tier = when {
            percent >= 100 -> 100
            percent >= 80 -> 80
            else -> return null
        }
        val daysLeft = (month.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
        val title = if (tier == 100) {
            "${category.name} is over budget"
        } else {
            "${category.name} is at $percent%"
        }
        val body = if (tier == 100) {
            "You've spent ${formatMinor(spentMinor, currency)} of " +
                "${formatMinor(limitMinor, currency)} — " +
                "${formatMinor(spentMinor - limitMinor, currency)} over."
        } else {
            "${formatMinor(remainingMinor, currency)} left with " +
                (if (daysLeft == 1) "1 day to go." else "$daysLeft days to go.")
        }
        return AppNotification(
            id = "budget:${budget.id}:${budget.periodStartEpochDay}:$tier",
            kind = NotificationKind.BUDGET_ALERT,
            title = title,
            body = body,
            occurredAtMillis = clock.millis(),
            target = NotificationTarget.BUDGETS,
            read = false,
        )
    }

    private fun BudgetProgress.currencyOf(): CurrencyCode =
        CurrencyCode.entries.firstOrNull {
            it.isoCode.equals(budget.currencyCode, ignoreCase = true)
        } ?: CurrencyCode.IRR

    private fun weeklyRecap(
        rows: List<Transaction>,
        today: LocalDate,
        previousWeekFrom: Long,
        currentWeekFrom: Long,
    ): AppNotification? {
        fun expenseTotal(fromInclusive: Long, toExclusive: Long): Long = rows
            .filter { it.occurredAt in fromInclusive until toExclusive }
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf(Transaction::amountMinor)

        val previous = expenseTotal(previousWeekFrom, currentWeekFrom)
        if (previous <= 0L) return null
        val current = expenseTotal(currentWeekFrom, Long.MAX_VALUE)
        val diff = previous - current
        val percent = abs(diff) * 100.0 / previous
        val percentLabel = String.format(
            Locale.US,
            if (percent >= 10) "%.0f" else "%.1f",
            percent,
        )
        val body = when {
            abs(diff) * 100.0 / previous < 0.05 -> "Spending matched last week almost exactly."
            diff > 0 -> "You spent $percentLabel% less than last week."
            else -> "You spent $percentLabel% more than last week."
        }
        return AppNotification(
            id = "recap:${today.toEpochDay()}",
            kind = NotificationKind.WEEKLY_RECAP,
            title = "Your weekly recap is ready",
            body = body,
            occurredAtMillis = clock.millis(),
            target = NotificationTarget.ACTIVITY,
            read = false,
        )
    }

    private fun syncNotification(
        lastSyncedAtMillis: Long,
    ): List<AppNotification> {
        if (clock.millis() - lastSyncedAtMillis > SYNC_FRESHNESS_MILLIS) return emptyList()
        val syncedAt = Instant.ofEpochMilli(lastSyncedAtMillis).atZone(clock.zone)
        return listOf(
            AppNotification(
                id = "sync:$lastSyncedAtMillis",
                kind = NotificationKind.SYNC_RESULT,
                title = "Sync complete",
                body = "Your ledger synced ${SYNC_FORMAT.format(syncedAt)}.",
                occurredAtMillis = lastSyncedAtMillis,
                target = NotificationTarget.ACTIVITY,
                read = false,
            ),
        )
    }

    private fun formatMinor(minor: Long, currency: CurrencyCode): String {
        val digits = currency.fractionDigits
        val format = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = digits
            maximumFractionDigits = digits
        }
        return "${format.format(BigDecimal.valueOf(minor, digits))} ${currency.isoCode}"
    }

    private companion object {
        const val COMPONENT = "NotificationRepository"
        const val SYNC_FRESHNESS_MILLIS = 7L * 24 * 60 * 60 * 1000
        val SYNC_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d · HH:mm", Locale.US)
    }
}
