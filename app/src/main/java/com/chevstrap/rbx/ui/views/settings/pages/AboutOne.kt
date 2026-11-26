package com.chevstrap.rbx.ui.views.settings.pages

import android.content.Context
import android.widget.LinearLayout
import com.chevstrap.rbx.R
import com.chevstrap.rbx.ui.viewModels.MethodAction
import com.chevstrap.rbx.ui.viewModels.settings.pages.AboutViewModel

object AboutOne {

    private val viewModel = AboutViewModel()

    fun addEveryPresets(
        context: Context,
        parentLayout: LinearLayout?,
        fragment: AboutOneFragment
    ) {
        val parent = parentLayout ?: return

        fragment.addSection(parent, "Chevstrap")
        fragment.addButton(
            "GitHub repository",
            "BlackManBusting3/Chevstrap-Expanded",
            MethodAction { viewModel.projectRepositoryPage() },
            R.drawable.lucide_link_2,
            LauncherSampleUi.ACCENT,
            LauncherSampleUi.ACCENT_SOFT
        )
        fragment.addButton(
            "Discord server",
            "discord.gg/FTfSJfHErX",
            MethodAction { viewModel.discordServerPage() },
            R.drawable.lucide_link_2,
            LauncherSampleUi.SUCCESS,
            "#122C25"
        )

        fragment.addSection(parent, "Contributors")
        fragment.addButton(
            "Java",
            "Creator",
            MethodAction { viewModel.javaPage() },
            R.drawable.lucide_user,
            "#C4B5FD",
            "#211D3A"
        )

        fragment.addSection(parent, "Special thanks")
        fragment.addButton(
            "Bloxstrap contributors",
            "Inspiration and foundation",
            MethodAction { viewModel.bsPage() },
            R.drawable.lucide_gamepad_2,
            LauncherSampleUi.WARNING,
            "#312713"
        )
    }
}
