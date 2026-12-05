# Release checklist

Run top to bottom for every release. Secrets never enter git: `.env`,
`*.jks`, `*.keystore`, and `mapping.txt` are ignored and must stay that way.

## 0. One-time signing setup

- [ ] Create the upload keystore **outside** the repository:

  ```bash
  keytool -genkeypair -v \
    -keystore C:/Users/AshenOne/keys/cashman-release.jks \
    -alias cashman -keyalg RSA -keysize 4096 -validity 10000
  ```

- [ ] Add the four keys to the gitignored `.env` (or export them):
      `CASHMAN_KEYSTORE_PATH`, `CASHMAN_KEYSTORE_PASSWORD`, `CASHMAN_KEY_ALIAS`,
      `CASHMAN_KEY_PASSWORD`. Environment variables win over `.env`.
- [ ] Back up the keystore **and** its passwords offline, separately from this
      machine. Losing either means the app can never be updated under
      `com.cashman.app`.
- [ ] Confirm nothing sensitive is tracked:

  ```bash
  git ls-files | grep -E '(^\.env$|\.jks$|\.keystore$|mapping\.txt$)'
  ```

  The command must print nothing.

## 1. Code and CI

- [ ] `dev` is green; every issue in the milestone is Done with a shipped
      comment.
- [ ] `./gradlew :app:assembleAlphaDebug test -PbuildDate=$(date -u +%Y%m%d)`
      passes locally.
- [ ] The alpha APK passed the full device script on a real phone (fresh
      install, offline queue, reconnect sync, sign-out/sign-in, dark + light).

## 2. Version bump

- [ ] Bump `cashman.versionName` and `cashman.versionCode` in `gradle.properties`
      together. `versionCode` must strictly increase for every upload.
- [ ] Keep the strategy in `gradle.properties` (not the version catalog):
      catalogs are for dependency coordinates and cannot be overridden per
      invocation; `providers.gradleProperty` keeps the configuration cache
      valid.

## 3. Release candidates (local, signed)

- [ ] Build both formats:

  ```bash
  ./gradlew :app:assembleProdRelease :app:bundleProdRelease \
    -PbuildDate=$(date -u +%Y%m%d) -PapiMode=remote
  ```

- [ ] Verify the signer is the release key, not the debug key:

  ```bash
  apksigner verify --print-certs app/build/outputs/apk/prod/release/*.apk
  keytool -printcert -jarfile app/build/outputs/bundle/prodRelease/*.aab
  ```

- [ ] Confirm the release BuildConfig uses the production HTTPS host and
      `API_MODE=REMOTE` (Gradle fails the build otherwise).
- [ ] Install `betaRelease` on a clean device: fresh install **and** upgrade
      over the previous alpha, airplane mode, queued write, reconnect,
      sign-out/sign-in.
- [ ] Keep `app/build/outputs/mapping/prodRelease/mapping.txt` with this
      release. Never commit it.

## 4. Tag and preview

- [ ] Tag `v<versionName>` from `dev` and push the tag. The release workflow
      builds `prodRelease` + AAB, archives the R8 mapping, and publishes a
      GitHub **prerelease** named `Cash-man <tag> (preview)`.
- [ ] CI has no signing secrets, so tag builds stay debug-signed and clearly
      labeled previews. Do not add the release keystore to repository secrets;
      cut distribution builds locally or from a protected environment.
- [ ] Confirm the published asset is `cashman-<tag>-preview.apk` and the mapping
      artifact exists.

## 5. Store submission

- [ ] Upload the signed AAB to Play Console internal testing.
- [ ] Upload the listing assets from `store/`: 512×512 icon, 1024×500 feature
      graphic, 1080×1920 screenshots, short and full descriptions.
- [ ] Complete Data safety (no analytics SDK, no ads, ledger stored on device,
      account credentials handled locally), content rating, and privacy policy.
- [ ] Promote internal → closed testing → production only after tester
      feedback is addressed.

## 6. After release

- [ ] Fast-forward `main` to the tag (release action, never automatic).
- [ ] Update README status and the roadmap.
- [ ] Verify the keystore backup still opens: `keytool -list -keystore <path>`.
- [ ] File follow-ups for tester feedback before starting the next cycle.
