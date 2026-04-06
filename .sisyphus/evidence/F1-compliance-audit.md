# F1: Plan Compliance Audit

## Summary
- Audit basis: 58 requirements total = 25 global requirements (Definition of Done, Must Have, Must NOT Have, Success Criteria) + 33 task acceptance criteria.
- Met: 19
- Partial: 28
- Missing: 11
- Evidence completeness: incomplete. Several required task artifacts are absent, and multiple plan TODOs remain unchecked.

## Detailed Findings

### Global Requirements
- [ ] Requirement: Definition of Done build/test commands succeed (`:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:connectedDebugAndroidTest`)
  - Status: MISSING
  - Evidence: `.sisyphus/evidence/F3-qa-execution.md:4-18`
  - Notes: `remodex-android/gradlew` is missing and system `gradle` is unavailable, so the plan's mandatory executable gates were not met.
- [ ] Requirement: Protocol/security/feature parity matrices are fully proven
  - Status: PARTIAL
  - Evidence: `remodex-android/PROTOCOL_PARITY.md:26-47`, `.sisyphus/evidence/F3-qa-execution.md:136-138`
  - Notes: protocol parity reference exists, but no full green parity matrix artifact exists across all required features.
- [ ] Requirement: Native Android UI with Jetpack Compose
  - Status: MET
  - Evidence: `remodex-android/ARCHITECTURE.md:119-145`
  - Notes: native Compose is documented and reflected by feature modules/screens.
- [ ] Requirement: Raw OkHttp-based WebSocket transport behind app-owned abstraction
  - Status: MET
  - Evidence: `remodex-android/core-network/src/main/java/com/remodex/network/RealtimeTransport.kt:7-30`, `remodex-android/core-network/src/main/java/com/remodex/network/OkHttpWebSocketClient.kt:22-142`
  - Notes: app-owned `RealtimeTransport` abstraction and raw OkHttp implementation exist.
- [ ] Requirement: WSS + certificate pinning support
  - Status: PARTIAL
  - Evidence: `remodex-android/core-network/src/main/java/com/remodex/network/CertificatePinning.kt:7-24`
  - Notes: support exists in code, but the required failure-path verification was not executed.
- [ ] Requirement: Ed25519 + X25519 + HKDF-SHA256 + AES-256-GCM
  - Status: MET
  - Evidence: `remodex-android/core-crypto/src/main/java/com/remodex/security/Ed25519X25519Engine.kt:38-215`
  - Notes: all required primitives are implemented.
- [ ] Requirement: Keystore-wrapped long-term secrets
  - Status: MET
  - Evidence: `remodex-android/core-crypto/src/main/java/com/remodex/security/SecureStore.kt:49-77`, `:183-199`
  - Notes: long-term identity private material is wrapped and recovery-aware.
- [ ] Requirement: SQLCipher-backed Room database
  - Status: PARTIAL
  - Evidence: `remodex-android/core-database/src/main/java/com/remodex/data/local/EncryptedDatabaseProvider.kt:21-30`, `:67-72`
  - Notes: SQLCipher-backed Room exists, but recovery currently deletes the database and uses `fallbackToDestructiveMigration`, which conflicts with safe-failure requirements.
- [ ] Requirement: Local DB is the UI source of truth
  - Status: PARTIAL
  - Evidence: `remodex-android/data-storage/src/main/java/com/remodex/data/storage/StorageRepositories.kt:37-47`, `:134-165`, `.sisyphus/evidence/F3-qa-execution.md:57-70`
  - Notes: repository flow is DB-backed, but some UI paths remain incomplete and stop/interrupt is not wired.
- [ ] Requirement: No Compose Multiplatform UI, no Scarlet dependency, no backend/protocol redesign
  - Status: MET
  - Evidence: `remodex-android/ARCHITECTURE.md:119-136`
  - Notes: documented architecture matches plan guardrails.
- [ ] Requirement: No direct UI binding to transient socket events
  - Status: PARTIAL
  - Evidence: `remodex-android/data-storage/src/main/java/com/remodex/data/storage/StorageRepositories.kt:37-47`, `:134-145`
  - Notes: repository pattern is correct, but incomplete UI/task wiring prevents full parity verification.
