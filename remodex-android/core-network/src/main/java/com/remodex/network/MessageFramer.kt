package com.remodex.network

import com.remodex.protocol.ClientAuth
import com.remodex.protocol.ClientHello
import com.remodex.protocol.EncryptedEnvelope
import com.remodex.protocol.EncryptedPayload
import com.remodex.protocol.JsonRpcWireError
import com.remodex.protocol.JsonRpcWireMessage
import com.remodex.protocol.ProtocolJson
import com.remodex.protocol.ResumeState
import com.remodex.protocol.SecureError
import com.remodex.protocol.SecureReady
import com.remodex.protocol.ServerHello
import com.remodex.protocol.TrustedSessionResolveRequest
import com.remodex.protocol.TrustedSessionResolveSuccessResponse
import kotlinx.serialization.KSerializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class MessageFramer {
    fun encodeRpc(message: RPCMessage): String {
        return ProtocolJson.canonical.encodeToString(JsonRpcWireMessage.serializer(), message.toWireMessage())
    }

    fun decodeRpc(text: String): RPCMessage {
        return ProtocolJson.canonical.decodeFromString<JsonRpcWireMessage>(text).toRpcMessage()
    }

    fun encodePayload(payload: EncryptedPayload): ByteArray {
        return ProtocolJson.canonical.encodeToString(EncryptedPayload.serializer(), payload).encodeToByteArray()
    }

    fun decodePayload(bytes: ByteArray): EncryptedPayload {
        return ProtocolJson.canonical.decodeFromString(bytes.decodeToString())
    }

    fun encodeEnvelope(envelope: EncryptedEnvelope): String {
        return ProtocolJson.canonical.encodeToString(EncryptedEnvelope.serializer(), envelope)
    }

    fun encodeResumeState(resumeState: ResumeState): String {
        return ProtocolJson.canonical.encodeToString(ResumeState.serializer(), resumeState)
    }

    fun trustedSessionResolveUrl(relayUrl: String): String? {
        val components = relayUrl.toHttpUrlOrNull() ?: return null
        val rewrittenScheme = when (components.scheme) {
            "wss" -> "https"
            "ws" -> "http"
            else -> components.scheme
        }
        val pathSegments = components.pathSegments.filter { it.isNotEmpty() }
        val newSegments = if (pathSegments.lastOrNull() == "relay") {
            pathSegments.dropLast(1) + listOf("v1", "trusted", "session", "resolve")
        } else {
            listOf("v1", "trusted", "session", "resolve")
        }
        return components.newBuilder()
            .scheme(rewrittenScheme)
            .encodedPath("/" + newSegments.joinToString("/"))
            .build()
            .toString()
    }

    fun decodeInbound(text: String): InboundFrame {
        val root = runCatching { ProtocolJson.canonical.parseToJsonElement(text).jsonObject }.getOrNull()
        val kind = root?.get("kind")?.jsonPrimitive?.contentOrNull

        return when (kind) {
            "serverHello" -> InboundFrame.ServerHelloFrame(decode(text, ServerHello.serializer()))
            "secureReady" -> InboundFrame.SecureReadyFrame(decode(text, SecureReady.serializer()))
            "secureError" -> InboundFrame.SecureErrorFrame(decode(text, SecureError.serializer()))
            "encryptedEnvelope" -> InboundFrame.EncryptedEnvelopeFrame(decode(text, EncryptedEnvelope.serializer()))
            "clientHello" -> InboundFrame.ClientHelloFrame(decode(text, ClientHello.serializer()))
            "clientAuth" -> InboundFrame.ClientAuthFrame(decode(text, ClientAuth.serializer()))
            "resumeState" -> InboundFrame.ResumeStateFrame(decode(text, ResumeState.serializer()))
            else -> InboundFrame.RpcFrame(decodeRpc(text))
        }
    }

    private fun <T> decode(text: String, serializer: KSerializer<T>): T {
        return ProtocolJson.canonical.decodeFromString(serializer, text)
    }

    private fun RPCMessage.toWireMessage(): JsonRpcWireMessage {
        return JsonRpcWireMessage(
            jsonrpc = jsonrpc,
            id = id?.let(::JsonPrimitive),
            method = method,
            params = params,
            result = result,
            error = error?.let { JsonRpcWireError(code = it.code, message = it.message, data = it.data) },
        )
    }

    private fun JsonRpcWireMessage.toRpcMessage(): RPCMessage {
        return RPCMessage(
            id = id?.jsonPrimitive?.contentOrNull,
            method = method,
            params = params as? JsonObject,
            result = result,
            error = error?.let { RPCError(code = it.code, message = it.message, data = it.data) },
            jsonrpc = jsonrpc,
        )
    }
}

sealed interface InboundFrame {
    data class ClientHelloFrame(val value: ClientHello) : InboundFrame
    data class ServerHelloFrame(val value: ServerHello) : InboundFrame
    data class ClientAuthFrame(val value: ClientAuth) : InboundFrame
    data class SecureReadyFrame(val value: SecureReady) : InboundFrame
    data class ResumeStateFrame(val value: ResumeState) : InboundFrame
    data class SecureErrorFrame(val value: SecureError) : InboundFrame
    data class EncryptedEnvelopeFrame(val value: EncryptedEnvelope) : InboundFrame
    data class RpcFrame(val value: RPCMessage) : InboundFrame
}

typealias TrustedResolveRequest = TrustedSessionResolveRequest
typealias TrustedResolveResponse = TrustedSessionResolveSuccessResponse
