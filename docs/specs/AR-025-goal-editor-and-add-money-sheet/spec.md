# AR-025 · Add-money sheet and goal editor

- Issue: https://github.com/alireza-moradbakhti/Cash-man/issues/26
- Phase / Sprint: Phase 3 · Budgets & goals / Sprint 5
- Estimate: 3 pts · P0
- Branch: feat/AR-025-goal-editor-and-add-money-sheet
- Status: In review

## Problem

Goals can be created and funded at the repository level (AR-023), but there is
no UI to do either. Users need a two-tap contribution flow and a sheet to
create, edit, and archive goals.

## Goals / Non-goals

- Two bottom sheets in `:feature:goals`: contribute ("Add to goal") and goal
  editor (create / edit / archive).
- Validation that blocks empty, zero, and malformed amounts without clearing
  what the user typed.
- Contribution timestamps taken from the injected `Clock`, so ledgers and
  future streak math see the real moment of the deposit.
- Non-goal: the goals list screen and its entry points (AR-024); streaks and
  projections (AR-026); celebration (AR-027); auto-save rules.

## Acceptance criteria

- [x] Contribution timestamp drives streaks and projections.
- [x] Invalid or zero contributions are blocked.
- [x] Editing a goal does not reset contributions.

## Technical design

### Contribute sheet

- `ContributeViewModel` observes `GoalRepository.observeGoal(goalId)` for name,
  currency, and remaining amount; input stays intact while the flow re-emits.
- `onAdd()` parses with `AmountParser` against the goal currency. `Empty`,
  `Zero`, `Invalid`, and `TooManyFractionDigits` map to inline errors and no
  repository call. A valid amount builds
  `ContributionDraft(amountMinor, goal.currencyCode, clock.millis(), note)`.
- Note is optional, capped at 80 characters, and trimmed to null when blank.
- Failures keep amount and note; the button returns to idle with an error line.

### Goal editor sheet

- `GoalEditorViewModel` reads the optional `goalId` route argument. Create uses
  `GoalDraft` with currency IRR (matches the design and existing fixtures);
  edit prefills name, target, deadline, and type, keeps the goal's currency
  fixed, and never touches contributions.
- Name capped at 40 characters, target parsed with `AmountParser`; blank name
  and non-positive targets block submit.
- Deadline is optional via a Material3 `DatePickerDialog`; a clear action
  removes it. Type chips map to icon keys: laptop, phone, trip, shield.
- Archive replaces delete, with a confirmation dialog; archive is terminal in
  the repository already.

### Navigation

- `goal-editor?goalId={goalId}` and `contribute/{goalId}` are registered in
  `CashmanApp` as sheet routes: the bottom bar and FAB hide while they are open.
- Entry points (goal cards, "New goal", "Add money") arrive with AR-024; the
  routes and callbacks are ready for it.

## Data and migrations

None. AR-023 already added the tables at DB v3; this task only calls the
repository.

## Test plan

- Unit: `ContributeViewModelTest` — clock timestamp, invalid/zero blocked, note
  handling, goal currency enforced, failure keeps input, missing goal flag.
- Unit: `GoalEditorViewModelTest` — create draft fields, prefill on edit,
  validation errors, currency fixed on edit, archive, failure keeps input.
- UI (Robolectric): `GoalSheetsTest` — sheet headings, remaining line, chips,
  error text, disabled/enabled submit, archive confirmation.
- Manual/device: see the issue comment (device availability recorded there).

## Risks and open questions

- Without AR-024 nothing opens these routes yet; the sheets are covered by
  Robolectric UI tests until the list lands.
- The design's "Needs X this week" line depends on pace math from AR-026; the
  sheet shows the remaining amount instead of inventing a weekly target.
