package com.remodex.data.session

import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.security.SecureStore
import com.remodex.security.SecureTransportManager
import com.remodex.security.model.CodexTrustedMacRecord
import com.remodex.security.model.CodexTrustedMacRegistry
import com.remodex.security.model.RelaySessionMetadata
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PairingTrustBootstrapper @Inject constructor(
    private val secureStore: SecureStore,
    private val secureTransportManager: SecureTransportManager,
) {
    suspend fun bootstrap(validatedQr: ValidatedPairingQr): Result<Unit> = runCatching {
        secureTransportManager.initializeIdentity()
        secureStore.storeRelaySession(
            RelaySessionMetadata(
                relayUrl = validatedQr.relayUrl,
                sessionId = validatedQr.sessionId,
                macDeviceId = validatedQr.macDeviceId,
                macIdentityPublicKey = validatedQr.macIdentityPublicKey,
                protocolVersion = SECURE_PROTOCOL_VERSION,
                lastAppliedBridgeOutboundSeq = 0,
            ),
        )

        val existing = secureStore.getTrustedMacRegistry() ?: CodexTrustedMacRegistry(emptyList(), null)
        val now = System.currentTimeMillis()
        val updatedRecord = CodexTrustedMacRecord(
            deviceId = validatedQr.macDeviceId,
            identityPublicKeyBase64 = validatedQr.macIdentityPublicKey,
            relayUrl = validatedQr.relayUrl,
            pairedAt = now,
            lastUsedAt = now,
        )
        val trustedMacs = existing.trustedMacs.filterNot { it.deviceId == updatedRecord.deviceId } + updatedRecord
        secureStore.storeTrustedMacRegistry(
            CodexTrustedMacRegistry(
                trustedMacs = trustedMacs,
                primaryMacId = validatedQr.macDeviceId,
            ),
        )
    }

    private companion object {
        private const val SECURE_PROTOCOL_VERSION = 1
    }
}
