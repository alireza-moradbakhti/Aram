package com.cashman.core.domain.goal

import com.cashman.core.model.GoalContribution
import com.cashman.core.model.GoalStatus
import com.cashman.core.model.SavingsGoal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalPaceCalculatorTest {

    private val today = LocalDate.of(2026, 12, 5)
    private val calculator = GoalPaceCalculator(clockOn("2026-12-05"))

    @Test
    fun `streak counts consecutive contribution weeks`() {
        val pace = calculator.calculate(
            progress = goal(target = 40_000_000, contributed = 14_600_000),
            contributions = listOf(
                contribution("2026-12-02"),
                contribution("2026-11-25"),
                contribution("2026-11-18"),
            ),
        )

        assertEquals(3, pace.streakWeeks)
    }

    @Test
    fun `a missed week resets the streak`() {
        val pace = calculator.calculate(
            progress = goal(target = 40_000_000, contributed = 2_000_000),
            contributions = listOf(
                contribution("2026-12-02"),
                contribution("2026-11-18"),
            ),
        )

        assertEquals(1, pace.streakWeeks)
    }

    @Test
    fun `an in-progress week without a contribution keeps the streak`() {
        val pace = calculator.calculate(
            progress = goal(target = 40_000_000, contributed = 2_000_000),
            contributions = listOf(
                contribution("2026-11-25"),
                contribution("2026-11-18"),
            ),
        )

        assertEquals(2, pace.streakWeeks)
    }

    @Test
    fun `stale contributions no longer count`() {
        val pace = calculator.calculate(
            progress = goal(target = 40_000_000, contributed = 1_000_000),
            contributions = listOf(contribution("2026-11-18")),
        )

        assertEquals(0, pace.streakWeeks)
    }

    @Test
    fun `no contributions yields an empty pace`() {
        val pace = calculator.calculate(
            progress = goal(target = 40_000_000, contributed = 0),
            contributions = emptyList(),
        )

        assertEquals(0, pace.streakWeeks)
        assertNull(pace.weeklyAverageMinor)
        assertNull(pace.projectedCompletionEpochDay)
        assertNull(pace.daysToCompletion)
        assertNull(pace.onTrackForDeadline)
        assertFalse(pace.isCompleted)
        assertFalse(pace.isPastDeadline)
    }

    @Test
    fun `projection divides the remaining amount by the average daily pace`() {
        val pace = calculator.calculate(
            progress = goal(target = 10_000_000, contributed = 7_000_000, deadline = "2026-12-10"),
            contributions = listOf(contribution("2026-11-28", amountMinor = 7_000_000)),
        )

        assertEquals(3_500_000L, pace.weeklyAverageMinor)
        assertEquals(3L, pace.daysToCompletion)
        assertEquals(LocalDate.of(2026, 12, 8).toEpochDay(), pace.projectedCompletionEpochDay)
        assertEquals(true, pace.onTrackForDeadline)
        assertFalse(pace.isPastDeadline)
    }

    @Test
    fun `reaching the target projects completion today`() {
        val pace = calculator.calculate(
            progress = goal(target = 40_000_000, contributed = 40_000_000),
            contributions = listOf(contribution("2026-11-28", amountMinor = 40_000_000)),
        )

        assertTrue(pace.isCompleted)
        assertEquals(0L, pace.daysToCompletion)
        assertEquals(today.toEpochDay(), pace.projectedCompletionEpochDay)
    }

    @Test
    fun `a token deposit cannot push the projection past the cap`() {
        val pace = calculator.calculate(
            progress = goal(target = 40_000_000, contributed = 1),
            contributions = listOf(contribution("2026-12-04", amountMinor = 1)),
        )

        assertEquals(GoalPaceCalculator.MAX_PROJECTION_DAYS, pace.daysToCompletion)
        assertEquals(
            today.plusDays(GoalPaceCalculator.MAX_PROJECTION_DAYS).toEpochDay(),
            pace.projectedCompletionEpochDay,
        )
    }

    @Test
    fun `a passed deadline is flagged while the goal is still open`() {
        val pace = calculator.calculate(
            progress = goal(target = 40_000_000, contributed = 7_000_000, deadline = "2026-12-01"),
            contributions = listOf(contribution("2026-11-28", amountMinor = 7_000_000)),
        )

        assertTrue(pace.isPastDeadline)
        assertEquals(false, pace.onTrackForDeadline)
        assertTrue(pace.projectedCompletionEpochDay!! >= today.toEpochDay())
    }

    @Test
    fun `projection is never in the past across scenarios`() {
        val scenarios = listOf(
            listOf(contribution("2026-12-02", amountMinor = 1)),
            listOf(contribution("2026-01-01", amountMinor = 1_000_000)),
            listOf(
                contribution("2026-11-30", amountMinor = 20_000_000),
                contribution("2026-12-01", amountMinor = 20_000_000),
            ),
        )

        scenarios.forEach { contributions ->
            val pace = calculator.calculate(
                progress = goal(
                    target = 40_000_000,
                    contributed = contributions.sumOf { it.amountMinor },
                ),
                contributions = contributions,
            )
            pace.projectedCompletionEpochDay?.let { projected ->
                assertTrue(projected >= today.toEpochDay())
            }
        }
    }

    @Test
    fun `the injected clock drives the result`() {
        val contributions = listOf(
            contribution("2026-11-28", amountMinor = 7_000_000),
        )
        val wording = goal(target = 10_000_000, contributed = 7_000_000)

        val early = calculator.calculate(wording, contributions)
        val later = GoalPaceCalculator(clockOn("2026-12-12")).calculate(wording, contributions)

        assertTrue(later.projectedCompletionEpochDay!! > early.projectedCompletionEpochDay!!)
    }

    private fun clockOn(day: String): Clock =
        Clock.fixed(Instant.parse("${day}T12:00:00Z"), ZoneOffset.UTC)

    private fun goal(
        target: Long,
        contributed: Long,
        deadline: String? = null,
    ) = GoalProgress(
        goal = SavingsGoal(
            id = "goal-1",
            name = "Laptop fund",
            targetMinor = target,
            currencyCode = "IRR",
            deadlineEpochDay = deadline?.let { LocalDate.parse(it).toEpochDay() },
            status = GoalStatus.ACTIVE,
            accountId = null,
            colorArgb = 0,
            iconKey = "laptop",
        ),
        contributedMinor = contributed,
    )

    private fun contribution(
        day: String,
        amountMinor: Long = 1_000_000,
    ) = GoalContribution(
        id = "contribution-$day-$amountMinor",
        goalId = "goal-1",
        amountMinor = amountMinor,
        contributedAt = Instant.parse("${day}T09:00:00Z").toEpochMilli(),
        note = null,
    )
}
