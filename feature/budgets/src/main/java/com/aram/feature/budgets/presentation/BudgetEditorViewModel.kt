package com.aram.feature.budgets.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aram.core.designsystem.state.SubmitState
import com.aram.core.domain.budget.BudgetDraft
import com.aram.core.domain.budget.BudgetProgress
import com.aram.core.domain.repository.BudgetRepository
import com.aram.core.domain.repository.LedgerDirectory
import com.aram.core.model.Category
import com.aram.core.model.CategoryKind
import com.aram.core.model.Outcome
import com.aram.core.money.AmountParseResult
import com.aram.core.money.AmountParser
import com.aram.core.money.CurrencyCode
import com.aram.core.money.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val BUDGET_ID_ARG = "budgetId"
const val BUDGET_MONTH_ARG = "month"

enum class BudgetAmountError { Empty, Zero, Invalid, TooManyFractionDigits }

enum class BudgetThresholdState { NEAR_LIMIT, OVER }

data class BudgetCategoryOption(
    val id: String,
    val name: String,
    val iconKey: String,
    val existingLimitMinor: Long?,
)

data class BudgetThresholdUi(
    val state: BudgetThresholdState,
    val percent: Int,
    val spentMinor: Long,
    val limitMinor: Long,
)

data class BudgetEditorUiState(
    val isEditing: Boolean = false,
    val month: YearMonth,
    val currency: CurrencyCode = CurrencyCode.IRR,
    val categories: List<BudgetCategoryOption> = emptyList(),
    val optionsLoaded: Boolean = false,
    val selectedCategoryId: String? = null,
    val amountInput: String = "",
    val amountError: BudgetAmountError? = null,
    val categoryMissing: Boolean = false,
    val spentMinor: Long = 0L,
    val threshold: BudgetThresholdUi? = null,
    val editingLimitMinor: Long? = null,
    val submitState: SubmitState = SubmitState.Idle,
    val deleteFailed: Boolean = false,
    val saved: Boolean = false,
    val deleted: Boolean = false,
) {
    val selectedCategory: BudgetCategoryOption?
        get() = categories.firstOrNull { it.id == selectedCategoryId }

    /** The chosen category's budget for this month, when creating. */
    val existingLimitMinor: Long?
        get() = if (isEditing) null else selectedCategory?.existingLimitMinor

    val canSave: Boolean
        get() = optionsLoaded && selectedCategoryId != null &&
            submitState !is SubmitState.Submitting && !saved && !deleted
}

