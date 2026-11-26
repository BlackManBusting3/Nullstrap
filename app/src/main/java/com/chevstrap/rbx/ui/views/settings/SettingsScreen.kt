package com.chevstrap.rbx.ui.views.settings

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.SettingsActivity
import com.chevstrap.rbx.ui.components.GlassStyle
import com.chevstrap.rbx.ui.components.GlassStyleVariant
import com.chevstrap.rbx.ui.viewModels.settings.SettingsScreenViewModel
import chevstrap.preference.PrefsManager
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class SettingsScreen(
    private val activity: SettingsActivity,
    private val viewModel: SettingsScreenViewModel
) {

    private val avatarExecutor = Executors.newSingleThreadExecutor()
    private val dividers = mutableListOf<View>()
    private val navItems = linkedMapOf<String, NavItem>()

    private var linear20: LinearLayout? = null
    private var textview5: TextView? = null
    private var textview1: TextView? = null
    private var buttonSave: LinearLayout? = null
    private var buttonSaveAndLaunch: LinearLayout? = null
    private var buttonClose: LinearLayout? = null
    private var linearBackground: LinearLayout? = null
    private var linear27: LinearLayout? = null
    private var lineardark: LinearLayout? = null
    private var linear024: LinearLayout? = null
    private var bottomNav: LinearLayout? = null
    private var avatarView: ImageView? = null

    data class NavItem(
        val page: String,
        val container: LinearLayout,
        val iconView: ImageView,
        val labelView: TextView,
        val icon: Int,
        val activeIcon: Int
    )

    fun initialize() {
        lineardark = activity.findViewById(R.id.linear_dark)
        linearBackground = activity.findViewById(R.id.linear_background)
        textview1 = activity.findViewById(R.id.textview1)
        linear024 = activity.findViewById(R.id.linear024)
        linear27 = activity.findViewById(R.id.linear27)
        linear20 = activity.findViewById(R.id.linear20)
        textview5 = activity.findViewById(R.id.textview5)
        buttonSave = activity.findViewById(R.id.button_save)
        buttonSaveAndLaunch = activity.findViewById(R.id.button_saveandlaunch)
        buttonClose = activity.findViewById(R.id.button_close)
        bottomNav = activity.findViewById(R.id.bottom_nav)
        avatarView = activity.findViewById(R.id.imageview_avatar)

        createMenu()
        styleBottomButtons()
        refreshAvatar()

        val imagePath = App.config.data.backgroundImageUri
        if (imagePath.isNotEmpty()) {
            displayCustomBackgroundImage(imagePath)
        }
    }

    private fun createMenu() {
        navItems.clear()
        addNavItem(
            page = SettingsScreenViewModel.PAGE_LAUNCHER,
            containerId = R.id.nav_launcher,
            iconId = R.id.nav_launcher_icon,
            labelId = R.id.nav_launcher_label,
            icon = R.drawable.bootstrapper_icon,
            activeIcon = R.drawable.bootstrapper_icon_on
        )
        addNavItem(
            page = SettingsScreenViewModel.PAGE_MODS,
            containerId = R.id.nav_mods,
            iconId = R.id.nav_mods_icon,
            labelId = R.id.nav_mods_label,
            icon = R.drawable.bootstrapper_icon,
            activeIcon = R.drawable.bootstrapper_icon_on
        )
        addNavItem(
            page = SettingsScreenViewModel.PAGE_SETTINGS,
            containerId = R.id.nav_settings,
            iconId = R.id.nav_settings_icon,
            labelId = R.id.nav_settings_label,
            icon = R.drawable.setting_icon,
            activeIcon = R.drawable.setting_icon_on
        )
        addNavItem(
            page = SettingsScreenViewModel.PAGE_ABOUT,
            containerId = R.id.nav_about,
            iconId = R.id.nav_about_icon,
            labelId = R.id.nav_about_label,
            icon = R.drawable.about_icon,
            activeIcon = R.drawable.about_icon_on
        )
    }

    private fun addNavItem(
        page: String,
        containerId: Int,
        iconId: Int,
        labelId: Int,
        icon: Int,
        activeIcon: Int
    ) {
        val container = activity.findViewById<LinearLayout?>(containerId) ?: return
        val iconView = activity.findViewById<ImageView?>(iconId) ?: return
        val labelView = activity.findViewById<TextView?>(labelId) ?: return

        val item = NavItem(
            page = page,
            container = container,
            iconView = iconView,
            labelView = labelView,
            icon = icon,
            activeIcon = activeIcon
        )

        navItems[page] = item
        container.setOnClickListener {
            activity.movePage(page)
        }
    }

    fun updateAllButtons() {
        val currentPage = viewModel.currentPage
        navItems.values.forEach { item ->
            updateNavItem(item, item.page == currentPage)
        }
    }

    fun refreshCurrentButton() {
        updateAllButtons()
        refreshAvatar()
    }

    fun setCurrentMenuButton(page: String) {
        viewModel.moveToPage(page)
    }

    private fun updateNavItem(item: NavItem, selected: Boolean) {
        val isDark = App.config.data.appThemeInApp != "light"
        val activeColor = if (isDark) "#A78BFA".toColorInt() else "#7C3AED".toColorInt()
        val inactiveColor = if (isDark) "#94A3B8".toColorInt() else "#64748B".toColorInt()
        val bgColor = if (selected) {
            if (isDark) "#241C38".toColorInt() else "#EDE9FE".toColorInt()
        } else {
            Color.TRANSPARENT
        }

        item.container.background = GradientDrawable().apply {
            cornerRadius = GlassStyle.pxFromDp(item.container, 12f).toFloat()
            setColor(bgColor)
        }
        item.iconView.setImageResource(if (selected) item.activeIcon else item.icon)
        item.iconView.setColorFilter(if (selected) activeColor else inactiveColor)
        item.labelView.setTextColor(if (selected) activeColor else inactiveColor)
    }

    fun setPageTitle(title: String) {
        textview5?.text = title
        textview1?.text = activity.getString(R.string.menu_title)
    }

    fun getContentContainer(): LinearLayout? {
        return linear20
    }

    fun animatePage(view: View?) {
        if (view == null) return
        view.translationY = 40f
        view.alpha = 0.96f
        view.animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(180L)
            .start()
    }

    fun fadeIn(view: View?) {
        if (view == null) return
        view.alpha = 0f
        view.visibility = View.VISIBLE
        view.animate()
            .alpha(1f)
            .setDuration(180L)
            .start()
    }

    fun refreshLinear27(refreshPage: () -> Unit) {
        updateAllButtons()
        refreshPage()
    }

    fun updateSmallMode(@Suppress("UNUSED_PARAMETER") isSmallMode: Boolean) {
        updateAllButtons()
    }

    fun updateTheme(changedVal: String, refreshPage: () -> Unit) {
        val isDark = changedVal != "light"
        val bg = if (isDark) "#0F1115".toColorInt() else "#F1F5F9".toColorInt()
        val top = if (isDark) "#151822".toColorInt() else "#FFFFFF".toColorInt()
        val divider = if (isDark) "#262B3A".toColorInt() else "#D8DCE8".toColorInt()
        val title = if (isDark) "#F8FAFC".toColorInt() else "#0F172A".toColorInt()
        val accent = if (isDark) "#A78BFA".toColorInt() else "#7C3AED".toColorInt()

        linearBackground?.setBackgroundColor(bg)
        lineardark?.setBackgroundColor(bg)
        activity.findViewById<View?>(R.id.top_bar)?.setBackgroundColor(top)
        bottomNav?.setBackgroundColor(top)
        activity.findViewById<View?>(R.id.linear24)?.setBackgroundColor(top)
        linear024?.setBackgroundColor(divider)
        textview5?.setTextColor(title)
        textview1?.setTextColor(accent)

        val imagePath = App.config.data.backgroundImageUri
        if (imagePath.isNotEmpty()) {
            try {
                displayCustomBackgroundImage(imagePath)
            } catch (_: Exception) {
            }
        }

        styleBottomButtons()
        updateAllButtons()
        refreshAvatar()
        refreshLinear27(refreshPage)
    }

    fun displayCustomBackgroundImage(path: String) {
        val bitmap = BitmapFactory.decodeFile(path) ?: return
        linearBackground?.background = bitmap.toDrawable(activity.resources)
    }

    fun refreshAvatar() {
        val view = avatarView ?: return
        view.setImageResource(R.drawable.chevstrap_icon)
        view.background = null
        view.clipToOutline = false

        if (PrefsManager.getToken().isEmpty()) {
            return
        }

        val parts = App.userData.split("#", limit = 3)
        val avatarUrl = parts.getOrNull(2).orEmpty().trim()
        if (avatarUrl.isBlank()) {
            return
        }

        avatarExecutor.execute {
            val bitmap = try {
                val connection = (URL(avatarUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    instanceFollowRedirects = true
                }
                connection.inputStream.use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
                null
            }

            if (bitmap == null || activity.isFinishing || activity.isDestroyed) {
                return@execute
            }

            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                if (PrefsManager.getToken().isEmpty()) {
                    view.setImageResource(R.drawable.chevstrap_icon)
                    return@runOnUiThread
                }
                val rounded = RoundedBitmapDrawableFactory.create(activity.resources, bitmap)
                rounded.isCircular = true
                view.setImageDrawable(rounded)
            }
        }
    }

    fun styleBottomButtons() {
        buttonSave?.let { styleButtonBTeal(it) }
        buttonClose?.let { styleButtonBlack(it) }
        buttonSaveAndLaunch?.let { styleButtonBTeal(it) }
    }

    fun styleButtonBTeal(button: LinearLayout) {
        GlassStyle.apply(button, GlassStyleVariant.ACCENT)
    }

    fun styleButtonBlack(button: LinearLayout) {
        GlassStyle.apply(button, GlassStyleVariant.NEUTRAL)
    }

    fun styleButtonTransparent(button: LinearLayout) {
        button.background = GradientDrawable().apply {
            cornerRadius = 5f
            setColor(Color.TRANSPARENT)
        }
    }

    fun addDivider() {
        val container = linear27 ?: return
        val divider = View(activity)
        val density = activity.resources.displayMetrics.density
        val heightPx = (density + 0.5f).toInt()
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            heightPx
        ).apply {
            setMargins(
                (10 * density + 0.5f).toInt(),
                (10 * density + 0.5f).toInt(),
                (10 * density + 0.5f).toInt(),
                (10 * density + 0.5f).toInt()
            )
        }
        divider.layoutParams = params
        divider.setBackgroundColor(
            if (App.config.data.appThemeInApp != "light") {
                "#262B3A".toColorInt()
            } else {
                "#D8DCE8".toColorInt()
            }
        )
        dividers += divider
        container.addView(divider)
    }

    fun clear() {
        avatarExecutor.shutdownNow()
        navItems.clear()
        dividers.clear()
    }
}
