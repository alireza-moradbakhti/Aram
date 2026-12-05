# Context — AR-040 · Online auth flow and secure token session

## Starting point

- Base branch: `feat/AR-039-mock-api-fixtures` (AR-039 is PR #65 into `dev`; the
  auth work needs its `/api` alignment and mock engine).
- Base commit: `d0b4c91` — `feat(network): align client with Aram-Api and add alpha mock fixtures`.

## Relevant code

| Area | Path |
| --- | --- |
| Domain contract | `core/domain/src/main/java/com/cashman/core/domain/repository/AuthRepository.kt` |
| Repository | `core/data/src/main/java/com/cashman/core/data/repository/AuthRepositoryImpl.kt` |
| Defaults | `core/data/src/main/java/com/cashman/core/data/defaults/DefaultData.kt` |
| Session id | `core/datastore/src/main/java/com/cashman/core/datastore/SessionDataStore.kt` |
| HTTP client | `core/network/src/main/kotlin/com/cashman/core/network/http/CashmanHttpClient.kt`, `CashmanClientPlugin.kt`, `TokenProvider.kt` |
| Calls | `core/network/src/main/kotlin/com/cashman/core/network/api/SafeApiCall.kt` |
| DTOs | `core/network/src/main/kotlin/com/cashman/core/network/dto/AuthDtos.kt`, `ProfileDtos.kt` |
| Mock backend | `core/network/src/main/kotlin/com/cashman/core/network/mock/MockApiEngine.kt`, `MockApiStore.kt` |
| DI | `app/src/main/java/com/cashman/app/di/NetworkModule.kt`, `core/data/src/main/java/com/cashman/core/data/di/DataModule.kt` |
| Onboarding | `feature/onboarding/src/main/java/com/cashman/feature/onboarding/presentation/` |
| Session VM | `app/src/main/java/com/cashman/app/session/MainViewModel.kt` |
| Design source | `Desktop/Project/Designs/Aram/index.html` lines 1129–1245 (Sign up, Log in) |

Backend: `Desktop/Project/Root/Aram-Api/src/Cash-man.Api/Features/Auth/AuthEndpoints.cs`.

## Conventions

- Money is `Long` minor units; never log amounts, notes, emails or tokens.
- Feature modules depend on `:core:designsystem`, `:core:domain`, `:core:model`
  only; they never see the network layer.
- `:core:network` is Android-free (`SourceGuardrailsTest`).
- No `!!` in `src/main`, no analytics SDK.

## Dependencies

- No new external library. Keystore crypto uses the platform API.
- `:core:data` gains `:core:network` + ktor client/JSON.

## Decisions log

1. **No refresh token.** Grep of the backend shows only `register`, `login`,
   `forgot-password`, `reset-password`, `change-password`, `me`, `profile`,
   `account`. The issue's "refresh once on 401" therefore becomes: a `401` on an
   authenticated call clears the token and session (Welcome), and an expired
   stored token is dropped on startup. Documented in the spec AC.
2. **Token at rest.** `androidx.security:security-crypto` deprecates
   `EncryptedSharedPreferences`; an AES/GCM `AndroidKeyStore` key with ciphertext
   in private prefs avoids a new dependency and the deprecation.
3. **Alpha in memory.** `BuildConfig.BUILD_STAGE == "alpha"` selects
   `InMemorySessionTokenStore`; beta/prod use the Keystore store. Keeps demo
   installs deterministic and never touches the Keystore on emulators.
4. **One repository implementation.** The `HttpClient` already abstracts mock vs
   OkHttp, so a single `AuthRepositoryImpl` serves both modes; no feature or DI
   variance beyond the token store and `Clock`.
5. **Cache wipe on explicit sign-out only.** A `401` clears credentials and
   session but keeps cached rows so an expired token cannot destroy data waiting
   in the future outbox. The outbox warning is deferred to AR-042.
6. **Guest mode preserved.** `createLocalProfile` stays and produces a session
   without a token; `observeSession` only expires sessions that *have* a token.
7. **Login 401 vs register 400.** The backend returns FastEndpoints validation
   bodies (`errors: {field: [msg]}`) for register and a `Result` message for
   login; both already map through `ApiError.toAppError()`.

## Verification log

- `./gradlew :app:assembleAlphaDebug test -PbuildDate=20261121` — pass in 33s.
  - `cashman-alpha-debug-1-20261121.apk` (17.5 MB) produced.
  - `:core:data` — `AuthRepositoryImplTest` 10/10.
  - `:feature:onboarding` — `WelcomeViewModelTest` 12/12.
  - `:app` — `MainViewModelTest` 4/4, `CashmanIconsTest`, `ExampleUnitTest`.
- Fix found during verification: `:app` did not depend on `:core:datastore`
  directly, so KSP could not resolve `SessionTokenStore` in `SessionModule`.
  Added an explicit `implementation(project(":core:datastore"))`; `:core:data`
  keeps its own dependency `implementation`, so `:app` needs its own edge.
- PR #66 (base `feat/AR-039-mock-api-fixtures`) — CI "Alpha build & test" pass.
  CI previously skipped stacked PRs because `ci.yml` only triggered for
  `main`/`dev`; the trigger now covers feature/fix/chore/docs/test bases.
- Device sheet on emulator-5554 (Android 16), stacked integration build:
  - Signed out to a local profile, then signed in as `demo@cashman.app` — session
    restored, header switched from "Local profile" to the account name, ledger
    pulled from the mock backend (13 entries).
  - Signed-in add of 250,000 IRR — `POST /api/sync/push` 200, queued counter
    cleared.
  - Fix found on device: new profiles were created with `USD`
    (`DefaultData.DEFAULT_CURRENCY`); changed to `IRR` so the add sheet shows
    "Cash · IRR". Re-verified on device.
- Rebuild after the fix: `:app:assembleAlphaDebug test -PbuildDate=20261122` —
  pass.
