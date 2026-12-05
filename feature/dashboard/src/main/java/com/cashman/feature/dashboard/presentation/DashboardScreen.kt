package com.cashman.feature.dashboard.presentation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashman.core.designsystem.CashmanTextStyles
import com.cashman.core.designsystem.CashmanTheme
import com.cashman.core.designsystem.cashmanColors
import com.cashman.core.designsystem.component.AmountText
import com.cashman.core.designsystem.component.CashmanChip
import com.cashman.core.designsystem.component.CashmanChipTone
import com.cashman.core.designsystem.component.CashmanIconButton
import com.cashman.core.designsystem.component.CashmanPrimaryButton
import com.cashman.core.designsystem.component.CashmanRing
import com.cashman.core.designsystem.component.GlassCard
import com.cashman.core.designsystem.component.MoneyLabel
import com.cashman.core.designsystem.component.ProgressBar
import com.cashman.core.designsystem.component.ProgressTone
import com.cashman.core.designsystem.component.SectionHeader
import com.cashman.core.designsystem.icon.CashmanIcons
import com.cashman.core.designsystem.text.formatMinor
import com.cashman.core.designsystem.text.formatSignedMinor
import com.cashman.core.domain.safetospend.SafeToSpend
import com.cashman.core.domain.safetospend.SafeToSpendBreakdown
import com.cashman.core.money.CurrencyCode
import com.cashman.core.money.Money
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

private enum class DashboardPhase { Loading, Error, Content }

private val DONUT_STROKE = 18.dp
private const val LEGEND_LIMIT = 4

