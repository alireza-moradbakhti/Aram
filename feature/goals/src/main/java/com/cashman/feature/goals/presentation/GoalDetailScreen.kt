package com.cashman.feature.goals.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashman.core.designsystem.CashmanTextStyles
import com.cashman.core.designsystem.cashmanColors
import com.cashman.core.designsystem.component.AmountText
import com.cashman.core.designsystem.component.CashmanChip
import com.cashman.core.designsystem.component.CashmanChipTone
import com.cashman.core.designsystem.component.CashmanIconButton
import com.cashman.core.designsystem.component.CashmanPrimaryButton
import com.cashman.core.designsystem.component.CashmanRing
import com.cashman.core.designsystem.component.GlassCard
import com.cashman.core.designsystem.component.ProgressBar
import com.cashman.core.designsystem.component.SectionHeader
import com.cashman.core.designsystem.icon.CashmanIcons
import com.cashman.core.designsystem.text.formatMinor

@Composable
fun GoalDetailRoute(
    onBack: () -> Unit = {},
    onAddMoney: (String) -> Unit = {},
    onEdit: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: GoalDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GoalDetailScreen(
        state = state,
        onBack = onBack,
        onAddMoney = onAddMoney,
        onEdit = onEdit,
        modifier = modifier,
    )
}

@Composable
fun GoalDetailScreen(
    state: GoalDetailUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onAddMoney: (String) -> Unit = {},
    onEdit: (String) -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CashmanIconButton(
                icon = CashmanIcons.chevronLeft,
                contentDescription = "Back to goals",
                onClick = onBack,
            )
            Text(
                text = state.name.ifBlank { "Goal" },
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            CashmanIconButton(
                icon = CashmanIcons.edit,
                contentDescription = "Edit goal",
                onClick = { onEdit(state.goalId) },
            )
        }

        when {
            state.loading -> DetailSkeleton()
            state.notFound -> Text(
                text = "This goal isn't available anymore.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.cashmanColors.textDim,
            )
            else -> DetailContent(
                state = state,
                onAddMoney = { onAddMoney(state.goalId) },
            )
        }
    }
}

@Composable
private fun DetailContent(
    state: GoalDetailUiState,
    onAddMoney: () -> Unit,
) {
    val colors = MaterialTheme.cashmanColors
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                if (state.isCompleted) {
                    CashmanChip(text = "Completed", tone = CashmanChipTone.Positive)
                    Spacer(Modifier.height(8.dp))
                }
                StreakBadge(
                    weeks = state.streakWeeks,
                    completed = state.isCompleted,
                )
            }
            CashmanRing(
                progress = state.fraction,
                size = 56,
                stroke = 6f,
            )
        }
        AmountText(
            amountMinor = state.savedMinor,
            currencyCode = state.currencyCode,
            fractionDigits = state.fractionDigits,
            style = CashmanTextStyles.heroAmountCompact,
            showCurrency = true,
            modifier = Modifier.padding(top = 12.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "of ${formatMinor(state.targetMinor, state.fractionDigits)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textDim,
            )
            Text(
                text = if (state.remainingMinor > 0L) {
                    "${formatMinor(state.remainingMinor, state.fractionDigits)} to go"
                } else {
                    "Target reached"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.textDim,
            )
        }
        ProgressBar(
            progress = state.fraction,
            modifier = Modifier.padding(top = 10.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (state.weeklyAverageMinor > 0L) {
                    "≈ ${formatMinor(state.weeklyAverageMinor, state.fractionDigits)} / week"
                } else {
                    "No average yet"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
            Text(
                text = "${state.percent}% saved",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }
    }

    InsightCard(state)

    CashmanPrimaryButton(
        text = "Add money",
        icon = CashmanIcons.add,
        onClick = onAddMoney,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
    )

    SectionHeader(
        title = "Contributions",
        subtitle = if (state.hasHistory) {
            "${state.groups.sumOf { it.rows.size }} total"
        } else {
            null
        },
    )

    if (!state.hasHistory) {
        EmptyHistory()
    } else {
        state.groups.forEach { group ->
            Text(
                text = group.monthLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Column {
                    group.rows.forEachIndexed { index, row ->
                        ContributionRow(
                            row = row,
                            currencyCode = state.currencyCode,
                            fractionDigits = state.fractionDigits,
                        )
                        if (index != group.rows.lastIndex) {
                            HorizontalDivider(color = colors.border, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakBadge(weeks: Int, completed: Boolean) {
    val colors = MaterialTheme.cashmanColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.primaryHi),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = when {
                completed -> "Goal complete"
                weeks > 0 -> "$weeks-week streak"
                else -> "No streak yet"
            },
            style = MaterialTheme.typography.labelMedium,
            color = colors.textDim,
        )
    }
}

@Composable
private fun InsightCard(state: GoalDetailUiState) {
    val colors = MaterialTheme.cashmanColors
    val title: String
    val body: String
    when {
        state.isCompleted -> {
            title = "Goal reached"
            body = "This goal is fully funded. Keep contributing or archive it from the goals list."
        }
        state.isPastDeadline -> {
            title = "Past target date"
            body = "The deadline passed, but every contribution still counts."
        }
        state.projectedLabel != null -> {
            title = when (state.onTrackForDeadline) {
                true -> "On pace"
                false -> "Behind pace"
                null -> "Projected"
            }
            body = "At this pace you'll hit the target by ${state.projectedLabel}." +
                if (state.streakWeeks == 0) {
                    " Add a contribution this week to start a streak."
                } else {
                    ""
                }
        }
        else -> {
            title = "No pace yet"
            body = "Add your first contribution to see a projection."
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface1)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = CashmanIcons.trending,
                contentDescription = null,
                tint = colors.primaryHi,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textDim,
            )
        }
    }
}

@Composable
private fun ContributionRow(
    row: GoalContributionRowUi,
    currencyCode: String,
    fractionDigits: Int,
) {
    val colors = MaterialTheme.cashmanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = CashmanIcons.arrowIn,
                contentDescription = null,
                tint = colors.primaryHi,
                modifier = Modifier.size(17.dp),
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
                text = row.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }
        AmountText(
            amountMinor = row.amountMinor,
            currencyCode = currencyCode,
            fractionDigits = fractionDigits,
            signed = true,
            color = colors.primaryHi,
        )
    }
}

@Composable
private fun EmptyHistory() {
    val colors = MaterialTheme.cashmanColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "No contributions yet",
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Add money to start the streak.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textDim,
        )
    }
}

@Composable
private fun DetailSkeleton() {
    val colors = MaterialTheme.cashmanColors
    Column(Modifier.fillMaxWidth()) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .height(if (index == 0) 180.dp else 64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface1)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp)),
            )
        }
    }
}
