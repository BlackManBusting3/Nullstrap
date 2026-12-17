package com.chevstrap.rbx.utility

import com.chevstrap.rbx.App
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

object RoValraApi {

    private const val BASE_URL = "https://apis.rovalra.com"
    private const val LOG_IDENTIFIER = "RoValraApi"

    data class ServerGeolocation(
        val city: String?,
        val region: String?,
        val countryCode: String?,
        val countryName: String?
    ) {
        fun displayLocation(): String? {
            val cityName = city?.takeIf { it.isNotBlank() } ?: return null
            val regionName = region?.takeIf { it.isNotBlank() }
            val country = (countryName ?: countryCode)?.takeIf { it.isNotBlank() }

            return when {
                regionName != null &&
                        !regionName.equals(cityName, ignoreCase = true) &&
                        country != null -> "$cityName, $regionName, $country"

                country != null -> "$cityName, $country"
                else -> cityName
            }
        }
    }

    data class Datacenter(
        val city: String?,
        val region: String?,
        val country: String?,
        val countryName: String?,
        val inactive: Boolean,
        val loadBalancing: Boolean
    )

    data class UnderratedGame(
        val placeId: Long,
        val universeId: Long,
        val category: String?
    )

    fun fetchServerGeolocation(ip: String): ServerGeolocation? {
        val response = getJson(
            "/v1/geolocation?ip=${URLEncoder.encode(ip, "UTF-8")}"
        ) as? JSONObject ?: return null

        if (!response.optString("status").equals("success", ignoreCase = true)) {
            return null
        }

        val location = response.optJSONObject("location") ?: return null

        return ServerGeolocation(
            city = location.optString("city").takeIf { it.isNotBlank() },
            region = location.optString("region").takeIf { it.isNotBlank() },
            countryCode = location.optString("country_code").takeIf { it.isNotBlank() },
            countryName = location.optString("country_name").takeIf { it.isNotBlank() }
        )
    }

    fun fetchDatacenters(): List<Datacenter> {
        val response = getJson("/v1/datacenters/list") as? JSONArray
            ?: return emptyList()

        val datacenters = ArrayList<Datacenter>(response.length())

        for (index in 0 until response.length()) {
            val entry = response.optJSONObject(index) ?: continue
            val location = entry.optJSONObject("location") ?: continue

            datacenters.add(
                Datacenter(
                    city = location.optString("city").takeIf { it.isNotBlank() },
                    region = location.optString("region").takeIf { it.isNotBlank() },
                    country = location.optString("country").takeIf { it.isNotBlank() },
                    countryName = location.optString("country_name").takeIf { it.isNotBlank() },
                    inactive = entry.optBoolean("inactive", false),
                    loadBalancing = entry.optBoolean("loadbalancing", false)
                )
            )
        }

        return datacenters
    }

    fun fetchUnderratedGames(): List<UnderratedGame> {
        val response = getJson("/v1/games/underrated") as? JSONObject
            ?: return emptyList()

        val games = response.optJSONArray("games") ?: return emptyList()
        val result = ArrayList<UnderratedGame>(games.length())

        for (index in 0 until games.length()) {
            val game = games.optJSONObject(index) ?: continue
            val placeId = game.optLong("place_id", 0L)
            val universeId = game.optLong("universe_id", 0L)

            if (placeId <= 0L) {
                continue
            }

            result.add(
                UnderratedGame(
                    placeId = placeId,
                    universeId = universeId,
                    category = game.optString("category").takeIf { it.isNotBlank() }
                )
            )
        }

        return result
    }

    data class ServerCounts(
        val totalServers: Int,
        val regions: List<Pair<String, Int>>,
        val newestPlaceVersion: Int?,
        val oldestPlaceVersion: Int?
    )

    /** Null means the service failed or disabled lookup; an empty list means no matching servers. */
    data class RegionalServer(val id: String, val location: String)

    fun fetchServersInRegion(placeId: Long, region: String): List<String>? =
        fetchRegionalServers(placeId, region)?.map { it.id }

    fun fetchRegionalServers(placeId: Long, region: String): List<RegionalServer>? {
        if (placeId <= 0L || region.isBlank()) return null
        val encoded = URLEncoder.encode(region, "UTF-8")
        val response = getJson("/v1/servers/region?place_id=$placeId&region=$encoded&limit=100") as? JSONObject ?: return null
        if (!response.optString("status").equals("success", ignoreCase = true) || response.optBoolean("disabled")) return null
        val servers = response.optJSONArray("servers") ?: return null
        val uuid = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
        return (0 until servers.length()).mapNotNull { index ->
            val server = servers.optJSONObject(index) ?: return@mapNotNull null
            val id = server.optString("server_id").takeIf { uuid.matches(it) } ?: return@mapNotNull null
            val location = listOf("city", "region", "country").mapNotNull { key ->
                server.optString(key).trim().takeIf { it.isNotBlank() && it != "null" }
            }.distinct().joinToString(", ")
            RegionalServer(id, location)
        }.distinctBy { it.id }
    }

    fun fetchServerCounts(placeId: Long): ServerCounts? {
        if (placeId <= 0L) {
            return null
        }

        val response = getJson("/v1/servers/counts?place_id=$placeId") as? JSONObject
            ?: return null

        if (!response.optString("status").equals("success", ignoreCase = true)) {
            return null
        }

        val counts = response.optJSONObject("counts") ?: return null
        val regionsObject = counts.optJSONObject("regions") ?: JSONObject()
        val regions = ArrayList<Pair<String, Int>>()

        val keys = regionsObject.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            regions.add(key to regionsObject.optInt(key, 0))
        }

        regions.sortByDescending { it.second }

        return ServerCounts(
            totalServers = counts.optInt("total_servers", 0),
            regions = regions,
            newestPlaceVersion = counts.optInt("newest_place_version", 0)
                .takeIf { it > 0 },
            oldestPlaceVersion = counts.optInt("oldest_place_version", 0)
                .takeIf { it > 0 }
        )
    }

    private fun getJson(path: String): Any? {
        return try {
            HTTPFetcher.getJson(BASE_URL + path)
        } catch (e: Exception) {
            App.logger.writeException("$LOG_IDENTIFIER::getJson", e)
            null
        }
    }
}
