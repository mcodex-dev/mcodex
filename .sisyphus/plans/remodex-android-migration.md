# Remodex Android Migration

## TL;DR
> **Summary**: Build a native Android client for Remodex using Jetpack Compose, Clean Architecture, raw OkHttp WebSocket transport, and Keystore-backed cryptography with strict protocol parity to the existing iOS/bridge stack.
> **Deliverables**:
> - Native Android multi-module architecture and feature shells
> - Protocol-parity transport, crypto, persistence, and platform integrations
> - Compose UI for onboarding, pairing, home/timeline, turn, settings, and paywall
> - Billing, notifications, biometrics, and git action support
> **Effort**: XL
> **Parallel**: YES - 3 waves
> **Critical Path**: 1 → 2 → 3 → 4 → 7 → 8 → 9 → F1-F4

## Context
### Original Request
Migrate Remodex to Android and confirm the technical direction is best practice before doing more implementation work.

### Interview Summary
- The user wants the plan first, not more coding.
- The app must remain interoperable with the existing iOS app and local bridge/relay model.
- Deep research was explicitly requested to validate whether native Android + Jetpack Compose is the right choice.

### Metis Review (gaps addressed)
- Make **interop parity** the first-class acceptance target before module implementation.
- Avoid UX redesign during migration; match current behavior first.
- Encode explicit guardrails for keystore invalidation, push trust boundaries, replay handling, and local-state authority.

## Work Objectives
### Core Objective
Ship a native Android Remodex client that matches the current iOS/bridge behavior for pairing, encrypted transport, timeline interaction, notifications, billing, and privileged actions without requiring backend or protocol redesign.

### Deliverables
- Android app architecture with strict module boundaries
- Protocol contract fixtures and parity tests against existing wire behavior
- Keystore-wrapped identity/session secret handling and encrypted local persistence
- Reliable realtime transport with reconnect, heartbeat, resume, and replay safeguards
- Compose UI matching current product flows
- Platform integrations: QR scan, FCM, biometrics, haptics
- Billing and git action workflows

### Definition of Done (verifiable conditions with commands)
- `./gradlew :app:assembleDebug` succeeds
- `./gradlew :app:testDebugUnitTest` succeeds
- `./gradlew :app:connectedDebugAndroidTest` succeeds on designated device/emulator matrix
- Contract/parity tests prove Android encodes/decodes the same secure handshake and envelope formats as existing iOS/bridge fixtures
- Security tests verify keystore invalidation, replay rejection, encrypted DB open, and log redaction behavior
- Feature parity matrix is fully checked for QR pair, reconnect, timeline rendering, stop/interrupt, notifications, billing, biometrics, and git actions

### Must Have
- Native Android UI with Jetpack Compose
- Raw OkHttp-based WebSocket transport behind app-owned abstraction
- WSS + certificate pinning support
- Ed25519 + X25519 + HKDF-SHA256 + AES-256-GCM
- Keystore-wrapped long-term secrets
- SQLCipher-backed Room database
- Local DB as UI source of truth

### Must NOT Have
- No Compose Multiplatform UI in this migration
- No Scarlet dependency in the final transport design
- No direct UI binding to transient socket events
- No raw private key exposure outside crypto boundary
- No push payload treated as authoritative state
- No secrets/session identifiers in logs
- No backend/protocol redesign unless explicitly approved later

## Verification Strategy
> ZERO HUMAN INTERVENTION - all verification is agent-executed.
- Test decision: tests-after with unit + integration + instrumented UI tests
- QA policy: Every task includes executable scenarios and artifact evidence
- Evidence: `.sisyphus/evidence/task-{N}-{slug}.{ext}`

## Execution Strategy
### Parallel Execution Waves
> Target: 5-8 tasks per wave. <3 per wave (except final) = under-splitting.

Wave 1: foundation contracts, architecture, crypto, transport skeleton, persistence foundation

Wave 2: repositories, pairing/session flows, UI shell, platform services

Wave 3: billing, git actions, parity hardening, end-to-end validation

### Dependency Matrix (full, all tasks)
- 1 blocks 2, 3, 4, 5, 6, 7
- 2 blocks 3, 5, 7, 8, 10, 11
- 3 blocks 5, 7, 8, 10, 11
- 4 blocks 6, 7, 8, 9, 10, 11
- 5 blocks 7, 8, 10, 11
- 6 blocks 8, 9, 11
- 7 blocks 8, 10, 11
- 8 blocks 10, 11
- 9 blocks 11
- 10 blocks 11

