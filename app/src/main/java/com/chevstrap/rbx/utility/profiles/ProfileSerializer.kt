package com.chevstrap.rbx.utility.profiles

import com.chevstrap.rbx.models.persistable.Profile
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Pure profile (de)serialization so the format can be tested without Android.
 */
object ProfileSerializer {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(profiles: List<Profile>): String = json.encodeToString(profiles)

    fun decode(text: String): List<Profile> {
        if (text.isBlank()) return emptyList()
        return try {
            json.decodeFromString<List<Profile>>(text)
        } catch (e: SerializationException) {
            emptyList()
        } catch (e: IllegalArgumentException) {
            emptyList()
        }
    }

    fun encodeOne(profile: Profile): String = json.encodeToString(profile)

    fun decodeOne(text: String): Profile? {
        if (text.isBlank()) return null
        return try {
            json.decodeFromString<Profile>(text)
        } catch (_: Exception) {
            null
        }
    }
}
