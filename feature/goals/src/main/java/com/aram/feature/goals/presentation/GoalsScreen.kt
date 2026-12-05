package com.aram.feature.goals.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aram.core.designsystem.AramTextStyles
import com.aram.core.designsystem.aramColors
import com.aram.core.designsystem.component.AramBar
import com.aram.core.designsystem.component.AramChip
import com.aram.core.designsystem.component.AramChipTone
import com.aram.core.designsystem.component.AramIconButton
import com.aram.core.designsystem.component.AramPrimaryButton
import com.aram.core.designsystem.component.AramRing
import com.aram.core.designsystem.component.AramSegmented
import com.aram.core.designsystem.component.GlassCard
import com.aram.core.designsystem.icon.AramIcons
import com.aram.core.designsystem.text.formatMinor

internal const val GOALS_SKELETON_TAG = "goals-skeleton"
internal fun goalCardTag(id: String): String = "goal-card-$id"
internal fun goalProgressTag(id: String): String = "goal-progress-$id"

@Composable
fun GoalsRoute(
    onBack: () -> Unit = {},
    onCreateGoal: () -> Unit = {},
    onAddMoney: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GoalsScreen(
        state = state,
        onBack = onBack,
        onCreateGoal = onCreateGoal,
        onAddMoney = onAddMoney,
        onSelectFilter = viewModel::onSelectFilter,
        modifier = modifier,
    )
}

@Composable
fun GoalsScreen(
    state: GoalsUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onCreateGoal: () -> Unit = {},
    onAddMoney: (String) -> Unit = {},
    onSelectFilter: (GoalsFilter) -> Unit = {},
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
            AramIconButton(
                icon = AramIcons.chevronLeft,
                contentDescription = "Back to home",
                onClick = onBack,
            )
            Text(
                text = "Goals",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            AramIconButton(
                icon = AramIcons.add,
                contentDescription = "New goal",
                onClick = onCreateGoal,
            )
        }

        when {
            state.loading -> GoalsSkeleton()
            state.isEmpty -> EmptyGoals(onCreateGoal = onCreateGoal)
            else -> GoalsContent(
                state = state,
                onCreateGoal = onCreateGoal,
                onAddMoney = onAddMoney,
                onSelectFilter = onSelectFilter,
            )
        }
    }
}

@Composable
private fun GoalsContent(
    state: GoalsUiState,
    onCreateGoal: () -> Unit,
    onAddMoney: (String) -> Unit,
    onSelectFilter: (GoalsFilter) -> Unit,
) {
    SavingsHero(state = state)

    AramSegmented(
        options = listOf("Active", "Completed"),
        selectedIndex = state.filter.ordinal,
        onSelect = { index -> onSelectFilter(GoalsFilter.entries[index]) },
        modifier = Modifier.padding(top = 16.dp),
    )

    val visible = state.visibleGoals
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (state.filter == GoalsFilter.Active) "Active" else "Completed",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "${visible.size} ${if (visible.size == 1) "goal" else "goals"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.aramColors.textFaint,
        )
    }

    if (visible.isEmpty()) {
        FilterEmpty(filter = state.filter, onCreateGoal = onCreateGoal)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            visible.forEach { goal ->
                GoalCard(
                    goal = goal,
                    currencyCode = state.currencyCode,
                    fractionDigits = state.fractionDigits,
                    onClick = { onAddMoney(goal.id) },
                )
            }
        }
    }

    AramPrimaryButton(
        text = "New goal",
        icon = AramIcons.add,
        onClick = onCreateGoal,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
    )
    Text(
        text = "Every contribution keeps your streak alive.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.aramColors.textFaint,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun SavingsHero(state: GoalsUiState) {
    val colors = MaterialTheme.aramColors
    val saved = formatMinor(state.totalSavedMinor, state.fractionDigits)
    val target = formatMinor(state.totalTargetMinor, state.fractionDigits)
    val goalCount = state.activeGoals.size
    val spoken = "Saved toward goals: $saved of $target ${state.currencyCode}, " +
        "${state.totalPercent}% of targets, $goalCount active. " +
        "${state.onPaceCount} on pace."
    GlassCard(
        modifier = Modifier
            .padding(top = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
                progressBarRangeInfo = ProgressBarRangeInfo(state.totalFraction, 0f..1f)
            },
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SAVED TOWARD GOALS",
                fontSize = 11.sp,
                letterSpacing = 0.9.sp,
                color = colors.textFaint,
            )
            if (goalCount > 0) {
                if (state.behindCount > 0) {
                    AramChip(text = "Needs a push", tone = AramChipTone.Warning)
                } else {
                    AramChip(text = "On track", tone = AramChipTone.Positive)
                }
            }
        }
        Row(
            modifier = Modifier.padding(top = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(text = saved, style = AramTextStyles.heroAmountCompact)
            Text(
                text = state.currencyCode,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Across $goalCount ${if (goalCount == 1) "active goal" else "active goals"}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textDim,
            )
            Text(
                text = if (state.bestStreakWeeks > 0) {
                    "Best streak ${state.bestStreakWeeks} " +
                        if (state.bestStreakWeeks == 1) "week" else "weeks"
                } else {
                    "No streak yet"
                },
                style = MaterialTheme.typography.labelMedium,
                color = colors.textDim,
            )
        }
        AramBar(
            progress = state.totalFraction,
            height = 10,
            modifier = Modifier.padding(top = 10.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${state.totalPercent}% of $target",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
            Text(
                text = "${state.onPaceCount} ${if (state.onPaceCount == 1) "goal" else "goals"} on pace",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }
    }
}

@Composable
private fun GoalCard(
    goal: GoalCardUi,
    currencyCode: String,
    fractionDigits: Int,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.aramColors
    val saved = formatMinor(goal.savedMinor, fractionDigits)
    val target = formatMinor(goal.targetMinor, fractionDigits)
    val deadlineSpoken = goal.deadlineLabel?.let { "due $it" } ?: "no target date"
    val streakSpoken = when {
        goal.isCompleted -> "done"
        goal.streakWeeks > 0 -> "${goal.streakWeeks}-week streak"
        else -> "no streak yet"
    }
    val spoken = "${goal.name}: $saved of $target $currencyCode, " +
        "${goal.percentSaved}% saved, $deadlineSpoken, $streakSpoken."
    val footerLeft = when {
        goal.isCompleted -> "${goal.percentSaved}% saved"
        goal.deadlineLabel != null -> "${goal.percentSaved}% saved · due ${goal.deadlineLabel}"
        else -> "${goal.percentSaved}% saved · no target date"
    }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(goalCardTag(goal.id))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
                progressBarRangeInfo = ProgressBarRangeInfo(goal.fraction, 0f..1f)
            },
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (goal.isCompleted) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(colors.successSoft)
                        .border(1.dp, Color(0x420E9F6E), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AramIcons.check,
                        contentDescription = null,
                        tint = colors.primaryHi,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                AramRing(
                    progress = goal.fraction,
                    size = 46,
                    stroke = 5f,
                    modifier = Modifier.testTag(goalProgressTag(goal.id)),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = "$saved / $target",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textFaint,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                AramBar(
                    progress = goal.fraction,
                    height = 6,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = footerLeft,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textFaint,
                    )
                    GoalStreak(goal = goal)
                }
            }
        }
    }
}

