package com.remodex.domain.protocol

import com.remodex.protocol.EncryptedEnvelope
import com.remodex.protocol.JsonRpcWireMessage
import com.remodex.protocol.SecureError
import com.remodex.protocol.TrustedSessionResolveErrorResponse
import com.remodex.protocol.TrustedSessionResolveRequest
import com.remodex.protocol.TrustedSessionResolveSuccessResponse
import kotlinx.serialization.Serializable

@Serializable
internal data class TrustedSessionResolveFixture(
    val request: TrustedSessionResolveRequest,
    val successResponse: TrustedSessionResolveSuccessResponse,
    val successResponseWithoutDisplayName: TrustedSessionResolveSuccessResponse,
    val errorResponses: List<TrustedSessionResolveErrorResponse>,
    val urlRewrite: UrlRewriteFixture,
)

@Serializable
internal data class UrlRewriteFixture(
    val relay: String,
    val resolve: String,
)

@Serializable
internal data class EncryptedEnvelopeFixture(
    val envelope: EncryptedEnvelopeWithPlaintext,
    val plaintext: com.remodex.protocol.EncryptedPayload,
    val derivedAad: DerivedAadFixture,
    val nonce: NonceFixture,
    val replayRejectedExample: ReplayRejectedFixture,
    val counterMismatchExample: CounterMismatchFixture,
)

@Serializable
internal data class EncryptedEnvelopeWithPlaintext(
    val kind: String,
    val v: Int,
    val sessionId: String,
    val keyEpoch: Int,
    val sender: com.remodex.protocol.EnvelopeSender,
    val counter: Long,
    val ciphertext: String,
    val tag: String,
)

@Serializable
internal data class DerivedAadFixture(
    val type: String,
    val base64: String,
    val description: String,
)

@Serializable
internal data class NonceFixture(
    val sender: String,
    val counter: Long,
    val base64: String,
    val hex: String,
)

@Serializable
internal data class ReplayRejectedFixture(
    val sender: String,
    val counter: Long,
    val reason: String,
)

@Serializable
internal data class CounterMismatchFixture(
    val sender: String,
    val counter: Long,
    val lastAppliedBridgeOutboundSeq: Long,
    val reason: String,
)

@Serializable
internal data class RpcMessageFixture(
    val request: JsonRpcWireMessage,
    val resultMessage: JsonRpcWireMessage,
    val errorMessage: JsonRpcWireMessage,
    val routingAliases: List<RoutingAliasFixture>,
    val updateRequiredExample: UpdateRequiredFixture,
)

@Serializable
internal data class RoutingAliasFixture(
    val kind: String,
    val phase: String,
    val innerJsonRpcAllowed: Boolean,
)

@Serializable
internal data class UpdateRequiredFixture(
    val rawMessage: JsonRpcWireMessage,
    val expectedSecureError: SecureError,
)
