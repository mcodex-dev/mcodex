package com.remodex.network

import okhttp3.CertificatePinner
import okhttp3.HttpUrl
import okhttp3.OkHttpClient

object CertificatePinning {
    fun apply(baseClient: OkHttpClient, url: HttpUrl, pins: List<String>): Result<OkHttpClient> {
        if (url.isHttps && pins.isEmpty()) {
            return Result.failure(IllegalStateException("Missing certificate pins for host ${url.host}"))
        }
        if (!url.isHttps) {
            return Result.success(baseClient)
        }

        val builder = CertificatePinner.Builder()
        builder.add(url.host, *pins.toTypedArray())
        return Result.success(
            baseClient.newBuilder()
                .certificatePinner(builder.build())
                .build(),
        )
    }
}
