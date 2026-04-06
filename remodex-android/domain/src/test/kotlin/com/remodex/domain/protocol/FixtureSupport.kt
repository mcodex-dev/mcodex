package com.remodex.domain.protocol

import com.remodex.protocol.ProtocolJson
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.long
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals

internal object FixtureSupport {
    private val root = File("src/test/fixtures")

    fun readFixture(name: String): String = root.resolve(name).readText(StandardCharsets.UTF_8).trimEnd('\n')

    fun <T> decodeFixture(name: String, serializer: DeserializationStrategy<T>): T {
        return ProtocolJson.canonical.decodeFromString(serializer, readFixture(name))
    }

    fun <T> assertCanonicalFixture(
        name: String,
        serializer: KSerializer<T>,
        value: T,
    ) {
        val expected = readFixture(name)
        val encoded = ProtocolJson.canonical.encodeToString(serializer, value)
        assertEquals(expected, encoded)
        assertArrayEquals(expected.toByteArray(StandardCharsets.UTF_8), encoded.toByteArray(StandardCharsets.UTF_8))
    }

    fun fixtureJsonObject(name: String): JsonObject {
        return ProtocolJson.canonical.parseToJsonElement(readFixture(name)).jsonObject
    }

    fun requireString(json: JsonObject, key: String): String = json.getValue(key).jsonPrimitive.content

    fun requireLong(json: JsonObject, key: String): Long = json.getValue(key).jsonPrimitive.long

    fun decodeBase64(value: String): ByteArray = Base64.getDecoder().decode(value)

    fun parseStringList(json: JsonObject, key: String): List<String> {
        return ProtocolJson.canonical.decodeFromJsonElement(ListSerializer(String.serializer()), json.getValue(key))
    }

    fun parseIntMap(json: JsonObject, key: String): Map<String, Int> {
        return ProtocolJson.canonical.decodeFromJsonElement(
            MapSerializer(String.serializer(), Int.serializer()),
            json.getValue(key),
        )
    }
}
