package com.remodex.domain.protocol

import com.remodex.protocol.EncryptedEnvelope
import com.remodex.protocol.EnvelopeSender
import com.remodex.protocol.WireCodecs
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class EncryptedEnvelopeParityTest {
    @Test
    fun `encrypted envelope encodes exactly like fixture`() {
        val fixture = FixtureSupport.decodeFixture(
            "encrypted-envelope.json",
            EncryptedEnvelopeFixture.serializer(),
        )

        val envelope = EncryptedEnvelope(
            kind = fixture.envelope.kind,
            v = fixture.envelope.v,
            sessionId = fixture.envelope.sessionId,
            keyEpoch = fixture.envelope.keyEpoch,
            sender = fixture.envelope.sender,
            counter = fixture.envelope.counter,
            ciphertext = fixture.envelope.ciphertext,
            tag = fixture.envelope.tag,
        )

        val root = FixtureSupport.fixtureJsonObject("encrypted-envelope.json")
        val expected = root.getValue("envelope").toString()
        val encoded = com.remodex.protocol.ProtocolJson.canonical.encodeToString(EncryptedEnvelope.serializer(), envelope)

        assertEquals(expected, encoded)
        assertArrayEquals(expected.toByteArray(), encoded.toByteArray())
    }

    @Test
    fun `envelope nonce and aad stay frozen`() {
        val fixture = FixtureSupport.decodeFixture(
            "encrypted-envelope.json",
            EncryptedEnvelopeFixture.serializer(),
        )

        val nonce = WireCodecs.buildEnvelopeNonce(EnvelopeSender.Iphone, fixture.envelope.counter)

        assertEquals(fixture.nonce.base64, java.util.Base64.getEncoder().encodeToString(nonce))
        assertEquals(fixture.nonce.hex, nonce.toHex())
        assertArrayEquals(byteArrayOf(), WireCodecs.envelopeAad())
        assertEquals("none", fixture.derivedAad.type)
        assertEquals("replayed_counter", fixture.replayRejectedExample.reason)
        assertEquals("ignored_as_stale_payload", fixture.counterMismatchExample.reason)
    }
}

private fun ByteArray.toHex(): String = joinToString(separator = "") { each -> "%02x".format(each) }
