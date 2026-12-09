package com.chevstrap.rbx.ui.views.customDialogs

import android.content.Intent
import android.net.Uri
import android.text.InputType
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.Frontend
import com.chevstrap.rbx.utility.HTTPFetcher
import com.chevstrap.rbx.utility.RoValraApi
import org.json.JSONObject

object RoValraTools {

    fun showDatacenters(activity: FragmentActivity?) {
        if (activity == null) {
            return
        }

        Thread {
            val datacenters = RoValraApi.fetchDatacenters()
                .filter { !it.inactive }
                .sortedWith(
                    compareBy(
                        { it.countryName ?: it.country.orEmpty() },
                        { it.city.orEmpty() }
                    )
                )

            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) {
                    return@runOnUiThread
                }

                if (datacenters.isEmpty()) {
                    Frontend.showMessageBox(
                        activity,
                        activity.getString(R.string.dialog_rovalra_unavailable)
                    )
                    return@runOnUiThread
                }

                val items = datacenters.map { datacenter ->
                    val location = buildString {
                        append(datacenter.city ?: "Unknown")

                        val region = datacenter.region
                        if (!region.isNullOrBlank() &&
                            !region.equals(datacenter.city, ignoreCase = true)
                        ) {
                            append(", ")
                            append(region)
                        }
                    }

                    FluentDialog.Item(
                        title = location,
                        subtitle = (datacenter.countryName ?: datacenter.country)
                            ?.takeIf { it.isNotBlank() },
                        icon = R.drawable.lucide_server
                    )
                }

                FluentDialog.showList(
                    activity = activity,
                    title = activity.getString(
                        R.string.dialog_rovalra_datacenters_title,
                        datacenters.size
                    ),
                    items = items,
                    closeText = activity.getString(R.string.common_close),
                    icon = R.drawable.lucide_server
                )
            }
        }.start()
    }

    fun showUnderratedGames(activity: FragmentActivity?) {
        if (activity == null) {
            return
        }

        Thread {
            val games = RoValraApi.fetchUnderratedGames()
            val entries = games.map { game ->
                GameEntry(
                    name = lookupGameName(game.universeId)
                        ?: activity.getString(
                            R.string.dialog_rovalra_place_fallback,
                            game.placeId
                        ),
                    category = game.category,
                    placeId = game.placeId
                )
            }

            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) {
                    return@runOnUiThread
                }

                if (entries.isEmpty()) {
                    Frontend.showMessageBox(
                        activity,
                        activity.getString(R.string.dialog_rovalra_unavailable)
                    )
                    return@runOnUiThread
                }

                val items = entries.map { entry ->
                    FluentDialog.Item(
                        title = entry.name,
                        subtitle = entry.category,
                        icon = R.drawable.lucide_gamepad_2,
                        onClick = { launchGame(activity, entry.placeId) }
                    )
                }

                FluentDialog.showList(
                    activity = activity,
                    title = activity.getString(R.string.dialog_rovalra_underrated_title),
                    items = items,
                    closeText = activity.getString(R.string.common_close),
                    icon = R.drawable.lucide_sparkles
                )
            }
        }.start()
    }

    fun showServerCounts(activity: FragmentActivity?) {
        if (activity == null) {
            return
        }

        FluentDialog.showInput(
            activity = activity,
            title = activity.getString(R.string.dialog_rovalra_server_counts_title),
            subtitle = activity.getString(R.string.dialog_rovalra_place_description),
            icon = R.drawable.lucide_search,
            hint = activity.getString(R.string.dialog_rovalra_place_hint),
            inputType = InputType.TYPE_CLASS_NUMBER,
            positiveText = activity.getString(R.string.dialog_rovalra_lookup),
            secondaryText = activity.getString(R.string.common_close),
            validate = { value ->
                val placeId = value.trim().toLongOrNull()
                if (placeId == null || placeId <= 0L) {
                    activity.getString(R.string.dialog_rovalra_invalid_place_id)
                } else {
                    null
                }
            },
            onSubmit = { value ->
                value.trim().toLongOrNull()?.let { placeId ->
                    lookupServerCounts(activity, placeId)
                }
            }
        )
    }

    private fun lookupServerCounts(
        activity: FragmentActivity,
        placeId: Long
    ) {
        Thread {
            val counts = RoValraApi.fetchServerCounts(placeId)

            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) {
                    return@runOnUiThread
                }

                if (counts == null) {
                    Frontend.showMessageBox(
                        activity,
                        activity.getString(R.string.dialog_rovalra_unavailable)
                    )
                    return@runOnUiThread
                }

                val items = ArrayList<FluentDialog.Item>()
                items.add(
                    FluentDialog.Item(
                        title = activity.getString(
                            R.string.dialog_rovalra_server_counts_total,
                            counts.totalServers
                        ),
                        icon = R.drawable.lucide_server
                    )
                )

                val newest = counts.newestPlaceVersion
                val oldest = counts.oldestPlaceVersion
                if (newest != null && oldest != null) {
                    items.add(
                        FluentDialog.Item(
                            title = activity.getString(
                                R.string.dialog_rovalra_server_counts_versions,
                                oldest,
                                newest
                            ),
                            icon = R.drawable.lucide_activity
                        )
                    )
                }

                counts.regions.forEach { (region, count) ->
                    items.add(
                        FluentDialog.Item(
                            title = activity.getString(
                                R.string.dialog_rovalra_server_counts_region,
                                region,
                                count
                            ),
                            icon = R.drawable.lucide_server
                        )
                    )
                }

                FluentDialog.showList(
                    activity = activity,
                    title = activity.getString(
                        R.string.dialog_rovalra_server_counts_result_title,
                        placeId
                    ),
                    items = items,
                    closeText = activity.getString(R.string.common_close),
                    icon = R.drawable.lucide_server
                )
            }
        }.start()
    }

    private fun lookupGameName(universeId: Long): String? {
        if (universeId <= 0L) {
            return null
        }

        return try {
            val response = HTTPFetcher.getJson(
                "https://games.roblox.com/v1/games?universeIds=$universeId"
            ) as? JSONObject

            response
                ?.optJSONArray("data")
                ?.optJSONObject(0)
                ?.optString("name")
                ?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            App.logger.writeException(
                "RoValraTools::lookupGameName",
                e
            )
            null
        }
    }

    private fun launchGame(
        activity: FragmentActivity,
        placeId: Long
    ) {
        try {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("roblox://experiences/start?placeId=$placeId")
            )
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(intent)
        } catch (e: Exception) {
            App.logger.writeException(
                "RoValraTools::launchGame",
                e
            )

            Toast.makeText(
                activity,
                R.string.dialog_rovalra_launch_failed,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private data class GameEntry(
        val name: String,
        val category: String?,
        val placeId: Long
    )
}
