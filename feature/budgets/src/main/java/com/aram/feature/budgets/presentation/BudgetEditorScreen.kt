package com.aram.feature.budgets.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aram.core.designsystem.AramTheme
import com.aram.core.designsystem.aramColors
import com.aram.core.designsystem.component.AmountTextField
import com.aram.core.designsystem.component.AramGhostButton
import com.aram.core.designsystem.component.AramIconButton
import com.aram.core.designsystem.component.AramPrimaryButton
import com.aram.core.designsystem.icon.AramIcons
import com.aram.core.designsystem.state.SubmitState
import com.aram.core.designsystem.text.formatMinor
import com.aram.core.money.CurrencyCode
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetEditorRoute(
    onClose: () -> Unit,
    onSaved: (isEditing: Boolean) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BudgetEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.aramColors

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved(state.isEditing)
    }
    LaunchedEffect(state.deleted) {
        if (state.deleted) onDeleted()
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
        BudgetEditorScreen(
            state = state,
            onCategorySelect = viewModel::onCategorySelected,
            onAmountChange = viewModel::onAmountChange,
            onSave = viewModel::onSave,
            onDelete = viewModel::onDelete,
            onClose = onClose,
        )
    }
}

@Composable
fun BudgetEditorScreen(
    state: BudgetEditorUiState,
    onCategorySelect: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.aramColors
    var deleteDialogOpen by rememberSaveable { mutableStateOf(false) }
    val digits = state.currency.fractionDigits
    val submitting = state.submitState is SubmitState.Submitting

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
                text = if (state.isEditing) "Edit budget" else "New budget",
                style = MaterialTheme.typography.titleMedium,
            )
            AramIconButton(
                icon = AramIcons.close,
                contentDescription = "Close",
                onClick = onClose,
            )
        }

        Text(
            text = "${monthTitle(state.month)} · ${resetLabel(state.month)}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textFaint,
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Category",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textFaint,
        )
        Spacer(Modifier.height(8.dp))

        if (state.isEditing) {
            val category = state.selectedCategory
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface1)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = budgetCategoryIcon(category?.iconKey.orEmpty()),
                    contentDescription = null,
                    tint = colors.primaryHi,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = category?.name ?: "Budget",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Fixed",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textFaint,
                )
            }
        } else if (!state.optionsLoaded) {
            Text(
                text = "Loading categories…",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textFaint,
            )
        } else if (state.categories.isEmpty()) {
            Text(
                text = "No expense categories yet.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textFaint,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.categories.forEach { category ->
                    BudgetCategoryChip(
                        label = category.name,
                        icon = budgetCategoryIcon(category.iconKey),
                        selected = category.id == state.selectedCategoryId,
                        onClick = { onCategorySelect(category.id) },
                    )
                }
            }
        }

        if (state.categoryMissing) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Choose a category to save.",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.danger,
            )
        }

        state.existingLimitMinor?.let { existing ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = "${state.selectedCategory?.name ?: "This category"} already has a budget " +
                    "this month (${formatMinor(existing, digits)} ${state.currency.isoCode}). " +
                    "Saving updates it.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textDim,
            )
        }

        Spacer(Modifier.height(16.dp))

        AmountTextField(
            value = state.amountInput,
            onValueChange = onAmountChange,
            currency = state.currency,
            label = "Monthly limit",
            error = state.amountError?.message(),
            hint = state.editingLimitMinor?.let {
                "Current limit ${formatMinor(it, digits)} ${state.currency.isoCode}"
            },
            enabled = !submitting,
            large = true,
        )

        state.threshold?.let {
            Spacer(Modifier.height(14.dp))
            ThresholdBanner(threshold = it)
        }

        if (state.submitState is SubmitState.Failed) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (state.deleteFailed) {
                    "Couldn't delete this budget. Try again."
                } else {
                    "Couldn't save this budget. Try again."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
        }

        Spacer(Modifier.height(18.dp))

        AramPrimaryButton(
            text = if (state.isEditing) "Save changes" else "Create budget",
            onClick = onSave,
            enabled = state.canSave,
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.isEditing) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !submitting) { deleteDialogOpen = true },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AramIcons.trash,
                    contentDescription = null,
                    tint = colors.danger,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Delete budget",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.danger,
                )
            }
        }
    }

    if (deleteDialogOpen) {
        DeleteBudgetDialog(
            onDismiss = { deleteDialogOpen = false },
            onConfirm = {
                deleteDialogOpen = false
                onDelete()
            },
        )
    }
}

@Composable
private fun ThresholdBanner(threshold: BudgetThresholdUi) {
    val colors = MaterialTheme.aramColors
    val over = threshold.state == BudgetThresholdState.OVER
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (over) colors.dangerSoft else colors.warningSoft)
            .border(
                1.dp,
                if (over) colors.danger.copy(alpha = 0.35f) else Color(0x47D97706),
                RoundedCornerShape(16.dp),
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AramIcons.alert,
            contentDescription = null,
            tint = if (over) colors.danger else colors.secondaryHi,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (over) {
                "This limit is already exceeded — ${threshold.percent}% of it is spent this month."
            } else {
                "You've already spent ${threshold.percent}% of this limit this month."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (over) colors.danger else colors.textDim,
        )
    }
}

@Composable
private fun BudgetCategoryChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.aramColors
    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(if (selected) colors.successSoft else colors.surface1)
            .border(1.dp, if (selected) Color(0x470E9F6E) else colors.border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.primaryHi else colors.textFaint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp),
            color = if (selected) colors.primaryHi else colors.textDim,
        )
    }
}

@Composable
private fun DeleteBudgetDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = MaterialTheme.aramColors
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
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
        ) {
            Text(
                text = "Delete this budget?",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp),
            )
            Text(
                text = "It disappears from this month's summary right away.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 20.sp),
                color = colors.textDim,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AramGhostButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.height(44.dp),
                )
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(colors.dangerSoft)
                        .border(1.dp, colors.danger.copy(alpha = 0.4f), CircleShape)
                        .clickable(onClick = onConfirm)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.danger,
                    )
                }
            }
        }
    }
}

private fun BudgetAmountError.message(): String = when (this) {
    BudgetAmountError.Empty -> "Enter a monthly limit."
    BudgetAmountError.Zero -> "The limit must be above zero."
    BudgetAmountError.Invalid -> "That doesn't look like an amount."
    BudgetAmountError.TooManyFractionDigits -> "Too many decimal places for this currency."
}

private fun resetLabel(month: YearMonth): String {
    val next = month.plusMonths(1).month.getDisplayName(TextStyle.SHORT, Locale.US)
    return "Resets 1 $next"
}

@Preview(name = "Budget editor · light", showBackground = true)
@Composable
private fun BudgetEditorPreview() {
    AramTheme(darkTheme = false) {
        BudgetEditorScreen(
            state = BudgetEditorUiState(
                month = YearMonth.of(2026, 11),
                optionsLoaded = true,
                categories = listOf(
                    BudgetCategoryOption("groceries", "Groceries", "groceries", 6_000_000),
                    BudgetCategoryOption("dining", "Dining out", "food", null),
                ),
                selectedCategoryId = "groceries",
                amountInput = "5000000",
                spentMinor = 4_120_000,
                threshold = BudgetThresholdUi(
                    state = BudgetThresholdState.NEAR_LIMIT,
                    percent = 82,
                    spentMinor = 4_120_000,
                    limitMinor = 5_000_000,
                ),
                currency = CurrencyCode.IRR,
            ),
            onCategorySelect = {},
            onAmountChange = {},
            onSave = {},
            onDelete = {},
            onClose = {},
        )
    }
}
