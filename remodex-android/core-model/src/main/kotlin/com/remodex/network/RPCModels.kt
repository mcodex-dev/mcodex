package com.remodex.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class RPCMessage(
    val id: String? = null,
    val method: String? = null,
    val params: JsonObject? = null,
    val result: JsonElement? = null,
    val error: RPCError? = null,
    val jsonrpc: String = "2.0"
)

@Serializable
data class RPCError(
    val code: Int,
    val message: String,
    val data: JsonElement? = null
)

@Serializable
data class SecureEnvelope(
    val kind: String,
    val v: Int,
    val sessionId: String,
    val keyEpoch: Int,
    val sender: Int,
    val counter: Long,
    val ciphertext: String,
    val tag: String
)

@Serializable
data class CodexPairingQRPayload(
    val v: Int,
    val relay: String,
    val sessionId: String,
    val macDeviceId: String,
    val macIdentityPublicKey: String,
    val expiresAt: Long
)
