# F2: Code Quality Review v2

## Scope
- Re-ran the architecture review for `remodex-android` after the post-audit fixes.
- Reviewed all `remodex-android/**/build.gradle.kts` files (root + app, core-*, domain, data-*, feature-* modules), `remodex-android/ARCHITECTURE.md`, domain sources, repository implementations, and production presentation classes (`MainActivity` plus all production ViewModels).
- Compared findings against `.sisyphus/evidence/F2-code-quality.md`.

## Files reviewed

### Build files
- `remodex-android/build.gradle.kts`
- `remodex-android/app/build.gradle.kts`
- `remodex-android/core-model/build.gradle.kts`
- `remodex-android/core-crypto/build.gradle.kts`
- `remodex-android/core-network/build.gradle.kts`
- `remodex-android/core-database/build.gradle.kts`
- `remodex-android/core-notifications/build.gradle.kts`
- `remodex-android/core-billing/build.gradle.kts`
- `remodex-android/core-ui/build.gradle.kts`
- `remodex-android/domain/build.gradle.kts`
- `remodex-android/data-auth/build.gradle.kts`
- `remodex-android/data-billing/build.gradle.kts`
- `remodex-android/data-session/build.gradle.kts`
- `remodex-android/data-storage/build.gradle.kts`
- `remodex-android/data-git/build.gradle.kts`
- `remodex-android/feature-pairing/build.gradle.kts`
- `remodex-android/feature-timeline/build.gradle.kts`
- `remodex-android/feature-settings/build.gradle.kts`
- `remodex-android/feature-billing/build.gradle.kts`
- `remodex-android/feature-security/build.gradle.kts`

### Architecture and domain files
- `remodex-android/ARCHITECTURE.md`
- `remodex-android/domain/build.gradle.kts`
- `remodex-android/domain/src/main/kotlin/com/remodex/domain/repository/*.kt`
- `remodex-android/domain/src/main/kotlin/com/remodex/domain/usecase/*.kt`

### Repository implementation files
- `remodex-android/app/src/main/java/com/remodex/di/RepositoryBindingsModule.kt`
- `remodex-android/data-auth/src/main/java/com/remodex/data/auth/AuthRepositoryImpl.kt`
- `remodex-android/data-billing/src/main/java/com/remodex/data/billing/BillingRepositoryImpl.kt`
- `remodex-android/data-git/src/main/java/com/remodex/data/git/GitRepositoryImpl.kt`
- `remodex-android/data-session/src/main/java/com/remodex/data/session/SessionRepositories.kt`
- `remodex-android/data-storage/src/main/java/com/remodex/data/storage/StorageRepositories.kt`

### Presentation files reviewed
- `remodex-android/app/src/main/java/com/remodex/MainActivity.kt`
- `remodex-android/feature-pairing/src/main/java/com/remodex/ui/viewmodel/QRScannerViewModel.kt`
- `remodex-android/feature-billing/src/main/java/com/remodex/ui/viewmodel/PaywallViewModel.kt`
- `remodex-android/feature-settings/src/main/java/com/remodex/ui/viewmodel/SettingsViewModel.kt`
- `remodex-android/feature-timeline/src/main/java/com/remodex/ui/viewmodel/ContentViewModel.kt`
- `remodex-android/feature-timeline/src/main/java/com/remodex/ui/viewmodel/TurnViewModel.kt`
- `remodex-android/feature-timeline/src/main/java/com/remodex/service/git/GitActionsViewModel.kt`

## Comparison against previous F2 audit

### Resolved since v1
1. **`feature-pairing` no longer depends on `:core-crypto`.**
   - Current dependency list is limited to `:domain`, `:core-model`, and `:core-ui` in `remodex-android/feature-pairing/build.gradle.kts:31-47`.
2. **Billing repository implementation moved out of `app`.**
   - `BillingRepositoryImpl` now lives in `remodex-android/data-billing/src/main/java/com/remodex/data/billing/BillingRepositoryImpl.kt:13-38`.
   - `app` only binds the interface to that implementation in `remodex-android/app/src/main/java/com/remodex/di/RepositoryBindingsModule.kt:57-59`.
   - A repo-wide search found no remaining `AppBillingRepository` class.
3. **`TurnViewModel.stopGeneration()` is now wired.**
   - `remodex-android/feature-timeline/src/main/java/com/remodex/ui/viewmodel/TurnViewModel.kt:76-80` now delegates to `messageRepository.stopTurn(...)` instead of staying empty.

### Still unresolved after the fixes
1. Presentation still depends on repositories directly instead of use cases.
2. The use case layer exists but is still not consumed by production Android code.
3. UI error handling still exposes raw exceptions and ignores `Result` values in multiple flows.
4. The billing contract still leaks Android activity requirements through a generic `PurchaseHost.raw` handle.

