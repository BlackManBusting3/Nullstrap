package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import chevstrap.extensions.FileTool
import com.chevstrap.rbx.App
import com.chevstrap.rbx.Paths
import com.chevstrap.rbx.R
import com.chevstrap.rbx.SettingsActivity
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.viewModels.settings.SettingsScreenViewModel
import java.io.File
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class LogsFragment : Fragment() {
    private val main = Handler(Looper.getMainLooper())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.page_fragment, container, false)
        view.findViewById<View>(R.id.linear_desc).visibility = View.GONE
        val root = view.findViewById<LinearLayout>(R.id.linear2)
        loader.execute {
            val files = listLogs()
            main.post { if (isAdded) render(root, files) }
        }
        return view
    }

    private fun render(root: LinearLayout, files: List<File>) {
        val ctx = requireContext()
        if (files.isEmpty()) {
            root.addView(emptyState(ctx))
            return
        }

        val current = App.logger.fileLocation?.let { runCatching { File(it).canonicalPath }.getOrNull() }
        files.groupBy { dayLabel(it.lastModified()) }.forEach { (day, entries) ->
            root.addView(LauncherSampleUi.sectionTitle(ctx, day, if (entries.size == 1) "1 log" else "${entries.size} logs").apply {
                if (root.childCount == 1) setPadding(paddingLeft, LauncherSampleUi.px(ctx, 6f), paddingRight, paddingBottom)
            })
            entries.forEach { root.addView(card(ctx, it, runCatching { it.canonicalPath }.getOrNull() == current)) }
        }
    }

    private fun emptyState(ctx: Context): View {
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(16f), px(32f), px(16f), px(32f))
            background = LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE, FluentTheme.CONTROL_RADIUS, FluentTheme.BORDER)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = px(6f) }
            addView(ImageView(ctx).apply {
                setImageResource(R.drawable.lucide_file_text)
                imageTintList = ColorStateList.valueOf(FluentTheme.SUBTLE.toColorInt())
            }, LinearLayout.LayoutParams(px(32f), px(32f)))
            addView(LauncherSampleUi.label(ctx, "No logs yet", 15f, FluentTheme.TEXT, true), LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = px(12f) })
        }
    }

    private fun card(ctx: Context, file: File, current: Boolean): View {
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(12f), px(12f), px(12f), px(12f))
            background = LauncherSampleUi.pressable(ctx, LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE, FluentTheme.CONTROL_RADIUS, FluentTheme.BORDER))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, px(3f), 0, px(3f)) }
            setOnClickListener { open(file) }
        }

        val tile = FrameLayout(ctx).apply { background = LauncherSampleUi.rounded(ctx, FluentTheme.SUBTLE_FILL, FluentTheme.OVERLAY_RADIUS) }
        tile.addView(ImageView(ctx).apply {
            setImageResource(R.drawable.lucide_file_text)
            imageTintList = ColorStateList.valueOf((if (current) FluentTheme.ACCENT else FluentTheme.MUTED).toColorInt())
        }, FrameLayout.LayoutParams(px(20f), px(20f), Gravity.CENTER))
        card.addView(tile, LinearLayout.LayoutParams(px(40f), px(40f)).apply { marginEnd = px(12f) })

        val copy = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        copy.addView(LauncherSampleUi.label(ctx, file.name, 14f, FluentTheme.TEXT, true))

        val meta = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(6f), 0, 0)
        }
        meta.addView(ImageView(ctx).apply {
            setImageResource(R.drawable.lucide_clock)
            imageTintList = ColorStateList.valueOf(FluentTheme.SUBTLE.toColorInt())
        }, LinearLayout.LayoutParams(px(12f), px(12f)).apply { marginEnd = px(4f) })
        val time = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(Date(file.lastModified()))
        meta.addView(LauncherSampleUi.label(ctx, "$time, ${sizeText(file.length())}", 12f, FluentTheme.SUBTLE), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (current) meta.addView(LauncherSampleUi.statusBadge(ctx, "Current", FluentTheme.SUCCESS).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, px(22f)).apply { marginStart = px(6f) } })
        copy.addView(meta)
        card.addView(copy, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        card.addView(LauncherSampleUi.smallButton(ctx, ResourceManagerEx.getStringOrEmpty(ctx, R.string.context_menu_logs_viewer_view)) { open(file) }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, px(32f)).apply { marginStart = px(10f) }
        })
        return card
    }

    private fun open(file: File) {
        if (!isAllowed(file)) return
        val activity = App.savedSettingsActivity as? SettingsActivity ?: return
        activity.movePage(SettingsScreenViewModel.PAGE_LOG_VIEWER, file.absolutePath)
    }

    private fun dayLabel(millis: Long): String {
        val day = Calendar.getInstance().apply { timeInMillis = millis }
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        fun same(a: Calendar, b: Calendar) = a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
        return when {
            same(day, today) -> "Today"
            same(day, yesterday) -> "Yesterday"
            else -> DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(Date(millis))
        }
    }

    private fun px(value: Float): Int = LauncherSampleUi.px(requireContext(), value)

    companion object {
        private val loader = Executors.newSingleThreadExecutor()

        val logDirectory: File get() = File(Paths.logs)

        fun listLogs(): List<File> {
            return try {
                FileTool.ensureDirectoryExists(logDirectory)
                FileTool.listFiles(logDirectory).filter { it.isFile && it.extension.equals("log", true) }.sortedByDescending { it.lastModified() }
            } catch (e: Exception) {
                App.logger.writeException("LogsFragment::listLogs", e)
                emptyList()
            }
        }

        fun isAllowed(file: File): Boolean {
            return try {
                file.isFile && file.extension.equals("log", true) && file.parentFile?.canonicalPath == logDirectory.canonicalPath
            } catch (_: Exception) {
                false
            }
        }

        fun sizeText(bytes: Long): String {
            return when {
                bytes < 1024 -> "$bytes B"
                bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
                else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
            }
        }
    }
}