# AR-034 · Signing, versioning, and store assets

- Issue: https://github.com/alireza-moradbakhti/Cash-man/issues/35
- Phase / Sprint: Phase 4 · Polish & release / Sprint 6
- Estimate: 3 pts · P0
- Branch: `feat/AR-034-signing-versioning-store-assets`
- Status: Ready for review

## Problem

The project builds six variants and already documents signing, but no release
keystore exists, no store listing assets exist, and the release checklist in
`docs/MASTER_PLAN.md` does not cover store submission. "Shippable" needs a
signed APK/AAB produced locally, assets a store listing can use, and a checklist
that keeps secrets out of git while CI keeps producing labeled previews.

## Goals / Non-goals

- Goal: a release keystore stored outside the repo, wired through the existing
  env/.env signing hooks; prove a signed `prodRelease` APK and AAB locally.
- Goal: a store asset set under `store/` — 512 px icon, 1024×500 feature
  graphic, 1080×1920 screenshots rendered from the real Compose UI, short and
  full listing text.
- Goal: a dedicated `docs/RELEASE_CHECKLIST.md` linked from README, covering
  signing, versioning, device pass, tagging, mapping archive, and store upload.
- Goal: tag workflow also produces the AAB (Play upload format).
- Non-goal: publishing to Google Play, creating a tag, or merging to `main`.
- Non-goal: changing API hosts, flavors, R8 rules, or app behavior.

## Acceptance criteria

- [x] A signed release APK/AAB builds locally.
- [x] No keystore or password is committed.
- [x] CI preview builds remain debug-signed and labeled as previews.

## Definition of done

- [x] Acceptance criteria met
- [x] Tests added or updated for the new logic
- [x] `./gradlew :app:assembleAlphaDebug test` passes locally
- [x] CI green on the pull request

## Technical design

### Signing

`app/build.gradle.kts` already reads `CASHMAN_KEYSTORE_PATH`,
`CASHMAN_KEYSTORE_PASSWORD`, `CASHMAN_KEY_ALIAS`, `CASHMAN_KEY_PASSWORD` from the
environment first, then the gitignored `.env` / `local.properties`, creates a
`release` signing config only when the keystore file exists, and otherwise falls
back to the debug key with a warning. This task supplies the missing keystore.

- Keystore lives at `C:/Users/AshenOne/keys/cashman-release.jks` (outside the
  repository). RSA 4096, alias `cashman`, validity 10 000 days.
- Passwords are generated locally and written only to `.env`; nothing is echoed.
- `.gitignore` already excludes `.env`, `.env.*` (keeping `.env.example`),
  `*.keystore`, `*.jks`, and `**/mapping.txt`.

### Versioning

`cashman.versionName` / `cashman.versionCode` stay in `gradle.properties` (read with
`providers.gradleProperty`, so the configuration cache stays valid). This is a
deliberate deviation from the issue's "from the version catalog": Gradle version
catalogs are designed for dependency coordinates, cannot be overridden per
invocation, and the catalog is already large. The single-source rule is kept:
both keys live together and are bumped together before tagging.

### Store assets

```
store/
  README.md                     asset inventory + regeneration instructions
  listing/short-description.txt ≤ 80 chars
  listing/full-description.txt  ≤ 4000 chars
  graphics/icon-512.png         512×512, from the adaptive launcher icon
  graphics/feature-graphic.png  1024×500, brand banner
  screenshots/                  1080×1920 PNGs of real screens
```

Screenshots are rendered by a Robolectric Compose test
(`app/src/test/.../StoreScreenshotTest`) using the same native-graphics harness
as `DashboardSkeletonRenderTest`. It is gated on `STORE_SHOTS=true` so normal CI
test runs never rewrite files. Sample data mirrors the in-app preview states
(IRR amounts, no personal data).

### CI

`.github/workflows/release.yml` (tag `v*`) builds `prodRelease`, archives the R8
mapping, renames the APK to `cashman-<tag>-preview.apk`, and publishes a GitHub
**prerelease**. It has no signing secrets, so the documented debug-key fallback
keeps it debug-signed and it is labeled a preview. The workflow also builds and
uploads `prodRelease` AAB for store submission. PR CI (`alphaDebug`) is
unchanged.

## Data and migrations

None.

## Test plan

- `:app:assembleProdRelease` and `:app:bundleProdRelease` with the release
  keystore present; verify signer with `apksigner verify --print-certs` and
  `keytool -printcert -jarfile` (AAB).
- Clean worktree without `.env`: `:app:signingReport` shows release variants on
  the debug signing config (CI fallback).
- `STORE_SHOTS=true ./gradlew :app:testAlphaDebugUnitTest --tests '*StoreScreenshotTest'`
  writes the five PNGs; verify dimensions with PIL.
- Full gate: `./gradlew :app:assembleAlphaDebug test -PbuildDate=$(date -u +%Y%m%d)`.
- Device: unavailable this run; no device-verified claims.

## Risks and open questions

- The keystore is the future Play upload key. It must be backed up together with
  its passwords; losing it blocks updates under `com.cashman.app`.
- Store screenshots are UI renders, not device captures. Re-capture on a device
  before the first Play upload if the store requires status-bar context.
- `store/` assets are marketing material; copy changes do not affect the app.