@Composable
fun DashboardRoute(
    displayName: String,
    modifier: Modifier = Modifier,
    onSeeAll: () -> Unit = {},
    onExplainSafeToSpend: () -> Unit = {},
    onAddTransaction: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        displayName = displayName,
        state = state,
        onExplainSafeToSpend = onExplainSafeToSpend,
        onSeeAll = onSeeAll,
        onAddTransaction = onAddTransaction,
        onOpenGoals = onOpenGoals,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
fun DashboardScreen(
    displayName: String,
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    onExplainSafeToSpend: () -> Unit = {},
    onSeeAll: () -> Unit = {},
    onAddTransaction: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val phase = when {
        state.isLoading -> DashboardPhase.Loading
        state.hasError -> DashboardPhase.Error
        else -> DashboardPhase.Content
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 96.dp),
    ) {
        Crossfade(
            targetState = phase,
            animationSpec = tween(durationMillis = 320),
            label = "dashboard-load",
        ) { current ->
            when (current) {
                DashboardPhase.Loading ->
                    DashboardSkeleton(modifier = Modifier.testTag(SKELETON_TAG))

                DashboardPhase.Error -> DashboardError(onRetry = onRetry)

                DashboardPhase.Content -> DashboardContent(
                    displayName = displayName,
                    state = state,
                    onExplainSafeToSpend = onExplainSafeToSpend,
                    onSeeAll = onSeeAll,
                    onAddTransaction = onAddTransaction,
                    onOpenGoals = onOpenGoals,
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(
    displayName: String,
    state: DashboardUiState,
    onExplainSafeToSpend: () -> Unit,
    onSeeAll: () -> Unit,
    onAddTransaction: () -> Unit,
    onOpenGoals: () -> Unit,
) {
    val colors = MaterialTheme.cashmanColors
    val currency = state.spent?.currency ?: CurrencyCode.IRR
    val fractionDigits = currency.fractionDigits
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                Text(
                    text = "Welcome back,",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textDim,
                )
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            CashmanIconButton(
                icon = CashmanIcons.notifications,
                contentDescription = "Notifications",
                onClick = {},
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        SafeToSpendHero(
            result = state.safeToSpend,
            onClick = onExplainSafeToSpend,
        )

        Spacer(Modifier.height(16.dp))

        val spent = state.spent ?: Money.zero(currency)
        val saved = state.saved ?: Money.zero(currency)
        val spentDelta = spentDeltaLabel(state, currency)
        val savedDelta = state.previousSaved
            ?.let { previous -> saved.amountMinor - previous.amountMinor }
            ?.takeIf { state.previousSaved != null }
            ?.let { delta -> formatSignedMinor(delta, fractionDigits) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                label = "This month",
                amountMinor = spent.amountMinor,
                currencyCode = currency.isoCode,
                fractionDigits = fractionDigits,
                delta = spentDelta,
                deltaUp = state.previousSpent == null || spent <= state.previousSpent,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Saved",
                amountMinor = saved.amountMinor,
                currencyCode = currency.isoCode,
                fractionDigits = fractionDigits,
                delta = savedDelta,
                deltaUp = (savedDelta?.startsWith("\u2212") != true),
                modifier = Modifier.weight(1f),
            )
        }

        if (state.isEmpty) {
            Spacer(Modifier.height(12.dp))
            EmptyFirstRunCard()
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionTile(CashmanIcons.add, "Add", Modifier.weight(1f), onClick = onAddTransaction)
            ActionTile(CashmanIcons.wallet, "Income", Modifier.weight(1f))
            ActionTile(CashmanIcons.qr, "Scan", Modifier.weight(1f))
            ActionTile(CashmanIcons.target, "Goal", Modifier.weight(1f), onClick = onOpenGoals)
        }

        SectionHeader(
            title = "Budgets",
            action = "See all",
            onAction = onSeeAll,
            modifier = Modifier.padding(top = 8.dp),
        )

        GlassCard(shape = RoundedCornerShape(22.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CashmanRing(progress = 0.68f, size = 76, modifier = Modifier.padding(end = 16.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "October", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "68%",
                            style = CashmanTextStyles.statValue,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    BudgetLine(label = "Groceries", value = "4,120,000 / 6,000,000")
                    ProgressBar(progress = 0.68f, height = 8, modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(10.dp))
                    BudgetLine(label = "Dining out", value = "1,760,000 / 2,000,000")
                    ProgressBar(
                        progress = 0.88f,
                        tone = ProgressTone.Warning,
                        height = 8,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }

        SectionHeader(title = "Recent", action = "See all", onAction = onSeeAll)

        GlassCard(
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (state.recent.isEmpty()) {
                EmptyRecent(onAddTransaction = onAddTransaction)
            } else {
                state.recent.forEachIndexed { index, row ->
                    RecentRow(
                        row = row,
                        onClick = onSeeAll,
                        showDivider = index != state.recent.lastIndex,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        SpendingDonutCard(donut = state.donut)

        Spacer(Modifier.height(12.dp))

        GlassCard(shape = RoundedCornerShape(22.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "This week", style = MaterialTheme.typography.titleMedium)
                CashmanChip(text = "−6.4%", tone = CashmanChipTone.Positive)
            }
            Spacer(Modifier.height(14.dp))
            WeekChart()
        }

        Spacer(Modifier.height(12.dp))

        SixMonthsCard(trend = state.trend)
    }
}

private fun spentDeltaLabel(state: DashboardUiState, currency: CurrencyCode): String? {
    val spent = state.spent ?: return null
    val previous = state.previousSpent ?: return null
    if (previous.amountMinor <= 0) return null
    val monthLabel = state.month
        ?.minusMonths(1)
        ?.month
        ?.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        ?: return null
    val diff = previous.amountMinor - spent.amountMinor
    val percent = abs(diff) * 100.0 / previous.amountMinor
    val direction = if (diff >= 0) "under" else "over"
    val percentLabel = String.format(
        Locale.US,
        if (percent >= 10) "%.0f" else "%.1f",
        percent,
    )
    return "$percentLabel% $direction $monthLabel"
}

@Composable
private fun EmptyFirstRunCard() {
    val colors = MaterialTheme.cashmanColors
    GlassCard(shape = RoundedCornerShape(22.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CashmanIcons.add,
                    contentDescription = null,
                    tint = colors.primaryHi,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "No activity this month",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "Add your first expense to unlock your safe-to-spend.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textFaint,
                )
            }
        }
    }
}

@Composable
private fun DashboardError(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.cashmanColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 96.dp, bottom = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colors.surface1)
                .border(1.dp, colors.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = CashmanIcons.notifications,
                contentDescription = null,
                tint = colors.textDim,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Couldn't load your dashboard",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Check your connection and try again.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textDim,
        )
        Spacer(Modifier.height(20.dp))
        CashmanPrimaryButton(text = "Try again", onClick = onRetry)
    }
}

@Composable
private fun SpendingDonutCard(donut: DonutUiState, modifier: Modifier = Modifier) {
    GlassCard(
        shape = RoundedCornerShape(22.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Where it went", style = MaterialTheme.typography.titleMedium)
            if (donut.monthLabel.isNotEmpty()) {
                CashmanChip(text = donut.monthLabel, tone = CashmanChipTone.Neutral)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpendingDonut(donut = donut, modifier = Modifier.size(132.dp))
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (donut.isEmpty) {
                    Text(
                        text = "No expenses yet this month",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.cashmanColors.textDim,
                    )
                } else {
                    donut.slices.take(LEGEND_LIMIT).forEach { slice ->
                        DonutLegendRow(slice = slice, fractionDigits = donut.fractionDigits)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpendingDonut(donut: DonutUiState, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.cashmanColors
    val sweepProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "donut-sweep",
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = DONUT_STROKE.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = colors.border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(strokePx, cap = StrokeCap.Butt),
            )
            var cursor = -90f
            donut.slices.forEach { slice ->
                val sweep = slice.sweepAngle * sweepProgress
                if (sweep > 0f) {
                    drawArc(
                        color = if (slice.colorArgb == 0) colors.primaryHi else Color(slice.colorArgb),
                        startAngle = cursor,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(strokePx, cap = StrokeCap.Butt),
                    )
                }
                cursor += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatMinor(donut.totalMinor, donut.fractionDigits),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "spent",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }
    }
}

@Composable
private fun DonutLegendRow(slice: DonutSlice, fractionDigits: Int) {
    val colors = MaterialTheme.cashmanColors
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (slice.colorArgb == 0) colors.primaryHi else Color(slice.colorArgb)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = slice.label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${slice.percent}%",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }
        Text(
            text = formatMinor(slice.amountMinor, fractionDigits),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textDim,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

@Composable
private fun SixMonthsCard(trend: TrendUiState) {
    val colors = MaterialTheme.cashmanColors
    GlassCard(
        shape = RoundedCornerShape(22.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Six months", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TrendLegendDot(color = colors.primaryHi, label = "In")
                TrendLegendDot(color = colors.secondaryHi, label = "Out")
            }
        }
        Spacer(Modifier.height(14.dp))
        if (trend.isEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No history yet — your last six months will show here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textDim,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            TrendChart(buckets = trend.buckets)
        }
    }
}

@Composable
private fun TrendLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.cashmanColors.textFaint,
        )
    }
}

@Composable
private fun TrendChart(buckets: List<MonthBucket>) {
    val colors = MaterialTheme.cashmanColors
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "trend-reveal",
    )
    val maxAmount = buckets.maxOf { maxOf(it.incomeMinor, it.expenseMinor) }.coerceAtLeast(1L)
    val incomeBrush = Brush.verticalGradient(listOf(colors.incomeBarStart, colors.incomeBarEnd))
    val expenseBrush = Brush.verticalGradient(listOf(colors.expenseBarStart, colors.expenseBarEnd))

    Column(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(TREND_CHART_HEIGHT),
        ) {
            val groupWidth = size.width / buckets.size
            val barWidth = minOf(12.dp.toPx(), groupWidth * 0.2f)
            val barGap = barWidth * 0.6f
            val pairWidth = barWidth * 2f + barGap
            buckets.forEachIndexed { index, bucket ->
                val pairStart = groupWidth * index + (groupWidth - pairWidth) / 2f
                drawTrendBar(
                    brush = incomeBrush,
                    fraction = bucket.incomeMinor.toFloat() / maxAmount,
                    x = pairStart,
                    width = barWidth,
                    reveal = reveal,
                )
                drawTrendBar(
                    brush = expenseBrush,
                    fraction = bucket.expenseMinor.toFloat() / maxAmount,
                    x = pairStart + barWidth + barGap,
                    width = barWidth,
                    reveal = reveal,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            buckets.forEach { bucket ->
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    color = colors.textFaint,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun DrawScope.drawTrendBar(
    brush: Brush,
    fraction: Float,
    x: Float,
    width: Float,
    reveal: Float,
) {
    if (fraction <= 0f) return
    val height = size.height * fraction.coerceAtMost(1f) * reveal
    if (height <= 0f) return
    val radius = minOf(5.dp.toPx(), width / 2f, height / 2f)
    drawRoundRect(
        brush = brush,
        topLeft = Offset(x, size.height - height),
        size = Size(width, height),
        cornerRadius = CornerRadius(radius, radius),
    )
}

@Composable
private fun DashboardSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                SkeletonBlock(
                    modifier = Modifier
                        .width(92.dp)
                        .height(11.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(Modifier.height(10.dp))
                SkeletonBlock(
                    modifier = Modifier
                        .width(128.dp)
                        .height(22.dp),
                    shape = RoundedCornerShape(7.dp),
                )
            }
            SkeletonBlock(modifier = Modifier.size(40.dp), shape = CircleShape)
        }

        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(188.dp),
            shape = RoundedCornerShape(28.dp),
        )

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(2) {
                SkeletonBlock(
                    modifier = Modifier
                        .weight(1f)
                        .height(100.dp),
                    shape = RoundedCornerShape(18.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(4) {
                SkeletonBlock(
                    modifier = Modifier
                        .weight(1f)
                        .height(66.dp),
                    shape = RoundedCornerShape(14.dp),
                )
            }
        }

        SkeletonSectionHeader(extraTop = 8.dp, widthFraction = 0.34f)
        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
            shape = RoundedCornerShape(22.dp),
        )
        SkeletonSectionHeader(widthFraction = 0.28f)
        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp),
            shape = RoundedCornerShape(22.dp),
        )
    }
}

@Composable
private fun SkeletonSectionHeader(
    extraTop: Dp = 0.dp,
    widthFraction: Float,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp + extraTop, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .height(24.dp),
            shape = RoundedCornerShape(7.dp),
        )
    }
}

@Composable
private fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
) {
    val colors = MaterialTheme.cashmanColors
    Box(
        modifier
            .clip(shape)
            .background(colors.surface1)
            .border(1.dp, colors.border, shape)
            .shimmerBand(),
    )
}

@Composable
private fun Modifier.shimmerBand(): Modifier {
    // Keyed to the theme, not the system setting: CashmanTheme can force either
    // scheme (settings override, previews, screenshot tests).
    val colors = MaterialTheme.cashmanColors
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val highlight = if (darkTheme) colors.shimmerDark else colors.shimmerLight
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerProgress",
    )
    return drawWithContent {
        drawContent()
        val bandWidth = size.width * 0.55f
        val startX = -bandWidth + (size.width + bandWidth) * progress
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, highlight, Color.Transparent),
                startX = startX,
                endX = startX + bandWidth,
            ),
        )
    }
}

private val TREND_CHART_HEIGHT = 96.dp

internal const val SKELETON_TAG = "dashboard-skeleton"
internal const val HERO_TAG = "dashboard-safe-to-spend"

@Composable
private fun SafeToSpendHero(
    result: SafeToSpend?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.cashmanColors
    val shape = RoundedCornerShape(28.dp)
    val total = result?.total ?: Money.zero(CurrencyCode.IRR)
    val fractionDigits = total.currency.fractionDigits
    val onTrack = total.amountMinor > 0
    val daysRemaining = result?.daysRemaining ?: 1
    val daily = result?.dailyAmount ?: total
    val incomeMinor = result?.breakdown?.income?.amountMinor ?: 0L
    val spentMinor = result?.breakdown?.spent?.amountMinor?.let { -it } ?: 0L
    val incomeShare = if (incomeMinor > 0) {
        ((spentMinor * 100.0) / incomeMinor).toInt().coerceIn(0, 100)
    } else {
        null
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(colors.heroStart, colors.heroMid, colors.heroEnd, colors.heroDeep),
                ),
            )
            .border(1.dp, colors.heroBorder, shape)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colorStops = arrayOf(0f to colors.heroGlow, 0.46f to Color.Transparent),
                        center = Offset(size.width * 0.08f, 0f),
                        radius = size.width * 1.2f,
                    ),
                )
                drawCircle(
                    color = colors.heroRing,
                    radius = 95.dp.toPx(),
                    center = Offset(size.width - 49.dp.toPx(), 49.dp.toPx()),
                    style = Stroke(width = 26.dp.toPx()),
                )
            }
            .clickable(onClick = onClick)
            .padding(20.dp)
            .testTag(HERO_TAG),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Safe to spend",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.heroOnDim,
                )
                HeroPill(
                    text = if (onTrack) "On track" else "At limit",
                    icon = CashmanIcons.check,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatMinor(total.amountMinor, fractionDigits),
                    style = CashmanTextStyles.heroAmount,
                    color = colors.heroOn,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = total.currency.isoCode,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.sp,
                    color = colors.heroOnFaint,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "\u2248 ${formatMinor(daily.amountMinor, fractionDigits)} a day for the next " +
                    if (daysRemaining == 1) "day" else "$daysRemaining days",
                style = MaterialTheme.typography.bodySmall,
                color = colors.heroOnMuted,
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (incomeShare != null) {
                    HeroPill(text = "$incomeShare% of income", icon = CashmanIcons.trending)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (daysRemaining == 1) "1 day left" else "$daysRemaining days left",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.heroOnSubtle,
                )
            }
        }
    }
}

