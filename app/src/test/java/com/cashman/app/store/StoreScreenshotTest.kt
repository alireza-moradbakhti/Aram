package com.cashman.app.store

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.cashman.core.designsystem.CashmanTheme
import com.cashman.core.domain.safetospend.SafeToSpend
import com.cashman.core.domain.safetospend.SafeToSpendBreakdown
import com.cashman.core.money.CurrencyCode
import com.cashman.core.money.Money
import com.cashman.feature.budgets.presentation.BudgetRowTone
import com.cashman.feature.budgets.presentation.BudgetRowUi
import com.cashman.feature.budgets.presentation.BudgetsScreen
import com.cashman.feature.budgets.presentation.BudgetsUiState
import com.cashman.feature.dashboard.presentation.DashboardScreen
import com.cashman.feature.dashboard.presentation.DashboardUiState
import com.cashman.feature.dashboard.presentation.DonutSlice
import com.cashman.feature.dashboard.presentation.DonutUiState
import com.cashman.feature.dashboard.presentation.MonthBucket
import com.cashman.feature.dashboard.presentation.RecentTransactionUi
import com.cashman.feature.dashboard.presentation.TrendUiState
import com.cashman.feature.goals.presentation.GoalCardUi
import com.cashman.feature.goals.presentation.GoalsScreen
import com.cashman.feature.goals.presentation.GoalsUiState
import com.cashman.feature.transactions.presentation.DayGroupUi
import com.cashman.feature.transactions.presentation.TransactionRowUi
import com.cashman.feature.transactions.presentation.TransactionsScreen
import com.cashman.feature.transactions.presentation.TransactionsUiState
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real screens into Play-listing screenshots at 1080×1920.
 * Gated on STORE_SHOTS so ordinary test runs never rewrite committed assets:
 *
 *     STORE_SHOTS=true ./gradlew :app:testAlphaDebugUnitTest --tests '*StoreScreenshotTest'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class StoreScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun requireStoreShots() {
        assumeTrue(System.getenv("STORE_SHOTS") == "true")
    }

    @Test
    fun `dashboard dark`() = render("01-dashboard-dark.png", dark = true) {
        DashboardScreen(displayName = "Cash-man", state = dashboardState())
    }

    @Test
    fun `dashboard light`() = render("02-dashboard-light.png", dark = false) {
        DashboardScreen(displayName = "Cash-man", state = dashboardState())
    }

    @Test
    fun `activity dark`() = render("03-activity-dark.png", dark = true) {
        TransactionsScreen(
            state = transactionsState(),
            onPreviousMonth = {},
            onNextMonth = {},
            onScopeChange = {},
            onAddTransaction = {},
            onRefresh = {},
        )
    }

    @Test
    fun `budgets dark`() = render("04-budgets-dark.png", dark = true) {
        BudgetsScreen(state = budgetsState())
    }

    @Test
    fun `goals dark`() = render("05-goals-dark.png", dark = true) {
        GoalsScreen(state = goalsState())
    }

    private fun render(name: String, dark: Boolean, content: @Composable () -> Unit) {
        composeRule.setContent {
            CashmanTheme(darkTheme = dark) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    content()
                }
            }
        }
        composeRule.waitForIdle()

        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("../store/screenshots").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue("Screenshot $file was not written", file.length() > 0L)
    }

    private fun dashboardState(): DashboardUiState {
        val currency = CurrencyCode.IRR
        val income = Money(85_000_000, currency)
        val spent = Money(48_200_000, currency)
        val total = Money(36_800_000, currency)
        return DashboardUiState(
            isLoading = false,
            month = YearMonth.of(2026, 10),
            safeToSpend = SafeToSpend(
                total = total,
                daysRemaining = 15,
                dailyAmount = Money(2_453_333, currency),
                breakdown = SafeToSpendBreakdown(
                    income = income,
                    spent = Money(-spent.amountMinor, currency),
                    plannedBudgets = Money.zero(currency),
                    upcomingBills = Money.zero(currency),
                    clampAdjustment = Money.zero(currency),
                    total = total,
                ),
            ),
            spent = spent,
            saved = income - spent,
            previousSpent = Money(51_500_000, currency),
            previousSaved = Money(33_500_000, currency),
            recent = listOf(
                RecentTransactionUi(
                    id = "t1",
                    title = "Café Nima",
                    meta = "Food & Drinks · 09:12",
                    categoryIconKey = "food",
                    amountMinor = -180_000,
                    fractionDigits = 0,
                    incoming = false,
                ),
                RecentTransactionUi(
                    id = "t2",
                    title = "Metro top-up",
                    meta = "Transport · 08:04",
                    categoryIconKey = "transport",
                    amountMinor = -500_000,
                    fractionDigits = 0,
                    incoming = false,
                ),
                RecentTransactionUi(
                    id = "t3",
                    title = "Salary",
                    meta = "Income · Oct 30",
                    categoryIconKey = "salary",
                    amountMinor = 85_000_000,
                    fractionDigits = 0,
                    incoming = true,
                ),
            ),
            donut = DonutUiState(
                monthLabel = "October",
                totalMinor = 48_200_000,
                fractionDigits = 0,
                slices = listOf(
                    DonutSlice("housing", "Housing", 0xFF3B82F6.toInt(), 21_000_000, 44, 0f, 156.85f),
                    DonutSlice("food", "Food & Drinks", 0xFF10B981.toInt(), 12_400_000, 26, 156.85f, 92.61f),
                    DonutSlice("transport", "Transport", 0xFFF59E0B.toInt(), 8_600_000, 18, 249.46f, 64.23f),
                    DonutSlice("uncategorized", "Other", 0, 6_200_000, 12, 313.69f, 46.31f),
                ),
            ),
            trend = TrendUiState(
                buckets = listOf(
                    MonthBucket("May", 71_000_000, 44_000_000),
                    MonthBucket("Jun", 72_000_000, 41_000_000),
                    MonthBucket("Jul", 74_000_000, 46_000_000),
                    MonthBucket("Aug", 73_000_000, 52_000_000),
                    MonthBucket("Sep", 78_000_000, 49_000_000),
                    MonthBucket("Oct", 80_000_000, 48_200_000),
                ),
            ),
        )
    }

    private fun transactionsState(): TransactionsUiState {
        val today = LocalDate.of(2026, 12, 5)
        fun row(id: String, title: String, detail: String, icon: String?, amount: Long, incoming: Boolean) =
            TransactionRowUi(id, title, detail, icon, amount, 0, incoming)
        return TransactionsUiState(
            month = YearMonth.of(2026, 12),
            today = today,
            loading = false,
            currency = CurrencyCode.IRR,
            groups = listOf(
                DayGroupUi(
                    date = today.minusDays(1),
                    totalMinor = -420_000,
                    transactions = listOf(
                        row("1", "Café Nima", "Food · 09:12 · Cash", "food", -180_000, false),
                        row("2", "Snapp ride", "Transport · 08:40 · Card", "transport", -240_000, false),
                        row("3", "Salary", "Income · 08:00 · Melli", "salary", 85_000_000, true),
                    ),
                ),
                DayGroupUi(
                    date = today.minusDays(2),
                    totalMinor = -1_490_000,
                    transactions = listOf(
                        row("4", "Grocery run", "Food · 18:20 · Card", "groceries", -1_240_000, false),
                        row("5", "Spotify", "Subscriptions · 12:00 · Auto-pay", "subscriptions", -250_000, false),
                    ),
                ),
            ),
            entryCount = 5,
            spentMinor = 1_910_000,
            incomeMinor = 85_000_000,
            incomeCount = 1,
            previousSpentMinor = 2_040_000,
        )
    }

    private fun budgetsState(): BudgetsUiState = BudgetsUiState(
        month = YearMonth.of(2026, 12),
        isCurrentMonth = true,
        loading = false,
        currencyCode = "IRR",
        fractionDigits = 0,
        totalLimitMinor = 40_000_000,
        totalSpentMinor = 23_400_000,
        totalRemainingMinor = 16_600_000,
        totalFraction = 0.585f,
        totalPercentUsed = 59,
        daysLeft = 15,
        perDayMinor = 1_106_666,
        rows = listOf(
            budgetRow("b1", "housing", "Rent & housing", "housing", 12_000_000, 15_000_000, BudgetRowTone.OK, 0.8f, 80),
            budgetRow("b2", "food", "Food & drinks", "food", 6_400_000, 8_000_000, BudgetRowTone.OK, 0.8f, 80),
            budgetRow("b3", "transport", "Transport", "transport", 3_100_000, 5_000_000, BudgetRowTone.OK, 0.62f, 62),
            budgetRow("b4", "subscriptions", "Subscriptions", "subscriptions", 1_900_000, 2_000_000, BudgetRowTone.NEAR_LIMIT, 0.95f, 95),
        ),
    )

    private fun budgetRow(
        id: String,
        categoryId: String,
        name: String,
        icon: String,
        spent: Long,
        limit: Long,
        tone: BudgetRowTone,
        fraction: Float,
        percent: Int,
    ) = BudgetRowUi(
        id = id,
        categoryId = categoryId,
        name = name,
        iconKey = icon,
        spentMinor = spent,
        limitMinor = limit,
        remainingMinor = (limit - spent).coerceAtLeast(0L),
        fraction = fraction,
        percentUsed = percent,
        overByMinor = 0L,
        currencyCode = "IRR",
        fractionDigits = 0,
        tone = tone,
    )

    private fun goalsState(): GoalsUiState = GoalsUiState(
        loading = false,
        activeGoals = listOf(
            goal("g1", "Laptop fund", 14_600_000, 40_000_000, 0.365f, 37, "31 Jan", 4),
            goal("g2", "Emergency fund", 22_500_000, 60_000_000, 0.375f, 38, null, 7),
            goal("g3", "Trip to Istanbul", 8_400_000, 25_000_000, 0.336f, 34, "20 Mar", 2),
        ),
        totalSavedMinor = 45_500_000,
        totalTargetMinor = 125_000_000,
        totalFraction = 0.364f,
        totalPercent = 36,
        bestStreakWeeks = 7,
        onPaceCount = 2,
        behindCount = 1,
    )

    private fun goal(
        id: String,
        name: String,
        saved: Long,
        target: Long,
        fraction: Float,
        percent: Int,
        deadline: String?,
        streak: Int,
    ) = GoalCardUi(
        id = id,
        name = name,
        savedMinor = saved,
        targetMinor = target,
        fraction = fraction,
        percentSaved = percent,
        deadlineLabel = deadline,
        streakWeeks = streak,
        isCompleted = false,
    )
}
