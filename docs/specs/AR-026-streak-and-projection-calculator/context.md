# Context — AR-026 · Streak and projected-completion calculator

## Starting point

- Base: `dev` @ 18509f6, stacked on `feat/AR-023-savings-goals-contributions`
  @ 86492c5 (PR #95) because `GoalProgress` / `GoalContribution` live there.
- Auto-retargets to `dev` when #95 merges.

## Relevant code

- `core/domain/.../goal/GoalProgress.kt` — remaining, fraction, isReached.
- `core/domain/.../safetospend/SafeToSpendCalculator.kt` — existing pattern:
  plain class with `Clock`, data-class result, JUnit tests with
  `Clock.fixed(..., ZoneOffset.UTC)`.
- `core/model/.../GoalContribution.kt` — id, goalId, amountMinor,
  contributedAt (epoch millis), note.

## Conventions

- Pure Kotlin, no Android imports, no coroutines required.
- `java.time` only (minSdk 26, Java 11 source level).
- Long minor units; ISO week identity via `IsoFields`.

## Decisions log

- Week key = `WEEK_BASED_YEAR * 100 + WEEK_OF_WEEK_BASED_YEAR`, so year
  boundaries cannot collide.
- The in-progress week does not break a streak when empty; the walk starts at
  that week if it has a contribution, otherwise at last week.
- Projection is linear in days from the first contribution to today
  (`elapsedDays` floored at 1), because weekly buckets would punish a goal
  created mid-week.
- Days to completion are capped at 36,500 so a token deposit cannot overflow
  `LocalDate`; the cap still yields a future date.
- Deadline fields: `isPastDeadline` only while not reached;
  `onTrackForDeadline` is null without a deadline or projection.

## Verification log

- `./gradlew :core:domain:testDebugUnitTest` — pass, including 11 new
  `GoalPaceCalculatorTest` cases.
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=20261205` — pass.
- Device: unavailable (`adb devices` empty); this task is pure logic and has no
  UI to drive.
