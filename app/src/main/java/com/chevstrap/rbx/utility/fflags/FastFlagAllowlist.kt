package com.chevstrap.rbx.utility.fflags

import android.content.Context
import com.chevstrap.rbx.App
import com.chevstrap.rbx.utility.HTTPFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lazily fetches and caches the official Roblox client settings key list. When no network is
 * available (or the request fails) the last cached copy is used, falling back to a bundled list of
 * well known flags.
 */
object FastFlagAllowlist {

    private const val CACHE_FILE = "fflag_allowlist.json"
    private const val REMOTE_URL =
        "https://clientsettingscdn.roblox.com/v2/settings/application/PCDesktopClient"

    /**
     * Small offline fallback. These are stable, publicly documented flags; the cached list will
     * normally be used instead once a device has fetched it successfully.
     */
    val FALLBACK: Set<String> = setOf(
        "DFIntTaskSchedulerTargetFps",
        "DFIntDebugFRMQualityLevelOverride",
        "DFIntS2PhysicsSenderRate",
        "DFIntConnectionMTUSize",
        "DFFlagDebugPauseVoxelizer",
        "FIntRenderShadowIntensity",
        "FIntRenderShadowMapBias",
        "FIntGrassMovementReducedMotionFactor",
        "FFlagDebugGraphicsDisableDirect3D11",
        "FFlagDebugGraphicsPreferD3D11",
        "FFlagDebugGraphicsPreferVulkan",
        "FFlagDebugSkyGray",
        "FFlagDisablePostFx",
        "FFlagRenderBasepartShadows",
        "FFlagRenderShadowMap",
        "FFlagDisableTerrain",
        "FFlagRemoveGrass",
        "FStringPerformanceStats",
        "DFIntPerformanceControlFrameTime",
        "DFIntMaxFrameBufferSize",
        "FFlagEnableQuickGameLaunch",
        "FFlagGameBasicSettingsFramerateCap",
        "FFlagDebugForceFSR",
        "DFIntTextureQualityOverride",
        "FIntTerrainArraySliceSize"
    )

    private val lock = Any()
    @Volatile
    private var cached: Set<String>? = null

    fun cached(context: Context?): Set<String> {
        cached?.let { return it }
        return synchronized(lock) {
            cached ?: loadFromDisk(context).also { cached = it }
        }
    }

    fun loadFromDisk(context: Context?): Set<String> {
        val file = cacheFile(context) ?: return FALLBACK
        if (!file.exists()) return FALLBACK
        return try {
            val array = JSONArray(file.readText())
            val names = LinkedHashSet<String>(array.length())
            for (index in 0 until array.length()) {
                val name = array.optString(index).trim()
                if (name.isNotEmpty()) names.add(name)
            }
            names.ifEmpty { FALLBACK }
        } catch (e: Exception) {
            App.logger.writeException("FastFlagAllowlist::loadFromDisk", e)
            FALLBACK
        }
    }

    /**
     * Refreshes the cache in the background. Returns the list that should be used for validation:
     * the freshly fetched list on success, otherwise the cached/fallback list.
     */
    suspend fun refresh(context: Context?): Set<String> = withContext(Dispatchers.IO) {
        try {
            val response = HTTPFetcher.getJson(REMOTE_URL)
            val root = response as? JSONObject ?: error("Unexpected allowlist response")
            val settings = root.optJSONObject("applicationSettings") ?: root
            val names = LinkedHashSet<String>()
            val keys = settings.keys()
            while (keys.hasNext()) {
                val key = keys.next().trim()
                if (key.isNotEmpty()) names.add(key)
            }
            if (names.isEmpty()) error("Allowlist response contained no flags")

            synchronized(lock) {
                cached = names
                writeToDisk(context, names)
            }
            names
        } catch (e: Exception) {
            App.logger.writeException("FastFlagAllowlist::refresh", e)
            cached(context)
        }
    }

    fun source(context: Context?): String {
        val file = cacheFile(context)
        return if (file != null && file.exists()) "Cached allowlist" else "Built-in fallback allowlist"
    }

    private fun writeToDisk(context: Context?, names: Set<String>) {
        val file = cacheFile(context) ?: return
        try {
            file.writeText(JSONArray(names.toList()).toString())
        } catch (e: Exception) {
            App.logger.writeException("FastFlagAllowlist::writeToDisk", e)
        }
    }

    private fun cacheFile(context: Context?): File? {
        val directory = context?.filesDir ?: App.appContext?.filesDir ?: return null
        return File(directory, CACHE_FILE)
    }
}