@Composable
private fun HeroPill(
    text: String,
    icon: ImageVector? = null,
) {
    val colors = MaterialTheme.cashmanColors
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(CircleShape)
            .background(colors.heroPill)
            .border(1.dp, colors.heroPillBorder, CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.heroOn,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = colors.heroOn)
    }
}

@Composable
private fun StatTile(
    label: String,
    amountMinor: Long,
    currencyCode: String,
    fractionDigits: Int,
    delta: String?,
    deltaUp: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.cashmanColors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface1)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 0.5.sp,
            color = colors.textFaint,
        )
        Spacer(Modifier.height(6.dp))
        AmountText(
            amountMinor = amountMinor,
            currencyCode = currencyCode,
            fractionDigits = fractionDigits,
            style = CashmanTextStyles.statValue,
        )
        if (delta != null) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (deltaUp) CashmanIcons.chevronUp else CashmanIcons.chevronDown,
                    contentDescription = null,
                    tint = if (deltaUp) colors.primaryHi else colors.secondaryHi,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = delta,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (deltaUp) colors.primaryHi else colors.secondaryHi,
                )
            }
        }
    }
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val colors = MaterialTheme.cashmanColors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface1)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = colors.primaryHi,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textDim,
        )
    }
}

@Composable
private fun BudgetLine(label: String, value: String) {
    val colors = MaterialTheme.cashmanColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textDim,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textDim,
        )
    }
}

