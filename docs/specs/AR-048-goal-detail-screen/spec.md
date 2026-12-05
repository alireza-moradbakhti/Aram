# AR-048 · Goal detail screen

- Issue: https://github.com/alireza-moradbakhti/Cash-man/issues/57
- Phase / Sprint: Phase 3 · Budgets & goals / Sprint 5
- Estimate: — pts · P1
- Branch: feat/AR-048-goal-detail-screen (stacked on feat/AR-027-goal-completion-celebration)
- Status: In progress

## Problem

The goals list and the add-money sheet shipped, but tapping a goal opened the
sheet directly. The prototype's `#goalDetailPhone` screen — arc, amounts, pace
insight, and the contribution ledger — had no equivalent.

## Goals / non-goals

- Goal: a detail route with the prototype layout: back, edit, hero arc, saved /
  target / remaining, streak, pace insight, add-money, contributions grouped by
  month.
- Goal: reuse the AR-025 sheet and editor for actions; live data from Room.
- Non-goal: scheduled "auto-contribution" rows and the "3 of 4 weeks" line —
  recurring rules are AR-030 and are not persisted yet.

## Acceptance criteria

- [x] Tapping a goal opens the detail screen with the prototype's layout.
- [x] Progress arc, amounts, and projected completion match the goal data.
- [x] Add money updates the arc and history immediately.
- [x] Empty history and completed-goal states handled.
- [ ] Dark and light; device pass on the Galaxy A53. (device unavailable; light/dark
  exercised in Robolectric/preview only)

## Technical design

- `GoalDetailViewModel` observes `observeGoal(id)` and switches to
  `observeContributions(id)` for the resolved goal, merging both through
  `GoalPaceCalculator` (streak, weekly average, projected day, deadline state).
- Contributions are sorted newest first and grouped by `YearMonth` in the
  clock's zone; titles fall back to "Contribution"; dates use `EEE d MMM`.
- `GoalDetailScreen` is stateless: header (back / name / edit), `GlassCard`
  hero (`CashmanRing`, `AmountText`, `ProgressBar`, foot stats), insight card,
  `CashmanPrimaryButton` "Add money", `SectionHeader` "Contributions", per-month
  `GlassCard` rows with signed `AmountText`.
- Navigation: goal card now opens `goalDetailRoute(id)`; the detail opens
  `contributeRoute(id)` and `goalEditorRoute(id)`; all three hide the bottom
  bar. Returning from the sheet re-reads the same flows, so the arc and ledger
  update without manual refresh.
- States: loading skeleton, not-found copy, empty history, completed chip and
  "Goal reached" insight.

## Data and migrations

None; read-only over existing tables and domain models.

## Test plan

- `GoalDetailViewModelTest` (4): amounts/percent/weekly average, month grouping
  newest first, completed goal, empty history, missing goal.
- `GoalDetailScreenTest` (5): hero/history rendering, add/edit callbacks, empty
  history, completed insight, not found.
- Full `:app:assembleAlphaDebug test`.

## Risks and open questions

- Projection depends on contribution timestamps; with no contributions the
  insight says "No pace yet" rather than inventing a date.
- Device verification is outstanding because no device is attached in this run.
