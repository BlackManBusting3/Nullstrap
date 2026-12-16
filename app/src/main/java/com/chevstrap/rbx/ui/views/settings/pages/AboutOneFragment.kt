package com.chevstrap.rbx.ui.views.settings.pages

import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ConfigManager
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.viewModels.MethodAction
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class AboutOneFragment : Fragment() {
    private val rows = NullSampleRows { context }
    private var textviewDesc: TextView? = null
    var manager: ConfigManager? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.page_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        manager = ConfigManager.instance
        App.savedFragmentActivity = requireActivity()

        textviewDesc = view.findViewById(R.id.textview_desc)
        textviewDesc?.text = ResourceManagerEx.getStringOrEmpty(
            requireContext(),
            R.string.about_description
        )

        val parent = view.findViewById<LinearLayout>(R.id.linear2)
        rows.reset()
        AboutOne.addEveryPresets(requireContext(), parent, this)
    }

    override fun onDestroyView() {
        textviewDesc = null
        rows.reset()
        super.onDestroyView()
    }

    fun addSection(parent: LinearLayout?, text: String?) {
        if (parent == null) return
        rows.section(parent, text.orEmpty())
    }

    fun addButton(
        name: String?,
        description: String?,
        method: MethodAction,
        icon: Int
    ) {
        rows.action(title = name.orEmpty(), subtitle = description, icon = icon, method = method, chevron = true)
    }

    fun addContributor(name: String, description: String, avatarUrl: String, method: MethodAction) {
        val ctx = context ?: return
        val row = rows.row(title = name, subtitle = description, icon = R.drawable.lucide_user,
            control = LauncherSampleUi.chevron(ctx), onClick = { method.invoke() }) ?: return
        val avatar = row.findViewWithTag<ImageView>(LauncherSampleUi.ICON_TAG) ?: return
        val size = LauncherSampleUi.px(ctx, 36f)
        avatar.layoutParams = avatar.layoutParams.apply { width = size; height = size }
        avatar.tag = avatarUrl
        val cached = avatars.get(avatarUrl)
        if (cached != null) {
            showAvatar(avatar, cached)
            return
        }
        val target = WeakReference(avatar)
        avatarLoader.execute {
            val bitmap = try {
                (URL(avatarUrl).openConnection() as HttpURLConnection).run {
                    connectTimeout = 5000
                    readTimeout = 5000
                    try { inputStream.use { BitmapFactory.decodeStream(it) } } finally { disconnect() }
                }
            } catch (_: Exception) { null } ?: return@execute
            avatars.put(avatarUrl, bitmap)
            avatarMain.post {
                target.get()?.takeIf { it.tag == avatarUrl }?.let { showAvatar(it, bitmap) }
            }
        }
    }

    companion object {
        private val avatarLoader = Executors.newFixedThreadPool(2)
        private val avatarMain = Handler(Looper.getMainLooper())
        private val avatars = object : LruCache<String, Bitmap>(1024 * 1024) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
        }

        private fun showAvatar(view: ImageView, bitmap: Bitmap) {
            view.imageTintList = null
            view.setPadding(0, 0, 0, 0)
            view.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(android.graphics.Color.TRANSPARENT) }
            view.clipToOutline = true
            view.scaleType = ImageView.ScaleType.CENTER_CROP
            view.setImageBitmap(bitmap)
        }
    }
}
