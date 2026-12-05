# AR-022 · Add shared progress and amount components to the design system

- Issue: https://github.com/alireza-moradbakhti/Cash-man/issues/23
- Phase / Sprint: Phase 3 · Budgets & goals / Sprint 5
- Estimate: 2 pts · P1
- Branch: feat/AR-022-shared-progress-components (stacked on feat/AR-024-goals-list)
- Status: In progress

## Problem

Budgets, dashboard, and goals each rendered the same progress rails and money
values with their own composables and hard-coded hex colors. Tones drifted
between screens, TalkBack had no progress semantics, and neither theme could be
previewed in isolation.

## Goals / non-goals

- Goal: one themed `ProgressBar` (positive/warning/danger), one `AmountText`
  built on integer minor units, one `SectionHeader` with optional subtitle and
  action.
- Goal: every color used by these components and their call sites comes from
  `CashmanColors`; hero and chart colors move into the theme as well.
- Goal: previews for normal, warning, over-limit in light and dark.
- Non-goal: restyling the screens; the visual language stays identical to the
  design source. `MoneyLabel` (signed transaction rows) and `CashmanRing` are kept
  as-is.

## Acceptance criteria

- [x] Budgets and dashboard reuse the components.
- [x] No hard-coded colors outside the theme.
- [x] Previewable in light and dark.

## Technical design

- `:core:designsystem` additions:
  - `ProgressTone { Positive, Warning, Danger }` and
    `ProgressBar(progress, tone, height, contentDescription)`; the rail always
    publishes `ProgressBarRangeInfo(clamped, 0f..1f)` and an optional
    content description.
  - `AmountText(amountMinor, currencyCode, fractionDigits, style, color,
    signed, showCurrency)` using `formatMinor`/`formatSignedMinor`; currency
    suffix follows the design's small muted label.
  - `SectionHeader(title, subtitle, action, onAction)` replaces the ad-hoc
    title/count rows.
  - `CashmanColors` gains tone borders (`successBorder`, `warningBorder`,
    `infoBorder`, `dangerBorder`), tone bar gradients
    (`warningBar*`, `dangerBar*`), the hero-on-green set (`heroOn`…`heroPillBorder`),
    chart bar gradients (`incomeBar*`, `expenseBar*`), and shimmer bands.
  - `fractionDigitsOf(isoCode)` helper in `MoneyFormat.kt`.
- Migrations: `BudgetsScreen`, `DashboardScreen`, `GoalsScreen` (the only
  call sites). `CashmanBar`/`CashmanBarTone`/`CashmanSectionHeader` are removed in favor
  of the new names, so all references compile against one API.
- `ComponentPreviews.kt` renders normal / warning / over-limit bars, IRR and
  USD amounts, and header variants in light and dark via `@Preview`.

## Data and migrations

None. Presentation-only change.

## Test plan

- Robolectric (`SharedComponentsTest`, 4 tests): value clamping, progress
  semantics, content description, currency fraction digits and suffix, signed
  negative amount, section-header subtitle and action click.
- Full `:app:assembleAlphaDebug test` for the three feature modules that
  consumed the old API.

## Risks and open questions

- `ProgressBar` now always emits `progressBarRangeInfo`; screens that already
  merge child semantics (goal cards) keep working because merged content
  descriptions still resolve to the parent.
- The hero-on-green palette is theme-invariant by design (the hero gradient is
  identical in light and dark), so those tokens carry the same values in both
  schemes.
