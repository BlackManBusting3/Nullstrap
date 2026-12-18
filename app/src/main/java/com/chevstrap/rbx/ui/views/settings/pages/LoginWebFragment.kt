package com.chevstrap.rbx.ui.views.settings.pages

import android.annotation.SuppressLint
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
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import chevstrap.preference.PrefsManager
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.SettingsActivity
import com.chevstrap.rbx.enums.DiscordAuthMode
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.SettingsScreenViewModel
import com.chevstrap.rbx.ui.viewModels.settings.pages.IntegrationsViewModel
import com.chevstrap.rbx.utility.DiscordAccount
import com.chevstrap.rbx.utility.DiscordOAuth
import org.json.JSONArray

class LoginWebFragment : Fragment() {
    private var webView: WebView? = null
    private var loadingBar: ProgressBar? = null
    private var oauthCard: View? = null
    private var modePair: MethodPair<IntegrationsViewModel, String>? = null
    private var webViewLoaded = false
    private var extracting = false
    private var done = false

    private val onModeChanged: (String) -> Unit = { renderAuthMode() }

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
                "Discord OAuth sign-in",
                16f,
                FluentTheme.TEXT,
                true
            )
        )
        card.addView(
            LauncherSampleUi.label(
                ctx,
                "Sign in through Discord securely, then return to Nullstrap automatically.",
                12f,
                FluentTheme.SUBTLE
            ).apply { isSingleLine = false },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = LauncherSampleUi.px(ctx, 4f) }
        )
        card.addView(
            LauncherSampleUi.smallButton(ctx, "Continue with Discord") {
                val error = DiscordOAuth.beginLogin(ctx)
                if (error != null) {
                    Toast.makeText(ctx, error, Toast.LENGTH_LONG).show()
                }
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LauncherSampleUi.px(ctx, 42f)
            ).apply { topMargin = LauncherSampleUi.px(ctx, 12f) }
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
        renderAuthMode()
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        App.logger.writeLine("LoginWebFragment::onViewCreated", "Opening Discord login (${PrefsManager.getDiscordAuthMode()})")
    }

    private fun renderAuthMode() {
        val oauth = PrefsManager.isOAuth2Mode()
        oauthCard?.visibility = if (oauth) View.VISIBLE else View.GONE

        if (oauth) {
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
        if (done || extracting || url == null || PrefsManager.isOAuth2Mode()) return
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
        modePair?.removeListener(onModeChanged)
        modePair = null
        oauthCard = null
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