## Architecture score
- Dependency Rules: **FAIL**
- Domain Purity: **PASS**
- Repository Pattern: **PASS**
- UseCase Pattern: **FAIL**
- Error Handling: **FAIL**
- SOLID Compliance: **FAIL**

## Findings by category

### 1. Dependency Rules
**FAIL**

What passes:
- Module-level Gradle dependencies now match the documented graph:
  - `feature-*` modules depend on `:domain`, `:core-model`, `:core-ui` (for example `feature-pairing/build.gradle.kts:31-47`, `feature-timeline/build.gradle.kts:31-47`, `feature-settings/build.gradle.kts:31-47`, `feature-billing/build.gradle.kts:31-47`, `feature-security/build.gradle.kts:31-47`).
  - `data-*` modules depend on `:domain`, `:core-model`, and relevant `core-*` modules (`data-auth/build.gradle.kts:26-34`, `data-billing/build.gradle.kts:26-34`, `data-session/build.gradle.kts:27-35`, `data-storage/build.gradle.kts:30-38`, `data-git/build.gradle.kts:27-35`).
  - `app` remains the composition root (`app/build.gradle.kts:71-121`).

Violations:
1. `QRScannerViewModel` injects repositories directly instead of use cases: `remodex-android/feature-pairing/src/main/java/com/remodex/ui/viewmodel/QRScannerViewModel.kt:21-25`.
2. `PaywallViewModel` injects `BillingRepository` directly: `remodex-android/feature-billing/src/main/java/com/remodex/ui/viewmodel/PaywallViewModel.kt:14-16`.
3. `SettingsViewModel` injects `SettingsRepository` directly: `remodex-android/feature-settings/src/main/java/com/remodex/ui/viewmodel/SettingsViewModel.kt:18-20`.
4. `ContentViewModel` injects `ThreadRepository` directly: `remodex-android/feature-timeline/src/main/java/com/remodex/ui/viewmodel/ContentViewModel.kt:16-18`.
5. `TurnViewModel` injects `ThreadRepository` and `MessageRepository` directly: `remodex-android/feature-timeline/src/main/java/com/remodex/ui/viewmodel/TurnViewModel.kt:19-22`.
6. `GitActionsViewModel` injects `GitRepository` directly: `remodex-android/feature-timeline/src/main/java/com/remodex/service/git/GitActionsViewModel.kt:16-18`.
7. `MainActivity` also reaches into `SettingsRepository` directly for startup routing: `remodex-android/app/src/main/java/com/remodex/MainActivity.kt:33-46`.

### 2. Domain Purity
**PASS**

Evidence:
1. `remodex-android/domain/build.gradle.kts:12-54` still enforces `verifyPureKotlinDomain` against `android.*`, `androidx.*`, `okhttp3.*`, Compose, and Room imports.
2. A direct import scan over `remodex-android/domain/src` found **no forbidden Android / Compose / Room / OkHttp imports**.
3. `domain` still only depends on `:core-model` at module level (`remodex-android/domain/build.gradle.kts:56-64`).

### 3. Repository Pattern
**PASS**

Evidence:
1. Concrete repository implementations are now located in `data-*` modules only:
   - `AuthRepositoryImpl` → `data-auth/.../AuthRepositoryImpl.kt:10-11`
   - `BillingRepositoryImpl` → `data-billing/.../BillingRepositoryImpl.kt:13-38`
   - `PairingRepositoryImpl` / `SessionRepositoryImpl` → `data-session/.../SessionRepositories.kt:58-302`
   - `ThreadRepositoryImpl` / `MessageRepositoryImpl` / `SettingsRepositoryImpl` → `data-storage/.../StorageRepositories.kt:31-357`
   - `GitRepositoryImpl` → `data-git/.../GitRepositoryImpl.kt:11-59`
2. `app` now only binds interfaces to data implementations in `RepositoryBindingsModule.kt:29-59`.

Repository-pattern caution (not enough to reverse the location fix):
- `BillingRepositoryImpl.purchasePackage()` still downcasts `PurchaseHost.raw` to `android.app.Activity` in `remodex-android/data-billing/src/main/java/com/remodex/data/billing/BillingRepositoryImpl.kt:30-33`, so the repository contract is still carrying a platform-specific requirement through a generic handle.

### 4. UseCase Pattern
**FAIL**

What passes:
1. The domain layer still defines 21 production `*UseCase` classes.
2. All reviewed production use cases still expose `operator fun invoke`, for example:
   - `remodex-android/domain/src/main/kotlin/com/remodex/domain/usecase/ObserveThreadsUseCase.kt:7-15`
   - `remodex-android/domain/src/main/kotlin/com/remodex/domain/usecase/AddMessageUseCase.kt:5-10`
   - `remodex-android/domain/src/main/kotlin/com/remodex/domain/usecase/StopTurnUseCase.kt:6-10`
   - `remodex-android/domain/src/main/kotlin/com/remodex/domain/usecase/CheckEntitlementsUseCase.kt:5-8`
   - `remodex-android/domain/src/main/kotlin/com/remodex/domain/usecase/ExecuteGitActionUseCase.kt:6-9`

