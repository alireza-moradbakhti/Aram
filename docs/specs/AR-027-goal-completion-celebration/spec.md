# AR-027 · Goal completion celebration

- Issue: https://github.com/alireza-moradbakhti/Cash-man/issues/28
- Phase / Sprint: Phase 3 · Budgets & goals / Sprint 5
- Estimate: 2 pts · P2
- Branch: feat/AR-027-goal-completion-celebration (stacked on feat/AR-022-shared-progress-components)
- Status: In progress

## Problem

Crossing a goal's target is persisted (`GoalRepositoryImpl.refreshStatus` marks
it `COMPLETED`) but the contribute sheet just closes. There is no moment of
recognition and no prompt to archive the finished goal.

## Goals / non-goals

- Goal: when a contribution crosses the target, show one celebration with the
  finished amount, then offer "Keep it" or "Archive goal".
- Goal: respect the system "remove animations" setting (animator duration
  scale 0) — no motion in that case.
- Non-goal: confetti libraries, sounds, or repeated celebrations on later
  contributions.

## Acceptance criteria

- [x] The celebration shows once per goal completion.
- [x] Reduced-motion setting disables animation.
- [x] The goal status is persisted.

## Technical design

- `ContributeViewModel` keeps the last `GoalProgress` snapshot from
  `observeGoal`. On a successful contribution whose amount crosses a
  previously unreached target, it publishes `justCompleted = true` with
  `totalSavedMinor`/`targetMinor`; the sheet then renders the celebration
  instead of closing.
- The route closes on `closed`, or on `saved && !justCompleted` (normal flow).
- `onKeepIt()` closes; `onArchive()` calls `GoalRepository.archive`, closes on
  success, and surfaces a retryable error on failure. Archiving is terminal in
  the data layer, so the goal leaves the active list.
- Reduced motion: `Settings.Global.ANIMATOR_DURATION_SCALE == 0` → the check
  pops in at full scale without an animation; otherwise a short scale/alpha
  spring.
- Persistence: unchanged data-layer behavior (`refreshStatus` → `COMPLETED`),
  already covered by `GoalRepositoryImplTest`.

## Data and migrations

None. `GoalStatus.COMPLETED` is already persisted on the goal row.

## Test plan

- `ContributeViewModelTest`: crossing sets celebration + totals; already
  reached goals do not celebrate; keep closes; archive calls the repository and
  closes; archive failure surfaces.
- `GoalSheetsTest`: celebration copy, buttons, and callbacks.
- Full `:app:assembleAlphaDebug test`.

## Risks and open questions

- Overshoot is allowed; the celebration shows the actual saved total, not the
  target.
- If the process dies after the contribution but before the celebration is
  dismissed, the goal reopens in its completed state without a second
  celebration — "once per completion" holds.