@HiltViewModel
class BudgetEditorViewModel @Inject constructor(
    private val repository: BudgetRepository,
    private val directory: LedgerDirectory,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val budgetId: String? = savedStateHandle.get<String>(BUDGET_ID_ARG)?.takeIf { it.isNotBlank() }

    private val month: YearMonth = savedStateHandle.get<String>(BUDGET_MONTH_ARG)
        ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        ?: YearMonth.now()

    private var allCategories: List<Category> = emptyList()
    private var categoriesLoaded = false
    private var progressByCategory: Map<String, BudgetProgress> = emptyMap()
    private var prefilled = false
    private var amountTouched = false

    private val _uiState = MutableStateFlow(
        BudgetEditorUiState(isEditing = budgetId != null, month = month),
    )
    val uiState: StateFlow<BudgetEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            directory.observeCategories().collect { categories ->
                allCategories = categories.filter {
                    it.kind == CategoryKind.EXPENSE && !it.archived
                }
                categoriesLoaded = true
                rebuild()
            }
        }
        viewModelScope.launch {
            repository.observeProgress(month).collect { progress ->
                progressByCategory = progress.associateBy { it.category.id }
                if (budgetId != null && !prefilled) prefillEdit()
                rebuild()
            }
        }
    }

    fun onCategorySelected(categoryId: String) {
        _uiState.update { state ->
            if (state.isEditing) return@update state
            val option = state.categories.firstOrNull { it.id == categoryId } ?: return@update state
            val spent = progressByCategory[categoryId]?.spentMinor ?: 0L
            amountTouched = false
            state.copy(
                selectedCategoryId = categoryId,
                amountInput = option.existingLimitMinor?.let { formatInput(it, state.currency) }.orEmpty(),
                amountError = null,
                categoryMissing = false,
                spentMinor = spent,
                threshold = thresholdFor(spent, option.existingLimitMinor),
                submitState = SubmitState.Idle,
            )
        }
    }

    fun onAmountChange(input: String) {
        _uiState.update { state ->
            val trimmed = input.take(MAX_AMOUNT_LENGTH)
            val limit = parsedLimitOf(trimmed, state.currency)
            amountTouched = true
            state.copy(
                amountInput = trimmed,
                amountError = null,
                threshold = thresholdFor(state.spentMinor, limit),
                submitState = SubmitState.Idle,
            )
        }
    }

    fun onSave() {
        val state = _uiState.value
        if (state.saved || state.deleted || state.submitState is SubmitState.Submitting) return
        val categoryId = state.selectedCategoryId
        if (categoryId == null) {
            _uiState.update { it.copy(categoryMissing = true) }
            return
        }
        val parsed = AmountParser.parse(state.amountInput, state.currency)
        val amountError = parsed.toInputError()
        if (parsed !is AmountParseResult.Valid || amountError != null) {
            _uiState.update { it.copy(amountError = amountError) }
            return
        }
        val draft = BudgetDraft(
            categoryId = categoryId,
            month = month,
            limitMinor = parsed.money.amountMinor,
            currencyCode = state.currency.isoCode,
        )
        _uiState.update {
            it.copy(submitState = SubmitState.Submitting, categoryMissing = false, deleteFailed = false)
        }
        viewModelScope.launch {
            when (val result = repository.upsert(draft)) {
                is Outcome.Success -> _uiState.update {
                    it.copy(submitState = SubmitState.Idle, saved = true)
                }

                is Outcome.Failure -> _uiState.update {
                    it.copy(submitState = SubmitState.Failed(result.error))
                }
            }
        }
    }

    fun onDelete() {
        val id = budgetId ?: return
        val state = _uiState.value
        if (state.deleted || state.submitState is SubmitState.Submitting) return
        _uiState.update { it.copy(submitState = SubmitState.Submitting, deleteFailed = false) }
        viewModelScope.launch {
            when (val result = repository.delete(id)) {
                is Outcome.Success -> _uiState.update {
                    it.copy(submitState = SubmitState.Idle, deleted = true)
                }

                is Outcome.Failure -> _uiState.update {
                    it.copy(submitState = SubmitState.Failed(result.error), deleteFailed = true)
                }
            }
        }
    }

    private fun prefillEdit() {
        val id = budgetId ?: return
        val progress = progressByCategory.values.firstOrNull { it.budget.id == id } ?: return
        prefilled = true
        _uiState.update { state ->
            val spent = progress.spentMinor
            state.copy(
                selectedCategoryId = progress.category.id,
                amountInput = formatInput(progress.budget.limitMinor, state.currency),
                editingLimitMinor = progress.budget.limitMinor,
                spentMinor = spent,
                threshold = thresholdFor(spent, progress.budget.limitMinor),
            )
        }
    }

    /**
     * Rebuilds the option list from the directory plus this month's spending
     * while preserving whatever the user already typed.
     */
    private fun rebuild() {
        _uiState.update { state ->
            val categories = allCategories.map { category ->
                BudgetCategoryOption(
                    id = category.id,
                    name = category.name,
                    iconKey = category.iconKey,
                    existingLimitMinor = progressByCategory[category.id]?.budget?.limitMinor,
                )
            }
            var selected = state.selectedCategoryId?.takeIf { id -> categories.any { it.id == id } }
            var amountInput = state.amountInput
            if (!state.isEditing && categories.isNotEmpty()) {
                val active = categories.firstOrNull { it.id == selected } ?: categories.first()
                selected = active.id
                if (!amountTouched) {
                    amountInput = active.existingLimitMinor
                        ?.let { formatInput(it, state.currency) }
                        .orEmpty()
                }
            }
            val spent = selected?.let { progressByCategory[it]?.spentMinor } ?: 0L
            state.copy(
                categories = categories,
                optionsLoaded = categoriesLoaded,
                selectedCategoryId = selected,
                amountInput = amountInput,
                spentMinor = spent,
                threshold = thresholdFor(
                    spent,
                    parsedLimitOf(amountInput, state.currency) ?: state.editingLimitMinor,
                ),
                editingLimitMinor = budgetId
                    ?.let { id -> progressByCategory.values.firstOrNull { it.budget.id == id } }
                    ?.budget?.limitMinor
                    ?: state.editingLimitMinor,
            )
        }
    }

    private fun thresholdFor(spentMinor: Long, limitMinor: Long?): BudgetThresholdUi? {
        if (limitMinor == null || limitMinor <= 0L) return null
        val percent = (spentMinor * 100 / limitMinor).toInt()
        val tone = when {
            percent >= 100 -> BudgetThresholdState.OVER
            percent >= 80 -> BudgetThresholdState.NEAR_LIMIT
            else -> return null
        }
        return BudgetThresholdUi(tone, percent, spentMinor, limitMinor)
    }

    private fun parsedLimitOf(input: String, currency: CurrencyCode): Long? =
        (AmountParser.parse(input, currency) as? AmountParseResult.Valid)?.money?.amountMinor

    private fun formatInput(minor: Long, currency: CurrencyCode): String =
        Money(minor, currency).majorUnits().setScale(currency.fractionDigits).toPlainString()

    private fun AmountParseResult.toInputError(): BudgetAmountError? = when (this) {
        is AmountParseResult.Valid -> null
        AmountParseResult.Empty -> BudgetAmountError.Empty
        AmountParseResult.Zero -> BudgetAmountError.Zero
        AmountParseResult.Invalid -> BudgetAmountError.Invalid
        is AmountParseResult.TooManyFractionDigits -> BudgetAmountError.TooManyFractionDigits
    }

    private companion object {
        const val MAX_AMOUNT_LENGTH = 15
    }
}
