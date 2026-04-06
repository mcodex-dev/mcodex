# F2: Code Quality Review

## Scope
- Reviewed `remodex-android/ARCHITECTURE.md`, `domain/build.gradle.kts`, all Android module `build.gradle.kts` files, domain/use case/repository sources, representative feature ViewModels, and test inventory under `src/test` / `src/androidTest`.
- Static review only. This environment does not provide `kotlin-lsp`, a Gradle wrapper, or a system `gradle` binary, so the verdict is based on verified source inspection rather than executed Android builds/tests.

## Architecture Score
- Dependency Rules: **FAIL**
- Domain Purity: **PASS**
- Repository Pattern: **FAIL**
- UseCase Pattern: **PASS**
- Error Handling: **FAIL**
- SOLID Compliance: **FAIL**

## Findings

### 1. Dependency rules
**FAIL**

Verified rules from `ARCHITECTURE.md` and `.sisyphus/notepads/remodex-android-migration/learnings.md`:
- `app → presentation, domain, data, core`
- `core-* → core-model only`
- `data-* → domain, core-model, core-*`
- `domain → core-model only (pure Kotlin)`
- `presentation → domain, core-ui, core-model`

Verified violations:
1. `feature-pairing/build.gradle.kts:35-38` depends on `:core-crypto` directly. That breaks the expected presentation-layer rule (`presentation → domain, core-ui, core-model`).
2. `app/src/main/java/com/remodex/di/AppBillingRepository.kt:12-38` implements `BillingRepository` inside the `app` module, and `app/src/main/java/com/remodex/di/RepositoryBindingsModule.kt:56-58` binds it there. Repository implementations are documented to live in `data-*`, not `app`.

Additional architecture drift:
- Feature ViewModels directly import repository interfaces instead of use cases:
  - `feature-pairing/src/main/java/com/remodex/ui/viewmodel/QRScannerViewModel.kt:10-11`
  - `feature-billing/src/main/java/com/remodex/ui/viewmodel/PaywallViewModel.kt:7`
  - `feature-timeline/src/main/java/com/remodex/ui/viewmodel/ContentViewModel.kt:6`
  - `feature-timeline/src/main/java/com/remodex/ui/viewmodel/TurnViewModel.kt:7-8`
  - `feature-timeline/src/main/java/com/remodex/service/git/GitActionsViewModel.kt:7`

### 2. Domain purity
**PASS**

Evidence:
1. `domain/build.gradle.kts:12-54` defines and wires `verifyPureKotlinDomain`, which blocks `android.*`, `androidx.*`, `okhttp3.*`, Compose, and Room imports.
2. A direct import scan over `remodex-android/domain/src` found **no forbidden Android / Compose / Room / OkHttp imports**.
3. Module-level dependency review shows `domain` only references `project(":core-model")` for internal module dependencies.

Notes:
- The domain module still uses common libraries such as coroutines/serialization, but no forbidden platform imports were found.

### 3. Repository pattern
**FAIL**

What passes:
- All repository interfaces do have implementations somewhere in the codebase:
  - `AuthRepository` → `data-auth/.../AuthRepositoryImpl.kt`
  - `ThreadRepository`, `MessageRepository`, `SettingsRepository` → `data-storage/.../StorageRepositories.kt`
  - `PairingRepository`, `SessionRepository` → `data-session/.../SessionRepositories.kt`
  - `GitRepository` → `data-git/.../GitRepositoryImpl.kt`
  - `BillingRepository` → `app/.../AppBillingRepository.kt`

Why this still fails:
1. `BillingRepository` implementation lives in `app`, not a `data-*` module (`app/src/main/java/com/remodex/di/AppBillingRepository.kt:12-38`).
2. The billing repository is not named `*RepositoryImpl`, breaking the stated naming convention in `.sisyphus/notepads/remodex-android-migration/learnings.md:43-45`.
3. `AppBillingRepository.purchasePackage()` downcasts `PurchaseHost.raw` to `android.app.Activity` (`AppBillingRepository.kt:30-34`), which leaks Android concerns through a repository contract instead of isolating them below the domain boundary.
4. `AuthRepositoryImpl` currently returns `flowOf(false)` only (`data-auth/src/main/java/com/remodex/data/auth/AuthRepositoryImpl.kt:10-11`), which looks like a placeholder rather than a meaningful data-layer implementation.

### 4. UseCase pattern
**PASS**

Evidence:
- Found 21 `*UseCase` classes in `domain/src/main/kotlin/com/remodex/domain/usecase/`.
- A direct grep found `operator fun invoke` on all 21 use cases.
- Representative examples:
  - `domain/.../ObserveThreadsUseCase.kt:7-15`
  - `domain/.../AddMessageUseCase.kt:5-10`
  - `domain/.../StopTurnUseCase.kt:6-10`

Important caveat:
- Although the use cases are implemented correctly, the presentation layer often bypasses them and talks to repositories directly. That weakens the intended Clean Architecture separation even though the `operator fun invoke` rule itself is satisfied.

### 5. Error handling
**FAIL**

What looks good:
- Data/domain layers frequently use `Result` and `runCatching`, for example:
  - `data-storage/.../StorageRepositories.kt:84-89,150-167,339-349`
  - `data-session/.../SessionRepositories.kt:72-85,101-117,240-359`
  - `domain/...` use cases forward `Result`-based operations cleanly.

