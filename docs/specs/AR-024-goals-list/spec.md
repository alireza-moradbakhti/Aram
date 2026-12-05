# AR-024 · Goals list with progress arcs and streak badges

- Issue: https://github.com/alireza-moradbakhti/Cash-man/issues/25
- Phase / Sprint: Phase 3 Budgets & goals / Sprint 5
- Estimate: 5 pts · P0
- Branch: `feat/AR-024-goals-list` (stacked on `feat/AR-025-goal-editor-and-add-money-sheet` + AR-026 calculator)
- Status: In progress

## Problem

Saving has no home screen. AR-023 shipped the repository, AR-025 shipped the
create/edit/add-money sheets, and AR-026 shipped the streak/projection math, but
nothing lists goals or reaches those sheets. The dashboard's "Goal" action is a
no-op.

## Goals / Non-goals

- Goal: a Goals screen that lists active and completed goals with progress arcs,
  saved/target amounts, deadline (or a clear alternative), and weekly streaks.
- Goal: entry points — dashboard Goal tile → list; list card → add money;
  header plus / bottom CTA → new goal.
- Non-goal: goal detail screen (AR-048) and edit/archive entry points (they live
  there); completion celebration (AR-027); auto-save (not modelled yet).

## Acceptance criteria

- [x] Progress and amounts match repository data.
- [x] Goals without a deadline render a clear alternative.
- [x] Cards preview with sample and empty states.

## Technical design

- `GoalsViewModel` (feature:goals): injects `GoalRepository`, `Clock`, and a
  `GoalPaceCalculator`. Collects `observeGoals()` then combines each goal with
  `observeContributions(goalId)` so streaks and pace stay live.
- `GoalsUiState`: loading, filter (Active/Completed), currency + fraction digits,
  active/completed `GoalCardUi` lists, hero totals (active goals only), best
  streak, on-pace count, status chip.
- `GoalCardUi`: id, name, saved/target, fraction, percent, `deadlineLabel`
  ("31 Jan") or null, streakWeeks, isCompleted.
- `GoalsScreen`: app bar (back, "Goals", new-goal plus), hero glass card
  (saved total, target, bar, streak/pace lines), `CashmanSegmented` Active/Completed,
  section count, cards (ring + name + amounts + bar + "x% saved · due 31 Jan" /
  "No target date" + streak), New goal CTA, footnote.
- Completed cards use a check tile instead of the ring and "Done" instead of a
  streak; the Completed tab is empty-safe.
- Empty state (no goals at all): target icon, "No goals yet", create CTA.
- Accessibility: each card merges semantics into one sentence
  ("Laptop fund: 14,600,000 of 40,000,000 IRR, 37% saved, due 31 Jan, 4-week
  streak"); the ring carries `progressBarRangeInfo`.
- Navigation: new `goals` destination in `CashmanApp`; dashboard Goal tile and any
  future entry navigate to it; cards navigate to `contribute/{id}`, plus/CTA to
  `goal-editor`.

## Data and migrations

None. Reads existing Room tables through `GoalRepository`.

## Test plan

- Unit (`GoalsViewModelTest`): totals/percent/fraction from repository data,
  active vs completed split, deadline label and no-deadline null, streak from
  contributions via the real calculator, dominant currency, empty list, status
  chip (behind deadline → Needs a push), filter switching.
- Robolectric (`GoalsScreenTest`): card content and amounts, empty state CTA,
  completed tab content, "No target date" alternative, progress semantics.
- CI-equivalent build; device run if a device is online.

## Risks and open questions

- Edit/archive has no entry point until AR-048; documented as a follow-up.
- Streak depends on AR-026's calculator, cherry-picked into this branch because
  the sheets (AR-025) and calculator (AR-026) live on separate unmerged PRs.
