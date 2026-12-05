package com.aram.feature.goals.presentation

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aram.core.designsystem.aramColors
import com.aram.core.designsystem.component.AmountTextField
import com.aram.core.designsystem.component.AramIconButton
import com.aram.core.designsystem.component.AramPrimaryButton
import com.aram.core.designsystem.icon.AramIcons
import com.aram.core.designsystem.state.SubmitState
import com.aram.core.designsystem.text.formatMinor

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
    val colors = MaterialTheme.aramColors

    LaunchedEffect(state.saved) {
        if (state.saved) onAdded()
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
) {
    val colors = MaterialTheme.aramColors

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
            AramIconButton(
                icon = AramIcons.close,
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

        AramPrimaryButton(
            text = "Add to goal",
            onClick = onAdd,
            enabled = state.canAdd,
            loading = state.submitState is SubmitState.Submitting,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
