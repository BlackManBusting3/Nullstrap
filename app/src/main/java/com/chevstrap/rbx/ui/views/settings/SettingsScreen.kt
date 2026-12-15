package com.chevstrap.rbx.ui.views.settings

import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import androidx.core.view.WindowCompat
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.SettingsActivity
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.components.GlassStyle
import com.chevstrap.rbx.ui.components.GlassStyleVariant
import com.chevstrap.rbx.ui.viewModels.settings.SettingsScreenViewModel
import com.chevstrap.rbx.utility.DiscordAccount

class SettingsScreen(
    private val activity: SettingsActivity,
    private val viewModel: SettingsScreenViewModel
) {

    private val accountListener: () -> Unit = { refreshAvatar() }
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
    private var isLandscapeNav = false

    data class NavItem(
        val page: String,
        val container: LinearLayout,
        val iconView: ImageView,
        val labelView: TextView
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
        activity.findViewById<View?>(R.id.account_pill)?.setOnClickListener { activity.openDiscordAccount() }
        DiscordAccount.addListener(accountListener)

        createMenu()
        applyNavOrientation(activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
        applyCompactChrome()
        styleBottomButtons()
        refreshAvatar()

        val imagePath = App.config.data.backgroundImageUri
        if (imagePath.isNotEmpty()) {
            displayCustomBackgroundImage(imagePath)
        }
    }

    private fun createMenu() {
        navItems.clear()
        addNavItem(SettingsScreenViewModel.PAGE_LAUNCHER, R.id.nav_launcher, R.id.nav_launcher_icon, R.id.nav_launcher_label)
        addNavItem(SettingsScreenViewModel.PAGE_FFLAGS, R.id.nav_fflags, R.id.nav_fflags_icon, R.id.nav_fflags_label)
        addNavItem(SettingsScreenViewModel.PAGE_MODS, R.id.nav_autoexec, R.id.nav_autoexec_icon, R.id.nav_autoexec_label)
        addNavItem(SettingsScreenViewModel.PAGE_SETTINGS, R.id.nav_settings, R.id.nav_settings_icon, R.id.nav_settings_label)
    }

    private fun addNavItem(page: String, containerId: Int, iconId: Int, labelId: Int) {
        val container = activity.findViewById<LinearLayout?>(containerId) ?: return
        val iconView = activity.findViewById<ImageView?>(iconId) ?: return
        val labelView = activity.findViewById<TextView?>(labelId) ?: return

        navItems[page] = NavItem(page, container, iconView, labelView)
        container.setOnClickListener {
            activity.movePage(page)
        }
    }

    fun applyNavOrientation(isLandscape: Boolean) {
        val body = activity.findViewById<LinearLayout?>(R.id.nav_body) ?: return
        val content = activity.findViewById<LinearLayout?>(R.id.linear1) ?: return
        val divider = linear024 ?: return
        val nav = bottomNav ?: return
        val dp = { value: Float -> GlassStyle.pxFromDp(body, value) }
        val compact = FluentTheme.compactGuiEnabled

        isLandscapeNav = isLandscape
        body.removeAllViews()

        if (isLandscape) {
            body.orientation = LinearLayout.HORIZONTAL
            nav.orientation = LinearLayout.VERTICAL
            nav.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            nav.setPadding(dp(if (compact) 3f else 4f), dp(3f), dp(if (compact) 3f else 4f), dp(if (compact) 5f else 8f))

            body.addView(nav, LinearLayout.LayoutParams(dp(if (compact) 72f else 80f), LinearLayout.LayoutParams.MATCH_PARENT))
            body.addView(divider, LinearLayout.LayoutParams(0, 0))
            body.addView(content, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))

            navItems.values.forEach { item ->
                item.container.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, dp(if (compact) 1f else 2f), 0, dp(if (compact) 1f else 2f))
                }
            }
        } else {
            body.orientation = LinearLayout.VERTICAL
            nav.orientation = LinearLayout.HORIZONTAL
            nav.gravity = Gravity.CENTER_VERTICAL
            nav.setPadding(dp(if (compact) 4f else 6f), dp(if (compact) 3f else 4f), dp(if (compact) 4f else 6f), dp(if (compact) 4f else 6f))

            body.addView(content, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            body.addView(divider, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1f)))
            body.addView(nav, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

            navItems.values.forEach { item ->
                item.container.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(dp(if (compact) 1f else 2f), 0, dp(if (compact) 1f else 2f), 0)
                }
            }
        }

        styleContentLayer()
        updateAllButtons()
    }

    private fun styleContentLayer() {
        val content = activity.findViewById<LinearLayout?>(R.id.linear1) ?: return
        val radius = GlassStyle.pxFromDp(content, FluentTheme.OVERLAY_RADIUS).toFloat()
        val stroke = GlassStyle.pxFromDp(content, 1f).coerceAtLeast(1)
        val hasBackground = hasCustomBackground()
        content.background = GradientDrawable().apply {
            if (hasBackground) {
                setColor(Color.TRANSPARENT)
            } else {
                setColor(FluentTheme.LAYER.toColorInt())
                setStroke(stroke, FluentTheme.LAYER_STROKE.toColorInt())
            }
            cornerRadii = if (isLandscapeNav) floatArrayOf(radius, radius, 0f, 0f, 0f, 0f, 0f, 0f) else floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        }
        content.clipToOutline = true
    }

    private fun hasCustomBackground(): Boolean =
        App.config.data.backgroundImageUri.isNotEmpty()

    fun updateAllButtons() {
        val currentPage = navPageFor(viewModel.currentPage)
        navItems.values.forEach { item ->
            updateNavItem(item, item.page == currentPage)
        }
    }

    private fun navPageFor(page: String?): String? {
        return when (page) {
            SettingsScreenViewModel.PAGE_ABOUT,
            SettingsScreenViewModel.PAGE_LOGS,
            SettingsScreenViewModel.PAGE_LOG_VIEWER,
            SettingsScreenViewModel.PAGE_INTEGRATIONS -> SettingsScreenViewModel.PAGE_SETTINGS
            else -> page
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
        val view = item.container
        val dp = { value: Float -> GlassStyle.pxFromDp(view, value) }
        val fill = GradientDrawable().apply {
            cornerRadius = dp(FluentTheme.CONTROL_RADIUS).toFloat()
            setColor(if (selected) FluentTheme.ACCENT_FILL.toColorInt() else Color.TRANSPARENT)
        }
        val indicator = GradientDrawable().apply {
            cornerRadius = dp(2f).toFloat()
            setColor(if (selected) FluentTheme.ACCENT.toColorInt() else Color.TRANSPARENT)
        }
        val layers = LayerDrawable(arrayOf(fill, indicator))
        if (isLandscapeNav) {
            layers.setLayerGravity(1, Gravity.START or Gravity.CENTER_VERTICAL)
            layers.setLayerSize(1, dp(3f), dp(16f))
        } else {
            layers.setLayerGravity(1, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            layers.setLayerSize(1, dp(16f), dp(3f))
            layers.setLayerInsetBottom(1, dp(2f))
        }
        val pressColor = ColorUtils.setAlphaComponent(FluentTheme.TEXT.toColorInt(), 0x14)
        view.background = RippleDrawable(ColorStateList.valueOf(pressColor), layers, GradientDrawable().apply {
            cornerRadius = dp(FluentTheme.CONTROL_RADIUS).toFloat()
            setColor(Color.WHITE)
        })
        view.minimumHeight = dp(if (FluentTheme.compactGuiEnabled) 48f else if (isLandscapeNav) 60f else 54f)
        item.iconView.setColorFilter((if (selected) FluentTheme.ACCENT else FluentTheme.SUBTLE).toColorInt())
        item.iconView.alpha = 1f
        item.labelView.setTextColor((if (selected) FluentTheme.ACCENT else FluentTheme.SUBTLE).toColorInt())
        item.labelView.typeface = Typeface.create(if (selected) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        item.iconView.layoutParams = item.iconView.layoutParams.apply {
            val iconSize = dp(if (FluentTheme.compactGuiEnabled) 20f else 22f)
            width = iconSize
            height = iconSize
        }
        item.labelView.textSize = if (FluentTheme.compactGuiEnabled) 10f else 11f
    }

    private fun applyCompactChrome() {
        val compact = FluentTheme.compactGuiEnabled
        val density = activity.resources.displayMetrics.density
        fun dp(value: Float) = (value * density + 0.5f).toInt()

        activity.findViewById<LinearLayout?>(R.id.top_bar)?.let { bar ->
            bar.minimumHeight = dp(if (compact) 46f else 52f)
            bar.setPadding(bar.paddingLeft, dp(if (compact) 4f else 6f), bar.paddingRight, dp(if (compact) 4f else 6f))
        }
        activity.findViewById<LinearLayout?>(R.id.account_pill)?.let { pill ->
            pill.layoutParams = pill.layoutParams.apply { height = dp(if (compact) 32f else 36f) }
        }
        activity.findViewById<ImageView?>(R.id.imageview_avatar)?.let { avatar ->
            avatar.layoutParams = avatar.layoutParams.apply {
                width = dp(if (compact) 25f else 28f)
                height = dp(if (compact) 25f else 28f)
            }
        }
        activity.findViewById<TextView?>(R.id.textview_account_name)?.textSize = if (compact) 12f else 13f
        activity.findViewById<TextView?>(R.id.textview5)?.textSize = if (compact) 14f else 15f
    }

    fun setPageTitle(title: String) {
        textview5?.text = title
        textview1?.text = activity.getString(R.string.menu_title)
        activity.findViewById<ImageView?>(R.id.imageview_brand)?.setImageResource(pageIcon(viewModel.currentPage))
    }

    private fun pageIcon(page: String?): Int {
        return when (page) {
            SettingsScreenViewModel.PAGE_LAUNCHER -> R.drawable.lucide_house
            SettingsScreenViewModel.PAGE_FFLAGS -> R.drawable.lucide_flag
            SettingsScreenViewModel.PAGE_MODS -> R.drawable.lucide_square_terminal
            SettingsScreenViewModel.PAGE_ABOUT -> R.drawable.lucide_info
            SettingsScreenViewModel.PAGE_LOGS, SettingsScreenViewModel.PAGE_LOG_VIEWER -> R.drawable.lucide_file_text
            SettingsScreenViewModel.PAGE_INTEGRATIONS -> R.drawable.lucide_layers
            SettingsScreenViewModel.PAGE_GAMES_HISTORY -> R.drawable.lucide_clock
            SettingsScreenViewModel.PAGE_LOGGED, SettingsScreenViewModel.PAGE_LOGIN_WEB -> R.drawable.lucide_user
            else -> R.drawable.lucide_settings
        }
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
        applyNavOrientation(activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
        updateAllButtons()
    }

    fun updateTheme(changedVal: String, refreshPage: () -> Unit) {
        val bg = FluentTheme.BG.toColorInt()
        val divider = FluentTheme.LAYER_STROKE.toColorInt()
        val title = FluentTheme.TEXT.toColorInt()
        val chrome = if (hasCustomBackground() || FluentTheme.liquidGlassEnabled) ColorUtils.setAlphaComponent(bg, 0xD8) else bg

        linearBackground?.setBackgroundColor(bg)
        lineardark?.setBackgroundColor(Color.TRANSPARENT)
        activity.findViewById<View?>(R.id.top_bar)?.setBackgroundColor(chrome)
        bottomNav?.setBackgroundColor(chrome)
        activity.findViewById<View?>(R.id.linear24)?.setBackgroundColor(chrome)
        activity.findViewById<View?>(R.id.top_bar_divider)?.visibility = View.GONE
        linear024?.setBackgroundColor(if (hasCustomBackground()) ColorUtils.setAlphaComponent(divider, 0x88) else divider)
        textview5?.setTextColor(title)
        textview1?.setTextColor(FluentTheme.SUBTLE.toColorInt())
        activity.findViewById<ImageView?>(R.id.imageview_search)?.let { search ->
            search.setColorFilter(title)
            search.background = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(title, 0x14)), null, GradientDrawable().apply {
                cornerRadius = GlassStyle.pxFromDp(search, FluentTheme.CONTROL_RADIUS).toFloat()
                setColor(Color.WHITE)
            })
        }
        activity.findViewById<ImageView?>(R.id.imageview_brand)?.setColorFilter(title)
        activity.findViewById<TextView?>(R.id.textview_account_name)?.setTextColor(title)
        activity.findViewById<ImageView?>(R.id.imageview_account_chevron)?.setColorFilter(FluentTheme.MUTED.toColorInt())
        activity.findViewById<View?>(R.id.account_pill)?.let { pill ->
            val radius = GlassStyle.pxFromDp(pill, 999f).toFloat()
            val base = GradientDrawable().apply {
                cornerRadius = radius
                setColor(FluentTheme.SURFACE.toColorInt())
                setStroke(GlassStyle.pxFromDp(pill, 1f), FluentTheme.BORDER_STRONG.toColorInt())
            }
            pill.background = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(title, 0x14)), base, GradientDrawable().apply { cornerRadius = radius; setColor(Color.WHITE) })
        }
        activity.window?.statusBarColor = bg
        activity.window?.navigationBarColor = bg
        activity.window?.decorView?.setBackgroundColor(bg)
        activity.findViewById<View?>(android.R.id.content)?.setBackgroundColor(bg)
        activity.window?.let { window ->
            val light = App.config.data.appThemeInApp == "light"
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
        styleContentLayer()

        val imagePath = App.config.data.backgroundImageUri
        if (imagePath.isNotEmpty()) {
            try {
                displayCustomBackgroundImage(imagePath)
            } catch (_: Exception) {
            }
        }

        styleBottomButtons()
        applyCompactChrome()
        applyNavOrientation(activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
        updateAllButtons()
        refreshAvatar()
        refreshLinear27(refreshPage)
    }

    fun displayCustomBackgroundImage(path: String) {
        val bitmap = BitmapFactory.decodeFile(path) ?: return
        linearBackground?.background = bitmap.toDrawable(activity.resources).apply {
            gravity = Gravity.CENTER
        }
    }

    fun refreshAvatar() {
        val view = avatarView ?: return
        val nameView = activity.findViewById<TextView>(R.id.textview_account_name)
        val pad = GlassStyle.pxFromDp(view, 6f)
        view.setImageResource(R.drawable.lucide_user)
        view.imageTintList = ColorStateList.valueOf(FluentTheme.ACCENT.toColorInt())
        view.scaleType = ImageView.ScaleType.FIT_CENTER
        view.setPadding(pad, pad, pad, pad)
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(FluentTheme.SUBTLE_FILL.toColorInt())
        }
        nameView?.text = "Guest"

        if (!DiscordAccount.isSignedIn) return

        val user = DiscordAccount.current()
        if (user == null) {
            nameView?.text = "Loading..."
            DiscordAccount.ensureLoaded()
            return
        }
        nameView?.text = user.username
        if (user.avatarUrl.isBlank()) return

        DiscordAccount.loadAvatar(user.avatarUrl) { bitmap ->
            if (bitmap == null || activity.isFinishing || activity.isDestroyed || DiscordAccount.current()?.avatarUrl != user.avatarUrl) return@loadAvatar
            view.setPadding(0, 0, 0, 0)
            view.imageTintList = null
            view.scaleType = ImageView.ScaleType.CENTER_CROP
            view.setImageDrawable(RoundedBitmapDrawableFactory.create(activity.resources, bitmap).apply { isCircular = true })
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
        divider.setBackgroundColor(FluentTheme.BORDER_STRONG.toColorInt())
        dividers += divider
        container.addView(divider)
    }

    fun clear() {
        DiscordAccount.removeListener(accountListener)
        navItems.clear()
        dividers.clear()
    }
}
