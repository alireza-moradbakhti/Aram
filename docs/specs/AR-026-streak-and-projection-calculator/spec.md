# AR-026 · Streak and projected-completion calculator

- Issue: https://github.com/alireza-moradbakhti/Cash-man/issues/27
- Phase / Sprint: Phase 3 · Budgets & goals / Sprint 5
- Estimate: 3 pts · P1
- Branch: feat/AR-026-streak-and-projection-calculator
- Status: In review

## Problem

The goals list and detail screens need a habit signal (weekly streak) and a
realistic finish date. Both must be pure calculations so they can be unit
tested without Android or a database.

## Goals / Non-goals

- `GoalPaceCalculator` in `:core:domain` (no Android imports) with an injected
  `Clock`.
- Weekly streak from consecutive ISO weeks that contain at least one
  contribution.
- Projection from the average daily contribution pace and the remaining
  amount, clamped so it never lands in the past.
- Non-goals: rendering (AR-024), celebration (AR-027), copywriting.

## Acceptance criteria

- [x] Streak breaks on a missed week and recovers on the next contribution.
- [x] Projection is never in the past.
- [x] No Android dependency.

## Technical design

```kotlin
data class GoalPace(
    val streakWeeks: Int,
    val weeklyAverageMinor: Long?,
    val projectedCompletionEpochDay: Long?,
    val daysToCompletion: Long?,
    val isCompleted: Boolean,
    val isPastDeadline: Boolean,
    val onTrackForDeadline: Boolean?,
)

class GoalPaceCalculator(private val clock: Clock) {
    fun calculate(progress: GoalProgress, contributions: List<GoalContribution>): GoalPace
}
```

- Week keys use `IsoFields.WEEK_BASED_YEAR` + `WEEK_OF_WEEK_BASED_YEAR` on the
  contribution's local date in `clock.zone`.
- The current week counts while it is in progress; a streak only breaks once a
  whole week has elapsed without a contribution. So the walk starts at this
  week when it has a contribution, otherwise at last week.
- Projection: `elapsedDays = max(1, daysBetween(firstContribution, today))`,
  `avgPerDay = contributed / elapsedDays`,
  `daysToCompletion = ceil(remaining / avgPerDay)`, capped at 36,500 days so a
  token deposit cannot overflow `LocalDate`. Projected date is
  `today + daysToCompletion`, therefore never in the past.
- Reached target: projection is today, `daysToCompletion = 0`.
- No contributions: streak 0, averages and projection null.
- `weeklyAverageMinor = contributed / weeksElapsed` (inclusive ISO week span).
- `isPastDeadline` compares today with a non-null deadline while not reached;
  `onTrackForDeadline` compares the projection with the deadline.

## Data and migrations

None. Reads existing `GoalProgress` + `GoalContribution` models.

## Test plan

Unit tests in `:core:domain`:
- consecutive weeks streak; gap resets; trailing current week tolerated;
  stale streak → 0; no contributions.
- projection math (days, date, weekly average), completed goal, huge
  projection clamp, passed deadline, on-track deadline, clock injection
  changes results, projected date never before today across scenarios.

## Risks and open questions

- Weekly average is a plain integer division (floors); UI formats it as
  "≈ X / week".
- Callers must pass live (non-deleted) contributions for the goal.
