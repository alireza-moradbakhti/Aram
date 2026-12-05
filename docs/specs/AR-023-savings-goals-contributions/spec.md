# AR-023 · Savings goals and contributions

- Issue: https://github.com/alireza-moradbakhti/Cash-man/issues/24
- Phase / Sprint: Phase 3 · Budgets & goals / Sprint 5
- Estimate: 3 pts · P0
- Branch: feat/AR-023-savings-goals-contributions
- Status: In review

## Problem

The app has goal tables (from the initial schema) but no repository: nothing
creates goals, records money added toward them, or derives progress. The
Goals tab is a static placeholder.

## Goals / Non-goals

- Goals: a `GoalRepository` covering create, edit, archive, observe progress;
  contributions that can be added, listed, and soft-deleted; progress as the
  sum of live contributions; status transitions ACTIVE → COMPLETED → ARCHIVED;
  currency guards; all writes scoped to the signed-in user.
- Non-goals: UI (AR-024/AR-025 own the screens), streak/projection math
  (AR-026), server sync for goals (the ledger sync does not carry goals yet),
  moving contributions between goals.

## Acceptance criteria

- [x] Progress never exceeds the target by more than the last contribution.
- [x] Archived goals are excluded from active lists.
- [x] All writes are scoped to the current user.

## Technical design

- `core:model` — extend `SavingsGoal` with `accountId`, `colorArgb`,
  `iconKey`; add `GoalContribution`.
- `core:domain` — `GoalDraft`, `ContributionDraft`, `GoalProgress`
  (contributed/remaining/fraction/isReached), and `GoalRepository`:
  - `observeGoals(includeArchived: Boolean = false)`
  - `observeGoal(id)`, `observeContributions(goalId)`
  - `create(draft)`, `update(id, draft)`, `archive(id)`
  - `addContribution(goalId, draft)`, `deleteContribution(id)`
- `core:database` — DAO queries for active/all goals, one goal, one
  contribution, per-goal totals, grouped totals for the list, status
  updates, archive, and soft delete. No schema change; the tables already
  exist in v3.
- `core:data` — `GoalRepositoryImpl` (session-scoped reads/writes, audit
  timestamps from the wall clock, `safeOutcome` error mapping) and
  `GoalMappers`.
- Progress is computed from `SUM(amountMinor)` of non-deleted
  contributions; `fraction` pins at 1 for bars, `remainingMinor` clamps at
  0, so the displayed progress can never exceed the target even when the
  final contribution overshoots.
- Status: archived is terminal; otherwise the stored status is COMPLETED
  when contributed ≥ target and ACTIVE below it, recomputed on every
  contribution add/delete and on edit. `addContribution` on an archived
  goal is rejected.

## Data and migrations

No schema or version change. Uses existing `savings_goals` and
`goal_contributions` tables (`deletedAt` tombstones already present).

## Test plan

- Unit (`core:data`): create/update/archive; progress sum with tombstones;
  80%→100% crossing flips status to COMPLETED; deleting the overshooting
  contribution reverts to ACTIVE; archived goals hidden from the active
  list but returned with `includeArchived = true`; contribution currency
  guard; unknown currency; validation of blank name / zero target;
  session scoping (other users' rows invisible, no session → Unauthorized,
  unknown goal → NotFound); archive blocks contributions.

## Risks and open questions

- Goals are local-only until the backend goals sync lands; the mock API has
  goal endpoints but `LedgerSync` does not pull them yet.
- Currency is fixed after creation (contributions must match the goal's
  currency); an edit that changes it is rejected rather than silently
  reinterpreting contributions.