Violations:
1. No production Kotlin file under `remodex-android/` imports `com.remodex.domain.usecase.*`.
2. The ViewModels continue to bypass available use cases and call repositories directly:
   - Pairing flow bypasses `PairWithQrCodeUseCase` / `CompleteOnboardingUseCase` in `QRScannerViewModel.kt:32-49`.
   - Billing flow bypasses `CheckEntitlementsUseCase` / `FetchBillingOfferingsUseCase` / `PurchaseBillingPackageUseCase` / `RestoreBillingPurchasesUseCase` in `PaywallViewModel.kt:20-35`.
   - Settings flow bypasses `ObserveSettingsUseCase` / `UpdateSettingsUseCase` in `SettingsViewModel.kt:22-49`.
   - Timeline flow bypasses `ObserveThreadsUseCase` / `CreateThreadUseCase` / `GetThreadUseCase` / `AddMessageUseCase` / `StopTurnUseCase` in `ContentViewModel.kt:23-38` and `TurnViewModel.kt:43-80`.
   - Git flow bypasses `GetGitStatusUseCase` / `ExecuteGitActionUseCase` in `GitActionsViewModel.kt:32-137`.

### 5. Error Handling
**FAIL**

Violations:
1. `GitActionsViewModel` still catches generic `Exception` in the UI layer and exposes `e.message` directly in `remodex-android/feature-timeline/src/main/java/com/remodex/service/git/GitActionsViewModel.kt:36-39`, `50-53`, `64-69`, `80-85`, `95-99`, `110-115`, and `126-132`.
2. `PaywallViewModel.fetchOfferings()` discards the `Result` from `BillingRepository.checkEntitlements()` even though the repository contract returns `Result<EntitlementStatus>` at `remodex-android/domain/src/main/kotlin/com/remodex/domain/repository/BillingRepository.kt:11`; the call is ignored in `remodex-android/feature-billing/src/main/java/com/remodex/ui/viewmodel/PaywallViewModel.kt:20-24`.
3. `SettingsViewModel.updateSettings()` discards the `Result<SettingsState>` returned by `SettingsRepository.updateSettings()` (`SettingsRepository.kt:22`) in `remodex-android/feature-settings/src/main/java/com/remodex/ui/viewmodel/SettingsViewModel.kt:44-49`.
4. `TurnViewModel.loadThread()` ignores the `Result<List<ThreadSummary>>` returned by `ThreadRepository.syncThreads()` (`ThreadRepository.kt:13`) in `remodex-android/feature-timeline/src/main/java/com/remodex/ui/viewmodel/TurnViewModel.kt:43-50`.
5. `TurnViewModel.stopGeneration()` ignores the `Result<Unit>` returned by `MessageRepository.stopTurn()` (`MessageRepository.kt:13`) in `remodex-android/feature-timeline/src/main/java/com/remodex/ui/viewmodel/TurnViewModel.kt:76-80`.

### 6. SOLID Compliance
**FAIL**

Dependency inversion violations:
1. Presentation classes depend on repository abstractions directly instead of use cases (`QRScannerViewModel.kt:21-25`, `PaywallViewModel.kt:14-16`, `SettingsViewModel.kt:18-20`, `ContentViewModel.kt:16-18`, `TurnViewModel.kt:19-22`, `GitActionsViewModel.kt:16-18`, `MainActivity.kt:33-46`).

Interface/abstraction leakage:
2. `PurchaseHost` exposes `val raw: Any` in `remodex-android/core-model/src/main/kotlin/com/remodex/core/model/BillingModels.kt:21-23`, and `BillingRepositoryImpl` assumes that `raw` is an Android `Activity` in `BillingRepositoryImpl.kt:30-33`. That weakens the abstraction boundary and couples the billing flow to a concrete platform object through an untyped escape hatch.

Single-responsibility pressure:
3. `GitActionsViewModel` owns multiple unrelated command paths (status, branches, commit, push, pull, checkout, create-branch) and also performs raw exception-to-string translation in the UI layer (`GitActionsViewModel.kt:32-137`). This is still a broad orchestration surface rather than a thin use-case-driven presenter.

## Conclusion
- [ ] APPROVE
- [x] REJECT

## Verdict
The post-fix Android codebase is **better than the original F2 audit**: the forbidden `feature-pairing -> :core-crypto` edge is gone, billing repository placement is corrected, and stop-turn wiring exists now. However, the architecture is still **not compliant enough to approve** because the presentation layer continues to bypass the use case layer, UI error handling still exposes raw exceptions and ignores `Result` contracts, and the billing abstraction still leaks an Android `Activity` requirement through a generic `Any` handle.
