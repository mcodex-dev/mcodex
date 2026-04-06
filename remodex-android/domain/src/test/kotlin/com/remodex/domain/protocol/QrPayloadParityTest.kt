package com.remodex.domain.protocol

import com.remodex.protocol.PairingQrPayload
import org.junit.Test

class QrPayloadParityTest {
    @Test
    fun `qr payload encodes exactly like fixture`() {
        val fixture = FixtureSupport.decodeFixture("qr-payload.json", PairingQrPayload.serializer())

        FixtureSupport.assertCanonicalFixture(
            name = "qr-payload.json",
            serializer = PairingQrPayload.serializer(),
            value = fixture,
        )
    }
}
