# Context — AR-025 · Add-money sheet and goal editor

## Starting point

- Base: `dev` @ 18509f6, stacked on `feat/AR-023-savings-goals-contributions`
  @ 86492c5 (PR #95) because `GoalRepository` is not on `dev` yet.
- The stacked base is retargeted to `dev` automatically once #95 merges.

## Relevant code

- `core/domain/.../repository/GoalRepository.kt` — observeGoals/observeGoal/
  create/update/archive/addContribution; `GoalDraft`, `ContributionDraft`,
  `GoalProgress` (remaining, fraction, isCompleted).
- `core/data/.../repository/GoalRepositoryImpl.kt` — trims names, rejects
  archived edits, locks currency, recomputes status after contributions.
- `feature/transactions/.../AddTransactionScreen.kt` — sheet scaffold (30dp
  top radius, drag handle, `imePadding` + scroll), date picker, delete dialog.
- `feature/budgets/.../BudgetsViewModel.kt` + tests — Hilt VM, `Clock` inject,
  `StandardTestDispatcher` + `Dispatchers.setMain` test pattern.
- `core/designsystem` — `AmountTextField` (large variant), `CashmanPrimaryButton`,
  `CashmanIconButton`, `CashmanChip`, `SubmitState`, `formatMinor`, `CashmanIcons`.
- `app/.../CashmanApp.kt` — `MainScaffold` hides bottom bar/FAB for sheet routes.

## Conventions

- Stateless screens take state + callbacks; routes own `hiltViewModel()` and
  `ModalBottomSheet`.
- Money stays `Long` minor units; parsing only through `AmountParser`.
- `SubmitState` for submit lifecycle; failures keep user input.
- No `!!`, no analytics, no amounts/notes in logs.

## Dependencies

- AR-023 (repository) via stacked branch.
- AR-024 will add the triggers; AR-026 replaces the remaining-amount line with
  pace math when streaks land.

## Decisions log

- Contribution timestamp: `Clock.millis()` injected into the VM, not the
  repository's wall clock, so tests can pin it.
- Create currency fixed to IRR: the design and current fixtures are IRR and
  the profile currency setting is not wired into goals yet.
- Goal "note" from the design is not stored: `SavingsGoalEntity` has no note
  column and adding one is out of scope here; the contribute note is stored.
- Archive instead of hard delete, matching the repository contract.
- Type chips use icon keys `laptop`, `phone`, `trip`, `shield`; the trip icon
  is a new `plane` vector in `CashmanIcons`.

## Verification log

- `./gradlew :feature:goals:testDebugUnitTest` — pass, 21 tests
  (7 ContributeViewModel, 8 GoalEditorViewModel, 6 Robolectric sheet tests).
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=20261205` — pass.
- Device: unavailable (`adb devices` empty at run time); no device-verified
  claim is made. Sheets are covered by Robolectric UI tests only.
- First failure fixed: `Target amount` renders uppercase in the large
  `AmountTextField`, so the UI test asserts `TARGET AMOUNT`.
- `NO_NOT_NULL_ASSERTIONS` check passes; no `!!` added.
