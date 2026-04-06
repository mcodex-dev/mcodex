package com.remodex.domain.protocol

import com.remodex.protocol.JsonRpcWireMessage
import com.remodex.protocol.ProtocolErrorCodes
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RpcMessageParityTest {
    @Test
    fun `json-rpc envelopes encode exactly like fixtures`() {
        val fixture = FixtureSupport.decodeFixture("rpc-message.json", RpcMessageFixture.serializer())
        val root = FixtureSupport.fixtureJsonObject("rpc-message.json")

        assertEquals(
            root.getValue("request").toString(),
            com.remodex.protocol.ProtocolJson.canonical.encodeToString(JsonRpcWireMessage.serializer(), fixture.request),
        )
        assertEquals(
            root.getValue("resultMessage").toString(),
            com.remodex.protocol.ProtocolJson.canonical.encodeToString(JsonRpcWireMessage.serializer(), fixture.resultMessage),
        )
        assertEquals(
            root.getValue("errorMessage").toString(),
            com.remodex.protocol.ProtocolJson.canonical.encodeToString(JsonRpcWireMessage.serializer(), fixture.errorMessage),
        )
    }

    @Test
    fun `routing aliases and error codes stay frozen`() {
        val rpcFixture = FixtureSupport.decodeFixture("rpc-message.json", RpcMessageFixture.serializer())
        val codes = FixtureSupport.fixtureJsonObject("error-codes.json")

        assertEquals(
            listOf(
                "clientHello",
                "serverHello",
                "clientAuth",
                "secureReady",
                "resumeState",
                "encryptedEnvelope",
                "secureError",
            ),
            rpcFixture.routingAliases.map { it.kind },
        )
        assertEquals(
            "update_required",
            rpcFixture.updateRequiredExample.expectedSecureError.code,
        )
        assertEquals(
            ProtocolErrorCodes.trustedSessionResolve,
            FixtureSupport.parseStringList(codes, "trustedSessionResolveCodes"),
        )
        assertEquals(
            ProtocolErrorCodes.secureError,
            FixtureSupport.parseStringList(codes, "secureErrorCodes"),
        )
        assertEquals(
            ProtocolErrorCodes.relayCloseCodes,
            FixtureSupport.parseIntMap(codes, "relayCloseCodes"),
        )

        val counterSemantics = codes.getValue("counterSemantics").jsonObject
        assertEquals(0L, counterSemantics.getValue("startsAt").jsonPrimitive.long)
        assertEquals(1L, counterSemantics.getValue("incrementsBy").jsonPrimitive.long)
        assertTrue(counterSemantics.getValue("rejectRule").jsonPrimitive.content.contains("counter <= last received counter"))
    }
}
