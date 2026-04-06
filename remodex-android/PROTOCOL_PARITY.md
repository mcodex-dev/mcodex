# Protocol parity reference for Remodex Android

This document is a reference for the normative wire contracts Android must match for parity with the iOS app, the bridge, and the relay.

## Audience

Android maintainers implementing the secure transport, relay resolution, and JSON-RPC routing layers.

## Scope

Included here:

- QR bootstrap payload
- trusted-session resolve request and responses
- secure transport control messages
- encrypted envelope shape, nonce, AAD, and replay rules
- JSON-RPC routing aliases
- error result codes and relay close codes

Excluded here:

- transport runtime orchestration
- crypto engine internals beyond their wire-visible outputs
- UI behavior and storage concerns

## Canonical Android parity artifacts

- Frozen models: `remodex-android/core-model/src/main/kotlin/com/remodex/protocol/`
- Frozen fixtures: `remodex-android/domain/src/test/fixtures/`
- Frozen transcript tests: `remodex-android/domain/src/test/kotlin/com/remodex/domain/protocol/`

## Parity matrix

| Contract | iOS / bridge source of truth | Android parity artifact | Notes |
|---|---|---|---|
| QR payload | `CodexSecureTransportModels.swift`, bridge pairing payload generation | `PairingQrPayload`, `qr-payload.json`, `QrPayloadParityTest.kt` | Wire shape is versioned with `v=2`. |
| Trusted-session resolve | `CodexSecureTransportModels.swift`, `CodexService+SecureTransport.swift`, `relay/server.js`, `relay/relay.js` | `TrustedSessionResolveRequest`, `TrustedSessionResolveSuccessResponse`, `TrustedSessionResolveErrorResponse`, `trusted-session-resolve.json`, `HandshakeParityTest.kt` | Relay URL rewrite is part of the frozen contract. |
| clientHello | `CodexSecureTransportModels.swift`, `secure-transport.js` | `ClientHello`, `client-hello.json`, `HandshakeParityTest.kt` | Plaintext control message before secure channel is ready. |
| serverHello | `CodexSecureTransportModels.swift`, `secure-transport.js` | `ServerHello`, `server-hello.json`, `HandshakeParityTest.kt` | Includes echoed `clientNonce` for stale-response rejection. |
| clientAuth | `CodexSecureTransportModels.swift`, `secure-transport.js` | `ClientAuth`, `client-auth.json`, `HandshakeParityTest.kt` | Signed over handshake transcript plus `client-auth` suffix. |
| secureReady | `CodexSecureTransportModels.swift`, `secure-transport.js` | `SecureReady`, `secure-ready.json`, `HandshakeParityTest.kt` | Marks secure channel readiness. |
| resumeState | `CodexSecureTransportModels.swift`, `CodexService+SecureTransport.swift` | `ResumeState`, `resume-state.json`, `HandshakeParityTest.kt` | Carries last applied bridge outbound sequence. |
| secureError | `CodexSecureTransportModels.swift`, `secure-transport.js` | `SecureError`, `error-codes.json`, `rpc-message.json` | Used for pre-handshake and transport failures. |
| encryptedEnvelope | `CodexSecureTransportModels.swift`, `secure-transport.js` | `EncryptedEnvelope`, `EncryptedPayload`, `encrypted-envelope.json`, `EncryptedEnvelopeParityTest.kt` | Sender is string-valued: `iphone` or `mac`. |
| JSON-RPC envelope | `RPCMessage.swift` | `JsonRpcWireMessage`, `JsonRpcWireError`, `rpc-message.json`, `RpcMessageParityTest.kt` | Inner payload after secure transport is standard JSON-RPC 2.0. |
| Error codes | `relay/server.js`, `relay/relay.js`, `secure-transport.js` | `ProtocolErrorCodes`, `error-codes.json`, `RpcMessageParityTest.kt` | Covers HTTP result codes, secure errors, and relay close codes. |

## Frozen semantics

### Handshake transcript

The transcript is length-prefixed and ordered exactly as follows:

1. `remodex-e2ee-v1`
2. `sessionId`
3. `protocolVersion` as decimal text
4. `handshakeMode` as wire text
5. `keyEpoch` as decimal text
6. `macDeviceId`
7. `phoneDeviceId`
8. raw `macIdentityPublicKey` bytes
9. raw `phoneIdentityPublicKey` bytes
10. raw `macEphemeralPublicKey` bytes
11. raw `phoneEphemeralPublicKey` bytes
12. `clientNonce`
13. `serverNonce`
14. `expiresAtForTranscript` as decimal text

The client-auth transcript is the handshake transcript plus one more length-prefixed segment: `client-auth`.

### Trusted-session resolve transcript

The trusted-session resolve signature input is length-prefixed in this exact order:

1. `remodex-trusted-session-resolve-v1`
2. `macDeviceId`
3. `phoneDeviceId`
4. raw `phoneIdentityPublicKey` bytes
5. `nonce`
6. `timestamp` as decimal text

### Monotonic counter semantics

- Each direction starts at `0` after handshake completion.
- Each successfully sent encrypted message increments by `1`.
- The encrypted envelope nonce is `1-byte sender prefix + 11-byte big-endian counter`.
- Sender prefix values are `1` for `mac` and `2` for `iphone`.
- Reject inbound encrypted envelopes when `counter <= last received counter`.
- Before signed `Long` overflow, close and renegotiate the secure session instead of wrapping.

### AAD

The bridge and iOS transport do not place envelope metadata into AEAD additional authenticated data.

- Frozen Android parity rule: AAD is the empty byte array.
- Session metadata such as `sessionId`, `keyEpoch`, `sender`, and `counter` is validated separately from AES-GCM input.

## Intentional deviations

There is one intentional implementation boundary in Android today:

- The new canonical wire models live in `core-model` and are verified by transcript tests now.
- The older runtime transport classes have not yet been fully migrated to these canonical models.

This is intentional for Wave 1 Task 2. The goal here is to freeze the wire contract before Wave 1 Task 5 adopts it in the live transport implementation.
