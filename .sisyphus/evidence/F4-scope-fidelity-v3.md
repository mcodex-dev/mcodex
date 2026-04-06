# F4: Scope Fidelity v3 (Re-run)

## Audit Basis
- Baseline counts below were captured **before** creating this v3 report file.
- Scope target: changes should stay inside `remodex-android/`, with no unauthorized iOS / bridge edits.

## File Count
- Files inside `remodex-android/`: **504**
- Files outside `remodex-android/`: **37**

### Outside `remodex-android/` breakdown
- `.sisyphus/evidence/*`: **31** files
- `.sisyphus/notepads/*`: **4** files
- `.sisyphus/plans/*`: **1** file
- `.sisyphus/boulder.json`: **1** file

## Key Verification

### 1. Scope spillover
- **FAIL** — work is still confined to `remodex-android/` plus `.sisyphus/`, but the outside set is **not limited to plan files**.
- No changed files were found under `CodexMobile/`, `phodex-bridge/`, or `relay/`.

### 2. Unauthorized iOS / Bridge changes
- **PASS** — no iOS, bridge, or relay paths appeared in the current working tree.

### 3. Generated artifact noise
- **FAIL** — `remodex-android/` includes **278** generated artifacts under `.gradle/`, `.kotlin/`, or `build/`.
- Source-like Android files account for the remaining **226** files.

### 4. Scarlet residue
- `remodex-android/gradle/libs.versions.toml`: **PASS** — no `scarlet` entries remain in the version catalog.
- Working tree residue: **FAIL** — stale generated Gradle accessors still exist under:
  - `remodex-android/.gradle/.../LibrariesForLibs$ScarletLibraryAccessors.class`
  - `remodex-android/.gradle/.../LibrariesForLibsInPluginsBlock$ScarletLibraryAccessors.class`

### 5. TODO scope
- **PASS** — no `TODO`, `FIXME`, or `HACK` markers were found in `remodex-android/` Kotlin/Gradle/XML/Markdown/TOML sources.
- Remaining `TODO` references are in `.sisyphus` planning/audit files, not Android production code.

### 6. Navigation / screen routing
- `RenodexNavGraph.kt` currently routes all discovered `*Screen.kt` files inside `remodex-android`:
  - `OnboardingScreen`
  - `QRScannerScreen`
  - `HomeScreen`
  - `TurnScreen`
  - `SettingsScreen`
  - `PaywallScreen`
  - `SecuritySettingsScreen`
- **PASS** for current screen routing.
- **FAIL** for full Task 8 parity scope: no archived-list screen or image-preview screen was found even though the migration plan calls for both.

## Module Boundary Check

### Task 1 — Module boundaries and dependency rules
- **WITHIN**
- `settings.gradle.kts` declares Android-only modules under `remodex-android/`.
- `domain/build.gradle.kts` includes an explicit forbidden-import verifier, and no Android / Compose / OkHttp imports were found in `domain/src/main`.

### Task 2 — Protocol parity contracts and fixtures
- **WITHIN**
- Protocol docs and parity artifacts remain inside `remodex-android/`.

### Task 3 — Crypto boundary
- **WITHIN**
- Crypto work is isolated to `core-crypto` and related Android-side test files.

### Task 4 — Persistence and authoritative local state
- **WITHIN**
- Database/storage work stays inside `core-database` and `data-storage`.

### Task 5 — Transport
- **WITHIN, WITH RESIDUE**
- Transport work stays in Android modules, but stale Scarlet-generated cache files remain in `.gradle/`.

### Task 6 — Domain/use-case layer
- **WITHIN, WITH GOLD-PLATING CONCERN**
- Scope stays inside `domain/` and Android data modules.
- Mild abstraction bloat remains: examples include one-line pass-through use cases such as `SendMessageUseCase.kt`, `GetGitStatusUseCase.kt`, and `ExecuteGitActionUseCase.kt`, plus duplicated pass-through methods in `data-git/GitRepositoryImpl.kt`.

### Task 7 — Pairing/session flows
- **WITHIN**
- Pairing and session files remain isolated to Android modules.

### Task 8 — Compose UI
- **UNDER**
- Current routed screens are wired, but archived-list and image-preview UI deliverables were not found.

### Task 9 — Platform services
- **WITHIN**
- Notifications, security, manifest, and Android resource integrations stay inside `remodex-android/`.

### Task 10 — Billing
- **WITHIN**
- Billing work remains inside `core-billing`, `data-billing`, `feature-billing`, and app wiring.

### Task 11 — Git actions
- **WITHIN**
- Git-related work remains in Android domain/data/service modules only.

## Verdict
- [ ] APPROVE
- [x] REJECT

## Scope Violations
1. Files outside `remodex-android/` are **not limited to `.sisyphus` plan files**; evidence, notepad, and boulder files are also present.
2. The Android tree contains **278 generated artifacts**, so the deliverable is not cleanly scoped to source/config/docs.
3. Scarlet is removed from `libs.versions.toml`, but stale generated `ScarletLibraryAccessors` files still remain in the Android Gradle cache.
4. Mild gold plating persists through pass-through use cases and redundant repository surface area.
5. Task 8 remains underdelivered because archived-list and image-preview screens were not found.

## Final Assessment
The migration remains contained to Android work plus `.sisyphus`, and there are **no unauthorized iOS or bridge changes**. However, the stricter F4 scope-fidelity standard still fails because outside-of-scope support artifacts extend beyond plan files, generated Android build/cache artifacts are present, Scarlet residue remains in Gradle-generated files, and the UI scope is still incomplete relative to the migration plan.
