package com.aram.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aram.core.designsystem.state.SubmitState
import com.aram.core.domain.goal.ContributionDraft
import com.aram.core.domain.repository.GoalRepository
import com.aram.core.model.Outcome
import com.aram.core.money.AmountParseResult
import com.aram.core.money.AmountParser
import com.aram.core.money.CurrencyCode
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContributeUiState(
    val goalId: String,
    val loading: Boolean = true,
    val goalName: String = "",
    val currency: CurrencyCode = CurrencyCode.IRR,
    val remainingMinor: Long = 0L,
    val amountInput: String = "",
    val note: String = "",
    val amountError: String? = null,
    val submitState: SubmitState = SubmitState.Idle,
    val saved: Boolean = false,
    val notFound: Boolean = false,
) {
    val canAdd: Boolean
        get() = !loading && !notFound && goalName.isNotBlank() && amountInput.isNotBlank() &&
            submitState !is SubmitState.Submitting && !saved
}

@HiltViewModel
class ContributeViewModel @Inject constructor(
    private val repository: GoalRepository,
    private val clock: Clock,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val goalId: String = savedStateHandle.get<String>(GOAL_ID_ARG).orEmpty()

    private val _uiState = MutableStateFlow(ContributeUiState(goalId = goalId))
    val uiState: StateFlow<ContributeUiState> = _uiState.asStateFlow()

    init {
        if (goalId.isBlank()) {
            _uiState.update { it.copy(loading = false, notFound = true) }
        } else {
            viewModelScope.launch {
                repository.observeGoal(goalId).collect { progress ->
                    if (progress == null) {
                        _uiState.update { it.copy(loading = false, notFound = true) }
                    } else {
                        _uiState.update {
                            it.copy(
                                loading = false,
                                notFound = false,
                                goalName = progress.goal.name,
                                currency = currencyOf(progress.goal.currencyCode),
                                remainingMinor = progress.remainingMinor,
                            )
                        }
                    }
                }
            }
        }
    }

    fun onAmountChange(input: String) {
        _uiState.update {
            it.copy(
                amountInput = input.take(MAX_AMOUNT_LENGTH),
                amountError = null,
            )
        }
    }

    fun onNoteChange(note: String) {
        _uiState.update { it.copy(note = note.take(MAX_NOTE_LENGTH)) }
    }

    fun onAdd() {
        val state = _uiState.value
        if (state.saved || state.submitState is SubmitState.Submitting) return

        val money = when (val parsed = AmountParser.parse(state.amountInput, state.currency)) {
            is AmountParseResult.Valid -> parsed.money
            AmountParseResult.Empty, AmountParseResult.Zero -> {
                showAmountError("Enter an amount above zero.")
                return
            }
            AmountParseResult.Invalid -> {
                showAmountError("Enter a valid amount.")
                return
            }
            is AmountParseResult.TooManyFractionDigits -> {
                showAmountError("Use at most ${parsed.max} decimal places.")
                return
            }
        }

        _uiState.update { it.copy(submitState = SubmitState.Submitting, amountError = null) }
        viewModelScope.launch {
            val note = state.note.take(MAX_NOTE_LENGTH).trim().ifEmpty { null }
            val result = repository.addContribution(
                goalId = goalId,
                draft = ContributionDraft(
                    amountMinor = money.amountMinor,
                    currencyCode = state.currency.isoCode,
                    contributedAt = clock.millis(),
                    note = note,
                ),
            )
            _uiState.update { current ->
                when (result) {
                    is Outcome.Success -> current.copy(
                        submitState = SubmitState.Idle,
                        saved = true,
                    )
                    is Outcome.Failure -> current.copy(
                        submitState = SubmitState.Failed(result.error),
                    )
                }
            }
        }
    }

    private fun showAmountError(message: String) {
        _uiState.update { it.copy(amountError = message, submitState = SubmitState.Idle) }
    }

    private fun currencyOf(isoCode: String): CurrencyCode =
        runCatching { CurrencyCode.fromIsoCode(isoCode) }.getOrDefault(CurrencyCode.IRR)

    companion object {
        const val MAX_AMOUNT_LENGTH = 15
        const val MAX_NOTE_LENGTH = 80
    }
}