@Composable
private fun GoalStreak(goal: GoalCardUi) {
    val colors = MaterialTheme.aramColors
    when {
        goal.isCompleted -> Text(
            text = "Done",
            style = MaterialTheme.typography.labelSmall,
            color = colors.primaryHi,
        )

        goal.streakWeeks > 0 -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(colors.primaryHi),
            )
            Text(
                text = "${goal.streakWeeks}-week streak",
                style = MaterialTheme.typography.labelSmall,
                color = colors.primaryHi,
                modifier = Modifier.padding(start = 5.dp),
            )
        }

        else -> Unit
    }
}

@Composable
private fun EmptyGoals(onCreateGoal: () -> Unit) {
    val colors = MaterialTheme.aramColors
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.surface2)
                    .border(1.dp, colors.border, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AramIcons.target,
                    contentDescription = null,
                    tint = colors.textDim,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = "No goals yet",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                text = "Name one thing you're saving for, and Aram holds a little back " +
                    "each Friday.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textDim,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(18.dp))
            AramPrimaryButton(
                text = "Create a goal",
                icon = AramIcons.add,
                onClick = onCreateGoal,
            )
        }
    }
}

@Composable
private fun FilterEmpty(filter: GoalsFilter, onCreateGoal: () -> Unit) {
    val colors = MaterialTheme.aramColors
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (filter == GoalsFilter.Active) {
                    "No active goals"
                } else {
                    "Nothing completed yet"
                },
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = if (filter == GoalsFilter.Active) {
                    "Everything you were saving for is done. Start something new."
                } else {
                    "Goals you fully reach land here, kept for the record."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textDim,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (filter == GoalsFilter.Active) {
                Spacer(Modifier.height(14.dp))
                AramPrimaryButton(
                    text = "New goal",
                    icon = AramIcons.add,
                    onClick = onCreateGoal,
                )
            }
        }
    }
}

@Composable
private fun GoalsSkeleton() {
    val colors = MaterialTheme.aramColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(GOALS_SKELETON_TAG),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassCard(
            modifier = Modifier.padding(top = 4.dp),
            contentPadding = PaddingValues(20.dp),
        ) {
            SkeletonBlock(widthFraction = 0.4f, height = 10.dp, color = colors.surface2)
            SkeletonBlock(
                widthFraction = 0.55f,
                height = 30.dp,
                color = colors.surface2,
                modifier = Modifier.padding(top = 14.dp),
            )
            SkeletonBlock(
                widthFraction = 1f,
                height = 10.dp,
                color = colors.surface2,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        repeat(3) {
            GlassCard(
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                SkeletonBlock(widthFraction = 0.5f, height = 12.dp, color = colors.surface2)
                SkeletonBlock(
                    widthFraction = 1f,
                    height = 6.dp,
                    color = colors.surface2,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun SkeletonBlock(
    widthFraction: Float,
    height: androidx.compose.ui.unit.Dp,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(CircleShape)
            .background(color),
    )
}
