package ca.rosebankgospelhall.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

// Small helpers that read JSON the forgiving way the app always has: a missing value
// becomes an empty string, zero or false instead of an error.

internal val JsonFormat = Json { ignoreUnknownKeys = true; isLenient = true }

internal fun parseJson(text: String): JsonElement = JsonFormat.parseToJsonElement(text)

private fun JsonObject.prim(key: String): JsonPrimitive? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }

internal fun JsonObject.str(key: String): String = prim(key)?.contentOrNull.orEmpty()

internal fun JsonObject.long(key: String): Long =
    prim(key)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() ?: it.contentOrNull?.toLongOrNull() } ?: 0L

internal fun JsonObject.int(key: String): Int = long(key).toInt()

internal fun JsonObject.bool(key: String): Boolean =
    prim(key)?.let { it.booleanOrNull ?: (it.contentOrNull == "true") } ?: false

/** Like [int], but fails when the value is missing (used for ids). */
internal fun JsonObject.reqInt(key: String): Int =
    prim(key)?.let { it.longOrNull ?: it.contentOrNull?.toLongOrNull() }?.toInt()
        ?: throw IllegalArgumentException("Missing $key")

internal fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
internal fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray

/** WordPress "rendered" fields, for example title.rendered. */
internal fun JsonObject.rendered(key: String): String = obj(key)?.str("rendered").orEmpty()
