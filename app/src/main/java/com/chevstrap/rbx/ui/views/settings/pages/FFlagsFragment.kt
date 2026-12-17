package com.chevstrap.rbx.ui.views.settings.pages

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.Frontend
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.MethodPair
import com.chevstrap.rbx.ui.viewModels.settings.pages.FFlagsViewModel
import com.chevstrap.rbx.ui.views.customDialogs.FluentDialog
import com.chevstrap.rbx.utility.FlagTweaks
import com.chevstrap.rbx.utility.fflags.FastFlagAllowlist
import com.chevstrap.rbx.utility.fflags.FastFlagValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FFlagsFragment : Fragment() {
    private var flagQuery = ""

    private val viewModel = FFlagsViewModel()
    private val rows = NullSampleRows { context }
    private var fastFlagsCard: LinearLayout? = null
    private var privilegeButton: TextView? = null
    private var privilegeMode: FlagTweaks.Mode? = null
    private var privilegeProbe = 0
    private var allowlist: Set<String> = FastFlagAllowlist.FALLBACK
    private var allowlistStatus: TextView? = null
    private var allowlistSource: TextView? = null
    private var allowlistRefreshRequested = false
    private var activeFlagsText: TextView? = null
    private var activeFlagsProbe = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        App.savedFragmentActivity = requireActivity()
        return inflater.inflate(R.layout.page_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        LauncherSampleUi.styleCompactPage(view)

        view.findViewById<TextView>(R.id.textview_desc)?.apply {
            text = str(R.string.menu_fflags_description)
            setTextColor(FluentTheme.MUTED.toColorInt())
        }

        allowlist = FastFlagAllowlist.cached(requireContext())

        val parent = view.findViewById<LinearLayout>(R.id.linear2) ?: return
        render(parent)

        if (!allowlistRefreshRequested) {
            allowlistRefreshRequested = true
            refreshAllowlist(showToast = false)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPrivilege()
    }

    override fun onDestroyView() {
        fastFlagsCard = null
        allowlistSource = null
        privilegeButton = null
        privilegeMode = null
        activeFlagsText = null
        activeFlagsProbe++
        rows.reset()
        super.onDestroyView()
    }

    private fun render(parent: LinearLayout) {
        val ctx = requireContext()
        rows.reset()

        rows.section(parent, str(R.string.menu_fflags_section_actions))
        val lastApplied = ctx.getSharedPreferences("fflag_apply_status", android.content.Context.MODE_PRIVATE).getString("fingerprint", null)
        val state = when {
            lastApplied == null -> "Saved locally; no successful apply recorded"
            lastApplied == flagsFingerprint() -> "Matches the last successful apply; runtime state is not verified"
            else -> "Saved changes differ from the last successful apply"
        }
        rows.row(title = "Saved / applied", subtitle = "$state. Target: com.roblox.client; relaunch Roblox after applying.", icon = R.drawable.lucide_info)
        if (FluentTheme.compactGuiEnabled) {
            privilegeButton = LauncherSampleUi.smallButton(ctx, privilegeLabel(privilegeMode)) { onPrivilegeClick() }
            rows.row(title = str(R.string.menu_fflags_privilege_title), subtitle = str(R.string.menu_fflags_privilege_description), icon = R.drawable.lucide_shield_check, control = privilegeButton)
        }
        rows.action(str(R.string.menu_fflags_add_fast_flag_title), str(R.string.menu_fflags_add_fast_flag_description), R.drawable.lucide_plus, MethodAction { showEditor(null, null) }, true)

        if (FluentTheme.compactGuiEnabled) {
            rows.action(str(R.string.menu_fflags_tweaks_remove_title), str(R.string.menu_fflags_tweaks_remove_description), R.drawable.lucide_trash_2, MethodAction { requirePrivilege { confirmTweaksRemove() } }, true, LauncherSampleUi.DANGER)
            rows.action(str(R.string.menu_fflags_tweaks_view_title), str(R.string.menu_fflags_tweaks_view_description), R.drawable.lucide_activity, MethodAction { requirePrivilege { viewTweaks() } }, true)
        } else {
        rows.section(
            parent,
            str(R.string.menu_fflags_section_tweaks),
            getString(R.string.menu_fflags_tweaks_count, FlagTweaks.currentTweaks().selectedCount)
        )
        privilegeButton = LauncherSampleUi.smallButton(ctx, privilegeLabel(privilegeMode)) { onPrivilegeClick() }
        rows.row(
            title = str(R.string.menu_fflags_privilege_title),
            subtitle = str(R.string.menu_fflags_privilege_description),
            icon = R.drawable.lucide_shield_check,
            control = privilegeButton
        )
        rows.toggle("tweaks_fps", str(R.string.menu_fflags_tweaks_fps_title), str(R.string.menu_fflags_tweaks_fps_description), MethodPair(viewModel, FFlagsViewModel::flagTweakFps), R.drawable.lucide_zap, onToggle = { refresh() })
        rows.toggle("tweaks_fps_counter", str(R.string.menu_fflags_tweaks_fps_counter_title), str(R.string.menu_fflags_tweaks_fps_counter_description), MethodPair(viewModel, FFlagsViewModel::flagTweakFpsCounter), R.drawable.lucide_activity, onToggle = { refresh() })
        rows.toggle("tweaks_sky", str(R.string.menu_fflags_tweaks_sky_title), str(R.string.menu_fflags_tweaks_sky_description), MethodPair(viewModel, FFlagsViewModel::flagTweakSky), R.drawable.lucide_palette, onToggle = { refresh() })
        rows.toggle("tweaks_grass", str(R.string.menu_fflags_tweaks_grass_title), str(R.string.menu_fflags_tweaks_grass_description), MethodPair(viewModel, FFlagsViewModel::flagTweakGrass), R.drawable.lucide_activity, onToggle = { refresh() })
        rows.toggle("tweaks_shadows", str(R.string.menu_fflags_tweaks_shadows_title), str(R.string.menu_fflags_tweaks_shadows_description), MethodPair(viewModel, FFlagsViewModel::flagTweakShadows), R.drawable.lucide_layers, onToggle = { refresh() })
        rows.toggle("tweaks_textures", str(R.string.menu_fflags_tweaks_textures_title), str(R.string.menu_fflags_tweaks_textures_description), MethodPair(viewModel, FFlagsViewModel::flagTweakTextures), R.drawable.lucide_image, onToggle = { refresh() })
        rows.action(str(R.string.menu_fflags_tweaks_apply_title), str(R.string.menu_fflags_tweaks_apply_description), R.drawable.lucide_play, MethodAction { requirePrivilege { applyTweaks() } }, true)
        rows.action(str(R.string.menu_fflags_tweaks_view_title), str(R.string.menu_fflags_tweaks_view_description), R.drawable.lucide_activity, MethodAction { requirePrivilege { viewTweaks() } }, true)
        rows.action(str(R.string.menu_fflags_tweaks_remove_title), str(R.string.menu_fflags_tweaks_remove_description), R.drawable.lucide_trash_2, MethodAction { requirePrivilege { confirmTweaksRemove() } }, true, LauncherSampleUi.DANGER)
        }

        rows.section(parent, "FastFlag allowlist")
        rows.toggle(
            "validate_fflag_allowlist",
            "Validate FastFlag allowlist",
            "Compare against cached PC client-settings keys; Android override eligibility is not verified.",
            MethodPair(viewModel, FFlagsViewModel::validateFastFlagAllowlist),
            R.drawable.lucide_shield_check,
            onToggle = { refresh() }
        )
        allowlistStatus = LauncherSampleUi.label(
            ctx,
            allowlistSummary(),
            12f,
            if (viewModel.validateFastFlagAllowlist) FluentTheme.MUTED else FluentTheme.SUCCESS
        )
        allowlistSource = rows.row(
            title = "Allowlist status",
            subtitle = FastFlagAllowlist.source(requireContext()),
            icon = R.drawable.lucide_check,
            control = allowlistStatus
        )?.findViewWithTag<TextView>(LauncherSampleUi.SUBTITLE_TAG)
        rows.action("Allowlist source details", "View cache status, update time and Android compatibility.", R.drawable.lucide_info,
            MethodAction { FluentDialog.showText(requireActivity(), "Allowlist source", FastFlagAllowlist.source(requireContext()), getString(android.R.string.ok)) }, true)
        rows.action(
            "Refresh allowlist",
            "Fetch the latest list and keep an offline copy.",
            R.drawable.lucide_activity,
            MethodAction { refreshAllowlist(showToast = true) }
        )
        rows.action(
            "Clean List",
            "Remove every FastFlag that is not on the allowlist.",
            R.drawable.lucide_trash_2,
            MethodAction { cleanAllowlist() },
            true,
            LauncherSampleUi.WARNING
        )

        if (FluentTheme.compactGuiEnabled) {
            rows.section(parent, "Applied FastFlags")
            rows.row(title = "On-device flags file", subtitle = "Read from ClientAppSettings.json. Roblox runtime acceptance is not verified.", icon = R.drawable.lucide_info)
            val code = TextView(ctx).apply {
                text = "Checking applied flags…"
                typeface = android.graphics.Typeface.MONOSPACE
                textSize = 12f
                setTextColor(FluentTheme.TEXT.toColorInt())
                setTextIsSelectable(true)
                setPadding(LauncherSampleUi.px(ctx, 14f), LauncherSampleUi.px(ctx, 12f), LauncherSampleUi.px(ctx, 14f), LauncherSampleUi.px(ctx, 12f))
                background = LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE_2, FluentTheme.CARD_RADIUS, FluentTheme.BORDER_STRONG)
            }
            activeFlagsText = code
            rows.panel { panel ->
                panel.visibility = View.VISIBLE
                panel.addView(code, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            }
            if (privilegeMode != null) refreshActiveFlags()
        } else {
            activeFlagsText = null
        }

        val fastBody = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; tag = LauncherSampleUi.GROUP_TAG }
        LauncherSampleUi.collapsibleSection(ctx, parent, str(R.string.menu_fflags_section_fast_flags), viewModel.tweakFlags.size.toString(), body = fastBody)
        fastBody.addView(LauncherSampleUi.searchField(ctx, "Search FastFlags", flagQuery) {
            flagQuery = it.trim()
            renderFastFlags()
        })
        val fastCard = LauncherSampleUi.group(ctx)
        fastBody.addView(fastCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = LauncherSampleUi.px(ctx, 3f) })
        fastFlagsCard = fastCard

        renderFastFlags()
        LauncherSampleUi.addSectionSearch(parent, "Search flags and settings") { query ->
            flagQuery = query
            renderFastFlags()
        }
    }

    private fun refresh() {
        val parent = view?.findViewById<LinearLayout>(R.id.linear2) ?: return
        parent.removeAllViews()
        render(parent)
    }

    private fun renderFastFlags() {
        val ctx = context ?: return
        val card = fastFlagsCard ?: return
        card.removeAllViews()

        if (viewModel.tweakFlags.isEmpty()) {
            LauncherSampleUi.addCardRow(card, LauncherSampleUi.row(ctx, str(R.string.menu_fflags_empty_title), str(R.string.menu_fflags_empty_description), R.drawable.lucide_flag, null))
            return
        }

        val matches = viewModel.tweakFlags.filter { (name, value) -> name.contains(flagQuery, true) || value.contains(flagQuery, true) }
        if (matches.isEmpty()) {
            LauncherSampleUi.addCardRow(card, LauncherSampleUi.row(ctx, "No matching flags", null, R.drawable.lucide_flag, null))
            return
        }
        matches.forEach { (name, value) ->
            val controls = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            LauncherSampleUi.markWideControl(controls)
            controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_pencil, LauncherSampleUi.MUTED) { showEditor(name, value) })
            controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_trash_2, LauncherSampleUi.DANGER) {
                deleteTweakFlag(name)
            })

            val validationOn = viewModel.validateFastFlagAllowlist
            val invalid = validationOn && !FastFlagValidator.isAllowed(name, allowlist, true)
            val subtitle = when {
                invalid -> "Not on the allowlist"
                value.isEmpty() -> "\"\""
                else -> value
            }
            val iconColor = if (invalid) LauncherSampleUi.WARNING else null
            LauncherSampleUi.addCardRow(
                card,
                LauncherSampleUi.row(
                    ctx,
                    name,
                    subtitle,
                    if (invalid) R.drawable.lucide_triangle_alert else null,
                    controls,
                    onClick = { showEditor(name, value) },
                    iconColor = iconColor
                )
            )
        }
    }

    private fun allowlistSummary(): String =
        FastFlagValidator.summary(
            viewModel.tweakFlags,
            allowlist,
            viewModel.validateFastFlagAllowlist
        )

    private fun refreshAllowlist(showToast: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            val previous = allowlist
            val updated = FastFlagAllowlist.refresh(requireContext())
            allowlist = updated
            if (!isAdded) return@launch
            allowlistStatus?.text = allowlistSummary()
            allowlistSource?.text = FastFlagAllowlist.source(requireContext())
            if (updated != previous) {
                refresh()
                if (showToast) {
                    showDarkToast("Allowlist updated (${updated.size} flags)", Toast.LENGTH_SHORT)
                }
            } else if (showToast) {
                showDarkToast("Allowlist is up to date (${updated.size} flags)", Toast.LENGTH_SHORT)
            }
        }
    }

    private fun cleanAllowlist() {
        if (!viewModel.validateFastFlagAllowlist) {
            showDarkToast("Enable allowlist validation first", Toast.LENGTH_SHORT)
            return
        }
        val disallowed = viewModel.tweakFlags.keys.filter { !FastFlagValidator.isAllowed(it, allowlist, true) }
        if (disallowed.isEmpty()) {
            showDarkToast("No disallowed flags to remove", Toast.LENGTH_SHORT)
            return
        }
        val ctx = requireContext()
        val preview = LauncherSampleUi.label(ctx, "The source is not a verified Android override allowlist. Valid Android flags may be removed.\n\n" + disallowed.joinToString("\n"), 13f, LauncherSampleUi.TEXT).apply {
            maxLines = Int.MAX_VALUE
            setPadding(LauncherSampleUi.px(ctx, 24f), 0, LauncherSampleUi.px(ctx, 24f), LauncherSampleUi.px(ctx, 16f))
        }
        FluentDialog.showContent(
            activity = requireActivity(),
            title = "Remove ${disallowed.size} flag(s)?",
            body = preview,
            primaryText = "Remove",
            secondaryText = getString(android.R.string.cancel),
            onPrimary = {
                val removed = viewModel.cleanDisallowedFlags(allowlist)
                refresh()
                if (FluentTheme.compactGuiEnabled) {
                    requirePrivilege(onNoPrivilege = { showDarkToast("Saved changes; privileged access is needed to apply them", Toast.LENGTH_LONG) }) {
                        applyTweaks { showDarkToast("Removed $removed disallowed flag(s)", Toast.LENGTH_SHORT) }
                    }
                } else showDarkToast("Removed $removed disallowed flag(s)", Toast.LENGTH_SHORT)
                true
            }
        )
    }

    private fun showEditor(name: String?, value: String?) {
        val ctx = requireContext()
        val nameInput = FluentDialog.inputField(
            ctx,
            str(R.string.menu_fflags_name_hint),
            name.orEmpty()
        )
        val valueInput = FluentDialog.inputField(
            ctx,
            str(R.string.menu_fflags_value_hint),
            value.orEmpty()
        )
        val layout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                LauncherSampleUi.px(ctx, 24f),
                0,
                LauncherSampleUi.px(ctx, 24f),
                LauncherSampleUi.px(ctx, 20f)
            )
            addView(nameInput)
            addView(
                valueInput,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = LauncherSampleUi.px(ctx, 10f) }
            )
            if (name != null && viewModel.validateFastFlagAllowlist && !FastFlagValidator.isAllowed(name, allowlist, true)) {
                addView(
                    LauncherSampleUi.label(
                        ctx,
                        "This flag is not on the allowlist. It can still be saved, but Clean List will remove it.",
                        12f,
                        LauncherSampleUi.WARNING
                    ),
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = LauncherSampleUi.px(ctx, 8f) }
                )
            }
        }

        FluentDialog.showContent(
            activity = requireActivity(),
            title = if (name == null) str(R.string.menu_fflags_add_fast_flag_title) else name,
            icon = R.drawable.lucide_flag,
            body = layout,
            primaryText = getString(android.R.string.ok),
            secondaryText = getString(android.R.string.cancel),
            showKeyboard = true,
            onShown = { nameInput.requestFocus() },
            onPrimary = {
                val newName = nameInput.text.toString().trim()
                if (newName.isEmpty()) {
                    nameInput.error = str(R.string.menu_mods_name_required)
                    false
                } else {
                    viewModel.setTweakFlag(newName, valueInput.text.toString(), name)
                    refresh()
                    requirePrivilege(
                        onNoPrivilege = {
                            showDarkToast(str(R.string.menu_fflags_fast_flag_saved_unapplied), Toast.LENGTH_LONG)
                        }
                    ) {
                        applyTweaks {
                            showDarkToast(str(R.string.menu_fflags_fast_flag_saved), Toast.LENGTH_SHORT)
                        }
                    }
                    true
                }
            }
        )
    }

    private fun deleteTweakFlag(name: String) {
        viewModel.removeTweakFlag(name)
        refresh()
        requirePrivilege(
            onNoPrivilege = {
                showDarkToast(str(R.string.menu_fflags_fast_flag_removed_unapplied), Toast.LENGTH_LONG)
            }
        ) {
            applyTweaks {
                showDarkToast(str(R.string.menu_fflags_fast_flag_removed), Toast.LENGTH_SHORT)
            }
        }
    }

    private fun privilegeLabel(mode: FlagTweaks.Mode?): String {
        return when (mode) {
            null -> str(R.string.menu_fflags_privilege_checking)
            FlagTweaks.Mode.NATIVE_ROOT -> str(R.string.menu_fflags_privilege_native_root)
            FlagTweaks.Mode.SHIZUKU -> str(R.string.menu_fflags_privilege_shizuku)
            FlagTweaks.Mode.NONE -> str(R.string.menu_fflags_privilege_unavailable)
        }
    }

    private fun updatePrivilegeLabel() {
        privilegeButton?.text = privilegeLabel(privilegeMode)
    }

    private fun refreshPrivilege() {
        if (!isAdded) return
        privilegeMode = null
        updatePrivilegeLabel()
        probePrivilege()
    }

    private fun probePrivilege(onDetected: ((FlagTweaks.Mode) -> Unit)? = null) {
        if (!isAdded) return
        val request = ++privilegeProbe
        viewLifecycleOwner.lifecycleScope.launch {
            val detected = withContext(Dispatchers.IO) {
                try {
                    FlagTweaks.refreshMode()
                } catch (_: Exception) {
                    FlagTweaks.Mode.NONE
                }
            }
            if (!isAdded || request != privilegeProbe) return@launch

            privilegeMode = detected
            updatePrivilegeLabel()
            refreshActiveFlags()
            onDetected?.invoke(detected)
        }
    }

    private fun onPrivilegeClick() {
        when (privilegeMode) {
            null -> refreshPrivilege()
            FlagTweaks.Mode.NATIVE_ROOT,
            FlagTweaks.Mode.SHIZUKU -> showOutput(
                str(R.string.menu_fflags_privilege_title),
                "${privilegeLabel(privilegeMode)} is active."
            )

            FlagTweaks.Mode.NONE -> {
                FlagTweaks.requestShizuku()
            }
        }
    }

    private fun requirePrivilege(onNoPrivilege: (() -> Unit)? = null, action: () -> Unit) {
        when (privilegeMode) {
            FlagTweaks.Mode.NATIVE_ROOT,
            FlagTweaks.Mode.SHIZUKU -> action()

            FlagTweaks.Mode.NONE -> {
                if (onNoPrivilege != null) {
                    onNoPrivilege()
                } else {
                    Frontend.showMessageBox(requireActivity(), str(R.string.menu_fflags_tweaks_no_privilege))
                }
            }

            null -> probePrivilege { mode ->
                if (mode == FlagTweaks.Mode.NONE) {
                    if (onNoPrivilege != null) {
                        onNoPrivilege()
                    } else {
                        Frontend.showMessageBox(requireActivity(), str(R.string.menu_fflags_tweaks_no_privilege))
                    }
                } else {
                    action()
                }
            }
        }
    }

    private fun flagsFingerprint(): String = FlagTweaks.currentTweaks().toString() + "|" + viewModel.tweakFlags.toSortedMap().toString()

    private fun refreshActiveFlags() {
        val target = activeFlagsText ?: return
        val request = ++activeFlagsProbe
        if (privilegeMode == FlagTweaks.Mode.NONE) {
            target.text = "Unavailable: grant Shizuku or root access to read the applied flags."
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { FlagTweaks.view() }
            if (!isAdded || request != activeFlagsProbe || target !== activeFlagsText) return@launch
            val file = result.output.substringAfter("== flags file ==", "").substringBefore("== fps ==").trim()
            target.text = when {
                !result.success -> "Could not read applied flags: ${result.output}"
                file == "(no flags file)" -> "{}\n\nNo flags file found."
                file.isBlank() -> "Could not read applied flags."
                else -> runCatching { org.json.JSONObject(file).toString(2) }.getOrDefault(file)
            }
        }
    }

    private fun applyTweaks(onSuccess: (() -> Unit)? = null) {
        val fingerprint = flagsFingerprint()
        runShell(str(R.string.menu_fflags_tweaks_apply_title), showSuccessOutput = !FluentTheme.compactGuiEnabled, onSuccess = {
            context?.getSharedPreferences("fflag_apply_status", android.content.Context.MODE_PRIVATE)?.edit()?.putString("fingerprint", fingerprint)?.apply()
            onSuccess?.invoke()
            refresh()
        }) {
            FlagTweaks.apply(FlagTweaks.currentTweaks(), viewModel.tweakFlags)
        }
    }

    private fun viewTweaks() {
        runShell(str(R.string.menu_fflags_tweaks_view_title)) { FlagTweaks.view() }
    }

    private fun confirmTweaksRemove() {
        Frontend.showMessageBoxWithRunnable(
            requireActivity(),
            str(R.string.menu_fflags_tweaks_remove_confirm),
            true,
            {
                runShell(
                    str(R.string.menu_fflags_tweaks_remove_title),
                    onSuccess = {
                        FlagTweaks.resetTweaks()
                        viewModel.clearTweakFlags()
                        context?.getSharedPreferences("fflag_apply_status", android.content.Context.MODE_PRIVATE)?.edit()?.remove("fingerprint")?.apply()
                        refresh()
                    }
                ) { FlagTweaks.remove() }
            },
            null
        )
    }

    private fun runShell(
        title: String,
        showSuccessOutput: Boolean = true,
        onSuccess: (() -> Unit)? = null,
        command: () -> FlagTweaks.ShellResult
    ) {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val result = try {
                command()
            } catch (e: Exception) {
                FlagTweaks.ShellResult(false, e.message.orEmpty())
            }

            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext

                if (result.success) {
                    onSuccess?.invoke()
                    if (showSuccessOutput) showOutput(title, result.output)
                } else {
                    Frontend.showMessageBox(
                        requireActivity(),
                        getString(R.string.menu_fflags_tweaks_failed, result.output.take(400))
                    )
                }
            }
        }
    }

    private fun showDarkToast(message: CharSequence, duration: Int) {
        val ctx = context ?: return
        val density = resources.displayMetrics.density
        val horizontal = (16f * density).toInt()
        val vertical = (10f * density).toInt()
        val text = TextView(ctx).apply {
            this.text = message
            textSize = 13f
            setTextColor(FluentTheme.TEXT.toColorInt())
            setPadding(horizontal, vertical, horizontal, vertical)
            background = LauncherSampleUi.rounded(ctx, FluentTheme.SURFACE_2, FluentTheme.CARD_RADIUS, FluentTheme.BORDER_STRONG)
        }

        Toast(ctx).apply {
            this.duration = duration
            view = text
        }.show()
    }

    private fun showOutput(title: String, output: String) {
        FluentDialog.showText(
            activity = requireActivity(),
            title = title,
            text = output,
            primaryText = getString(android.R.string.ok)
        )
    }

    private fun str(id: Int): String = ResourceManagerEx.getStringOrEmpty(requireContext(), id)
}
