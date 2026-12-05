# Context — AR-047 · In-app notifications screen

## Starting point
- Base: dev @ 18509f6 (post-AR-020, compose-bom 2026.11.01, AGP 9.5.3)

## Relevant code
- `app/.../navigation/AramApp.kt` — NavHost, bottom bar visibility by route.
- `feature/dashboard/.../DashboardScreen.kt` — bell `AramIconButton` onClick = {}.
- `feature/settings/.../SettingsScreen.kt` — Notifications row toast (demo).
- `core/data/.../BudgetRepositoryImpl.kt` — observeProgress pattern.
- `core/datastore/.../SyncMetadataDataStore.kt` — Preferences DataStore pattern.
- Icons: `AramIcons.alert / trending / check / clock / notifications`.

## Conventions
- Money stays integer minor units; no analytics; stateless screens; no `!!`.
- Feature modules: Hilt VM + `XxxRoute` + stateless `XxxScreen`.

## Dependencies
- feature:notifications → core:designsystem, core:domain, core:model.
- core:data → core:datastore (read store).

## Decisions log
- Derive rows from local budgets/transactions/sync metadata instead of seed data.
- Read state in its own Preferences DataStore keyed by stable notification id.
- Notification actions navigate to Budgets/Activity; Manage opens Profile.
- Quiet hours copy is fixed for now (settings persistence is a separate task).

## Verification log
- `./gradlew :core:data:test :feature:notifications:testDebugUnitTest` — 1 VM assertion fixed (older-than-week label), then green; 10 notifications tests pass.
- `./gradlew :app:assembleAlphaDebug test -PbuildDate=...` — pending final run.
- Device: unavailable this run (adb `192.168.1.105:5555` refused); not device-verified.