### Agent Dispatch Summary
- Wave 1 → 5 tasks → unspecified-high / ultrabrain / deep
- Wave 2 → 4 tasks → unspecified-high / visual-engineering / deep
- Wave 3 → 2 tasks → unspecified-high / deep

## TODOs
> Implementation + Test = ONE task. Never separate.

- [x] 1. Lock Android Module Boundaries and Dependency Rules

  **What to do**: Restructure the Android app into `app`, `core-model`, `core-crypto`, `core-network`, `core-database`, `core-notifications`, `core-billing`, `core-ui`, `domain`, `data-auth`, `data-session`, `data-storage`, `data-git`, and feature modules for pairing, timeline, settings, billing, and security. Define dependency rules so `domain` stays pure Kotlin and platform code is isolated.
  **Must NOT do**: Do not leave security, networking, and UI logic mixed in a single module tree. Do not let `domain` import Android, Room, OkHttp, or Compose types.

  **Recommended Agent Profile**:
  - Category: `unspecified-high` - Reason: architecture refactor with explicit boundaries
  - Skills: [`android-clean-architecture`] - enforce dependency inversion and module layout
  - Omitted: [`mobile-android-design`] - UI details are not the main risk in this task

  **Parallelization**: Can Parallel: NO | Wave 1 | Blocks: 2,3,4,5,6,7 | Blocked By: none

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService.swift` - current mixed responsibility to split
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+Connection.swift` - transport responsibilities currently intertwined with app state
  - External: `https://developer.android.com/topic/architecture` - Android layered architecture baseline
  - External: `https://kotlinlang.org/docs/multiplatform/multiplatform-reasons-to-try.html` - shared-logic vs native-UI tradeoff rationale

  **Acceptance Criteria**:
  - [ ] Gradle settings/build files declare the agreed module graph and compile cleanly with no forbidden dependency edges
  - [ ] Static check or build convention prevents `domain` from depending on Android/framework code
  - [ ] Architecture README or module contract doc exists inside Android project and matches actual module graph

  **QA Scenarios**:
  ```
  Scenario: Module graph validates
    Tool: Bash
    Steps: Run `./gradlew projects` and `./gradlew :app:assembleDebug`
    Expected: All declared modules resolve and app builds without cyclic dependency errors
    Evidence: .sisyphus/evidence/task-1-module-graph.txt

  Scenario: Forbidden dependency regression
    Tool: Bash
    Steps: Run `! grep -R "^import android\\.|^import androidx\\.|^import okhttp3\\.|^import androidx.compose\\." remodex-android/domain/src/main/kotlin` and fail if any match is returned
    Expected: Build fails if domain imports Android/Compose/Room/OkHttp symbols
    Evidence: .sisyphus/evidence/task-1-module-graph-error.txt
  ```

  **Commit**: NO | Message: `chore(android): establish clean architecture modules` | Files: `remodex-android/**`

- [x] 2. Define Protocol Parity Contract and Fixture Suite

  **What to do**: Extract and freeze the normative wire contracts Android must match: QR payload, trusted-session resolve request/response, control messages (`clientHello`, `serverHello`, `clientAuth`, `secureReady`, `resumeState`), encrypted envelope shape, sender/counter semantics, and event aliases. Add fixture files and parity tests that compare Android encoding/decoding against captured iOS/bridge examples.
  **Must NOT do**: Do not infer protocol behavior from partial Android code. Do not silently normalize or rename fields without a documented parity rule.

  **Recommended Agent Profile**:
  - Category: `deep` - Reason: protocol correctness is the highest interop risk
  - Skills: [`api-security-best-practices`] - preserve trust boundaries while documenting contracts
  - Omitted: [`android-clean-architecture`] - this is contract extraction, not module design

  **Parallelization**: Can Parallel: NO | Wave 1 | Blocks: 3,5,7,8,10,11 | Blocked By: 1

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Services/CodexSecureTransportModels.swift` - canonical secure models
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+SecureTransport.swift` - iPhone handshake/envelope behavior
  - Pattern: `phodex-bridge/src/secure-transport.js` - bridge-side contract
  - Pattern: `relay/server.js` - trusted-session resolve route
  - Pattern: `CodexMobile/CodexMobile/Models/RPCMessage.swift` - JSON-RPC envelope

  **Acceptance Criteria**:
  - [ ] Fixture set covers all normative message types and edge cases called out by Metis/Oracle
  - [ ] Android tests fail if any field names, byte ordering, counters, or transcript bytes drift from fixtures
  - [ ] A parity matrix maps each iOS/bridge contract to its Android implementation owner

  **QA Scenarios**:
  ```
  Scenario: Contract fixture decode/encode parity
    Tool: Bash
    Steps: Run `./gradlew :app:testDebugUnitTest --tests '*ProtocolParity*'`
    Expected: All fixtures round-trip exactly and byte-level transcript tests pass
    Evidence: .sisyphus/evidence/task-2-protocol-parity.txt

  Scenario: Replay/counter mismatch fixture
    Tool: Bash
    Steps: Run test case for duplicate or stale envelope counter
    Expected: Android rejects stale envelope and emits expected error/result state
    Evidence: .sisyphus/evidence/task-2-protocol-parity-error.txt
  ```

  **Commit**: NO | Message: `test(android): add protocol parity fixtures` | Files: `remodex-android/**`

