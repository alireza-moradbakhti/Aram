# Context — AR-034 · Signing, versioning, and store assets

## Starting point

- Base: `feat/AR-048-goal-detail-screen` at `b706c1c` (stacked PR; retargets to
  `dev` when AR-048 merges).
- Working tree carries the user's uncommitted AR-046 screenshot modification and
  untracked `.tmp/`; both are never staged.

## Relevant code

- `app/build.gradle.kts:13-34` — version properties, build date, secret loader
  (`.env` + `local.properties`), `releaseKeystore` existence check.
- `app/build.gradle.kts:56-83` — conditional `release` signing config and the
  debug-key fallback for preview releases.
- `app/build.gradle.kts:128-195` — deterministic APK naming and the API matrix
  (alpha=mock, release requires HTTPS/remote).
- `gradle.properties:20-27` — `cashman.versionName`, `cashman.versionCode`, API hosts.
- `.github/workflows/release.yml` — tag `v*` → `assembleProdRelease`, mapping
  artifact, `cashman-<tag>-preview.apk`, GitHub prerelease.
- `feature/dashboard/src/test/.../DashboardSkeletonRenderTest.kt` — Robolectric
  native-graphics screenshot pattern (`captureToImage`, 780×2000 at xhdpi).
- `docs/MASTER_PLAN.md:154` — existing short release checklist.
- `README.md:246-281` — variants, signing, keystore setup already documented.
- `.env.example` — documents the four `CASHMAN_*` signing keys.

## Conventions

- Money is integer minor units; sample data uses IRR.
- Secrets never printed, copied, or committed; `.env` is gitignored.
- No analytics SDK; alpha-only PR CI; PRs never merged without approval.
- Screenshots are not committed to feature branches unless the task is about
  screenshots (this task is).

## Dependencies

- `keytool` (JDK) and Android SDK `apksigner`/`jarsigner` for verification.
- Chrome headless for SVG → PNG rasterization of icon and feature graphic.
- Python + Pillow for image composition/verification (available locally).

## Decisions log

1. **Versioning stays in `gradle.properties`**, not the version catalog. The
   catalog is for dependency coordinates; `providers.gradleProperty` keeps the
   configuration cache valid and allows CI overrides. Recorded in README and the
   release checklist.
2. **Store screenshots are real Compose renders**, not device captures or
   mockups: the test device is offline this run and fabricated marketing art
   would not represent the app. Generator is gated by `STORE_SHOTS=true`.
3. **Keystore path `C:/Users/AshenOne/keys/cashman-release.jks`** (outside repo).
   README already used `C:/keys` as an example; the user profile path is chosen
   so no admin rights are needed.
4. **Tag workflow gains `bundleProdRelease`** so the Play-upload format is
   produced by the same release run; APK stays for sideloading testers.
5. **Launcher icon already branded** (green adaptive background + white wallet
   glyph); the 512 px store icon is derived from it, and the stale comment
   claiming an alpha marker is corrected.
6. **Project renamed to Cash-man on 2026-12-05**, on top of the AR-034 work:
   GitHub repo `alireza-moradbakhti/Cash-man`, project board title/readme,
   package `com.aram` → `com.cashman`, application id `com.cashman.app`, labels
   "Cash-man"/"Cash-man Beta", `cashman.*` Gradle properties and artifact names,
   `CASHMAN_*` signing keys, new keystore `cashman-release.jks` (alias
   `cashman`, cert `CN=Cash-man`), Room schema dir
   `com.cashman.core.database.CashmanDatabase`, and store copy/graphics. The
   external design source (`Designs/Aram`) and backend clone (`Aram-Api`) keep
   their names.

## Verification log

- `gh issue view 35` — acceptance criteria captured above (2026-12-05).
- PR #101 CI: pass, 6m5s (AR-048).
- Post-rename clean gate: `./gradlew clean :app:assembleAlphaDebug test -PbuildDate=20261205` — BUILD SUCCESSFUL in 6m36s (653 tasks).
- Signed `prodRelease`: `cashman-prod-release-1-20261205.apk` (3,025,416 B) and
  `app-prod-release.aab` (6,927,694 B); `apksigner`/`keytool` report
  `CN=Cash-man, OU=Mobile, O=Cash-man, L=Tehran, ST=Tehran, C=IR`
  (APK SHA-256 `bfb514fa…66b66`).
- Fallback: `CASHMAN_KEYSTORE_PATH=<missing> ./gradlew :app:signingReport` →
  `Variant: prodRelease` / `Config: debug` (debug keystore) — CI preview path.
  Re-verified in a clean worktree at `1d4e447` with no `.env` and no
  `local.properties`: `prodRelease` → `Config: debug`, alias `AndroidDebugKey`.
- Store assets re-rendered after rename: 5 screenshots 1080×1920, feature
  graphic 1024×500 (Persian lockup removed).
- Device: `adb devices` empty → all device checks marked unavailable.
