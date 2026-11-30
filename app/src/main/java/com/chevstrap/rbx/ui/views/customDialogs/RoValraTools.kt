package com.chevstrap.rbx.ui.views.customDialogs

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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
                    buildString {
                        append(datacenter.city ?: "Unknown")

                        val region = datacenter.region
                        if (!region.isNullOrBlank() &&
                            !region.equals(datacenter.city, ignoreCase = true)
                        ) {
                            append(", ")
                            append(region)
                        }

                        val country = datacenter.countryName ?: datacenter.country
                        if (!country.isNullOrBlank()) {
                            append(" — ")
                            append(country)
                        }
                    }
                }.toTypedArray()

                AlertDialog.Builder(activity)
                    .setTitle(
                        activity.getString(
                            R.string.dialog_rovalra_datacenters_title,
                            datacenters.size
                        )
                    )
                    .setItems(items, null)
                    .setPositiveButton(R.string.common_close, null)
                    .show()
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

                val labels = entries.map { entry ->
                    entry.category?.let { "${entry.name}\n$it" } ?: entry.name
                }.toTypedArray()

                AlertDialog.Builder(activity)
                    .setTitle(R.string.dialog_rovalra_underrated_title)
                    .setItems(labels) { _, index ->
                        launchGame(activity, entries[index].placeId)
                    }
                    .setNegativeButton(R.string.common_close, null)
                    .show()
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
