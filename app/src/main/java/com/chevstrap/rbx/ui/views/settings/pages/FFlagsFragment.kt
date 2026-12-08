package com.chevstrap.rbx.ui.views.settings.pages

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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
import com.chevstrap.rbx.utility.FlagTweaks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FFlagsFragment : Fragment() {

    private val viewModel = FFlagsViewModel()
    private val rows = NullSampleRows { context }
    private var fastFlagsCard: LinearLayout? = null
    private var privilegeButton: TextView? = null
    private var privilegeMode: FlagTweaks.Mode? = null
    private var privilegeProbe = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        App.savedFragmentActivity = requireActivity()
        return inflater.inflate(R.layout.page_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.textview_desc)?.text = str(R.string.menu_fflags_description)

        val parent = view.findViewById<LinearLayout>(R.id.linear2) ?: return
        render(parent)
    }

    override fun onResume() {
        super.onResume()
        refreshPrivilege()
    }

    override fun onDestroyView() {
        fastFlagsCard = null
        privilegeButton = null
        privilegeMode = null
        rows.reset()
        super.onDestroyView()
    }

    private fun render(parent: LinearLayout) {
        val ctx = requireContext()
        rows.reset()

        rows.section(parent, str(R.string.menu_fflags_section_actions))
        rows.action(str(R.string.menu_fflags_add_fast_flag_title), str(R.string.menu_fflags_add_fast_flag_description), R.drawable.lucide_plus, MethodAction { showEditor(null, null) }, true)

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

        val fastBody = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        LauncherSampleUi.collapsibleSection(ctx, parent, str(R.string.menu_fflags_section_fast_flags), viewModel.tweakFlags.size.toString(), body = fastBody)
        val fastCard = LauncherSampleUi.card(ctx)
        fastBody.addView(fastCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = LauncherSampleUi.px(ctx, 3f) })
        fastFlagsCard = fastCard

        renderFastFlags()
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

        viewModel.tweakFlags.forEach { (name, value) ->
            val controls = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_pencil, LauncherSampleUi.MUTED) { showEditor(name, value) })
            controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_trash_2, LauncherSampleUi.DANGER) {
                deleteTweakFlag(name)
            })

            LauncherSampleUi.addCardRow(card, LauncherSampleUi.row(ctx, name, value.ifEmpty { "\"\"" }, null, controls, onClick = { showEditor(name, value) }))
        }
    }

    private fun showEditor(name: String?, value: String?) {
        val ctx = requireContext()
        val pad = LauncherSampleUi.px(ctx, 20f)
        val nameInput = EditText(ctx).apply {
            hint = str(R.string.menu_fflags_name_hint)
            isSingleLine = true
            setText(name.orEmpty())
        }
        val valueInput = EditText(ctx).apply {
            hint = str(R.string.menu_fflags_value_hint)
            isSingleLine = true
            setText(value.orEmpty())
        }
        val layout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, LauncherSampleUi.px(ctx, 8f), pad, 0)
            addView(nameInput)
            addView(valueInput)
        }

        AlertDialog.Builder(ctx)
            .setTitle(if (name == null) str(R.string.menu_fflags_add_fast_flag_title) else name)
            .setView(layout)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val newName = nameInput.text.toString().trim()
                if (newName.isEmpty()) return@setPositiveButton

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
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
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

    private fun applyTweaks(onSuccess: (() -> Unit)? = null) {
        runShell(str(R.string.menu_fflags_tweaks_apply_title), onSuccess = onSuccess) {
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
                        refresh()
                    }
                ) { FlagTweaks.remove() }
            },
            null
        )
    }

    private fun runShell(
        title: String,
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
                    showOutput(title, result.output)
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
            setTextColor(Color.WHITE)
            setPadding(horizontal, vertical, horizontal, vertical)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#333333"))
                cornerRadius = 12f * density
            }
        }

        Toast(ctx).apply {
            this.duration = duration
            view = text
        }.show()
    }

    private fun showOutput(title: String, output: String) {
        val ctx = requireContext()
        val padding = LauncherSampleUi.px(ctx, 16f)
        val text = TextView(ctx).apply {
            this.text = output
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextColor(FluentTheme.TEXT.toColorInt())
            setPadding(padding, padding / 2, padding, padding / 2)
        }
        val scroll = ScrollView(ctx).apply {
            addView(text, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun str(id: Int): String = ResourceManagerEx.getStringOrEmpty(requireContext(), id)
}