@Composable
private fun RecentRow(
    row: RecentTransactionUi,
    onClick: () -> Unit,
    showDivider: Boolean = true,
) {
    val colors = MaterialTheme.cashmanColors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = categoryIcon(row.categoryIconKey),
                    contentDescription = null,
                    tint = colors.textDim,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = row.meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textFaint,
                )
            }
            MoneyLabel(
                amount = row.amountMinor,
                incoming = row.incoming,
                fractionDigits = row.fractionDigits,
            )
        }
        if (showDivider) {
            HorizontalDivider(color = colors.border, thickness = 1.dp)
        }
    }
}

@Composable
private fun EmptyRecent(onAddTransaction: () -> Unit) {
    val colors = MaterialTheme.cashmanColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = CashmanIcons.barChart,
                contentDescription = null,
                tint = colors.textDim,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(text = "No transactions yet", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Your first expense takes ten seconds. Everything else builds from there.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textDim,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        CashmanPrimaryButton(
            text = "Add expense",
            icon = CashmanIcons.add,
            onClick = onAddTransaction,
        )
    }
}

private fun categoryIcon(iconKey: String?): ImageVector = when (iconKey) {
    "wallet" -> CashmanIcons.wallet
    "food" -> CashmanIcons.cafe
    "groceries" -> CashmanIcons.cart
    "transport" -> CashmanIcons.car
    "home" -> CashmanIcons.home
    "utilities" -> CashmanIcons.receipt
    "shopping" -> CashmanIcons.shoppingBag
    "health" -> CashmanIcons.shield
    "fun" -> CashmanIcons.smile
    "subscriptions" -> CashmanIcons.musicNote
    "salary" -> CashmanIcons.arrowIn
    "freelance" -> CashmanIcons.trending
    else -> CashmanIcons.receipt
}

