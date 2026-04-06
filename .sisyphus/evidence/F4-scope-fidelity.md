# F4: Scope Fidelity and Non-Regression

## Scope Verification
- Files Outside remodex-android/: 32 untracked files
- Modified iOS/Bridge Files: 0 tracked modifications, 0 untracked files in `CodexMobile/`, `phodex-bridge/`, or `relay/`
- New Modules: 18 declared in `remodex-android/settings.gradle.kts` (audit brief expected 17; Task 1 text itself enumerates 18)
- Total New Files: 240 untracked files inside `remodex-android/` (`217` source/config/docs-like files, `23` generated artifacts under `.gradle/` or `build/`)

## Scope Creep Detection
- [x] No unauthorized iOS changes
- [x] No unauthorized bridge changes
- [ ] No gold plating detected
- [ ] All TODOs within scope

### Findings
1. **Outside-scope file spillover exists.** The migration is not isolated to `remodex-android/`. In addition to expected `.sisyphus` plan/evidence files, the working tree includes root-level or tooling artifacts outside scope such as `.agents/`, `.factory/`, `.openhands/`, `ANDROID_MIGRATION_PLAN.md`, and `skills-lock.json`.
2. **Generated artifacts are present in the deliverable tree.** `remodex-android/.gradle/`, `remodex-android/build/`, and `remodex-android/core-model/build/` are untracked build outputs, not planned source deliverables.
3. **Forbidden Scarlet residue remains.** `remodex-android/gradle/libs.versions.toml` still declares `scarlet`, `scarlet-okhttp`, and `scarlet-lifecycle`, even though the plan explicitly says Scarlet must not be part of the final transport design.
4. **Task 8 is underdelivered.** `RenodexNavGraph.kt` wires only onboarding, scanner, home, turn, and settings routes. `PaywallScreen.kt` and `SecuritySettingsScreen.kt` exist but are not wired into app navigation, and no archived-list or image-preview UI implementation was found.
5. **Missing iOS-parity features are not documented.** Archived-thread storage support exists (`ThreadDao.getArchivedThreads()`), but no archived-list screen or image-preview screen was found, and no Android documentation records these omissions.
6. **Light abstraction bloat is present.** Several use cases and repository wrappers are one-line pass-through indirections (for example `SendMessageUseCase.kt`, `GetGitStatusUseCase.kt`, `GitRepositoryImpl.kt`) without additional business rules. This is not the main failure, but it is evidence of mild gold plating beyond the minimum required implementation.
7. **Protocol parity is documented as incomplete at runtime.** `PROTOCOL_PARITY.md` explicitly states the runtime transport classes have not yet been fully migrated to the canonical wire models. That keeps Task 2 artifacts strong, but it weakens the claim that final bridge protocol parity is fully closed.

## Boundary Check

### Task 1 Boundaries
- Expected: Module structure only
- Actual: Multi-module structure, top-level Android docs, and boundary checks are present. `settings.gradle.kts` declares 18 modules. This matches the explicit Task 1 list, but conflicts with the audit brief's "17 modules" expectation.
- Status: WITHIN

### Task 2 Boundaries
- Expected: Protocol contracts + fixtures
- Actual: `PROTOCOL_PARITY.md`, frozen fixtures under `domain/src/test/fixtures/`, and parity tests (`HandshakeParityTest.kt`, `EncryptedEnvelopeParityTest.kt`, `RpcMessageParityTest.kt`, `QrPayloadParityTest.kt`) are present.
- Status: WITHIN

### Task 3 Boundaries
- Expected: Crypto engine + Keystore
- Actual: `core-crypto` contains secure transport and keystore-backed identity/session primitives. Scope appears aligned to crypto/secret lifecycle work.
- Status: WITHIN

### Task 4 Boundaries
- Expected: Room + SQLCipher
- Actual: `core-database` and `data-storage` exist with Room entities/DAO flow and authoritative local-state plumbing. Scope appears aligned.
- Status: WITHIN

### Task 5 Boundaries
- Expected: WebSocket transport
- Actual: `core-network` uses OkHttp transport classes and `data-session` centralizes session lifecycle, but the version catalog still retains Scarlet entries forbidden by scope.
- Status: OVER

### Task 6 Boundaries
- Expected: Domain use cases
- Actual: Domain repository interfaces and use cases are present, but many are ultra-thin wrappers with little added behavior.
- Status: OVER

### Task 7 Boundaries
- Expected: Pairing flow
- Actual: Pairing screens, validation, reconnect, trust bootstrap, and biometric repair hooks are present in `feature-pairing` and `data-session`.
- Status: WITHIN

### Task 8 Boundaries
- Expected: Compose screens
- Actual: Onboarding, scanner, home, turn, and settings screens exist. However archived list and image preview screens were not found, and paywall/security screens are not connected in `RenodexNavGraph.kt`.
- Status: UNDER

### Task 9 Boundaries
- Expected: Platform services
- Actual: QR, notifications, biometrics, and haptics/platform plumbing exist across `feature-pairing`, `core-notifications`, and security helpers. No evidence of scope expansion beyond platform integrations.
- Status: WITHIN

### Task 10 Boundaries
- Expected: Billing integration
- Actual: Billing manager/client, repository adapter, paywall screen, and billing view model exist. Scope appears aligned.
- Status: WITHIN

### Task 11 Boundaries
- Expected: Git actions
- Actual: Git action service, repository, and protocol-parity tests exist and stay within Android-side orchestration.
- Status: WITHIN

## Scope Notes

### Files outside remodex-android/
- Expected audit artifacts: `.sisyphus/evidence/*`, `.sisyphus/notepads/*`, `.sisyphus/plans/*`
- Unexpected scope spillover:
  - `.agents/skills/android-clean-architecture/SKILL.md`
  - `.agents/skills/mobile-android-design/**`
  - `.factory/skills/android-clean-architecture`
  - `.factory/skills/mobile-android-design`
  - `.openhands/skills/android-clean-architecture`
  - `.openhands/skills/mobile-android-design`
  - `ANDROID_MIGRATION_PLAN.md`
  - `skills-lock.json`

### iOS / bridge non-regression
- `git status --short --untracked-files=no` returned no tracked modifications.
- No untracked files were found under `CodexMobile/`, `phodex-bridge/`, or `relay/`.
- Result: no direct iOS/bridge source regression was introduced in the current working tree.

### Git history hygiene
- Recent history does not show obvious `WIP` or `debug` commit messages in the last 30 commits.
- The working tree is not in a clean reviewable branch state, because the migration exists primarily as untracked files rather than a narrow committed diff.

## Verdict
- [ ] APPROVE - Scope maintained, no creep
- [x] REJECT - 6 scope violations found

The Android migration stays mostly inside the intended product area, but it does **not** fully satisfy the original scope-fidelity requirements. The main blockers are: outside-scope file spillover, generated artifact noise, stale Scarlet dependency declarations, underdelivered Compose parity (missing archived list and image preview, with paywall/security not wired into navigation), and unresolved protocol-parity caveats recorded in the Android docs.