- [x] 3. Implement Core Crypto Boundary and Secret Lifecycle

  **What to do**: Build `core-crypto` around Keystore-wrapped long-term keys, Ed25519 signing, X25519 ECDH, HKDF-SHA256, AES-256-GCM with AAD, secure random, transcript hashing, and key invalidation/recovery handling. Use capabilities/interfaces so other modules never handle raw long-term private keys directly.
  **Must NOT do**: Do not store raw long-term private keys in plain prefs/files/DB. Do not omit keystore invalidation recovery, biometric enrollment change handling, or log redaction.

  **Recommended Agent Profile**:
  - Category: `unspecified-high` - Reason: security-critical Android implementation
  - Skills: [`api-security-best-practices`, `owasp-security`] - keystore, secret handling, logging guardrails
  - Omitted: [`mobile-android-design`] - not UI work

  **Parallelization**: Can Parallel: YES | Wave 1 | Blocks: 5,7,8,10,11 | Blocked By: 1,2

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Services/SecureStore.swift` - keychain storage behavior to mirror semantically
  - Pattern: `CodexMobile/CodexMobile/Services/CodexMessagePersistence.swift` - encrypted at-rest history expectations
  - External: `https://developer.android.com/privacy-and-security/keystore` - keystore guidance
  - External: `https://developer.android.com/privacy-and-security/security-best-practices` - Android security guardrails

  **Acceptance Criteria**:
  - [ ] All long-term secrets are stored via Keystore-wrapped blobs or non-exportable hardware-backed primitives
  - [ ] AES-256-GCM implementation includes random IVs and authenticated metadata handling
  - [ ] Unit tests cover sign/verify, shared-secret derivation, transcript hashing, encryption/decryption, invalid tag rejection, and key invalidation recovery

  **QA Scenarios**:
  ```
  Scenario: Crypto happy path
    Tool: Bash
    Steps: Run `./gradlew :app:testDebugUnitTest --tests '*Crypto*'`
    Expected: Ed25519 verify, X25519 shared secret, HKDF, and AES-GCM tests all pass
    Evidence: .sisyphus/evidence/task-3-crypto.txt

  Scenario: Keystore invalidation / corrupted wrapped key
    Tool: Bash
    Steps: Run dedicated invalidation/corruption tests
    Expected: App enters recovery flow without leaking secret material or crashing process
    Evidence: .sisyphus/evidence/task-3-crypto-error.txt
  ```

  **Commit**: NO | Message: `feat(android): implement crypto boundary` | Files: `remodex-android/**`

