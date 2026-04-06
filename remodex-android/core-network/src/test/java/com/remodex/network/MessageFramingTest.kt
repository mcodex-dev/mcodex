package com.remodex.network

import com.remodex.protocol.EncryptedEnvelope
import com.remodex.protocol.EncryptedPayload
import com.remodex.protocol.JsonRpcWireError
import com.remodex.protocol.JsonRpcWireMessage
import com.remodex.protocol.ProtocolJson
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageFramingTest {
    private val framer = MessageFramer()

    @Test
    fun `rpc encode decode stays fixture-compatible`() {
        val fixture = ProtocolJson.canonical.decodeFromString<RpcFixture>(readFixture("rpc-message.json"))
        val request = fixture.request.toRpcMessage()

        assertEquals(
            ProtocolJson.canonical.parseToJsonElement(readFixture("rpc-message.json")).jsonObject["request"].toString(),
            framer.encodeRpc(request),
        )
        assertEquals(request, framer.decodeRpc(framer.encodeRpc(request)))
    }

    @Test
    fun `encrypted payload and envelope stay fixture-compatible`() {
        val fixture = ProtocolJson.canonical.decodeFromString<EnvelopeFixture>(readFixture("encrypted-envelope.json"))

        assertEquals(
            ProtocolJson.canonical.parseToJsonElement(readFixture("encrypted-envelope.json")).jsonObject["envelope"].toString(),
            framer.encodeEnvelope(fixture.envelope),
        )
        assertEquals(
            ProtocolJson.canonical.encodeToString(EncryptedPayload.serializer(), fixture.plaintext),
            framer.encodePayload(fixture.plaintext).decodeToString(),
        )
    }

    @Test
    fun `trusted session resolve url rewrite matches fixture`() {
        val root = ProtocolJson.canonical.parseToJsonElement(readFixture("trusted-session-resolve.json")).jsonObject
        val relay = root.getValue("urlRewrite").jsonObject.getValue("relay").jsonPrimitive.content
        val resolve = root.getValue("urlRewrite").jsonObject.getValue("resolve").jsonPrimitive.content

        assertEquals(resolve, framer.trustedSessionResolveUrl(relay))
    }

    @Test
    fun `decode inbound classifies secure control and rpc frames`() {
        val secureReady = readFixture("secure-ready.json")
        val rpcRequest = ProtocolJson.canonical.parseToJsonElement(readFixture("rpc-message.json")).jsonObject.getValue("request").toString()

        assertTrue(framer.decodeInbound(secureReady) is InboundFrame.SecureReadyFrame)
        assertTrue(framer.decodeInbound(rpcRequest) is InboundFrame.RpcFrame)
    }

    private fun readFixture(name: String): String {
        return File("../domain/src/test/fixtures/$name").readText().trimEnd('\n')
    }
}

@Serializable
private data class RpcFixture(
    val request: JsonRpcWireMessage,
    val resultMessage: JsonRpcWireMessage,
    val errorMessage: JsonRpcWireMessage,
)

@Serializable
private data class EnvelopeFixture(
    val envelope: EncryptedEnvelope,
    val plaintext: EncryptedPayload,
)

private fun JsonRpcWireMessage.toRpcMessage(): RPCMessage {
    return RPCMessage(
        id = id?.jsonPrimitive?.content,
        method = method,
        params = params as? JsonObject,
        result = result,
        error = error?.let { RPCError(it.code, it.message, it.data) },
        jsonrpc = jsonrpc,
    )
}
