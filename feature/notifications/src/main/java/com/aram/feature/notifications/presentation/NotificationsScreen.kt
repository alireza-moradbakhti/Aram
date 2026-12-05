package com.aram.feature.notifications.presentation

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aram.core.designsystem.AramTheme
import com.aram.core.designsystem.aramColors
import com.aram.core.designsystem.component.AramIconButton
import com.aram.core.designsystem.component.GlassCard
import com.aram.core.designsystem.icon.AramIcons
import com.aram.core.model.NotificationKind
import com.aram.core.model.NotificationTarget
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun NotificationsRoute(
    onBack: () -> Unit,
    onOpenTarget: (NotificationTarget) -> Unit,
    onManageQuietHours: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotificationsScreen(
        state = state,
        onBack = onBack,
        onFilterChange = viewModel::setFilter,
        onMarkAllRead = viewModel::markAllRead,
        onOpen = { row ->
            viewModel.markRead(row)
            onOpenTarget(row.target)
        },
        onManageQuietHours = onManageQuietHours,
        modifier = modifier,
    )
}

@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onBack: () -> Unit = {},
    onFilterChange: (NotificationFilter) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onOpen: (NotificationRowUi) -> Unit = {},
    onManageQuietHours: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.aramColors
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
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AramIconButton(
                icon = AramIcons.chevronLeft,
                contentDescription = "Back",
                onClick = onBack,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Notifications",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            if (state.unreadCount > 0) {
                Text(
                    text = "Mark all read",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primaryHi,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onMarkAllRead)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill(
                    label = "All",
                    selected = state.filter == NotificationFilter.ALL,
                    onClick = { onFilterChange(NotificationFilter.ALL) },
                )
                FilterPill(
                    label = "Unread",
                    selected = state.filter == NotificationFilter.UNREAD,
                    onClick = { onFilterChange(NotificationFilter.UNREAD) },
                )
            }
            Text(
                text = when (state.unreadCount) {
                    0 -> "All read"
                    1 -> "1 unread"
                    else -> "${state.unreadCount} unread"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
            )
        }

        Spacer(Modifier.height(8.dp))

        if (!state.isLoading && state.isEmpty) {
            EmptyNotifications(filter = state.filter)
        }

        state.groups.forEach { group ->
            Text(
                text = group.label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textFaint,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            )
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            ) {
                group.rows.forEachIndexed { index, row ->
                    NotificationRow(
                        row = row,
                        onClick = { onOpen(row) },
                        showDivider = index != group.rows.lastIndex,
                    )
                }
            }
        }

        QuietHoursBanner(
            onManage = onManageQuietHours,
            modifier = Modifier.padding(top = 24.dp),
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.aramColors
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) colors.primaryHi else colors.textDim,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.successSoft else colors.surface1)
            .border(
                width = 1.dp,
                color = if (selected) Color(0x470E9F6E) else colors.border,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun NotificationRow(
    row: NotificationRowUi,
    onClick: () -> Unit,
    showDivider: Boolean,
) {
    val colors = MaterialTheme.aramColors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(row.kind.tileBackground())
                    .border(1.dp, colors.border, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = row.kind.icon(),
                    contentDescription = null,
                    tint = row.kind.iconTint(),
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!row.read) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.primaryHi),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = row.title,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = row.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textDim,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = row.timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textFaint,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = row.actionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryHi,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onClick)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(color = colors.border, thickness = 1.dp)
        }
    }
}

@Composable
private fun EmptyNotifications(filter: NotificationFilter) {
    val colors = MaterialTheme.aramColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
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
                imageVector = AramIcons.notifications,
                contentDescription = null,
                tint = colors.textDim,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "You're all caught up",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (filter == NotificationFilter.UNREAD) {
                "No unread notifications. Budget alerts and weekly recaps will land here."
            } else {
                "New budget alerts and weekly recaps will land here."
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.textDim,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun QuietHoursBanner(
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.aramColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface1)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.infoSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AramIcons.clock,
                contentDescription = null,
                tint = colors.tertiaryHi,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = "Quiet hours", style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Push pauses 22:00–07:00",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textDim,
            )
        }
        Text(
            text = "Manage",
            style = MaterialTheme.typography.labelMedium,
            color = colors.primaryHi,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onManage)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

private fun NotificationKind.icon(): ImageVector = when (this) {
    NotificationKind.BUDGET_ALERT -> AramIcons.alert
    NotificationKind.WEEKLY_RECAP -> AramIcons.barChart
    NotificationKind.SYNC_RESULT -> AramIcons.check
}

@Composable
private fun NotificationKind.iconTint(): Color {
    val colors = MaterialTheme.aramColors
    return when (this) {
        NotificationKind.BUDGET_ALERT -> colors.secondaryHi
        NotificationKind.WEEKLY_RECAP -> colors.tertiaryHi
        NotificationKind.SYNC_RESULT -> colors.primaryHi
    }
}

@Composable
private fun NotificationKind.tileBackground(): Color {
    val colors = MaterialTheme.aramColors
    return when (this) {
        NotificationKind.BUDGET_ALERT -> colors.warningSoft
        NotificationKind.WEEKLY_RECAP -> colors.infoSoft
        NotificationKind.SYNC_RESULT -> colors.successSoft
    }
}

@Preview(name = "Notifications · light", showBackground = true, showSystemUi = true)
@Composable
private fun NotificationsPreview() {
    AramTheme(darkTheme = false) {
        NotificationsScreen(
            state = NotificationsUiState(
                isLoading = false,
                unreadCount = 2,
                groups = listOf(
                    NotificationGroupUi(
                        label = "Today",
                        rows = listOf(
                            NotificationRowUi(
                                id = "1",
                                kind = NotificationKind.BUDGET_ALERT,
                                title = "Dining out is at 88%",
                                body = "2,400,000 IRR left with 9 days to go.",
                                timeLabel = "18 minutes ago",
                                actionLabel = "Review budget",
                                target = NotificationTarget.BUDGETS,
                                read = false,
                            ),
                            NotificationRowUi(
                                id = "2",
                                kind = NotificationKind.WEEKLY_RECAP,
                                title = "Your weekly recap is ready",
                                body = "You spent 6.4% less than last week.",
                                timeLabel = "2 hours ago",
                                actionLabel = "See breakdown",
                                target = NotificationTarget.ACTIVITY,
                                read = false,
                            ),
                        ),
                    ),
                ),
            ),
        )
    }
}
