package com.cashman.feature.goals.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cashman.core.designsystem.cashmanColors
import com.cashman.core.designsystem.component.AmountTextField
import com.cashman.core.designsystem.component.CashmanIconButton
import com.cashman.core.designsystem.component.CashmanPrimaryButton
import com.cashman.core.designsystem.icon.CashmanIcons
import com.cashman.core.designsystem.state.SubmitState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorRoute(
    onClose: () -> Unit,
    onSaved: () -> Unit,
    onArchived: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GoalEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.cashmanColors

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }
    LaunchedEffect(state.archived) {
        if (state.archived) onArchived()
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
        GoalEditorScreen(
            state = state,
            onNameChange = viewModel::onNameChange,
            onTargetChange = viewModel::onTargetChange,
            onDeadlineChange = viewModel::onDeadlineChange,
            onIconChange = viewModel::onIconChange,
            onSave = viewModel::onSave,
            onArchive = viewModel::onArchive,
            onClose = onClose,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalEditorScreen(
    state: GoalEditorUiState,
    onNameChange: (String) -> Unit,
    onTargetChange: (String) -> Unit,
    onDeadlineChange: (Long?) -> Unit,
    onIconChange: (String) -> Unit,
    onSave: () -> Unit,
    onArchive: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.cashmanColors
    var datePickerOpen by rememberSaveable { mutableStateOf(false) }
    var archiveDialogOpen by rememberSaveable { mutableStateOf(false) }
    val type = GoalType.fromKey(state.iconKey)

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
                text = if (state.isEditing) "Edit goal" else "New goal",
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

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Goal name",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = colors.textDim,
            )
            BasicTextField(
                value = state.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.loading && !state.saved,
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
                            .border(
                                width = 1.dp,
                                color = if (state.nameError != null) colors.danger else colors.border,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .background(colors.surface1, RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (state.name.isEmpty()) {
                            Text(
                                text = "New phone",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textFaint,
                            )
                        }
                        inner()
                    }
                },
            )
            state.nameError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.danger,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        AmountTextField(
            value = state.targetInput,
            onValueChange = onTargetChange,
            currency = state.currency,
            label = "Target amount",
            placeholder = "0",
            error = state.targetError,
            enabled = !state.loading && !state.saved,
            large = true,
        )

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .background(colors.surface1, RoundedCornerShape(14.dp))
                .clickable(enabled = !state.loading && !state.saved) { datePickerOpen = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = CashmanIcons.calendar,
                contentDescription = null,
                tint = colors.textDim,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Target date",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            val deadline = state.deadlineEpochDay?.let(LocalDate::ofEpochDay)
            Text(
                text = deadline?.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                    ?: "None",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textDim,
            )
            if (deadline != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = CashmanIcons.close,
                    contentDescription = "Clear target date",
                    tint = colors.textFaint,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onDeadlineChange(null) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Type",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = colors.textDim,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GoalType.entries.forEach { option ->
                GoalTypeChip(
                    type = option,
                    selected = option == type,
                    enabled = !state.loading && !state.saved,
                    onClick = { onIconChange(option.iconKey) },
                )
            }
        }

        if (state.submitState is SubmitState.Failed) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Couldn't save this goal. Try again.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
        }

        Spacer(Modifier.height(18.dp))

        CashmanPrimaryButton(
            text = if (state.isEditing) "Save changes" else "Create goal",
            onClick = onSave,
            enabled = state.canSave,
            loading = state.submitState is SubmitState.Submitting,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.isEditing) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = state.submitState !is SubmitState.Submitting) {
                        archiveDialogOpen = true
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = CashmanIcons.trash,
                    contentDescription = null,
                    tint = colors.danger,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Archive goal",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.danger,
                )
            }
        }
    }

    if (datePickerOpen) {
        GoalDeadlinePicker(
            initial = state.deadlineEpochDay?.let(LocalDate::ofEpochDay) ?: LocalDate.now(),
            onDismiss = { datePickerOpen = false },
            onConfirm = { date ->
                datePickerOpen = false
                onDeadlineChange(date.toEpochDay())
            },
        )
    }

    if (archiveDialogOpen) {
        ArchiveGoalDialog(
            onDismiss = { archiveDialogOpen = false },
            onConfirm = {
                archiveDialogOpen = false
                onArchive()
            },
        )
    }
}

@Composable
private fun GoalTypeChip(
    type: GoalType,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.cashmanColors
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) colors.surface1 else colors.surface1.copy(alpha = 0.4f))
            .border(
                width = 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                } else {
                    colors.border
                },
                shape = CircleShape,
            )
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = type.icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else colors.textDim,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = type.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                colors.textDim
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDeadlinePicker(
    initial: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onConfirm(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(),
                        )
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun ArchiveGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = MaterialTheme.cashmanColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.borderStrong, RoundedCornerShape(26.dp))
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
        ) {
            Text(
                text = "Archive this goal?",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp),
            )
            Text(
                text = "It leaves your active goals. Contributions stay in your record.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 20.sp),
                color = colors.textDim,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.textDim)
                }
                TextButton(onClick = onConfirm) {
                    Text("Archive", color = colors.danger)
                }
            }
        }
    }
}
