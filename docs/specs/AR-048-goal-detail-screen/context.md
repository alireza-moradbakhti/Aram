# Context — AR-048 · Goal detail screen

## Starting point

- Base branch: `feat/AR-027-goal-completion-celebration` at `4436352`.
- Chain: dev → AR-023/025 → AR-026 → AR-024 → AR-022 → AR-027 → this branch.
- Design source: `Designs/Aram/index.html` `#goalDetailPhone` (lines 2215-2371)
  and the `.goal-hero`, `.goal-insight`, `.list-row` styles.

## Relevant code

- `feature/goals/.../GoalRoutes.kt` — new `GOAL_DETAIL_ROUTE` /
  `goalDetailRoute`.
- `feature/goals/.../GoalDetailViewModel.kt` — new; combines
  `observeGoal` + `observeContributions`, formats months/days in the clock
  zone, delegates pace to `GoalPaceCalculator`.
- `feature/goals/.../GoalDetailScreen.kt` — new stateless screen.
- `feature/goals/.../GoalsScreen.kt` — card callback renamed `onOpenGoal`.
- `app/.../navigation/CashmanApp.kt` — detail composable, hidden chrome, card
  opens the detail instead of the sheet.
- `core/designsystem/.../component` — `CashmanRing`, `AmountText`, `ProgressBar`,
  `SectionHeader`, `GlassCard`, `CashmanChip`.

## Conventions

- Integer minor units; formatting through `AmountText`/`formatMinor`.
- Stateless screens, themed tokens only, no `!!`, no analytics.
- Robolectric Compose tests with `createComposeRule` (v2).

## Dependencies

- AR-024 (list), AR-025 (sheet/editor), AR-026 (pace calculator), AR-022
  (shared components), AR-027 (completion copy in the sheet).

## Decisions log

- Card tap now opens the detail (replacing the AR-024 shortcut to the sheet);
  the detail is the single place with the ledger and projection.
- Scheduled auto-contribution rows from the prototype are omitted until AR-030
  supplies real recurring data; the design's footer note goes with them.
- Empty history keeps one primary action (the hero's Add money) rather than a
  duplicate CTA.
- Groups render a month label per group instead of the prototype's single
  "October" tag, satisfying "grouped by month" for multi-month ledgers.

## Verification log

- `./gradlew :feature:goals:testDebugUnitTest` — 49 tests, 0 failures (4 new
  view-model, 5 new screen).
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=20261205` — see result.
- Device: unavailable (`adb devices` empty) — Galaxy A53 pass outstanding.
