package com.remodex.network

import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class CertificatePinningTest {
    @Test
    fun `https transport requires certificate pins`() {
        val baseClient = OkHttpClient()
        val result = CertificatePinning.apply(
            baseClient = baseClient,
            url = "https://relay.example.test/relay".toHttpUrl(),
            pins = emptyList(),
        )

        assertTrue(result.isFailure)
    }

    @Test
    fun `https transport applies certificate pinner when pins are provided`() {
        val baseClient = OkHttpClient()
        val result = CertificatePinning.apply(
            baseClient = baseClient,
            url = "https://relay.example.test/relay".toHttpUrl(),
            pins = listOf("sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="),
        ).getOrThrow()

        assertNotSame(baseClient, result)
    }

    @Test
    fun `non tls transport keeps base client unchanged`() {
        val baseClient = OkHttpClient()
        val result = CertificatePinning.apply(
            baseClient = baseClient,
            url = "http://relay.local.test/relay".toHttpUrl(),
            pins = emptyList(),
        ).getOrThrow()

        assertSame(baseClient, result)
    }
}
