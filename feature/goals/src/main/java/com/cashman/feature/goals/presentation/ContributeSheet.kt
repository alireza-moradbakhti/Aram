package com.cashman.feature.goals.presentation

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashman.core.designsystem.CashmanTextStyles
import com.cashman.core.designsystem.cashmanColors
import com.cashman.core.designsystem.component.AmountText
import com.cashman.core.designsystem.component.AmountTextField
import com.cashman.core.designsystem.component.CashmanGhostButton
import com.cashman.core.designsystem.component.CashmanIconButton
import com.cashman.core.designsystem.component.CashmanPrimaryButton
import com.cashman.core.designsystem.icon.CashmanIcons
import com.cashman.core.designsystem.state.SubmitState
import com.cashman.core.designsystem.text.formatMinor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributeRoute(
    onClose: () -> Unit,
    onAdded: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ContributeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.cashmanColors

    LaunchedEffect(state.saved, state.justCompleted, state.closed) {
        if (state.closed || (state.saved && !state.justCompleted)) onAdded()
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.borderStrong),
            )
        },
        modifier = modifier,
    ) {
        ContributeScreen(
            state = state,
            onAmountChange = viewModel::onAmountChange,
            onNoteChange = viewModel::onNoteChange,
            onAdd = viewModel::onAdd,
            onClose = onClose,
            onKeepIt = viewModel::onKeepIt,
            onArchive = viewModel::onArchive,
        )
    }
}

@Composable
fun ContributeScreen(
    state: ContributeUiState,
    onAmountChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onAdd: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onKeepIt: () -> Unit = {},
    onArchive: () -> Unit = {},
) {
    val colors = MaterialTheme.cashmanColors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (state.goalName.isBlank()) "Add money" else "Add to ${state.goalName}",
                style = MaterialTheme.typography.titleMedium,
            )
            CashmanIconButton(
                icon = CashmanIcons.close,
                contentDescription = "Close",
                onClick = onClose,
            )
        }

        Spacer(Modifier.height(12.dp))

        if (state.notFound) {
            Text(
                text = "This goal isn't available anymore.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textDim,
            )
            return@Column
        }

        if (state.justCompleted) {
            GoalReached(
                state = state,
                onKeepIt = onKeepIt,
                onArchive = onArchive,
            )
            return@Column
        }

        AmountTextField(
            value = state.amountInput,
            onValueChange = onAmountChange,
            currency = state.currency,
            label = "Amount",
            placeholder = "0",
            error = state.amountError,
            enabled = !state.saved && !state.loading,
            large = true,
        )

        if (state.loading) return@Column

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (state.remainingMinor > 0L) {
                    "Needs ${formatMinor(state.remainingMinor, state.currency.fractionDigits)} " +
                        state.currency.isoCode
                } else {
                    "Target reached"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = colors.textDim,
            )
            Text(
                text = "Counts today",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.textFaint,
            )
        }

        Spacer(Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Note (optional)",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = colors.textDim,
            )
            BasicTextField(
                value = state.note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.saved,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .background(colors.surface1, RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (state.note.isEmpty()) {
                            Text(
                                text = "Skipped a taxi this week",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textFaint,
                            )
                        }
                        inner()
                    }
                },
            )
        }

        if (state.submitState is SubmitState.Failed) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Couldn't add this contribution. Try again.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
        }

        Spacer(Modifier.height(16.dp))

        CashmanPrimaryButton(
            text = "Add to goal",
            onClick = onAdd,
            enabled = state.canAdd,
            loading = state.submitState is SubmitState.Submitting,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GoalReached(
    state: ContributeUiState,
    onKeepIt: () -> Unit,
    onArchive: () -> Unit,
) {
    val colors = MaterialTheme.cashmanColors
    val reducedMotion = rememberReducedMotion()
    val reveal = remember { Animatable(if (reducedMotion) 1f else 0.6f) }
    val alpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            launch { reveal.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing)) }
        }
        alpha.animateTo(1f, tween(durationMillis = if (reducedMotion) 0 else 260))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .scale(reveal.value)
                .alpha(alpha.value)
                .clip(CircleShape)
                .background(colors.successSoft)
                .border(1.dp, colors.successBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = CashmanIcons.check,
                contentDescription = null,
                tint = colors.primaryHi,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(text = "Goal reached", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${state.goalName} is fully funded.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textDim,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        AmountText(
            amountMinor = state.totalSavedMinor,
            currencyCode = state.currency.isoCode,
            fractionDigits = state.currency.fractionDigits,
            style = CashmanTextStyles.heroAmountCompact,
            showCurrency = true,
        )
        Spacer(Modifier.height(20.dp))
        CashmanPrimaryButton(
            text = "Keep it",
            onClick = onKeepIt,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        CashmanGhostButton(
            text = "Archive goal",
            onClick = onArchive,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.archiveState is SubmitState.Failed) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Couldn't archive this goal. Try again.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
        }
    }
}

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}
