package com.bilipulse.app.data.network

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

internal fun JsonObject?.obj(key: String): JsonObject? {
    val el = this?.get(key) ?: return null
    return el as? JsonObject
}

internal fun JsonObject?.arr(key: String): JsonArray? {
    val el = this?.get(key) ?: return null
    return el as? JsonArray
}

internal fun JsonObject?.str(key: String, default: String = ""): String {
    val el = this?.get(key) ?: return default
    if (el is JsonNull) return default
    return (el as? JsonPrimitive)?.content ?: default
}

internal fun JsonObject?.long(key: String, default: Long = 0L): Long {
    val el = this?.get(key) ?: return default
    val p = el as? JsonPrimitive ?: return default
    return p.longOrNull ?: p.content.toLongOrNull() ?: default
}

internal fun JsonObject?.int(key: String, default: Int = 0): Int {
    val el = this?.get(key) ?: return default
    val p = el as? JsonPrimitive ?: return default
    return p.intOrNull ?: p.content.toIntOrNull() ?: default
}

internal fun JsonObject?.bool(key: String, default: Boolean = false): Boolean {
    val el = this?.get(key) ?: return default
    val p = el as? JsonPrimitive ?: return default
    return p.booleanOrNull ?: default
}

internal fun JsonElement?.asObj(): JsonObject? = this as? JsonObject
