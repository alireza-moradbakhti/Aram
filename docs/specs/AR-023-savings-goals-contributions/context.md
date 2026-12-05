# Context — AR-023 · Savings goals and contributions

## Starting point
- Base: dev @ 18509f6

## Relevant code
- `core/model/.../SavingsGoal.kt` — `SavingsGoal`, `GoalStatus`
  (ACTIVE/COMPLETED/ARCHIVED).
- `core/database/.../entity/GoalEntities.kt` — `SavingsGoalEntity`,
  `GoalContributionEntity` (both with `deletedAt`).
- `core/database/.../dao/SavingsGoalDao.kt` — upserts, observe goals,
  per-goal total, per-user cleanup.
- `core/data/.../repository/BudgetRepositoryImpl.kt` — reference for
  session scoping, validation, `safeOutcome`, audit timestamps.
- `core/data/.../TestDoubles.kt` — `FakeSavingsGoalDao` stub to extend.
- `core/data/.../repository/BudgetRepositoryImplTest.kt` — test style.
- `docs/API_CONTRACT.md` + `GoalDtos.kt` — server shape (amounts as
  IRR doubles); the local repository works in minor units and does not
  sync yet.

## Conventions
- Money is integer minor units; `CurrencyCode.fromIsoCode` guards codes.
- Every read/write filters by the session user id; no session → empty
  flows / `AppError.Unauthorized` writes.
- Audit timestamps use `System.currentTimeMillis()` (wall clock), not the
  injected clock; flows run on `dispatchers.io`.
- No `!!` in `src/main`; no analytics; errors surface as `Outcome`.

## Decisions log
- Progress = SUM of non-deleted contributions, not a stored counter, so
  soft-deleting a contribution changes progress immediately.
- Status is recomputed (ACTIVE/COMPLETED) on contribution add/delete and
  on edit; ARCHIVED is terminal and blocks further contributions and
  edits. A completed goal reverts to ACTIVE only when its progress drops
  below the target (e.g. a contribution is deleted), keeping the badge
  honest.
- Currency is fixed at creation; `update` rejects a different currency
  rather than reinterpreting recorded contributions.
- Contribution currency is required and must equal the goal currency;
  unknown codes are rejected.
- New DAO queries replace the unused `observeGoals`/`observeContributedTotal`
  helpers so the interface only exposes what the repository uses.

## Dependencies
- core:data already depends on core:domain, core:database, core:money,
  core:common, core:logging.

## Verification log
- `./gradlew :core:data:testDebugUnitTest` — pass (11 new goal tests).
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=<today> --console=plain`
  — BUILD SUCCESSFUL.
- Device: unavailable (no adb device attached this run); no UI in scope for
  this task, so nothing device-specific to verify.
