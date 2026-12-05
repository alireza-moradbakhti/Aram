package com.cashman.feature.goals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cashman.core.domain.goal.GoalPace
import com.cashman.core.domain.goal.GoalPaceCalculator
import com.cashman.core.domain.goal.GoalProgress
import com.cashman.core.domain.repository.GoalRepository
import com.cashman.core.money.CurrencyCode
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class GoalsFilter { Active, Completed }

data class GoalCardUi(
    val id: String,
    val name: String,
    val savedMinor: Long,
    val targetMinor: Long,
    val fraction: Float,
    val percentSaved: Int,
    /** "31 Jan" when the goal has a deadline; null renders the alternative. */
    val deadlineLabel: String?,
    val streakWeeks: Int,
    val isCompleted: Boolean,
)

data class GoalsUiState(
    val loading: Boolean = true,
    val filter: GoalsFilter = GoalsFilter.Active,
    val currencyCode: String = "IRR",
    val fractionDigits: Int = 0,
    val activeGoals: List<GoalCardUi> = emptyList(),
    val completedGoals: List<GoalCardUi> = emptyList(),
    val totalSavedMinor: Long = 0L,
    val totalTargetMinor: Long = 0L,
    val totalFraction: Float = 0f,
    val totalPercent: Int = 0,
    val bestStreakWeeks: Int = 0,
    val onPaceCount: Int = 0,
    val behindCount: Int = 0,
) {
    val isEmpty: Boolean get() = !loading && activeGoals.isEmpty() && completedGoals.isEmpty()

    val visibleGoals: List<GoalCardUi>
        get() = if (filter == GoalsFilter.Active) activeGoals else completedGoals
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val repository: GoalRepository,
    clock: Clock,
) : ViewModel() {

    private val calculator = GoalPaceCalculator(clock)
    private val filter = MutableStateFlow(GoalsFilter.Active)

    private val _uiState = MutableStateFlow(GoalsUiState())
    val uiState: StateFlow<GoalsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeGoals()
                .flatMapLatest(::withPace)
                .combine(filter) { rows, selected -> buildState(rows, selected) }
                .collect { state -> _uiState.value = state }
        }
    }

    fun onSelectFilter(selected: GoalsFilter) {
        filter.value = selected
        _uiState.value = _uiState.value.copy(filter = selected)
    }

    private fun withPace(goals: List<GoalProgress>): Flow<List<GoalRow>> {
        if (goals.isEmpty()) return flowOf(emptyList())
        val flows = goals.map { progress ->
            repository.observeContributions(progress.goal.id)
                .map { contributions ->
                    GoalRow(progress, calculator.calculate(progress, contributions))
                }
        }
        return combine(flows) { it.toList() }
    }

    private fun buildState(rows: List<GoalRow>, selected: GoalsFilter): GoalsUiState {
        val currency = rows
            .groupingBy { it.progress.goal.currencyCode }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?: DEFAULT_CURRENCY
        val active = rows.filterNot { it.progress.isCompleted }
        val completed = rows.filter { it.progress.isCompleted }
        val totalSaved = active.sumOf { it.progress.contributedMinor }
        val totalTarget = active.sumOf { it.progress.targetMinor }
        return GoalsUiState(
            loading = false,
            filter = selected,
            currencyCode = currency,
            fractionDigits = fractionDigitsOf(currency),
            activeGoals = active.map(::toCard),
            completedGoals = completed.map(::toCard),
            totalSavedMinor = totalSaved,
            totalTargetMinor = totalTarget,
            totalFraction = fractionOf(totalSaved, totalTarget),
            totalPercent = percentOf(totalSaved, totalTarget),
            bestStreakWeeks = active.maxOfOrNull { it.pace.streakWeeks } ?: 0,
            onPaceCount = active.count { it.pace.onTrackForDeadline == true },
            behindCount = active.count {
                it.pace.isPastDeadline || it.pace.onTrackForDeadline == false
            },
        )
    }

    private fun toCard(row: GoalRow): GoalCardUi {
        val goal = row.progress.goal
        return GoalCardUi(
            id = goal.id,
            name = goal.name,
            savedMinor = row.progress.contributedMinor,
            targetMinor = goal.targetMinor,
            fraction = row.progress.fraction,
            percentSaved = percentOf(row.progress.contributedMinor, goal.targetMinor),
            deadlineLabel = goal.deadlineEpochDay?.let { DEADLINE_FORMAT.format(LocalDate.ofEpochDay(it)) },
            streakWeeks = row.pace.streakWeeks,
            isCompleted = row.progress.isCompleted,
        )
    }

    private fun percentOf(part: Long, whole: Long): Int =
        if (whole <= 0L) 0 else (part.toDouble() / whole.toDouble() * 100).roundToInt()

    private fun fractionOf(part: Long, whole: Long): Float =
        if (whole <= 0L) 0f else (part.toDouble() / whole.toDouble()).coerceIn(0.0, 1.0).toFloat()

    private fun fractionDigitsOf(isoCode: String): Int =
        runCatching { CurrencyCode.fromIsoCode(isoCode).fractionDigits }.getOrDefault(0)

    private data class GoalRow(val progress: GoalProgress, val pace: GoalPace)

    private companion object {
        const val DEFAULT_CURRENCY = "IRR"
        val DEADLINE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    }
}
