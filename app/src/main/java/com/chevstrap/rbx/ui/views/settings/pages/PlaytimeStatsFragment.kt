package com.chevstrap.rbx.ui.views.settings.pages

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.utility.playtime.PlaySession
import com.chevstrap.rbx.utility.playtime.PlaytimeCalculator
import com.chevstrap.rbx.utility.playtime.PlaytimeStore
import com.chevstrap.rbx.utility.playtime.PlaytimeSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Local playtime dashboard: totals, per-experience hours, recent sessions and daily streaks.
 */
class PlaytimeStatsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.page_fragment, container, false)
        view.findViewById<TextView>(R.id.textview_desc)?.text =
            "Local only. Sessions are recorded when Roblox is launched through Nullstrap."
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val root = view.findViewById<LinearLayout>(R.id.linear2)
        viewLifecycleOwner.lifecycleScope.launch {
            val summary = withContext(Dispatchers.IO) { PlaytimeStore.summary() }
            render(root, summary)
        }
    }

    private fun render(root: LinearLayout, summary: PlaytimeSummary) {
        val ctx = requireContext()
        root.removeAllViews()

        root.addView(LauncherSampleUi.sectionTitle(ctx, "Overview", format(summary.totalMillis)))

        val cards = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        cards.addView(statCard(ctx, "Total playtime", format(summary.totalMillis), "All recorded sessions", weight = 1f))
        cards.addView(statCard(ctx, "Sessions", summary.sessionCount.toString(), "Completed sessions", weight = 1f))
        root.addView(cards)
        root.addView(
            statCard(
                ctx,
                "Daily streak",
                "${summary.dailyStreak} day(s)",
                "Longest: ${summary.longestDailyStreak} day(s)"
            )
        )

        root.addView(LauncherSampleUi.sectionTitle(ctx, "Hours per experience", summary.experiences.size.toString()))
        if (summary.experiences.isEmpty()) {
            root.addView(emptyRow(ctx, "No playtime yet. Launch a game to start tracking."))
        } else {
            summary.experiences.forEach { exp ->
                root.addView(
                    LauncherSampleUi.row(
                        ctx,
                        exp.name.ifBlank { "Place ${exp.placeId}" },
                        listOfNotNull(
                            exp.creator.takeIf { it.isNotBlank() }?.let { "By $it" },
                            TimerLabel.format(exp.totalMillis),
                            "${exp.sessionCount} session(s)"
                        ).joinToString(" • "),
                        com.chevstrap.rbx.R.drawable.lucide_gamepad_2,
                        null
                    )
                )
            }
        }

        root.addView(LauncherSampleUi.sectionTitle(ctx, "Recent sessions", summary.recentSessions.size.toString()))
        if (summary.recentSessions.isEmpty()) {
            root.addView(emptyRow(ctx, "No recent sessions."))
        } else {
            summary.recentSessions.forEach { session ->
                root.addView(sessionRow(ctx, session))
            }
        }
    }

    private fun statCard(ctx: android.content.Context, title: String, value: String, subtitle: String, weight: Float? = null): View {
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = LauncherSampleUi.rounded(ctx, LauncherSampleUi.SURFACE, FluentTheme.CONTROL_RADIUS, FluentTheme.BORDER)
            setPadding(LauncherSampleUi.px(ctx, 14f), LauncherSampleUi.px(ctx, 12f), LauncherSampleUi.px(ctx, 14f), LauncherSampleUi.px(ctx, 12f))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight ?: 0f).apply {
                if (weight == null) {
                    width = LinearLayout.LayoutParams.MATCH_PARENT
                    topMargin = LauncherSampleUi.px(ctx, 6f)
                } else {
                    marginEnd = LauncherSampleUi.px(ctx, 6f)
                }
            }
        }
        card.addView(LauncherSampleUi.label(ctx, title, 12f, FluentTheme.MUTED))
        card.addView(LauncherSampleUi.label(ctx, value, 20f, FluentTheme.TEXT, true).apply {
            setPadding(0, LauncherSampleUi.px(ctx, 4f), 0, 0)
        })
        card.addView(LauncherSampleUi.label(ctx, subtitle, 12f, FluentTheme.SUBTLE).apply {
            setPadding(0, LauncherSampleUi.px(ctx, 4f), 0, 0)
        })
        return card
    }

    private fun emptyRow(ctx: android.content.Context, text: String): View =
        LauncherSampleUi.row(ctx, text, null, com.chevstrap.rbx.R.drawable.lucide_clock, null)

    private fun sessionRow(ctx: android.content.Context, session: PlaySession): View {
        val formatter = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault())
        val started = if (session.startedAt > 0L) formatter.format(Date(session.startedAt)) else "Unknown"
        return LauncherSampleUi.row(
            ctx,
            session.name.ifBlank { "Place ${session.placeId}" },
            "$started • ${TimerLabel.format(session.durationMillis)}",
            com.chevstrap.rbx.R.drawable.lucide_clock,
            null
        )
    }

    private fun format(millis: Long): String = PlaytimeCalculator.formatDuration(millis)

    private object TimerLabel {
        fun format(millis: Long): String = PlaytimeCalculator.formatDuration(millis)
    }
}
