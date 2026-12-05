package com.cashman.core.domain.goal

import com.cashman.core.model.GoalContribution
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import kotlin.math.ceil

/**
 * Habit and finish-date signals for one goal. [weeklyAverageMinor] and
 * [projectedCompletionEpochDay] are null until the goal has a contribution.
 */
data class GoalPace(
    val streakWeeks: Int,
    val weeklyAverageMinor: Long?,
    val projectedCompletionEpochDay: Long?,
    val daysToCompletion: Long?,
    val isCompleted: Boolean,
    val isPastDeadline: Boolean,
    val onTrackForDeadline: Boolean?,
)

/**
 * Pure calculation (no Android types) so the list and detail screens can show
 * streaks and projections from the same numbers the tests pin.
 */
class GoalPaceCalculator(private val clock: Clock) {

    fun calculate(progress: GoalProgress, contributions: List<GoalContribution>): GoalPace {
        val zone: ZoneId = clock.zone
        val today = LocalDate.now(clock)
        val dates = contributions.map { instantOf(it.contributedAt).atZone(zone).toLocalDate() }
        val weeks = dates.map(::weekKey).toSet()

        val streak = streakWeeks(weeks, today)
        val completed = progress.isReached
        val earliest = dates.minOrNull()

        val average: Long?
        val projectedEpochDay: Long?
        val daysToCompletion: Long?

        if (earliest == null || progress.contributedMinor <= 0L) {
            average = null
            projectedEpochDay = null
            daysToCompletion = null
        } else {
            average = weeklyAverage(progress.contributedMinor, earliest, today)
            if (completed) {
                projectedEpochDay = today.toEpochDay()
                daysToCompletion = 0L
            } else {
                val elapsedDays = ChronoUnit.DAYS.between(earliest, today).coerceAtLeast(1L)
                val perDay = progress.contributedMinor.toDouble() / elapsedDays.toDouble()
                val days = ceil(progress.remainingMinor / perDay)
                    .toLong()
                    .coerceIn(0L, MAX_PROJECTION_DAYS)
                projectedEpochDay = today.plusDays(days).toEpochDay()
                daysToCompletion = days
            }
        }

        val deadline = progress.goal.deadlineEpochDay?.let(LocalDate::ofEpochDay)
        val pastDeadline = deadline != null && !completed && today.isAfter(deadline)
        val onTrack = if (deadline == null || projectedEpochDay == null) {
            null
        } else {
            projectedEpochDay <= deadline.toEpochDay()
        }

        return GoalPace(
            streakWeeks = streak,
            weeklyAverageMinor = average,
            projectedCompletionEpochDay = projectedEpochDay,
            daysToCompletion = daysToCompletion,
            isCompleted = completed,
            isPastDeadline = pastDeadline,
            onTrackForDeadline = onTrack,
        )
    }

    /**
     * Walks back week by week while contributions exist. The current week is
     * still in progress, so it may be empty without breaking the streak.
     */
    private fun streakWeeks(weeks: Set<Int>, today: LocalDate): Int {
        var cursor = if (weekKey(today) in weeks) 0 else 1
        var streak = 0
        while (weekKey(today.minusWeeks(cursor.toLong())) in weeks) {
            streak++
            cursor++
            if (cursor > MAX_STREAK_WEEKS) break
        }
        return streak
    }

    private fun weeklyAverage(contributedMinor: Long, earliest: LocalDate, today: LocalDate): Long {
        val firstMonday = earliest.with(DayOfWeek.MONDAY)
        val currentMonday = today.with(DayOfWeek.MONDAY)
        val weeks = (ChronoUnit.WEEKS.between(firstMonday, currentMonday) + 1)
            .coerceAtLeast(1L)
        return contributedMinor / weeks
    }

    private fun weekKey(date: LocalDate): Int =
        date.get(IsoFields.WEEK_BASED_YEAR) * 100 + date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    private fun instantOf(epochMillis: Long): Instant = Instant.ofEpochMilli(epochMillis)

    companion object {
        /** ~100 years; keeps `LocalDate.plusDays` inside its range. */
        const val MAX_PROJECTION_DAYS = 36_500L
        const val MAX_STREAK_WEEKS = 5_200
    }
}
