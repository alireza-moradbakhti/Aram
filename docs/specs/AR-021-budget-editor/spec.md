# AR-021 · Budget editor with 80% and 100% alert states

- Issue: https://github.com/alireza-moradbakhti/Aram/issues/22
- Phase / Sprint: Phase 3 · Budgets & goals / Sprint 5
- Estimate: 3 pts · P0
- Branch: feat/AR-021-budget-editor
- Status: In review

## Problem

The Budgets tab can list budgets but has no way to create, edit, or delete
one — both CTAs show a "coming soon" snackbar. Threshold states exist on the
list; the editor has to make limits editable without letting duplicates form.

## Goals / Non-goals

- Goals: a create/edit/delete bottom sheet with a category picker and money
  input; inline 80%/100% preview against the month's spending; validation for
  zero and duplicate category/month; immediate summary refresh.
- Non-goals: moving a budget between categories by editing, rollover math,
  budget alerts as push notifications, multi-currency conversion.

## Acceptance criteria

- [x] Saving an existing category/month updates instead of duplicating.
- [x] Alerts trigger only when crossing thresholds.
- [x] Deleting a budget removes it from the summary immediately.

## Technical design

- `BudgetRepository.upsert` already replaces the row for
  (user, category, month) and revives tombstones; `delete` soft-deletes. No
  domain/data change is needed.
- `BudgetEditorViewModel` (feature:budgets, Hilt) takes `month` and optional
  `budgetId` from the route, combines `LedgerDirectory.observeCategories()`
  with `BudgetRepository.observeProgress(month)` and owns the form state.
  - Create: expense categories as chips; picking a category that already has
    a budget pre-fills its limit and shows an "updates it" notice.
  - Edit: category is fixed; amount pre-filled from the existing budget.
  - Threshold preview: 80% / 100% banner computed from the month's spending
    for the selected category and the typed limit.
  - Validation: `AmountParser` (empty/zero/invalid/fraction digits) plus a
    missing-category message; failures surface as `SubmitState.Failed`.
- `BudgetEditorScreen` is a `ModalBottomSheet` styled like the transaction
  sheet (header, close, amount field, chips, primary button, delete link and
  confirm dialog) — the prototype has no editor sheet, so the transaction
  sheet is the in-app reference.
- Navigation: `budget-editor?month=YYYY-MM&budgetId=…` inside the main
  NavHost; the bottom bar hides like the transaction sheet. Budgets list
  callbacks now pass the visible month, so creating from a browsed month
  targets that month.

## Data and migrations

None — budgets already carry `categoryId`, `periodStartEpochDay`,
`limitMinor`, `currencyCode`.

## Test plan

- Unit: VM create/update/delete, zero/invalid amount, missing category,
  duplicate prefill notice, 80%/100% preview, failure state.
- UI: Robolectric — threshold banner, duplicate notice, delete link hidden
  on create, save/delete callbacks.
- Existing budgets list tests updated for the month-carrying callbacks.
- Manual: create, edit, delete, dark/light, device pending.

## Risks and open questions

- Editing does not move a budget between categories (the repo keys on
  category/month); the editor fixes the category when editing.
- Currency is IRR for new budgets, matching the tab's default display.
