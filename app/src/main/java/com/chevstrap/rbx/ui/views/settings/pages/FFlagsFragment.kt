package com.chevstrap.rbx.ui.views.settings.pages

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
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
    private var flagsCard: LinearLayout? = null
    private var fastFlagsCard: LinearLayout? = null
    private var query = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        App.savedFragmentActivity = requireActivity()
        return inflater.inflate(R.layout.page_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.textview_desc)?.text = str(R.string.menu_fflags_description)

        val parent = view.findViewById<LinearLayout>(R.id.linear2) ?: return
        render(parent)

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val available = viewModel.isAutoexecuteAvailable() || FlagTweaks.mode() != FlagTweaks.Mode.NONE
            withContext(Dispatchers.Main) {
                if (!isAdded || available) return@withContext
                Frontend.showMessageBox(requireActivity(), str(R.string.dialog_mods_delta_autoexecute_missing))
            }
        }
    }

    override fun onDestroyView() {
        flagsCard = null
        rows.reset()
        super.onDestroyView()
    }

    private fun render(parent: LinearLayout) {
        val ctx = requireContext()
        rows.reset()

        rows.section(parent, str(R.string.menu_fflags_section_actions))
        rows.toggle(id = "fflags_enabled", title = str(R.string.menu_fflags_enable_title), subtitle = str(R.string.menu_fflags_enable_description), method = MethodPair(viewModel, FFlagsViewModel::enabled), icon = R.drawable.lucide_flag)
        rows.action(str(R.string.menu_fflags_add_title), str(R.string.menu_fflags_add_description), R.drawable.lucide_plus, MethodAction { showEditor(null, null) }, true)
        rows.action(str(R.string.menu_fflags_add_fast_flag_title), str(R.string.menu_fflags_add_fast_flag_description), R.drawable.lucide_plus, MethodAction { showEditor(null, null, true) }, true)
        rows.action(str(R.string.menu_fflags_import_title), str(R.string.menu_fflags_import_description), R.drawable.lucide_upload, MethodAction { showImport() }, true)
        rows.action(str(R.string.menu_fflags_copy_title), str(R.string.menu_fflags_copy_description), R.drawable.lucide_copy, MethodAction { copyJson() }, true)
        rows.action(str(R.string.menu_fflags_clear_title), str(R.string.menu_fflags_clear_description), R.drawable.lucide_trash_2, MethodAction { confirmClear() }, true, LauncherSampleUi.DANGER)

        rows.section(
            parent,
            str(R.string.menu_fflags_section_tweaks),
            getString(R.string.menu_fflags_tweaks_count, FlagTweaks.currentTweaks().selectedCount)
        )
        rows.row(
            title = str(R.string.menu_fflags_privilege_title),
            subtitle = str(R.string.menu_fflags_privilege_description),
            icon = R.drawable.lucide_shield_check,
            control = LauncherSampleUi.smallButton(ctx, privilegeLabel()) { onPrivilegeClick() }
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

        val body = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        LauncherSampleUi.collapsibleSection(ctx, parent, str(R.string.menu_fflags_section_flags), viewModel.flags.size.toString(), body = body)
        body.addView(LauncherSampleUi.searchField(ctx, str(R.string.menu_fflags_search_hint), query) {
            query = it
            renderFlags()
        })

        val card = LauncherSampleUi.card(ctx)
        body.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = LauncherSampleUi.px(ctx, 3f) })
        flagsCard = card

        renderFlags()
        renderFastFlags()
    }

    private fun refresh() {
        val parent = view?.findViewById<LinearLayout>(R.id.linear2) ?: return
        while (parent.childCount > 1) parent.removeViewAt(1)
        render(parent)
    }

    private fun renderFlags() {
        val ctx = context ?: return
        val card = flagsCard ?: return
        card.removeAllViews()

        val visible = viewModel.flags.filter { (name, value) ->
            query.isBlank() || name.contains(query, true) || value.contains(query, true)
        }

        if (visible.isEmpty()) {
            LauncherSampleUi.addCardRow(card, LauncherSampleUi.row(ctx, str(R.string.menu_fflags_empty_title), str(R.string.menu_fflags_empty_description), R.drawable.lucide_flag, null))
            return
        }

        visible.forEach { (name, value) ->
            val controls = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_pencil, LauncherSampleUi.MUTED) { showEditor(name, value) })
            controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_trash_2, LauncherSampleUi.DANGER) {
                viewModel.remove(name)
                refresh()
            })

            LauncherSampleUi.addCardRow(card, LauncherSampleUi.row(ctx, name, value.ifEmpty { "\"\"" }, null, controls, onClick = { showEditor(name, value) }))
        }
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
            controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_pencil, LauncherSampleUi.MUTED) { showEditor(name, value, true) })
            controls.addView(LauncherSampleUi.iconButton(ctx, R.drawable.lucide_trash_2, LauncherSampleUi.DANGER) {
                viewModel.removeTweakFlag(name)
                refresh()
            })

            LauncherSampleUi.addCardRow(card, LauncherSampleUi.row(ctx, name, value.ifEmpty { "\"\"" }, null, controls, onClick = { showEditor(name, value, true) }))
        }
    }

    private fun showEditor(name: String?, value: String?, direct: Boolean = false) {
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

        val addTitle = if (direct) {
            str(R.string.menu_fflags_add_fast_flag_title)
        } else {
            str(R.string.menu_fflags_add_title)
        }

        AlertDialog.Builder(ctx)
            .setTitle(if (name == null) addTitle else name)
            .setView(layout)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val newName = nameInput.text.toString().trim()
                if (newName.isEmpty()) return@setPositiveButton

                if (direct) {
                    viewModel.setTweakFlag(newName, valueInput.text.toString(), name)
                    refresh()
                    if (FlagTweaks.mode() == FlagTweaks.Mode.NONE) {
                        Toast.makeText(ctx, R.string.menu_fflags_fast_flag_saved_unapplied, Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(ctx, R.string.menu_fflags_fast_flag_saved, Toast.LENGTH_SHORT).show()
                        applyTweaks()
                    }
                } else {
                    viewModel.set(newName, valueInput.text.toString(), name)
                    refresh()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showImport() {
        val ctx = requireContext()
        val pad = LauncherSampleUi.px(ctx, 20f)
        val input = EditText(ctx).apply {
            hint = "{\n  \"FFlagName\": \"value\"\n}"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            minLines = 6
            maxLines = 12
            gravity = Gravity.TOP or Gravity.START
        }
        val layout = LinearLayout(ctx).apply {
            setPadding(pad, LauncherSampleUi.px(ctx, 8f), pad, 0)
            addView(input, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }

        AlertDialog.Builder(ctx)
            .setTitle(str(R.string.menu_fflags_import_title))
            .setView(layout)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val count = viewModel.importJson(input.text.toString())
                if (count == null) {
                    Frontend.showMessageBox(requireActivity(), str(R.string.menu_fflags_invalid_json))
                    return@setPositiveButton
                }
                Toast.makeText(ctx, getString(R.string.menu_fflags_imported, count), Toast.LENGTH_SHORT).show()
                refresh()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun copyJson() {
        val ctx = requireContext()
        val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("FFlags", viewModel.exportJson()))
        Toast.makeText(ctx, str(R.string.menu_fflags_copied), Toast.LENGTH_SHORT).show()
    }

    private fun confirmClear() {
        Frontend.showMessageBoxWithRunnable(
            requireActivity(),
            str(R.string.menu_fflags_clear_confirm),
            true,
            {
                viewModel.clear()
                if (isAdded) refresh()
            },
            null
        )
    }

    private fun privilegeLabel(): String {
        return when (FlagTweaks.mode()) {
            FlagTweaks.Mode.NATIVE_ROOT -> str(R.string.menu_fflags_privilege_native_root)
            FlagTweaks.Mode.SHIZUKU -> str(R.string.menu_fflags_privilege_shizuku)
            FlagTweaks.Mode.NONE -> str(R.string.menu_fflags_privilege_unavailable)
        }
    }

    private fun onPrivilegeClick() {
        when (FlagTweaks.mode()) {
            FlagTweaks.Mode.NATIVE_ROOT,
            FlagTweaks.Mode.SHIZUKU -> showOutput(
                str(R.string.menu_fflags_privilege_title),
                "${privilegeLabel()} is active."
            )

            FlagTweaks.Mode.NONE -> {
                FlagTweaks.requestShizuku()
                refresh()
            }
        }
    }

    private fun requirePrivilege(action: () -> Unit) {
        if (FlagTweaks.mode() == FlagTweaks.Mode.NONE) {
            Frontend.showMessageBox(requireActivity(), str(R.string.menu_fflags_tweaks_no_privilege))
            return
        }
        action()
    }

    private fun applyTweaks() {
        val allFlags = LinkedHashMap<String, String>()
        allFlags.putAll(viewModel.flags)
        allFlags.putAll(viewModel.tweakFlags)
        runShell { FlagTweaks.apply(FlagTweaks.currentTweaks(), allFlags) }
    }

    private fun viewTweaks() {
        runShell { FlagTweaks.view() }
    }

    private fun confirmTweaksRemove() {
        Frontend.showMessageBoxWithRunnable(
            requireActivity(),
            str(R.string.menu_fflags_tweaks_remove_confirm),
            true,
            {
                FlagTweaks.resetTweaks()
                runShell { FlagTweaks.remove() }
                if (isAdded) refresh()
            },
            null
        )
    }

    private fun runShell(command: () -> FlagTweaks.ShellResult) {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val result = try {
                command()
            } catch (e: Exception) {
                FlagTweaks.ShellResult(false, e.message.orEmpty())
            }

            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext

                if (result.success) {
                    showOutput(str(R.string.menu_fflags_tweaks_apply_title), result.output)
                } else {
                    Frontend.showMessageBox(
                        requireActivity(),
                        getString(R.string.menu_fflags_tweaks_failed, result.output.take(400))
                    )
                }
            }
        }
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