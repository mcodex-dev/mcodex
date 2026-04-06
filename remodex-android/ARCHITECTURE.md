# Remodex Android Architecture

## Overview

Remodex Android follows **Clean Architecture** with strict module boundaries and dependency rules. This document describes the module structure, dependency graph, and architectural decisions.

## Module Structure

```
remodex-android/
├── app/                    # Android entry point, DI wiring, Application class
├── core-model/             # Shared domain models (pure Kotlin)
├── core-crypto/            # Security/cryptography (Keystore, Ed25519, X25519, AES-GCM)
├── core-network/           # Raw OkHttp WebSocket transport
├── core-database/          # Room + SQLCipher persistence
├── core-notifications/     # FCM/push handling
├── core-billing/           # RevenueCat billing integration
├── core-ui/                # Shared Compose components, theme, haptics
├── domain/                 # UseCases, repository interfaces (PURE KOTLIN)
├── data-auth/              # Auth repository implementations
├── data-session/           # Session/transport repository implementations
├── data-storage/           # Storage/DB repository implementations
├── data-git/               # Git actions repository implementations
├── feature-pairing/        # QR scan, onboarding flows
├── feature-timeline/       # Home/timeline UI, turn screen
├── feature-settings/       # Settings UI
├── feature-billing/        # Paywall/billing UI
└── feature-security/       # Security settings UI
```

## Dependency Rules

```
┌─────────────────────────────────────────────────────────────────┐
│                           app                                   │
│  (Entry point, wires all modules together via DI)              │
└─────────────────────────────────────────────────────────────────┘
    ↓         ↓         ↓         ↓         ↓         ↓
┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐
│feature-*│ │ data-*  │ │  core-* │ │ domain  │ │core-ui  │
└────┬────┘ └────┬────┘ └────┬────┘ └────┬────┘ └────┬────┘
     │           │           │           │           │
     └───────────┴───────────┴───────────┴───────────┘
                         ↓
                   ┌─────────────┐
                   │  core-model │
                   │ (pure Kotlin)
                   └─────────────┘
```

### Strict Rules

1. **`core-model`** - Foundation module with pure Kotlin data classes. No Android dependencies.

2. **`domain`** - Business logic layer:
   - Contains UseCases and Repository interfaces
   - **MUST BE PURE KOTLIN** - no Android, Room, OkHttp, or Compose imports
   - Depends only on `core-model`
   - Verified by `verifyPureKotlinDomain` Gradle task

3. **`core-*` modules** - Technical capabilities:
   - `core-crypto`: Ed25519 signing, X25519 ECDH, AES-256-GCM, Keystore
   - `core-network`: Raw OkHttp WebSocket with reconnect/backoff
   - `core-database`: Room + SQLCipher encrypted persistence
   - `core-notifications`: FCM push handling
   - `core-billing`: RevenueCat SDK integration
   - `core-ui`: Shared Compose components, theme, haptics
   - All depend only on `core-model`

4. **`data-*` modules** - Repository implementations:
   - Implement repository interfaces from `domain`
   - Coordinate between local (DB) and remote (network) sources
   - Depend on `domain`, `core-model`, and relevant `core-*` modules

5. **`feature-*` modules** - UI features:
   - Screens, ViewModels, navigation
   - Depend on `domain`, `core-model`, `core-ui`
   - Use Hilt for DI

6. **`app`** - Application module:
   - Depends on ALL other modules
   - Wires everything together via Hilt modules
   - Contains `Application` class and `MainActivity`

## Verification

### Domain Purity Check

The `domain` module has an automated check that fails the build if any forbidden imports are detected:

```kotlin
// Forbidden imports in domain:
import android.*
import androidx.*
import okhttp3.*
import androidx.compose.*
import androidx.room.*
```

Run the check manually:
```bash
./gradlew :domain:verifyPureKotlinDomain
```

### Module Graph Validation

List all modules:
```bash
./gradlew projects
```

Build the app:
```bash
./gradlew :app:assembleDebug
```

## Architectural Decisions

### Native Android (Not Compose Multiplatform)

**Decision**: Use native Android with Jetpack Compose instead of Compose Multiplatform.

**Rationale**:
- Better security integration (Android Keystore)
- Native platform feature access (CameraX, FCM, Biometrics)
- Performance optimizations
- Full control over threading and lifecycle

### Raw OkHttp (Not Scarlet)

**Decision**: Use raw OkHttp WebSocket instead of Scarlet library.

**Rationale**:
- Full control over framing, reconnect logic, and state machine
- Better protocol parity with iOS/bridge implementation
- No abstraction overhead for custom wire format

### MVVM Default, Reducer-Style for High-Event Flows

**Decision**: Standard MVVM for most screens, reducer-style state management only for high-event flows (e.g., timeline with many incoming messages).

**Rationale**:
- Matches iOS implementation patterns
- Simpler for most screens
- Predictable for complex event streams

### SQLCipher for Encrypted Persistence

**Decision**: Room + SQLCipher for encrypted local database.

**Rationale**:
- AES-256 encryption at rest
- SQLCipher passphrase is Keystore-wrapped
- Recovery flow handles key invalidation

### Keystore-Wrapped Secrets

**Decision**: All long-term cryptographic secrets stored via Android Keystore.

**Rationale**:
- Hardware-backed security when available
- Automatic key invalidation on biometric enrollment changes
- Recovery flow for key rotation scenarios

## Security Guardrails

### MUST NOT
- Store raw long-term private keys in SharedPreferences/plain files
- Let domain import Android/Room/OkHttp/Compose types
- Render UI directly from transient network callbacks
- Trust push payload contents as session state
- Log secrets or session identifiers

### MUST
- All long-term secrets stored via Keystore-wrapped blobs
- AES-256-GCM with random IVs and authenticated metadata
- WSS with certificate pinning
- Encrypted DB passphrase Keystore-wrapped
- Local DB is source of truth for UI (socket events → repository → storage → Compose state)

## Protocol Parity

The Android implementation maintains strict protocol parity with iOS/bridge:

- QR payload structure identical
- Trusted-session resolve request/response matching
- Control messages: clientHello, serverHello, clientAuth, secureReady, resumeState
- Encrypted envelope shape with sender/counter semantics
- Replay protection via monotonic counters

See `domain/src/test/` for fixture-based parity tests.

## References

- [Android Clean Architecture Guide](https://developer.android.com/topic/architecture)
- [SQLCipher with Room](https://proandroiddev.com/how-to-encrypt-your-room-database-in-android-using-sqlcipher-0bce78328bd6)
- [Android Keystore](https://developer.android.com/privacy-and-security/keystore)
- iOS reference: `CodexMobile/CodexMobile/Services/`