@Composable
private fun WeekChart() {
    val colors = MaterialTheme.cashmanColors
    val bars = listOf(38, 62, 88, 54, 46, 30, 22)
    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEachIndexed { index, value ->
            val isToday = index == 2
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(value / 100f)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(
                            if (isToday) {
                                Brush.verticalGradient(
                                    listOf(colors.expenseBarStart, colors.expenseBarEnd),
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(colors.incomeBarStart, colors.incomeBarEnd),
                                )
                            },
                        ),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = labels[index],
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = colors.textFaint,
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DashboardContentPreview() {
    CashmanTheme(darkTheme = false) {
        DashboardScreen(displayName = "Ava Bennett", state = sampleDashboardState())
    }
}

@Preview(name = "Content · dark", showBackground = true, showSystemUi = true)
@Composable
private fun DashboardContentDarkPreview() {
    CashmanTheme(darkTheme = true) {
        DashboardScreen(displayName = "Ava Bennett", state = sampleDashboardState())
    }
}

@Preview(name = "Empty · light", showBackground = true, showSystemUi = true)
@Composable
private fun DashboardEmptyPreview() {
    CashmanTheme(darkTheme = false) {
        DashboardScreen(
            displayName = "Ava Bennett",
            state = sampleDashboardState().copy(
                isEmpty = true,
                spent = Money.zero(CurrencyCode.IRR),
                saved = Money.zero(CurrencyCode.IRR),
                previousSpent = null,
                previousSaved = null,
            ),
        )
    }
}

@Preview(name = "Error · light", showBackground = true, showSystemUi = true)
@Composable
private fun DashboardErrorPreview() {
    CashmanTheme(darkTheme = false) {
        DashboardScreen(
            displayName = "Ava Bennett",
            state = DashboardUiState(isLoading = false, hasError = true),
        )
    }
}

@Preview(name = "Loading · light", showBackground = true, showSystemUi = true)
@Composable
private fun DashboardSkeletonLightPreview() {
    CashmanTheme(darkTheme = false) {
        DashboardScreen(displayName = "Ava Bennett", state = DashboardUiState(isLoading = true))
    }
}

@Preview(name = "Loading · dark", showBackground = true, showSystemUi = true)
@Composable
private fun DashboardSkeletonDarkPreview() {
    CashmanTheme(darkTheme = true) {
        DashboardScreen(displayName = "Ava Bennett", state = DashboardUiState(isLoading = true))
    }
}

private fun sampleDashboardState(): DashboardUiState {
    val month = YearMonth.of(2026, 11)
    val currency = CurrencyCode.IRR
    val income = Money(85_000_000, currency)
    val spent = Money(48_200_000, currency)
    val total = Money(36_800_000, currency)
    return DashboardUiState(
        isLoading = false,
        month = month,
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
            monthLabel = "November",
            totalMinor = 48_200_000,
            fractionDigits = 0,
            slices = buildDonutSlices(
                listOf(
                    CategorySpend("housing", "Housing", 0xFF3B82F6.toInt(), 21_000_000),
                    CategorySpend("food", "Food & Drinks", 0xFF10B981.toInt(), 12_400_000),
                    CategorySpend("transport", "Transport", 0xFFF59E0B.toInt(), 8_600_000),
                    CategorySpend("uncategorized", "Other", 0, 6_200_000),
                ),
            ),
        ),
        trend = TrendUiState(
            buckets = listOf(
                MonthBucket("Jun", 72_000_000, 41_000_000),
                MonthBucket("Jul", 74_000_000, 46_000_000),
                MonthBucket("Aug", 73_000_000, 52_000_000),
                MonthBucket("Sep", 78_000_000, 49_000_000),
                MonthBucket("Oct", 80_000_000, 51_500_000),
                MonthBucket("Nov", 85_000_000, 48_200_000),
            ),
        ),
    )
}
