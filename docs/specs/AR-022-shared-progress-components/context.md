# Context — AR-022 · Add shared progress and amount components

## Starting point

- Base branch: `feat/AR-024-goals-list` at `0c06d02`
  (`feat(goals): add goals list with progress rings and streaks`).
- Stacked there because the goals screen (the third consumer) only exists on
  that branch; AR-022 removes `CashmanBar`/`CashmanSectionHeader`, which AR-024's code
  would still reference. PR targets the AR-024 branch and retargets to `dev`
  once the stack merges.

## Relevant code

- `core/designsystem/.../Theme.kt` — `CashmanColors` token data class; both
  `darkCashmanColors` and `lightCashmanColors` gained the new token groups.
- `core/designsystem/.../component/Controls.kt` — `CashmanChip` (now uses border
  tokens), new `ProgressTone` + `ProgressBar`, `SectionHeader`;
  `CashmanBar`/`CashmanBarTone`/`CashmanSectionHeader` removed.
- `core/designsystem/.../component/AmountText.kt` — new.
- `core/designsystem/.../text/MoneyFormat.kt` — `fractionDigitsOf(isoCode)`.
- `feature/budgets/.../BudgetsScreen.kt` — hero amount, category bars, category
  icon borders, "Categories" header.
- `feature/dashboard/.../DashboardScreen.kt` — `StatTile` (new signature),
  two section headers, hero, hero pill, trend/week charts, shimmer highlight.
- `feature/goals/.../GoalsScreen.kt` — hero amount, hero and card rails,
  Active/Completed header.

## Conventions

- Money is always integer minor units; formatting goes through
  `formatMinor`/`formatSignedMinor` with explicit fraction digits.
- Screens stay stateless; components read `MaterialTheme.cashmanColors`.
- No hard-coded colors in feature screens; theme-invariant values live in
  `CashmanColors` in both schemes.
- No analytics, no `!!` in `src/main`.

## Dependencies

- Depends on AR-024 (goals screen) and AR-026 (`GoalPaceCalculator`, already on
  the base) for the goals consumer.
- No new libraries.

## Decisions log

- Kept `MoneyLabel` for signed transaction rows; `AmountText(signed = true)` is
  available for new call sites but no refactor of transactions was in scope.
- `ProgressBar` exposes `progressBarRangeInfo` unconditionally so screen-reader
  users always get the value; callers that merge semantics (goal cards) still
  announce the composed sentence.
- Hero-on-green and chart stops were tokenized instead of left as literals to
  satisfy "no hard-coded colors outside the theme".
- Left `CashmanRing` and the dashboard skeletons untouched.

## Verification log

- `./gradlew :core:designsystem:testDebugUnitTest` — BUILD SUCCESSFUL,
  `SharedComponentsTest` 4 tests, 0 failures.
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=20261205` — BUILD
  SUCCESSFUL; feature tests executed (`GoalsViewModelTest`, `GoalsScreenTest`,
  `GoalSheetsTest`, `GoalEditorViewModelTest`, `ContributeViewModelTest`), APK
  `cashman-alpha-debug-1-20261205.apk` produced.
- Fixed during the task: dashboard `onOpenGoals` plumbing and the goals hero
  `saved` string after the amount switch (both compile-only regressions).
- Device: unavailable (`adb devices` empty) — not device-verified.