- [x] 4. Implement Encrypted Persistence and Authoritative Local State

  **What to do**: Build `core-database` and `data-storage` using Room + SQLCipher, DataStore for non-secret prefs, and encrypted file persistence for history/export artifacts as needed. Make local persistence the only source of truth for UI rendering; socket events must flow through repositories into storage before reaching Compose state.
  **Must NOT do**: Do not let UI render directly from transient network callbacks. Do not persist secrets in DataStore or unencrypted SharedPreferences.

  **Recommended Agent Profile**:
  - Category: `unspecified-high` - Reason: persistence, migration, and encryption interplay
  - Skills: [`android-clean-architecture`, `api-security-best-practices`] - repository ownership and encrypted local storage
  - Omitted: [`mobile-android-design`] - no UI design emphasis here

  **Parallelization**: Can Parallel: YES | Wave 1 | Blocks: 6,7,8,9,10,11 | Blocked By: 1

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Models/CodexThread.swift` - thread model semantics
  - Pattern: `CodexMobile/CodexMobile/Models/CodexMessage.swift` - message model semantics
  - Pattern: `CodexMobile/CodexMobile/Services/AIChangeSetPersistence.swift` - change-set persistence expectations
  - External: `https://proandroiddev.com/how-to-encrypt-your-room-database-in-android-using-sqlcipher-0bce78328bd6` - SQLCipher with Room

  **Acceptance Criteria**:
  - [ ] Room schema covers threads, messages, change sets, settings-backed references, and queued actions required by parity scope
  - [ ] SQLCipher passphrase is keystore-wrapped and recoverable only through approved secret lifecycle path
  - [ ] Repository tests prove UI-facing flows come from DB-backed state updates, not direct network mutation

  **QA Scenarios**:
  ```
  Scenario: Encrypted DB opens and persists timeline
    Tool: Bash
    Steps: Run `./gradlew :app:testDebugUnitTest --tests '*Repository*'`
    Expected: Repositories persist data, reload it, and expose state via Flow from DB
    Evidence: .sisyphus/evidence/task-4-persistence.txt

  Scenario: Wrong/corrupted DB key
    Tool: Bash
    Steps: Run SQLCipher open failure test
    Expected: Failure is surfaced via recovery path; app does not silently recreate data-loss state
    Evidence: .sisyphus/evidence/task-4-persistence-error.txt
  ```

  **Commit**: NO | Message: `feat(android): add encrypted persistence layer` | Files: `remodex-android/**`

- [x] 5. Implement App-Owned Realtime Transport and Session State Machine

  **What to do**: Build a raw OkHttp WebSocket transport behind a `RealtimeTransport` interface with explicit connection states, heartbeat/ping, reconnect backoff with jitter, auth/session resume hooks, trusted-session resolve flow, inbound/outbound framing, and replay/ack handling. Keep transport lifecycle centralized in `data-session`.
  **Must NOT do**: Do not use Scarlet. Do not let individual screens own WebSocket lifecycle. Do not trust push payload contents as session state.

  **Recommended Agent Profile**:
  - Category: `deep` - Reason: protocol + lifecycle + reconnect correctness
  - Skills: [`api-security-best-practices`] - WSS, pinning, replay, handshake boundaries
  - Omitted: [`android-clean-architecture`] - architecture is already set; transport correctness dominates

  **Parallelization**: Can Parallel: YES | Wave 1 | Blocks: 7,8,10,11 | Blocked By: 1,2,3

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+Transport.swift` - framing and receive/send loops
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+Connection.swift` - reconnect policy and close-code handling
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+Incoming.swift` - inbound routing expectations
  - External: `https://square.github.io/okhttp/` - transport foundation
  - External: `https://aws.amazon.com/blogs/architecture/exponential-backoff-and-jitter/` - reconnect strategy

  **Acceptance Criteria**:
  - [ ] OkHttp transport supports open/message/failure/close with explicit state machine transitions
  - [ ] Heartbeat, reconnect, and resume behavior matches documented parity fixtures
  - [ ] WSS and certificate pinning configuration are implemented with failure-path tests

  **QA Scenarios**:
  ```
  Scenario: Reconnect and resume
    Tool: Bash
    Steps: Run integration tests against mocked relay/bridge transport fixture server
    Expected: Client reconnects with jittered backoff, resumes correctly, and avoids duplicate message delivery
    Evidence: .sisyphus/evidence/task-5-transport.txt

  Scenario: TLS/pinning failure
    Tool: Bash
    Steps: Run integration test against bad cert or mismatched pin fixture
    Expected: Connection is rejected, error surfaced, and no insecure fallback occurs
    Evidence: .sisyphus/evidence/task-5-transport-error.txt
  ```

  **Commit**: NO | Message: `feat(android): implement realtime transport` | Files: `remodex-android/**`