Verified problems:
1. `feature-timeline/src/main/java/com/remodex/service/git/GitActionsViewModel.kt:36-39,50-53,64-69,80-85,95-99,110-115,126-132` catches generic `Exception` in the UI layer and exposes raw exception messages via `_error.value = e.message`.
2. `feature-billing/src/main/java/com/remodex/ui/viewmodel/PaywallViewModel.kt:20-24` calls `billingRepository.checkEntitlements()` and discards its `Result`, relying on side effects rather than explicit error propagation.
3. `feature-timeline/src/main/java/com/remodex/ui/viewmodel/TurnViewModel.kt:75-76` leaves `stopGeneration()` empty, so the stop-turn path is not actually wired through the available `StopTurnUseCase` / repository contract.

### 6. Test coverage and quality
**PARTIAL**

Inventory:
- Unit test files found: **44**
- Android instrumentation test files found: **2**

Good coverage areas:
- Domain protocol parity and use case tests (`domain/src/test/...`)
- Crypto/network/database boundary tests (`core-crypto`, `core-network`, `core-database`)
- Storage reconciliation tests (`data-storage/src/test/.../RepositoryAuthorityTest.kt`)
- Billing logic and one billing ViewModel test (`core-billing`, `feature-billing`)
- Git protocol/repository tests (`data-git`)

Representative meaningful tests reviewed:
1. `data-storage/src/test/java/com/remodex/data/storage/RepositoryAuthorityTest.kt:51-127` validates local-first authority, failed-send persistence, and out-of-order event reconciliation.
2. `domain/src/test/kotlin/com/remodex/domain/usecase/ObserveThreadsUseCaseTest.kt:10-34` verifies sync + fallback behavior for a domain use case.
3. `feature-billing/src/test/java/com/remodex/ui/viewmodel/PaywallViewModelTest.kt:30-63` verifies ViewModel delegation order and behavior.

Missing or weak coverage:
1. `feature-timeline` has **no** `src/test` coverage despite holding multiple ViewModels and the git UI adapter.
2. `feature-settings` has **no** `src/test` coverage.
3. `feature-security` has **no** `src/test` coverage.
4. `feature-pairing` has instrumentation tests, but no local `src/test` coverage for `QRScannerViewModel` logic.
5. `data-auth` has **no** tests and currently contains a placeholder-like implementation.
6. `app`-level `AppBillingRepository` has no direct tests even though it is the concrete `BillingRepository` implementation.

### 7. Code smells found
1. `remodex-android/feature-pairing/build.gradle.kts`: direct `:core-crypto` dependency from a feature module breaks the documented layer boundary.
2. `remodex-android/app/src/main/java/com/remodex/di/AppBillingRepository.kt`: repository implementation placed in `app`; Android `Activity` cast occurs inside a repository.
3. `remodex-android/feature-timeline/src/main/java/com/remodex/service/git/GitActionsViewModel.kt`: raw `Exception` handling in UI and direct repository usage.
4. `remodex-android/feature-timeline/src/main/java/com/remodex/ui/viewmodel/TurnViewModel.kt`: `stopGeneration()` is empty even though stop-turn behavior exists elsewhere.
5. `remodex-android/feature-settings/src/main/java/com/remodex/ui/screens/SettingsScreen.kt:76`: hardcoded app version string `"Remodex v1.0.0"`.
6. `remodex-android/data-storage/src/main/java/com/remodex/data/storage/StorageRepositories.kt:64,76-77`: hardcoded fallback values `"New chat"`, `"gpt-5.4"`, `"pinkgreen"`.
7. `remodex-android/data-session/src/main/java/com/remodex/data/session/SessionRepositories.kt:592-600,610-618`: repeated hardcoded fallback values for thread title/model/provider.
8. `remodex-android/feature-security/src/main/java/com/remodex/ui/screens/SecuritySettingsScreen.kt:24`: placeholder text indicates unfinished feature-level behavior.
9. `remodex-android/data-auth/src/main/java/com/remodex/data/auth/AuthRepositoryImpl.kt:10-11`: placeholder implementation always reports unauthenticated state.

### 8. TODO / FIXME / secrets scan
- `TODO` / `FIXME` in production Kotlin sources: **none found**
- Hardcoded API keys or obvious secrets in Android sources: **none found**
- RevenueCat key handling is configuration-based rather than embedded in source (`app/build.gradle.kts:11-13,30-32`; `core-billing/.../RevenueCatBillingClient.kt` metadata lookup)

## SOLID assessment
- **Single Responsibility**: mostly good in core/data modules, but `app` owning a repository implementation weakens module responsibility boundaries.
- **Open/Closed**: generally acceptable, though repeated hardcoded defaults make future changes more brittle than necessary.
- **Liskov / Interface Segregation**: no major static violations found in reviewed files.
- **Dependency Inversion**: weakened by presentation directly depending on repositories instead of use cases, and by an `app`-owned repository implementation.

## Test Coverage
- Unit Tests: **44 files**
- Integration Tests: **2 androidTest files**
- Missing Coverage:
  - `feature-timeline` ViewModels (`ContentViewModel`, `TurnViewModel`, `GitActionsViewModel`)
  - `feature-settings`
  - `feature-security`
  - `data-auth`
  - `app` billing repository wiring

## Verdict
- [ ] APPROVE - Architecture sound, patterns consistent
- [x] REJECT - **8 architectural / quality violations** found

## Bottom line
The Android codebase has a solid foundation: domain purity is enforced, repository interfaces exist, use cases consistently use `operator fun invoke`, and there is meaningful coverage around protocol/security/storage boundaries. However, the current implementation does **not** fully comply with its own Clean Architecture rules because presentation reaches into repositories directly, `feature-pairing` crosses into `core-crypto`, billing repository logic sits in `app` instead of `data-*`, and some UI/error-handling paths remain incomplete or exception-driven.
