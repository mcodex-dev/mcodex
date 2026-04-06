package com.remodex.protocol

import kotlinx.serialization.json.Json

object ProtocolJson {
    val canonical: Json = Json {
        encodeDefaults = true
        explicitNulls = true
        prettyPrint = false
        ignoreUnknownKeys = false
        isLenient = false
    }
}