- [x] 6. Implement Domain Use Cases and Repository Composition

  **What to do**: Add pure domain models, repository interfaces, and use cases for pairing, session observe/resume, timeline observe, send message, stop turn, sync threads, notification routing, entitlement checks, and git actions. Compose repositories from storage + transport + platform services.
  **Must NOT do**: Do not place business rules in ViewModels or Composables. Do not expose DTOs/entities directly to presentation.

  **Recommended Agent Profile**:
  - Category: `unspecified-high` - Reason: cleanly composing app behavior from multiple layers
  - Skills: [`android-clean-architecture`] - use cases and repository boundaries
  - Omitted: [`mobile-android-design`] - not UI-focused

  **Parallelization**: Can Parallel: YES | Wave 2 | Blocks: 8,9,10,11 | Blocked By: 4

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+Messages.swift` - message send/update behavior to preserve
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+Helpers.swift` - thread rename/fork routing expectations
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+RuntimeConfig.swift` - runtime setting semantics

  **Acceptance Criteria**:
  - [ ] Each major business operation has a dedicated use case with tests
  - [ ] Presentation consumes domain models and immutable UI state only
  - [ ] Repository composition proves local storage remains source of truth while transport updates reconcile correctly

  **QA Scenarios**:
  ```
  Scenario: Domain flow happy path
    Tool: Bash
    Steps: Run `./gradlew :app:testDebugUnitTest --tests '*UseCase*'`
    Expected: Use cases return correct state transitions for pairing, messaging, settings, and git flows
    Evidence: .sisyphus/evidence/task-6-domain.txt

  Scenario: Repository conflict/reconcile path
    Tool: Bash
    Steps: Run tests with out-of-order transport events and local queued actions
    Expected: Repository resolves to authoritative local state without duplicate or missing rows
    Evidence: .sisyphus/evidence/task-6-domain-error.txt
  ```

  **Commit**: NO | Message: `feat(android): add domain and repository layer` | Files: `remodex-android/**`

- [x] 7. Implement Pairing, Identity Bootstrap, and Live Session Recovery

  **What to do**: Build the pairing feature end-to-end: QR scan, payload validation, trust bootstrap, secure handshake, trusted-session resolve, reconnect from saved identity, keystore invalidation recovery, expired QR handling, duplicate scan handling, and session revocation/re-pair UX.
  **Must NOT do**: Do not accept expired or malformed QR payloads. Do not silently replace existing trust records without explicit policy. Do not continue after keystore invalidation without recovery UX.

  **Recommended Agent Profile**:
  - Category: `deep` - Reason: complex cross-layer state machine with security implications
  - Skills: [`api-security-best-practices`, `mobile-android-design`] - secure flow + Android UX fit
  - Omitted: [`android-clean-architecture`] - architecture already decided

  **Parallelization**: Can Parallel: YES | Wave 2 | Blocks: 8,10,11 | Blocked By: 2,3,4,5

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Views/QRScannerView.swift` - current pairing scan UX
  - Pattern: `CodexMobile/CodexMobile/Views/QRScannerPairingValidator.swift` - validation requirements
  - Pattern: `CodexMobile/CodexMobile/Views/Home/ContentViewModel.swift` - reconnect decision flow
  - Pattern: `relay/relay.js` - trusted-session resolve behavior

  **Acceptance Criteria**:
  - [ ] Fresh pair, trusted reconnect, expired QR, revoked session, and duplicate scan paths are all implemented and tested
  - [ ] Live session recovery after process death or background resume follows documented policy
  - [ ] All pairing/session identifiers are redacted from logs and evidence output

  **QA Scenarios**:
  ```
  Scenario: Fresh pair success
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.PairingHappyPathTest`; inject fixture QR via test harness/deeplink or `adb shell am start -n com.remodex.debug/.MainActivity --es fixture_qr valid_pair_payload`; capture screenshot with `adb exec-out screencap -p > .sisyphus/evidence/task-7-pairing.png`
    Expected: Session establishes, trust state persists, and app lands in timeline/home state
    Evidence: .sisyphus/evidence/task-7-pairing.png

  Scenario: Expired QR / revoked session
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.PairingFailurePathTest`; inject expired/revoked fixture QR through the same harness
    Expected: Flow rejects with explicit recovery UI and does not persist invalid trust state
    Evidence: .sisyphus/evidence/task-7-pairing-error.txt
  ```

  **Commit**: NO | Message: `feat(android): implement secure pairing flow` | Files: `remodex-android/**`

- [ ] 8. Implement Compose Screens with Existing Product-Parity UX

  **What to do**: Build onboarding, home/sidebar, thread/timeline, turn composer, settings, archived list, image preview, and paywall screens in native Jetpack Compose. Match current Remodex behavior and IA before redesign. Use MVVM broadly, but reducer-style state machines inside pairing/timeline/purchase flows where event density warrants it.
  **Must NOT do**: Do not redesign navigation or invent new UX during parity pass. Do not let Composables hold business-critical state or own connection logic.

  **Recommended Agent Profile**:
  - Category: `visual-engineering` - Reason: Android-first UI implementation with parity constraints
  - Skills: [`mobile-android-design`] - Material 3, adaptive Compose, navigation patterns
  - Omitted: [`frontend-design`] - preserve current product structure rather than inventing a new visual system

  **Parallelization**: Can Parallel: YES | Wave 2 | Blocks: 10,11 | Blocked By: 2,4,5,6,7

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Views/Turn/TurnView.swift` - turn screen behavior to mirror
  - Pattern: `CodexMobile/CodexMobile/Views/Sidebar/SidebarThreadListView.swift` - sidebar grouping/collapse semantics
  - Pattern: `CodexMobile/CodexMobile/Views/SettingsView.swift` - settings scope
  - Pattern: `CodexMobile/CodexMobile/Views/Payments/RevenueCatPaywallView.swift` - paywall content and package presentation

  **Acceptance Criteria**:
  - [ ] Navigation and screen-level interactions match the agreed parity matrix
  - [ ] Timeline renders from DB-backed state, supports streaming updates, and preserves stop/interrupt UX
  - [ ] Accessibility basics are covered: content descriptions, touch targets, text scaling resilience, and dark/light theme support

  **QA Scenarios**:
  ```
  Scenario: Main user journey
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.MainUserJourneyTest`; capture screenshots with `adb exec-out screencap -p > .sisyphus/evidence/task-8-ui.png`
    Expected: Pair → open thread → send message → stream response → interrupt → open settings all pass in one Espresso/UIAutomator suite without crashes
    Evidence: .sisyphus/evidence/task-8-ui.png

  Scenario: Late event and timeline reconciliation
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.TimelineReconciliationTest`
    Expected: Injected out-of-order updates reconcile into existing rows without duplicates, phantom entries, or flattened timeline ordering
    Evidence: .sisyphus/evidence/task-8-ui-error.txt
  ```

  **Commit**: NO | Message: `feat(android): build parity compose screens` | Files: `remodex-android/**`

- [x] 9. Implement Platform Services: QR Camera, FCM, Biometrics, Haptics

  **What to do**: Wire CameraX + ML Kit for QR scan, FCM service and notification channels, biometric unlock gating for approved security-sensitive paths, and haptic feedback mapped to current iOS interactions. Define clear background/foreground behavior and notification tap routing. If Firebase project credentials are unavailable in execution, provide a debug-only notification injector/test double that reuses the exact production payload schema for automated QA.
  **Must NOT do**: Do not rely on push payload data as authoritative app state. Do not block app startup on biometrics unless explicitly specified for a flow.

  **Recommended Agent Profile**:
  - Category: `unspecified-high` - Reason: multiple Android platform APIs with lifecycle edges
  - Skills: [`mobile-android-design`, `api-security-best-practices`] - platform UX + biometric/security boundaries
  - Omitted: [`android-clean-architecture`] - feature integration task, not architecture design

  **Parallelization**: Can Parallel: YES | Wave 2 | Blocks: 11 | Blocked By: 4,6

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+Notifications.swift` - notification semantics
  - Pattern: `CodexMobile/CodexMobile/Services/HapticFeedback.swift` - current haptic event set
  - Pattern: `CodexMobile/CodexMobile/Services/LocalNetworkAuthorization.swift` - local-network prompt semantics to mirror where applicable
  - External: `https://developer.android.com/training/camerax`
  - External: `https://firebase.google.com/docs/cloud-messaging`
  - External: `https://developer.android.com/training/sign-in/biometric-auth`

  **Acceptance Criteria**:
  - [ ] QR scan succeeds on target device matrix and handles camera permission denial gracefully
  - [ ] FCM registration, channel creation, notification tap routing, and background wake behaviors are tested against either real Firebase sandbox config or an approved debug payload injector
  - [ ] Biometrics and haptics work only in the intended flows and degrade safely on unsupported devices

  **QA Scenarios**:
  ```
  Scenario: QR and notification happy path
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.PlatformHappyPathTest`; if Firebase sandbox config is absent, inject a notification via debug receiver/service using `adb shell am broadcast ...` with the production payload shape; capture screenshot with `adb exec-out screencap -p > .sisyphus/evidence/task-9-platform.png`
    Expected: QR scan succeeds, notification appears in the correct channel, and tapping routes to the intended thread/turn view
    Evidence: .sisyphus/evidence/task-9-platform.png

  Scenario: Permission/biometric denial
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.PermissionAndBiometricDenialTest`
    Expected: Camera or biometric denial results in recoverable UI, no dead-end flow, and no crash
    Evidence: .sisyphus/evidence/task-9-platform-error.txt
  ```

  **Commit**: NO | Message: `feat(android): add platform integrations` | Files: `remodex-android/**`

- [ ] 10. Implement Billing and Entitlement Reconciliation

  **What to do**: Add Play Billing via RevenueCat Android SDK, mirror the current paywall/package selection UX, persist entitlement state via repository, and define the authoritative entitlement-check path. Encode restore flow, purchase interruption, offline entitlement display, and post-purchase UI refresh. If RevenueCat/Play sandbox credentials are unavailable during execution, provide an interface-backed fake billing gateway for automated QA and reserve live sandbox verification as a gated follow-up step.
  **Must NOT do**: Do not trust only transient client callback state without reconciliation. Do not make billing completion unblock all features before entitlement refresh resolves.

  **Recommended Agent Profile**:
  - Category: `unspecified-high` - Reason: external SDK + state reconciliation + UI update flow
  - Skills: [`mobile-android-design`] - paywall and purchase UX parity
  - Omitted: [`api-security-best-practices`] - billing is not the primary security driver here

  **Parallelization**: Can Parallel: YES | Wave 3 | Blocks: 11 | Blocked By: 2,3,5,6,7,8

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Services/Payments/SubscriptionService.swift` - current subscription state flow
  - Pattern: `CodexMobile/CodexMobile/Views/Payments/RevenueCatPaywallView.swift` - paywall structure
  - Pattern: `CodexMobile/CodexMobile/Views/Payments/SubscriptionGateView.swift` - entitlement gating expectations

  **Acceptance Criteria**:
  - [ ] Offerings load, purchase completes, restore works, and entitlement-gated UI responds correctly using either live sandbox credentials or the approved fake billing gateway
  - [ ] Purchase cancellation/failure/offline states are recoverable and correctly messaged
  - [ ] Entitlement source of truth is explicit in code and tests

  **QA Scenarios**:
  ```
  Scenario: Successful purchase and unlock
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.BillingSuccessTest`; use RevenueCat sandbox if credentials exist, otherwise switch test build to fake billing gateway; capture screenshot with `adb exec-out screencap -p > .sisyphus/evidence/task-10-billing.png`
    Expected: Purchase flow succeeds, entitlement refreshes, and gated feature unlocks without app restart
    Evidence: .sisyphus/evidence/task-10-billing.png

  Scenario: Cancel or failed purchase
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.BillingFailureTest`
    Expected: Paywall stays stable, failure/cancel message is shown, and no false entitlement unlock occurs
    Evidence: .sisyphus/evidence/task-10-billing-error.txt
  ```

  **Commit**: NO | Message: `feat(android): integrate billing and entitlements` | Files: `remodex-android/**`

- [ ] 11. Implement Git Actions, End-to-End Parity, and Rollout Guardrails

  **What to do**: Add git action orchestration through the existing bridge contract, isolate git work off UI/transport threads, implement parity matrix checks, and harden rollout gates for protocol correctness, performance, and device coverage. Include stop/interrupt behavior, queued action recovery, and privileged-operation boundaries.
  **Must NOT do**: Do not run git actions inside Composables or transport listeners. Do not mark the app complete without parity evidence for git, reconnect, notifications, and secure storage recovery.

  **Recommended Agent Profile**:
  - Category: `deep` - Reason: final system integration and privileged workflow hardening
  - Skills: [`android-clean-architecture`, `api-security-best-practices`] - privileged boundary + orchestration
  - Omitted: [`mobile-android-design`] - only minor UI glue relative to system risk

  **Parallelization**: Can Parallel: NO | Wave 3 | Blocks: none | Blocked By: 4,5,6,7,8,9,10

  **References**:
  - Pattern: `CodexMobile/CodexMobile/Services/GitActionsService.swift` - bridge method set to mirror
  - Pattern: `CodexMobile/CodexMobile/Models/GitActionModels.swift` - result shapes
  - Pattern: `CodexMobile/CodexMobile/Services/CodexService+IncomingSupport.swift` - alias normalization mindset for backward compatibility

  **Acceptance Criteria**:
  - [ ] Git status/commit/branch/log flows work through the Android app against the existing bridge contract
  - [ ] Full parity matrix is green across transport, security, UI, platform, billing, and git features
  - [ ] Rollout checklist includes device/API matrix, performance thresholds, and known-safe recovery flows

  **QA Scenarios**:
  ```
  Scenario: Git action happy path
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.GitHappyPathTest` against the test bridge session and capture screenshot with `adb exec-out screencap -p > .sisyphus/evidence/task-11-git.png`
    Expected: Git status and safe git log render correctly and do not block timeline responsiveness
    Evidence: .sisyphus/evidence/task-11-git.png

  Scenario: Git action conflict/failure
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.remodex.androidtest.GitFailurePathTest`
    Expected: Failure is surfaced safely, UI remains responsive, and transport state stays healthy
    Evidence: .sisyphus/evidence/task-11-git-error.txt
  ```

  **Commit**: NO | Message: `feat(android): add git actions and parity hardening` | Files: `remodex-android/**`

## Final Verification Wave (MANDATORY — after ALL implementation tasks)
> 4 review agents run in PARALLEL. ALL must APPROVE. Present consolidated results to user and get explicit "okay" before completing.
> **Do NOT auto-proceed after verification. Wait for user's explicit approval before marking work complete.**
- [ ] F1. Plan Compliance Audit — oracle

  **QA Scenario**:
  ```
  Scenario: Plan/task conformance
    Tool: task + Bash
    Steps: Run `./gradlew :app:assembleDebug :app:testDebugUnitTest`, then run `task(subagent_type="oracle", load_skills=[], run_in_background=false, prompt="Audit implementation results against .sisyphus/plans/remodex-android-migration.md and report any plan compliance violations.")`
    Expected: Oracle confirms each completed task maps cleanly to this plan with no skipped guardrails
    Evidence: .sisyphus/evidence/f1-plan-compliance.txt
  ```

- [ ] F2. Code Quality Review — unspecified-high

  **QA Scenario**:
  ```
  Scenario: Code quality and static health
    Tool: Bash
    Steps: Run `./gradlew :app:lintDebug :app:testDebugUnitTest`
    Expected: No release-blocking lint issues, test suite green, and reviewer signs off on maintainability
    Evidence: .sisyphus/evidence/f2-code-quality.txt
  ```

- [ ] F3. Real Manual QA — unspecified-high

  **QA Scenario**:
  ```
  Scenario: End-to-end Android smoke suite
    Tool: Bash
    Steps: Run `./gradlew :app:connectedDebugAndroidTest` on the agreed emulator/device matrix and collect screenshots/logcat artifacts
    Expected: Pairing, timeline, notifications, billing stub/sandbox, and git happy-path smoke tests all pass
    Evidence: .sisyphus/evidence/f3-manual-qa.txt
  ```

- [ ] F4. Scope Fidelity Check — deep

  **QA Scenario**:
  ```
  Scenario: Scope drift audit
    Tool: task
    Steps: Run `task(subagent_type="deep", load_skills=[], run_in_background=false, prompt="Compare final changed files to .sisyphus/plans/remodex-android-migration.md and the parity matrix. Flag any scope drift, backend redesign, Compose Multiplatform usage, Scarlet dependency, or missing parity feature.")`
    Expected: No unauthorized backend redesign, no Compose Multiplatform UI, no Scarlet dependency, and no omitted required parity features
    Evidence: .sisyphus/evidence/f4-scope-fidelity.txt
  ```

## Commit Strategy
- Do not commit during planning.
- During execution, commit after each completed wave or after any high-risk vertical slice lands green.
- Prefer commit scopes: `android-architecture`, `android-security`, `android-transport`, `android-storage`, `android-ui`, `android-platform`, `android-billing`, `android-git`.

## Success Criteria
- Android client pairs and reconnects reliably with the existing bridge/relay model
- Protocol parity tests prove no wire/schema drift from current iOS/bridge contracts
- Local encrypted persistence survives normal app lifecycle and fails safely on invalidation/corruption
- Native Android UX reaches parity for the defined scope without redesign-driven scope creep
- Final review wave passes and user explicitly approves completion
