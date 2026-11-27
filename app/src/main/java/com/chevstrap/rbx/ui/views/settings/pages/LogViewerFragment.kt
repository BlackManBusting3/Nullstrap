package com.chevstrap.rbx.ui.views.settings.pages

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import chevstrap.extensions.FileTool
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.components.FluentTheme
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class LogViewerFragment : Fragment() {
    private val main = Handler(Looper.getMainLooper())
    private var content: TextView? = null
    private var loaded: String = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val file = File(arguments?.getString(ARG_PATH).orEmpty())
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16f), px(10f), px(16f), px(16f))
        }
        root.addView(header(ctx, file))

        val text = TextView(ctx).apply {
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(FluentTheme.MUTED.toColorInt())
            setTextIsSelectable(true)
            setLineSpacing(0f, 1.15f)
            setPadding(px(12f), px(10f), px(12f), px(10f))
            text = "Loading..."
        }
        content = text
        val horizontal = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        horizontal.addView(text)
        val vertical = ScrollView(ctx).apply {
            background = LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE, FluentTheme.CONTROL_RADIUS, FluentTheme.BORDER)
            clipToOutline = true
            isFillViewport = true
        }
        vertical.addView(horizontal)
        root.addView(vertical, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = px(8f) })

        loader.execute {
            val result = try {
                if (LogsFragment.isAllowed(file)) FileTool.safeRead(file) else "Unable to open this log file."
            } catch (e: Exception) {
                App.logger.writeException("LogViewerFragment::read", e)
                "Failed to read log: ${e.message}"
            }
            main.post {
                loaded = result
                content?.text = result.ifEmpty { "This log is empty." }
            }
        }
        return root
    }

    override fun onDestroyView() {
        content = null
        super.onDestroyView()
    }

    private fun header(ctx: Context, file: File): View {
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(12f), px(12f), px(8f), px(12f))
            background = LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE, FluentTheme.CONTROL_RADIUS, FluentTheme.BORDER)
        }

        val tile = FrameLayout(ctx).apply { background = LauncherSampleUi.rounded(ctx, FluentTheme.SUBTLE_FILL, FluentTheme.OVERLAY_RADIUS) }
        tile.addView(ImageView(ctx).apply {
            setImageResource(R.drawable.lucide_file_text)
            imageTintList = ColorStateList.valueOf(FluentTheme.ACCENT.toColorInt())
        }, FrameLayout.LayoutParams(px(20f), px(20f), Gravity.CENTER))
        card.addView(tile, LinearLayout.LayoutParams(px(40f), px(40f)).apply { marginEnd = px(12f) })

        val copy = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        copy.addView(LauncherSampleUi.label(ctx, file.name, 14f, FluentTheme.TEXT, true))
        val modified = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()).format(Date(file.lastModified()))
        copy.addView(LauncherSampleUi.label(ctx, "$modified, ${LogsFragment.sizeText(file.length())}", 12f, FluentTheme.SUBTLE).apply { setPadding(0, px(2f), 0, 0) })
        card.addView(copy, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        card.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_copy, FluentTheme.TEXT) {
            if (loaded.isEmpty()) return@iconButton
            val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@iconButton
            clipboard.setPrimaryClip(ClipData.newPlainText(file.name, loaded))
            Toast.makeText(ctx, "Copied log to clipboard", Toast.LENGTH_SHORT).show()
        })
        return card
    }

    private fun px(value: Float): Int = LauncherSampleUi.px(requireContext(), value)

    companion object {
        private const val ARG_PATH = "log_path"
        private val loader = Executors.newSingleThreadExecutor()

        fun newInstance(path: String): LogViewerFragment {
            return LogViewerFragment().apply { arguments = Bundle().apply { putString(ARG_PATH, path) } }
        }
    }
}