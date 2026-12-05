package com.cashman.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cashman.core.designsystem.state.SubmitState
import com.cashman.core.domain.goal.GoalDraft
import com.cashman.core.domain.repository.GoalRepository
import com.cashman.core.model.AppError
import com.cashman.core.model.Outcome
import com.cashman.core.money.AmountParseResult
import com.cashman.core.money.AmountParser
import com.cashman.core.money.CurrencyCode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GoalEditorUiState(
    val goalId: String? = null,
    val loading: Boolean = false,
    val name: String = "",
    val targetInput: String = "",
    val currency: CurrencyCode = CurrencyCode.IRR,
    val deadlineEpochDay: Long? = null,
    val iconKey: String = GoalType.LAPTOP.iconKey,
    val nameError: String? = null,
    val targetError: String? = null,
    val submitState: SubmitState = SubmitState.Idle,
    val saved: Boolean = false,
    val archived: Boolean = false,
    val notFound: Boolean = false,
) {
    val isEditing: Boolean get() = goalId != null

    val canSave: Boolean
        get() = !loading && !notFound && name.isNotBlank() && targetInput.isNotBlank() &&
            submitState !is SubmitState.Submitting && !saved && !archived
}

@HiltViewModel
class GoalEditorViewModel @Inject constructor(
    private val repository: GoalRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val goalId: String? = savedStateHandle[GOAL_ID_ARG]
    private var prefilled = false

    private val _uiState = MutableStateFlow(
        GoalEditorUiState(goalId = goalId, loading = goalId != null),
    )
    val uiState: StateFlow<GoalEditorUiState> = _uiState.asStateFlow()

    init {
        if (goalId != null) {
            viewModelScope.launch {
                val progress = repository.observeGoal(goalId).first()
                if (progress == null) {
                    _uiState.update { it.copy(loading = false, notFound = true) }
                } else if (!prefilled) {
                    prefilled = true
                    val currency = currencyOf(progress.goal.currencyCode)
                    _uiState.update {
                        it.copy(
                            loading = false,
                            name = progress.goal.name,
                            targetInput = formatInput(progress.goal.targetMinor, currency),
                            currency = currency,
                            deadlineEpochDay = progress.goal.deadlineEpochDay,
                            iconKey = GoalType.fromKey(progress.goal.iconKey).iconKey,
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(name: String) {
        _uiState.update {
            it.copy(name = name.take(MAX_NAME_LENGTH), nameError = null)
        }
    }

    fun onTargetChange(input: String) {
        _uiState.update {
            it.copy(targetInput = input.take(MAX_AMOUNT_LENGTH), targetError = null)
        }
    }

    fun onDeadlineChange(epochDay: Long?) {
        _uiState.update { it.copy(deadlineEpochDay = epochDay) }
    }

    fun onIconChange(iconKey: String) {
        val type = GoalType.entries.firstOrNull { it.iconKey == iconKey } ?: return
        _uiState.update { it.copy(iconKey = type.iconKey) }
    }

    fun onSave() {
        val state = _uiState.value
        if (state.saved || state.archived || state.submitState is SubmitState.Submitting) return

        val name = state.name.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(nameError = "Give the goal a name.") }
            return
        }

        val money = when (val parsed = AmountParser.parse(state.targetInput, state.currency)) {
            is AmountParseResult.Valid -> parsed.money
            AmountParseResult.Empty, AmountParseResult.Zero -> {
                showTargetError("Enter a target above zero.")
                return
            }
            AmountParseResult.Invalid -> {
                showTargetError("Enter a valid amount.")
                return
            }
            is AmountParseResult.TooManyFractionDigits -> {
                showTargetError("Use at most ${parsed.max} decimal places.")
                return
            }
        }

        val draft = GoalDraft(
            name = name,
            targetMinor = money.amountMinor,
            currencyCode = state.currency.isoCode,
            deadlineEpochDay = state.deadlineEpochDay,
            iconKey = state.iconKey,
        )

        _uiState.update { it.copy(submitState = SubmitState.Submitting) }
        viewModelScope.launch {
            val result = if (goalId == null) {
                repository.create(draft)
            } else {
                repository.update(goalId, draft)
            }
            when (result) {
                is Outcome.Success -> _uiState.update {
                    it.copy(submitState = SubmitState.Idle, saved = true)
                }
                is Outcome.Failure -> applyFailure(result.error)
            }
        }
    }

    fun onArchive() {
        val id = goalId ?: return
        val state = _uiState.value
        if (state.archived || state.submitState is SubmitState.Submitting) return

        _uiState.update { it.copy(submitState = SubmitState.Submitting) }
        viewModelScope.launch {
            when (val result = repository.archive(id)) {
                is Outcome.Success -> _uiState.update {
                    it.copy(submitState = SubmitState.Idle, archived = true)
                }
                is Outcome.Failure -> _uiState.update {
                    it.copy(submitState = SubmitState.Failed(result.error))
                }
            }
        }
    }

    private fun applyFailure(error: AppError) {
        _uiState.update { state ->
            when (error) {
                is AppError.NotFound -> state.copy(
                    submitState = SubmitState.Idle,
                    notFound = true,
                )
                is AppError.Validation -> state.copy(
                    submitState = SubmitState.Failed(error),
                    nameError = error.fields["name"],
                    targetError = error.fields["target"],
                )
                else -> state.copy(submitState = SubmitState.Failed(error))
            }
        }
    }

    private fun showTargetError(message: String) {
        _uiState.update { it.copy(targetError = message, submitState = SubmitState.Idle) }
    }

    private fun currencyOf(isoCode: String): CurrencyCode =
        runCatching { CurrencyCode.fromIsoCode(isoCode) }.getOrDefault(CurrencyCode.IRR)

    private fun formatInput(amountMinor: Long, currency: CurrencyCode): String {
        val digits = amountMinor.toString()
        if (currency.fractionDigits == 0) return digits
        val padded = digits.padStart(currency.fractionDigits + 1, '0')
        val major = padded.dropLast(currency.fractionDigits)
        val minor = padded.takeLast(currency.fractionDigits).trimEnd('0')
        return if (minor.isEmpty()) major else "$major.$minor"
    }

    companion object {
        const val MAX_NAME_LENGTH = 40
        const val MAX_AMOUNT_LENGTH = 15
    }
}
