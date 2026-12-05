# Context — AR-027 · Goal completion celebration

## Starting point

- Base branch: `feat/AR-022-shared-progress-components` at `22382aa`
  (shared `ProgressBar`/`AmountText`/`SectionHeader`).
- Chain: dev → AR-023/025 → AR-026 → AR-024 → AR-022 → this branch.

## Relevant code

- `feature/goals/.../ContributeViewModel.kt` — observes `GoalProgress`, parses
  the amount, calls `GoalRepository.addContribution`.
- `feature/goals/.../ContributeSheet.kt` — `LaunchedEffect(state.saved)` closes
  the sheet; the form is a `Column` inside `ModalBottomSheet`.
- `core/data/.../GoalRepositoryImpl.kt:198-265` — `addContribution` →
  `refreshStatus` → `statusFor` marks `COMPLETED` when the sum clears target.
- `core/domain/.../GoalProgress.kt` — `isReached`, `remainingMinor`,
  `fraction`; `isCompleted` reads the persisted status.
- `feature/goals/.../GoalsViewModel.kt` — completed goals split via
  `progress.isCompleted`; archived goals are excluded by the repository.

## Conventions

- Stateless screens; state carries only display data.
- Money is integer minor units with `fractionDigits`; UI formats through
  `AmountText`/`formatMinor`.
- No `!!` in `src/main`; no analytics.
- Theme tokens only; no color literals.

## Dependencies

- Uses `GoalRepository.archive` (existing) and `SubmitState` from
  `:core:designsystem.state`.

## Decisions log

- Celebration lives inside the contribute sheet rather than a separate screen:
  it is the direct result of the tap, and both actions ("Keep it", "Archive
  goal") are sheet-scoped.
- "Once per completion" comes from the before/after comparison against the
  observed snapshot, not from a persisted flag: a completed goal never crosses
  again.
- Reduced motion reads the animator duration scale (the same system value the
  "Remove animations" accessibility toggle sets), so no extra setting is
  invented.

## Verification log

- `./gradlew :feature:goals:testDebugUnitTest` — 40 tests, 0 failures
  (6 new: crossing, no repeat, keep, archive, archive failure, celebration UI).
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=20261205` — BUILD
  SUCCESSFUL.
- Persistence: `GoalRepositoryImplTest` already asserts the row flips to
  `COMPLETED` after the crossing contribution and back to `ACTIVE` when a
  contribution is deleted.
- Device: unavailable (`adb devices` empty) — not device-verified.
