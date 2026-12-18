package com.chevstrap.rbx.ui.views.settings.pages

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Toast
import android.widget.TextView
import android.text.format.Formatter
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.SettingsActivity
import com.chevstrap.rbx.enums.DiscordAuthMode
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.views.customDialogs.FluentDialog
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.SettingsScreenViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.IntegrationsViewModel
import com.chevstrap.rbx.utility.DiscordAccount
import com.chevstrap.rbx.integrations.DiscordSdkDownload
import com.chevstrap.rbx.integrations.DiscordSocialPresence
import org.json.JSONArray

class LoginWebFragment : Fragment() {
    private var webView: WebView? = null
    private var loadingBar: ProgressBar? = null
    private var oauthCard: View? = null
    private var sdkDetails: TextView? = null
    private var sdkProgress: ProgressBar? = null
    private var sdkProgressText: TextView? = null
    private var sdkDownloadButton: View? = null
    private var sdkUninstallButton: View? = null
    private var modePair: MethodPair<IntegrationsViewModel, String>? = null
    private var webViewLoaded = false
    private var extracting = false
    private var done = false

    private val onModeChanged: (String) -> Unit = { renderAuthMode() }
    private val onDownloadChanged: (DiscordSdkDownload.DownloadState) -> Unit = { renderSdkState(it) }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        webViewLoaded = false
        extracting = false
        done = false

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val modeTitle = ctx.getString(R.string.menu_integrations_discord_auth_mode_title)
        val pair = MethodPair(
            NullUiRows.integrationsViewModel,
            IntegrationsViewModel::discordAuthMode
        )
        modePair = pair
        val modePill = LauncherSampleUi.pill(
            ctx,
            NullUiRows.options(DiscordAuthMode.entries.map { it.label(ctx) to it.key }),
            pair,
            modeTitle
        )
        val modeRow = LauncherSampleUi.row(
            ctx,
            modeTitle,
            ctx.getString(R.string.menu_integrations_discord_auth_mode_description),
            R.drawable.lucide_user,
            modePill.view,
            null
        )
        root.addView(
            modeRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = LauncherSampleUi.px(ctx, 10f) }
        )

        val content = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        loadingBar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            visibility = View.GONE
        }
        content.addView(
            loadingBar,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LauncherSampleUi.px(ctx, 4f))
        )

        webView = WebView(ctx).apply {
            setBackgroundColor(FluentTheme.BG.toColorInt())
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = settings.userAgentString.replace("; wv", "").replace(Regex("Version/[\\d.]+ "), "")
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false

                override fun onPageFinished(view: WebView, url: String?) {
                    loadingBar?.visibility = View.GONE
                    checkUrl(view, url)
                }

                override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                    checkUrl(view, url)
                }
            }
        }
        content.addView(
            webView,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                LauncherSampleUi.px(ctx, 16f),
                LauncherSampleUi.px(ctx, 14f),
                LauncherSampleUi.px(ctx, 16f),
                LauncherSampleUi.px(ctx, 14f)
            )
            background = LauncherSampleUi.rounded(
                ctx,
                FluentTheme.SURFACE,
                FluentTheme.OVERLAY_RADIUS,
                FluentTheme.BORDER
            )
        }
        card.addView(
            LauncherSampleUi.label(
                ctx,
                "Discord SDK",
                16f,
                FluentTheme.TEXT,
                true
            )
        )
        card.addView(
            LauncherSampleUi.label(
                ctx,
                "Rich Presence uses the account signed in to the Discord app on this device.",
                12f,
                FluentTheme.SUBTLE
            ).apply { isSingleLine = false },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = LauncherSampleUi.px(ctx, 4f) }
        )
        sdkDetails = LauncherSampleUi.label(ctx, "", 12f, FluentTheme.SUBTLE).apply {
            isSingleLine = false
        }
        card.addView(sdkDetails, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = LauncherSampleUi.px(ctx, 12f) })
        sdkProgress = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = ColorStateList.valueOf(FluentTheme.ACCENT.toColorInt())
            progressBackgroundTintList = ColorStateList.valueOf(FluentTheme.SURFACE_2.toColorInt())
            indeterminateTintList = ColorStateList.valueOf(FluentTheme.ACCENT.toColorInt())
            visibility = View.GONE
        }
        card.addView(sdkProgress, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LauncherSampleUi.px(ctx, 8f)
        ).apply { topMargin = LauncherSampleUi.px(ctx, 12f) })
        sdkProgressText = LauncherSampleUi.label(ctx, "", 12f, FluentTheme.SUBTLE).apply {
            isSingleLine = false
            visibility = View.GONE
        }
        card.addView(sdkProgressText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = LauncherSampleUi.px(ctx, 6f) })
        sdkDownloadButton = LauncherSampleUi.smallButton(ctx, "Download Discord SDK") {
                if (!DiscordSdkDownload.discordInstalled(ctx)) {
                    showSdkDialog(
                        "Discord app required",
                        "Install the official Discord app and sign in before using Discord SDK Rich Presence.",
                        "Get Discord",
                        "Cancel"
                    ) {
                            runCatching {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.discord")))
                            }
                    }
                } else if (DiscordSdkDownload.isInstalled(ctx)) {
                    showSdkDialog("Discord SDK installed", "The SDK for this device is already installed.", "OK")
                } else {
                    val abi = DiscordSdkDownload.abi()
                    val size = DiscordSdkDownload.expectedSize(abi)?.let { Formatter.formatShortFileSize(ctx, it) }
                    showSdkDialog(
                        "Download Discord SDK?",
                        "Rich Presence only works while you are signed in to the installed official Discord app.\n\n" +
                            "Discord SDK ${DiscordSdkDownload.VERSION} · ${abi ?: "Unsupported device"}" +
                            (size?.let { " · $it" } ?: ""),
                        "Download",
                        "Cancel"
                    ) {
                            DiscordSdkDownload.download(ctx) { error ->
                                if (!isAdded || view == null) return@download
                                if (error == null) {
                                    DiscordAccount.resetCachedState()
                                    renderSdkState(DiscordSdkDownload.state)
                                    if (PrefsManager.isSdkMode()) {
                                        val ready = DiscordSocialPresence.initialize(requireActivity())
                                        if (!ready) showSdkDialog("SDK could not start", "The SDK was downloaded but could not be loaded. See the Discord error for details.", "OK")
                                    }
                                } else {
                                    showSdkDialog("SDK download failed", error, "OK")
                                }
                            }
                    }
                }
            }
        card.addView(
            sdkDownloadButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LauncherSampleUi.px(ctx, 42f)
            ).apply { topMargin = LauncherSampleUi.px(ctx, 12f) }
        )
        sdkUninstallButton = LauncherSampleUi.smallButton(ctx, "Uninstall Discord SDK") {
                showSdkDialog(
                    "Uninstall Discord SDK?",
                    "Discord SDK Rich Presence will stop until you download it again. If the SDK is in use, its memory and storage will be fully released after restarting Nullstrap.",
                    "Uninstall",
                    "Cancel"
                ) {
                        val removed = DiscordSdkDownload.uninstall(ctx)
                        DiscordAccount.resetCachedState()
                        renderSdkState(DiscordSdkDownload.state)
                        if (!removed) showSdkDialog("Could not uninstall SDK", "Try again after the download has finished.", "OK")
                }
            }
        card.addView(
            sdkUninstallButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LauncherSampleUi.px(ctx, 42f)
            ).apply { topMargin = LauncherSampleUi.px(ctx, 8f) }
        )
        oauthCard = card
        content.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        root.addView(content)
        pair.addListener(onModeChanged)
        DiscordSdkDownload.addListener(onDownloadChanged)
        renderAuthMode()
        return root
    }

    private fun showSdkDialog(
        title: String,
        message: String,
        primary: String,
        secondary: String? = null,
        action: () -> Unit = {}
    ) {
        val activity = activity ?: return
        FluentDialog.showContent(
            activity = activity,
            title = title,
            subtitle = message,
            body = View(activity),
            primaryText = primary,
            secondaryText = secondary,
            onPrimary = { action(); true }
        )
    }

    private fun renderSdkState(state: DiscordSdkDownload.DownloadState) {
        val ctx = context ?: return
        val abi = DiscordSdkDownload.abi()
        val installed = DiscordSdkDownload.isInstalled(ctx)
        val bytes = if (installed) DiscordSdkDownload.library(ctx).length()
            else DiscordSdkDownload.expectedSize(abi)
        val size = bytes?.let { Formatter.formatShortFileSize(ctx, it) } ?: "Unknown size"
        sdkDetails?.text = if (abi == null) {
            "This device architecture is not supported."
        } else {
            "${if (installed) "Installed" else "Available"}: Discord SDK ${DiscordSdkDownload.VERSION}\n$abi · $size"
        }
        sdkDownloadButton?.apply {
            isEnabled = !state.running && !installed && abi != null
            alpha = if (isEnabled) 1f else 0.45f
        }
        sdkUninstallButton?.apply {
            isEnabled = !state.running && installed
            alpha = if (isEnabled) 1f else 0.45f
        }
        sdkProgress?.apply {
            visibility = if (state.running) View.VISIBLE else View.GONE
            isIndeterminate = state.total <= 0 || state.verifying
            if (!isIndeterminate) progress = ((state.bytes * 100 / state.total).coerceIn(0, 100)).toInt()
        }
        sdkProgressText?.apply {
            visibility = if (state.running || state.error != null) View.VISIBLE else View.GONE
            text = when {
                state.verifying -> "Verifying download…"
                state.running && state.total > 0 -> "Downloading ${Formatter.formatShortFileSize(ctx, state.bytes)} / ${Formatter.formatShortFileSize(ctx, state.total)} · ${(state.bytes * 100 / state.total).coerceIn(0, 100)}%"
                state.running -> "Downloading ${Formatter.formatShortFileSize(ctx, state.bytes)}…"
                else -> state.error.orEmpty()
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.logger.writeLine("LoginWebFragment::onViewCreated", "Opening Discord login (${PrefsManager.getDiscordAuthMode()})")
    }

    private fun renderAuthMode() {
        val sdk = PrefsManager.isSdkMode()
        oauthCard?.visibility = if (sdk) View.VISIBLE else View.GONE

        if (sdk) {
            if (DiscordSdkDownload.isInstalled(requireContext())) {
                activity?.let { DiscordSocialPresence.initialize(it) }
            }
            webView?.let { view ->
                if (view.visibility == View.VISIBLE) {
                    view.stopLoading()
                    view.onPause()
                }
                view.visibility = View.GONE
            }
            loadingBar?.visibility = View.GONE
            return
        }

        val view = webView ?: return
        view.visibility = View.VISIBLE
        if (!webViewLoaded) {
            webViewLoaded = true
            loadingBar?.visibility = View.VISIBLE
            view.loadUrl(LOGIN_URL)
        } else {
            view.onResume()
            loadingBar?.visibility = if (extracting && !done) View.VISIBLE else View.GONE
        }
    }

    private fun checkUrl(view: WebView, url: String?) {
        if (done || extracting || url == null || PrefsManager.isSdkMode()) return
        if (!url.contains("discord.com/app") && !url.contains("discord.com/channels")) return
        extracting = true
        loadingBar?.visibility = View.VISIBLE
        extractToken(view, 0)
    }

    private fun extractToken(view: WebView, attempt: Int) {
        if (done || webView == null) return
        view.evaluateJavascript(TOKEN_JS) { raw ->
            val token = try { JSONArray("[$raw]").optString(0).orEmpty() } catch (_: Exception) { "" }
            if (token.isNotBlank() && token != "null") {
                onTokenRetrieved(token)
            } else if (attempt < 10) {
                view.postDelayed({ extractToken(view, attempt + 1) }, 500L)
            } else {
                extracting = false
                loadingBar?.visibility = View.GONE
                context?.let { Toast.makeText(it, "Could not read the Discord session, try logging in again.", Toast.LENGTH_LONG).show() }
                App.logger.writeLine("LoginWebFragment::extractToken", "Token not found after ${attempt + 1} attempts")
            }
        }
    }

    private fun onTokenRetrieved(token: String) {
        done = true
        try {
            DiscordAccount.setToken(token)
        } catch (e: Exception) {
            App.logger.writeException("LoginWebFragment::onTokenRetrieved", e)
        }
        webView?.visibility = View.GONE
        loadingBar?.visibility = View.GONE
        (activity as? SettingsActivity)?.movePage(SettingsScreenViewModel.PAGE_LOGGED)
    }

    override fun onDestroyView() {
        DiscordSdkDownload.removeListener(onDownloadChanged)
        modePair?.removeListener(onModeChanged)
        modePair = null
        oauthCard = null
        sdkDetails = null
        sdkProgress = null
        sdkProgressText = null
        sdkDownloadButton = null
        sdkUninstallButton = null
        webView?.apply {
            stopLoading()
            webViewClient = WebViewClient()
            destroy()
        }
        webView = null
        loadingBar = null
        super.onDestroyView()
    }

    companion object {
        private const val LOGIN_URL = "https://discord.com/login"
        private const val TOKEN_JS = "(function(){try{var i=document.createElement('iframe');i.style.display='none';document.body.appendChild(i);var t=i.contentWindow.localStorage.token;i.remove();return t?JSON.parse(t):'';}catch(e){return '';}})()"
    }
}
