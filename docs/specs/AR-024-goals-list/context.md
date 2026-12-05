# Context — AR-024 · Goals list with progress arcs and streak badges

## Starting point

- Base: `feat/AR-025-goal-editor-and-add-money-sheet` (72539f5) with AR-026's
  calculator cherry-picked (8f4890c). Both unmerged PRs (#96, #97) target the
  AR-023 branch; GitHub retargets them to `dev` as each base merges.

## Relevant code

- `core/domain/.../repository/GoalRepository.kt` — `observeGoals(includeArchived)`
  (archived excluded by default), `observeGoal`, `observeContributions`.
- `core/domain/.../goal/GoalProgress.kt` — `fraction`, `isReached`, `isCompleted`.
- `core/domain/.../goal/GoalPaceCalculator.kt` — streaks, weekly average,
  projection, `onTrackForDeadline`.
- `core/model/.../SavingsGoal.kt`, `GoalContribution.kt`.
- `core/designsystem` — `GlassCard`, `CashmanRing`, `CashmanBar`, `CashmanSegmented`,
  `CashmanSectionHeader`, `CashmanAppBar`, `CashmanIconButton`, `CashmanPrimaryButton`,
  `CashmanChip`, `formatMinor`.
- `feature/budgets/.../BudgetsScreen.kt` — card/hero/skeleton patterns to mirror.
- `feature/goals/.../GoalRoutes.kt` — `goalEditorRoute()`, `contributeRoute(id)`.
- `app/.../CashmanApp.kt` — sheet routes already wired; add the `goals` destination.
- `feature/dashboard/.../DashboardScreen.kt` — `ActionTile` Goal tile is a no-op;
  add `onOpenGoals`.

## Conventions

- Money stays integer minor units; display via `formatMinor(amount, fractionDigits)`.
- Stateless screens; state and filter live in the ViewModel.
- No `!!`, no analytics, no logging of amounts/names.
- Custom components over Material defaults; both themes.

## Dependencies

- AR-025 sheets (routes), AR-026 calculator (streaks), AR-023 repository.

## Decisions log

- Card tap opens Add money (`contribute/{id}`), matching AR-025's note that card
  entry points land with AR-024. Edit/archive wait for AR-048 goal detail.
- Card footer shows percent + deadline (or "No target date"), streak on the
  right; deadline is an acceptance criterion and the design keeps streak there too.
- Filter is part of `GoalsUiState` (testable, screen stays stateless).
- Hero totals cover active goals only; completed cards live in their own tab.

## Verification log

- `:feature:goals:testDebugUnitTest` — pass: 34 tests (GoalsViewModelTest 8,
  GoalsScreenTest 5, plus the 21 existing sheet tests).
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=...` — BUILD SUCCESSFUL
  in 1m13s.
- Device: unavailable (`adb devices` empty) — not device-verified.
- First build failure: `onOpenGoals` unresolved in `DashboardContent`; fixed by
  threading the callback through the private composable.
