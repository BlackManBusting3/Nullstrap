package com.chevstrap.rbx.ui.viewModels.settings.pages

import com.chevstrap.rbx.App
import com.chevstrap.rbx.R
import com.chevstrap.rbx.extensions.ResourceManagerEx
import com.chevstrap.rbx.ui.Frontend
import com.chevstrap.rbx.utility.RootShell
import java.io.File

class ModsViewModel {

    var aiAgentsEnabled: Boolean
        get() = isModPresent(AI_AGENTS_FILE)
        set(value) {
            applyMod(AI_AGENTS_FILE, AI_AGENTS_CONTENT, value)
        }

    var mspaintEnabled: Boolean
        get() = isModPresent(MSPAINT_FILE)
        set(value) {
            applyMod(MSPAINT_FILE, MSPAINT_CONTENT, value)
        }

    var nullGuiEnabled: Boolean
        get() = isModPresent(NULL_GUI_FILE)
        set(value) {
            applyMod(NULL_GUI_FILE, NULL_GUI_CONTENT, value)
        }

    fun isAutoexecuteAvailable(): Boolean {
        if (File(AUTOEXECUTE_DIR).isDirectory) return true
        return rootAvailable() && RootShell.isDirectory(AUTOEXECUTE_DIR)
    }

    private fun applyMod(fileName: String, content: String, enabled: Boolean) {
        if (enabled) {
            if (!isAutoexecuteAvailable()) {
                showMissingWarning()
                return
            }

            writeMod(fileName, content)
        } else {
            deleteMod(fileName)
        }
    }

    private fun isModPresent(fileName: String): Boolean {
        val file = File(AUTOEXECUTE_DIR, fileName)

        if (file.isFile) return true

        return rootAvailable() && RootShell.exists(file.absolutePath)
    }

    private fun writeMod(fileName: String, content: String) {
        val file = File(AUTOEXECUTE_DIR, fileName)

        try {
            file.writeText(content)
            return
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return

        RootShell.execAsRoot(
            "printf '%s' ${RootShell.esc(content)} > ${RootShell.esc(file.absolutePath)}"
        )
    }

    private fun deleteMod(fileName: String) {
        val file = File(AUTOEXECUTE_DIR, fileName)

        try {
            if (file.delete()) return
        } catch (_: Exception) {
        }

        if (!rootAvailable()) return

        RootShell.execAsRoot("rm -f ${RootShell.esc(file.absolutePath)}")
    }

    private fun rootAvailable(): Boolean {
        return App.config.data.useRootAccess && RootShell.isRootGranted()
    }

    private fun showMissingWarning() {
        val activity = App.savedFragmentActivity ?: return
        val context = App.appContext ?: activity

        Frontend.showMessageBox(
            activity,
            ResourceManagerEx.getStringOrEmpty(
                context,
                R.string.dialog_mods_delta_autoexecute_missing
            )
        )
    }

    companion object {
        private const val AUTOEXECUTE_DIR = "/storage/emulated/0/Delta/Autoexecute"

        private const val AI_AGENTS_FILE = "InRobloxAIAgents"
        private const val MSPAINT_FILE = "Mspaint"
        private const val NULL_GUI_FILE = "NullscapeJavaGUI"

        private const val AI_AGENTS_CONTENT =
            "loadstring(game:HttpGet(\"https://raw.githubusercontent.com/CarlDV/ProjectUAI /main/dist/uai.lua\"))()"

        private const val MSPAINT_CONTENT =
            "loadstring(game:HttpGet(\"https://www.mspaint.cc/loader.luau\"))()ttpGet(\"https://www.mspaint.cc/loader.luau\"))()"

        private const val NULL_GUI_CONTENT =
            "loadstring(game:HttpGet('https://raw.githubusercontent.com/BlackManBusting3/Null-gui-fork/refs/heads/main/nullfinal.lua'))()"
    }
}
