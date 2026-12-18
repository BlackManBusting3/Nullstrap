package com.chevstrap.rbx.utility.fflags

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object FastFlagImport {
    fun parse(text: String): Map<String, String> {
        val json = try { Json.parseToJsonElement(text) } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Enter a valid JSON object.")
        }
        if (json !is JsonObject || json.isEmpty()) throw IllegalArgumentException("Enter a JSON object containing at least one flag.")
        val flags = LinkedHashMap<String, String>()
        for ((rawName, value) in json) {
            val name = rawName.trim()
            if (name.isEmpty() || name in flags) throw IllegalArgumentException("Flag names must be nonempty and unique.")
            if (value !is JsonPrimitive || value is JsonNull) throw IllegalArgumentException("$name must have a string, number, or boolean value.")
            flags[name] = value.content
        }
        return flags
    }
}
