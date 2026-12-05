package com.cashman.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cashman.core.domain.goal.GoalPaceCalculator
import com.cashman.core.domain.goal.GoalProgress
import com.cashman.core.domain.repository.GoalRepository
import com.cashman.core.model.GoalContribution
import com.cashman.core.money.CurrencyCode
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class GoalContributionRowUi(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountMinor: Long,
)

data class GoalContributionGroupUi(
    val monthLabel: String,
    val rows: List<GoalContributionRowUi>,
)

data class GoalDetailUiState(
    val goalId: String,
    val loading: Boolean = true,
    val notFound: Boolean = false,
    val name: String = "",
    val currencyCode: String = "",
    val fractionDigits: Int = 0,
    val savedMinor: Long = 0L,
    val targetMinor: Long = 0L,
    val remainingMinor: Long = 0L,
    val fraction: Float = 0f,
    val percent: Int = 0,
    val streakWeeks: Int = 0,
    val weeklyAverageMinor: Long = 0L,
    val projectedLabel: String? = null,
    val isCompleted: Boolean = false,
    val isPastDeadline: Boolean = false,
    val onTrackForDeadline: Boolean? = null,
    val hasHistory: Boolean = false,
    val groups: List<GoalContributionGroupUi> = emptyList(),
)

@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    private val repository: GoalRepository,
    clock: Clock,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val goalId: String = savedStateHandle.get<String>(GOAL_ID_ARG).orEmpty()
    private val calculator = GoalPaceCalculator(clock)
    private val zone = clock.zone

    private val _uiState = MutableStateFlow(GoalDetailUiState(goalId = goalId))
    val uiState: StateFlow<GoalDetailUiState> = _uiState.asStateFlow()

    init {
        if (goalId.isBlank()) {
            _uiState.value = _uiState.value.copy(loading = false, notFound = true)
        } else {
            viewModelScope.launch {
                repository.observeGoal(goalId)
                    .flatMapLatest { progress ->
                        if (progress == null) {
                            flowOf(null)
                        } else {
                            repository.observeContributions(goalId)
                                .map { contributions -> build(progress, contributions) }
                        }
                    }
                    .collect { state ->
                        _uiState.value = state ?: GoalDetailUiState(
                            goalId = goalId,
                            loading = false,
                            notFound = true,
                        )
                    }
            }
        }
    }

    private fun build(
        progress: GoalProgress,
        contributions: List<GoalContribution>,
    ): GoalDetailUiState {
        val pace = calculator.calculate(progress, contributions)
        val currency = runCatching {
            CurrencyCode.fromIsoCode(progress.goal.currencyCode)
        }.getOrDefault(CurrencyCode.IRR)
        val groups = contributions
            .sortedByDescending { it.contributedAt }
            .groupBy { zoned(it.contributedAt).let(YearMonth::from) }
            .map { (month, rows) ->
                GoalContributionGroupUi(
                    monthLabel = MONTH_FORMAT.format(zoned(rows.first().contributedAt)),
                    rows = rows.map(::row),
                )
            }
        return GoalDetailUiState(
            goalId = goalId,
            loading = false,
            name = progress.goal.name,
            currencyCode = currency.isoCode,
            fractionDigits = currency.fractionDigits,
            savedMinor = progress.contributedMinor,
            targetMinor = progress.goal.targetMinor,
            remainingMinor = progress.remainingMinor,
            fraction = progress.fraction,
            percent = percentOf(progress),
            streakWeeks = pace.streakWeeks,
            weeklyAverageMinor = pace.weeklyAverageMinor ?: 0L,
            projectedLabel = pace.projectedCompletionEpochDay?.let {
                PROJECTION_FORMAT.format(java.time.LocalDate.ofEpochDay(it))
            },
            isCompleted = pace.isCompleted,
            isPastDeadline = pace.isPastDeadline,
            onTrackForDeadline = pace.onTrackForDeadline,
            hasHistory = groups.isNotEmpty(),
            groups = groups,
        )
    }

    private fun row(contribution: GoalContribution): GoalContributionRowUi =
        GoalContributionRowUi(
            id = contribution.id,
            title = contribution.note?.takeIf { it.isNotBlank() } ?: "Contribution",
            subtitle = DAY_FORMAT.format(zoned(contribution.contributedAt)),
            amountMinor = contribution.amountMinor,
        )

    private fun zoned(epochMillis: Long): ZonedDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone)

    private fun percentOf(progress: GoalProgress): Int =
        if (progress.targetMinor <= 0L) {
            0
        } else {
            ((progress.contributedMinor.toDouble() / progress.targetMinor) * 100).roundToInt()
        }

    companion object {
        private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)
        private val MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM", Locale.US)
        private val PROJECTION_FORMAT = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    }
}
