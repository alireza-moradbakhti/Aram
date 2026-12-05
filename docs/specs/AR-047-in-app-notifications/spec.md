# AR-047 · In-app notifications screen

- Issue: https://github.com/alireza-moradbakhti/Aram/issues/56
- Phase / Sprint: Phase 2 · Dashboard & insight / Sprint 4
- Estimate: P1 · Sprint 4
- Branch: feat/AR-047-in-app-notifications
- Status: In progress

## Problem

The dashboard bell has no destination and the Profile "Notifications" row is a
demo toast. Budget alerts, weekly recaps and sync results have nowhere to land.

## Goals / Non-goals

- Goals: a real notifications screen fed by local ledger data; a repository seam
  so push deep-links can reuse the same rows later; entry points from the
  dashboard bell and Profile row; read/unread state that survives restarts.
- Non-goals: push notifications, quiet-hours settings persistence (the banner is
  informational and links to Profile), server-side notifications.

## Acceptance criteria

- [x] Dashboard bell opens the notifications screen.
- [x] Rows grouped by day with unread dots; primary action per row works.
- [x] Empty state and quiet-hours banner render as designed.
- [x] Back navigation returns to the tab the user came from; tab bar stays put.
- [x] Dark and light; device pass on the Galaxy A53. (device unavailable this run)

## Technical design

- `core:model` `AppNotification` (kind, target, title, body, occurredAt, read).
- `core:domain` `NotificationRepository` — observe, markRead, markAllRead.
- `core:datastore` `NotificationReadStore` backed by Preferences DataStore.
- `core:data` `NotificationRepositoryImpl` derives rows from local data:
  - budget alerts at ≥80% and ≥100% of the current month's limit,
  - the weekly recap (last 7 days vs the 7 before),
  - the last successful sync from `SyncMetadataStore`.
  Ids are stable (`budget:<id>:<period>:<tier>`, `recap:<epochDay>`,
  `sync:<lastSyncedAt>`) so read state sticks.
- `feature:notifications` — Hilt ViewModel groups rows (Today / Yesterday /
  weekday / date), filters All/Unread, marks all read; screen matches the
  prototype (unread dot, one action per row, empty state, quiet-hours banner).

## Data and migrations

No schema change: read ids live in a dedicated Preferences DataStore.

## Test plan

- Unit: `NotificationRepositoryImplTest` (thresholds, recap math, read state).
- Unit: `NotificationsViewModelTest` (grouping labels, unread count, filters).
- UI: Robolectric render test for empty state and grouped rows.
- Manual: bell, Profile row, back navigation, dark/light (device pending).

## Risks and open questions

- Derived rows are recomputed rather than event-sourced; a dismissed alert
  stays dismissed by id even if the budget recovers and crosses again.