- [ ] Requirement: No raw private key exposure outside crypto boundary
  - Status: MET
  - Evidence: `remodex-android/core-crypto/src/main/java/com/remodex/security/Ed25519X25519Engine.kt:223-234`
  - Notes: signing is capability-based and uses `SecureStore` internally.
- [ ] Requirement: No push payload treated as authoritative state
  - Status: MET
  - Evidence: `.sisyphus/evidence/task-9-platform.txt:4-10`
  - Notes: notification routing exists, but authoritative state still flows through repositories/storage.
- [ ] Requirement: No secrets/session identifiers in logs
  - Status: PARTIAL
  - Evidence: `remodex-android/core-crypto/src/main/java/com/remodex/security/SecurityLog.kt:5-25`, `.sisyphus/evidence/task-3-crypto.txt:29-39`
  - Notes: redaction utilities exist, but Task 3 evidence explicitly records a plaintext session ID persistence concern and no end-to-end log audit artifact exists.
- [ ] Requirement: Pair/reconnect, protocol parity, encrypted persistence, UX parity, and final review wave all pass
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/F3-qa-execution.md:41-138`
  - Notes: several flows are only partial, and the plan's final completion conditions are not satisfied.

### Task 1: Lock Android Module Boundaries and Dependency Rules
- [ ] Requirement: Gradle settings/build files declare the agreed module graph and compile cleanly with no forbidden dependency edges
  - Status: PARTIAL
  - Evidence: `remodex-android/settings.gradle.kts:23-41`, `.sisyphus/evidence/task-1-module-graph.txt:3-29`
  - Notes: the module graph exists, but compile-clean verification was not executed. Evidence also contains an internal inconsistency (`17` vs `18` modules).
- [ ] Requirement: Static check or build convention prevents `domain` from depending on Android/framework code
  - Status: MET
  - Evidence: `remodex-android/domain/build.gradle.kts:12-54`
  - Notes: `verifyPureKotlinDomain` is implemented and wired into `compileKotlin` and `check`.
- [ ] Requirement: Architecture README/module contract doc exists and matches module graph
  - Status: MET
  - Evidence: `remodex-android/ARCHITECTURE.md:1-198`
  - Notes: the document exists and matches the declared modules.

### Task 2: Define Protocol Parity Contract and Fixture Suite
- [ ] Requirement: Fixture set covers normative message types and edge cases
  - Status: MET
  - Evidence: `remodex-android/domain/src/test/fixtures/*`, `remodex-android/PROTOCOL_PARITY.md:26-47`
  - Notes: fixtures exist for QR, trusted-session resolve, control messages, encrypted envelopes, JSON-RPC, and error codes.
- [ ] Requirement: Android tests fail if field names, transcript bytes, counters, or transcript bytes drift from fixtures
  - Status: MET
  - Evidence: `remodex-android/domain/src/test/kotlin/com/remodex/domain/protocol/HandshakeParityTest.kt:46-76`, `EncryptedEnvelopeParityTest.kt:38-53`, `RpcMessageParityTest.kt:33-71`
  - Notes: transcript, counter, nonce, alias, and canonical JSON checks are present.
- [ ] Requirement: A parity matrix maps each iOS/bridge contract to its Android implementation owner
  - Status: PARTIAL
  - Evidence: `remodex-android/PROTOCOL_PARITY.md:32-47`
  - Notes: the matrix maps contracts to Android artifacts, but not consistently to an implementation owner/module owner as requested.

### Task 3: Implement Core Crypto Boundary and Secret Lifecycle
- [ ] Requirement: All long-term secrets are stored via Keystore-wrapped blobs or non-exportable hardware-backed primitives
  - Status: MET
  - Evidence: `remodex-android/core-crypto/src/main/java/com/remodex/security/SecureStore.kt:49-77`, `:299-369`
  - Notes: long-term identity material is wrapped through Android Keystore.
- [ ] Requirement: AES-256-GCM implementation includes random IVs and authenticated metadata handling
  - Status: MET
  - Evidence: `remodex-android/core-crypto/src/main/java/com/remodex/security/Ed25519X25519Engine.kt:155-206`
  - Notes: 32-byte keys, 12-byte IVs, and AAD support are implemented.
- [ ] Requirement: Unit tests cover sign/verify, shared-secret derivation, transcript hashing, encryption/decryption, invalid tag rejection, and key invalidation recovery
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/task-3-crypto.txt:11-18`, `:41-52`
  - Notes: tests exist, but executable verification is environment-blocked.

### Task 4: Implement Encrypted Persistence and Authoritative Local State
- [ ] Requirement: Room schema covers threads, messages, change sets, settings-backed references, and queued actions required by parity scope
  - Status: MISSING
  - Evidence: `remodex-android/core-database/src/main/java/com/remodex/data/local/AppDatabase.kt:14-27`
  - Notes: only `ThreadEntity`, `MessageEntity`, and `ChangeSetEntity` are present; no queued-action or settings-reference entities were found.
- [ ] Requirement: SQLCipher passphrase is keystore-wrapped and recoverable only through approved secret lifecycle path
  - Status: PARTIAL
  - Evidence: `remodex-android/core-database/src/main/java/com/remodex/data/local/DatabasePassphraseStore.kt:21-55`, `EncryptedDatabaseProvider.kt:21-30`, `:51-72`
  - Notes: the passphrase is protected via `EncryptedSharedPreferences` + `MasterKey`, but recovery clears the passphrase and deletes the database, which conflicts with the plan's safe-recovery requirement.
- [ ] Requirement: Repository tests prove UI-facing flows come from DB-backed state updates, not direct network mutation
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/task-4-persistence.txt:14-27`, `remodex-android/data-storage/src/test/java/com/remodex/data/storage/FlowEmissionTest.kt`, `RepositoryAuthorityTest.kt`
  - Notes: tests exist and source design is correct, but they were not executed.

### Task 5: Implement App-Owned Realtime Transport and Session State Machine
- [ ] Requirement: OkHttp transport supports open/message/failure/close with explicit state transitions
  - Status: MET
  - Evidence: `remodex-android/core-network/src/main/java/com/remodex/network/RealtimeTransport.kt:15-30`, `OkHttpWebSocketClient.kt:40-141`
  - Notes: lifecycle callbacks and state transitions are present.
- [ ] Requirement: Heartbeat, reconnect, and resume behavior matches documented parity fixtures
  - Status: PARTIAL
  - Evidence: `remodex-android/core-network/src/main/java/com/remodex/network/OkHttpWebSocketClient.kt:75-91`, `ReconnectPolicy.kt:6-24`, `remodex-android/data-session/src/main/java/com/remodex/data/session/SessionRepositories.kt:422-452`
  - Notes: ping interval, jittered reconnect, resume-state sending, and replay cursor handling exist, but the required integration verification was not executed.
- [ ] Requirement: WSS and certificate pinning configuration are implemented with failure-path tests
  - Status: PARTIAL
  - Evidence: `remodex-android/core-network/src/main/java/com/remodex/network/CertificatePinning.kt:7-24`, `.sisyphus/evidence/task-5-transport.txt:13-34`
  - Notes: implementation and test files exist, but no executed failure-path evidence is present.

### Task 6: Implement Domain Use Cases and Repository Composition
- [ ] Requirement: Each major business operation has a dedicated use case with tests
  - Status: PARTIAL
  - Evidence: `remodex-android/domain/src/main/kotlin/com/remodex/domain/usecase/*.kt`, `.sisyphus/evidence/task-6-domain.txt:4-25`
  - Notes: many use cases exist, but notification routing is not represented as a dedicated use case and test execution is blocked.
- [ ] Requirement: Presentation consumes domain models and immutable UI state only
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/task-6-domain.txt:4-10`, `.sisyphus/evidence/F3-qa-execution.md:72-83`
  - Notes: domain model boundaries exist, but some presentation flows are still static/incomplete (notably settings).
- [ ] Requirement: Repository composition proves local storage remains source of truth while transport updates reconcile correctly
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/task-6-domain.txt:8-10`, `remodex-android/data-storage/src/main/java/com/remodex/data/storage/StorageRepositories.kt:37-47`, `:134-145`
  - Notes: composition exists, but proof is limited to unexecuted tests.

### Task 7: Implement Pairing, Identity Bootstrap, and Live Session Recovery
- [ ] Requirement: Fresh pair, trusted reconnect, expired QR, revoked session, and duplicate scan paths are all implemented and tested
  - Status: MISSING
  - Evidence: `remodex-android/data-session/src/main/java/com/remodex/data/session/SessionRepositories.kt:101-177`, `.sisyphus/evidence/task-7-pairing.txt:18-32`
  - Notes: expired/revoked paths exist, but duplicate-scan/trust-conflict handling is not wired, and tests were not executed.
- [ ] Requirement: Live session recovery after process death or background resume follows documented policy
  - Status: PARTIAL
  - Evidence: `remodex-android/data-session/src/main/java/com/remodex/data/session/SessionRepositories.kt:72-85`, `:240-243`
  - Notes: trusted reconnect exists, but no repository evidence proves process-death/background recovery policy.
- [ ] Requirement: All pairing/session identifiers are redacted from logs and evidence output
  - Status: PARTIAL
  - Evidence: `remodex-android/core-crypto/src/main/java/com/remodex/security/SecurityLog.kt:5-25`, `.sisyphus/evidence/task-3-crypto.txt:29-39`
  - Notes: redaction exists, but Task 3 review notes still identify session/trust-state handling concerns.
- [ ] Requirement: Do not persist trust before authenticated handshake completes
  - Status: MISSING
  - Evidence: `remodex-android/data-session/src/main/java/com/remodex/data/session/SessionRepositories.kt:119-154`
  - Notes: `bootstrapTrust()` persists relay session and trusted Mac registry immediately from QR validation, before any `secureReady` completion.

### Task 8: Implement Compose Screens with Existing Product-Parity UX
- [ ] Requirement: Navigation and screen-level interactions match the agreed parity matrix
  - Status: PARTIAL
  - Evidence: `bg_e542f492`, `.sisyphus/evidence/F3-qa-execution.md:72-83`
  - Notes: onboarding, QR, home, turn, and settings screens exist, but paywall is not routed and archived-list/image-preview/sidebar parity is incomplete.
- [ ] Requirement: Timeline renders from DB-backed state, supports streaming updates, and preserves stop/interrupt UX
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/F3-qa-execution.md:57-70`
  - Notes: DB-backed timeline behavior exists, but `TurnViewModel.stopGeneration()` is still empty, so stop/interrupt parity is incomplete.
- [ ] Requirement: Accessibility basics are covered
  - Status: PARTIAL
  - Evidence: `remodex-android/feature-settings/src/main/java/com/remodex/ui/screens/SettingsScreen.kt:25-81`, `bg_e542f492`
  - Notes: dark/light theming and some content descriptions exist, but no clear evidence was found for touch target guarantees or text-scaling resilience.
- [ ] Requirement: Task 8 evidence artifacts exist
  - Status: MISSING
  - Evidence: `bg_e542f492`
  - Notes: `.sisyphus/evidence/task-8-ui.png` and `.sisyphus/evidence/task-8-ui-error.txt` are missing.

### Task 9: Implement Platform Services: QR Camera, FCM, Biometrics, Haptics
- [ ] Requirement: QR scan succeeds on target device matrix and handles camera permission denial gracefully
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/task-9-platform.txt:4-41`, `bg_20e84c8e`
  - Notes: CameraX permission-state handling exists, but target-device matrix execution evidence is absent.
- [ ] Requirement: FCM registration, channel creation, notification tap routing, and background wake behavior are tested against Firebase sandbox or approved debug injector
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/task-9-platform.txt:4-41`, `bg_20e84c8e`
  - Notes: service/model wiring exists, but the required sandbox/debug-injector verification artifact was not found.
- [ ] Requirement: Biometrics and haptics work only in intended flows and degrade safely on unsupported devices
  - Status: MET
  - Evidence: `.sisyphus/evidence/task-9-platform.txt:4-28`, `bg_20e84c8e`
  - Notes: biometric availability mapping and no-op haptic degradation are present.
- [ ] Requirement: Task 9 evidence artifacts exist
  - Status: MISSING
  - Evidence: `.sisyphus/evidence/task-9-platform.txt:1-41`
  - Notes: the plan expects `.sisyphus/evidence/task-9-platform.png` and `.sisyphus/evidence/task-9-platform-error.txt`; neither exists.

### Task 10: Implement Billing and Entitlement Reconciliation
- [ ] Requirement: Offerings load, purchase completes, restore works, and entitlement-gated UI responds correctly using sandbox or approved fake gateway
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/task-10-billing.txt:4-43`, `bg_20e84c8e`
  - Notes: RevenueCat integration and fake-client tests exist, but execution evidence is absent and the task remains unchecked in the plan.
- [ ] Requirement: Purchase cancellation/failure/offline states are recoverable and correctly messaged
  - Status: PARTIAL
  - Evidence: `.sisyphus/evidence/task-10-billing.txt:9-13`, `:30-43`, `bg_20e84c8e`
  - Notes: error handling is implemented in code/tests, but no executed failure artifact is present.
- [ ] Requirement: Entitlement source of truth is explicit in code and tests
  - Status: MET
  - Evidence: `remodex-android/domain/src/main/kotlin/com/remodex/domain/repository/BillingRepository.kt:8-18`, `.sisyphus/evidence/task-10-billing.txt:4-13`
  - Notes: repository/state boundary is explicit.
- [ ] Requirement: Task 10 evidence artifacts exist
  - Status: MISSING
  - Evidence: `.sisyphus/evidence/task-10-billing.txt:1-43`
  - Notes: the plan expects `.sisyphus/evidence/task-10-billing.png` and `.sisyphus/evidence/task-10-billing-error.txt`; neither exists.

### Task 11: Implement Git Actions, End-to-End Parity, and Rollout Guardrails
- [ ] Requirement: Git status/commit/branch/log flows work through the Android app against the existing bridge contract
  - Status: MET
  - Evidence: `.sisyphus/evidence/task-11-git.txt:4-31`, `bg_20e84c8e`
  - Notes: git RPC parity and `cwd` scoping are implemented in code/tests.
- [ ] Requirement: Full parity matrix is green across transport, security, UI, platform, billing, and git features
  - Status: MISSING
  - Evidence: `.sisyphus/evidence/task-11-git.txt:33-42`, `bg_20e84c8e`
  - Notes: no full parity-matrix artifact was found, and Task 11 remains unchecked in the plan.
- [ ] Requirement: Rollout checklist includes device/API matrix, performance thresholds, and known-safe recovery flows
  - Status: MISSING
  - Evidence: `bg_20e84c8e`
  - Notes: no rollout checklist artifact was found in the repository.
- [ ] Requirement: Task 11 evidence artifacts exist
  - Status: MISSING
  - Evidence: `.sisyphus/evidence/task-11-git.txt:1-42`
  - Notes: the plan expects `.sisyphus/evidence/task-11-git.png` and `.sisyphus/evidence/task-11-git-error.txt`; neither exists.

## Key Compliance Failures
- `remodex-android/gradlew` is missing, so the plan's mandatory executable build/test gates were never satisfied.
- Task 4 persistence recovery currently deletes the database and allows destructive migration, which conflicts with the plan's safe-recovery requirement.
- Task 7 persists trust/session metadata before authenticated pairing completes.
- Task 8 is incomplete: missing routed screens, missing stop-turn wiring, and missing required evidence artifacts.
- Tasks 9-11 have implementation work, but required failure-path artifacts and rollout/parity evidence are incomplete or missing.

## Verdict
- [ ] APPROVE - All requirements met
- [x] REJECT - 11 requirements are missing, 28 are only partially met, and the plan's mandatory build/test/evidence gates are not satisfied.
