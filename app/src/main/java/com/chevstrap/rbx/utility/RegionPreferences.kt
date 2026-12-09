package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App

/**
 * Preferred server region used by the rejoin / region-hop quick actions. Roblox matchmaking does
 * not expose a public "force region" launch flag, so this preference is applied on rejoin (the
 * quick actions tell the user which region is preferred) and is stored per profile.
 */
object RegionPreferences {

    /** value -> label */
    val REGIONS: List<Pair<String, String>> = listOf(
        "auto" to "Automatic",
        "US" to "United States",
        "EU" to "Europe",
        "GB" to "United Kingdom",
        "DE" to "Germany",
        "FR" to "France",
        "NL" to "Netherlands",
        "SE" to "Sweden",
        "PL" to "Poland",
        "BR" to "Brazil",
        "CA" to "Canada",
        "IN" to "India",
        "JP" to "Japan",
        "KR" to "South Korea",
        "SG" to "Singapore",
        "AU" to "Australia",
        "ZA" to "South Africa"
    )

    fun label(value: String = App.config.data.preferredRegion): String =
        REGIONS.firstOrNull { it.first == value }?.second ?: value

    fun isAutomatic(value: String = App.config.data.preferredRegion): Boolean =
        value.isBlank() || value == "auto"
}
