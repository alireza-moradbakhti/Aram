# Context — AR-021 · Budget editor

## Starting point
- Base: dev @ 18509f6

## Relevant code
- `feature/budgets/.../BudgetsScreen.kt` — list, month nav, empty state,
  80%/100% row tones and total card already shipped (AR-020).
- `feature/budgets/.../BudgetsViewModel.kt` — `BudgetRowUi`, tone mapping.
- `core/domain/.../repository/BudgetRepository.kt` — observeProgress/upsert/delete.
- `core/data/.../repository/BudgetRepositoryImpl.kt` — upsert keys on
  (user, category, month), revives tombstones; validates limit > 0.
- `core/data/.../repository/BudgetRepositoryImplTest.kt` — proves duplicate
  updates replace the row.
- `feature/transactions/.../AddTransactionScreen.kt` — sheet header, amount
  field, category chips, delete dialog reference.
- `core/designsystem/.../component/AmountTextField.kt` — stateless money input.
- `core/money/.../AmountParser.kt` — parse/zero/invalid rules.

## Conventions
- Money is integer minor units; `AmountParser` → `Money.amountMinor`.
- Stateless screen + Hilt VM + `XxxRoute`; no `!!` in `src/main`; no analytics.
- Sheets use `ModalBottomSheet` with a 30dp top radius and drag handle.

## Decisions log
- Edit mode fixes the category: `upsert` keys on category/month, so letting
  the user swap categories would silently create a second budget and leave
  the original. Create mode exposes the chip picker.
- Picking an already-budgeted category in create mode loads that budget's
  limit into the field and shows an "updating it" notice, matching the
  upsert contract.
- Threshold preview computes from `observeProgress(month)` spending, so it
  reflects real expenses, not a static demo number.
- Route carries the visible month so creating while browsing September edits
  September, not today's month.
- Delete has no undo yet; the repository has no budget restore API (upsert
  would revive, but the snackbar lives above the screen and hoisting a
  restore callback is out of scope).
- The amount field is only auto-filled from an existing budget while the
  user has not typed into it (`amountTouched`), so a late progress emission
  cannot clobber a typed limit but still completes the prefill when
  categories arrive before budgets.

## Dependencies
- feature:budgets already depends on core:domain/data/model/designsystem/money.

## Verification log
- `./gradlew :feature:budgets:testDebugUnitTest` — pass (27 tests).
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=<today> --console=plain`
  — BUILD SUCCESSFUL.
- Device: unavailable (no adb devices attached this run); UI states covered
  by Robolectric tests instead, device pass pending.
