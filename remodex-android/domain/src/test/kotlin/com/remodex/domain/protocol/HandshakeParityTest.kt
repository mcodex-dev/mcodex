package com.remodex.domain.protocol

import com.remodex.protocol.ClientAuth
import com.remodex.protocol.ClientHello
import com.remodex.protocol.ProtocolJson
import com.remodex.protocol.ResumeState
import com.remodex.protocol.SecureReady
import com.remodex.protocol.ServerHello
import com.remodex.protocol.TrustedSessionResolveRequest
import com.remodex.protocol.WireCodecs
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class HandshakeParityTest {
    @Test
    fun `handshake control messages encode exactly like fixtures`() {
        FixtureSupport.assertCanonicalFixture(
            name = "client-hello.json",
            serializer = ClientHello.serializer(),
            value = FixtureSupport.decodeFixture("client-hello.json", ClientHello.serializer()),
        )
        FixtureSupport.assertCanonicalFixture(
            name = "server-hello.json",
            serializer = ServerHello.serializer(),
            value = FixtureSupport.decodeFixture("server-hello.json", ServerHello.serializer()),
        )
        FixtureSupport.assertCanonicalFixture(
            name = "client-auth.json",
            serializer = ClientAuth.serializer(),
            value = FixtureSupport.decodeFixture("client-auth.json", ClientAuth.serializer()),
        )
        FixtureSupport.assertCanonicalFixture(
            name = "secure-ready.json",
            serializer = SecureReady.serializer(),
            value = FixtureSupport.decodeFixture("secure-ready.json", SecureReady.serializer()),
        )
        FixtureSupport.assertCanonicalFixture(
            name = "resume-state.json",
            serializer = ResumeState.serializer(),
            value = FixtureSupport.decodeFixture("resume-state.json", ResumeState.serializer()),
        )
    }

    @Test
    fun `handshake transcript bytes stay frozen`() {
        val clientHello = FixtureSupport.decodeFixture("client-hello.json", ClientHello.serializer())
        val serverHello = FixtureSupport.decodeFixture("server-hello.json", ServerHello.serializer())

        val transcript = WireCodecs.buildHandshakeTranscript(clientHello, serverHello)
        val clientAuthTranscript = WireCodecs.buildClientAuthTranscript(clientHello, serverHello)

        assertEquals(
            "0000000f72656d6f6465782d653265652d76310000001873657373696f6e2d31323334353637383930616263646566000000013100000011747275737465645f7265636f6e6e65637400000001300000000f6d61632d6d696e692d6465762d303100000014616e64726f69642d70686f6e652d6465762d3031000000200102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20000000202122232425262728292a2b2c2d2e2f303132333435363738393a3b3c3d3e3f400000002065666768696a6b6c6d6e6f707172737475767778797a7b7c7d7e7f8081828384000000204142434445464748494a4b4c4d4e4f505152535455565758595a61626364656600000014636c69656e742d6e6f6e63652de298952d303031000000147365727665722d6e6f6e63652de298952d3030320000000d31373335363839363030303030",
            transcript.toHex(),
        )
        assertEquals(
            "0000014a0000000f72656d6f6465782d653265652d76310000001873657373696f6e2d31323334353637383930616263646566000000013100000011747275737465645f7265636f6e6e65637400000001300000000f6d61632d6d696e692d6465762d303100000014616e64726f69642d70686f6e652d6465762d3031000000200102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20000000202122232425262728292a2b2c2d2e2f303132333435363738393a3b3c3d3e3f400000002065666768696a6b6c6d6e6f707172737475767778797a7b7c7d7e7f8081828384000000204142434445464748494a4b4c4d4e4f505152535455565758595a61626364656600000014636c69656e742d6e6f6e63652de298952d303031000000147365727665722d6e6f6e63652de298952d3030320000000d313733353638393630303030300000000b636c69656e742d61757468",
            clientAuthTranscript.toHex(),
        )
    }

    @Test
    fun `trusted-session resolve transcript bytes stay frozen`() {
        val fixture = FixtureSupport.decodeFixture(
            "trusted-session-resolve.json",
            TrustedSessionResolveFixture.serializer(),
        )

        val transcript = WireCodecs.buildTrustedSessionResolveTranscript(fixture.request)
        assertEquals(
            "0000002272656d6f6465782d747275737465642d73657373696f6e2d7265736f6c76652d76310000000f6d61632d6d696e692d6465762d303100000014616e64726f69642d70686f6e652d6465762d3031000000202122232425262728292a2b2c2d2e2f303132333435363738393a3b3c3d3e3f40000000157265736f6c76652d6e6f6e63652de298952d3030310000000d31373335363836303030313233",
            transcript.toHex(),
        )
    }
}

private fun ByteArray.toHex(): String = joinToString(separator = "") { each -> "%02x".format(each) }
