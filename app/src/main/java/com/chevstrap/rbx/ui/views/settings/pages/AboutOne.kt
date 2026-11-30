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

        fragment.addSection(parent, "NullStrap")
        fragment.addButton("GitHub repository", "BlackManBusting3/Chevstrap-Expanded", MethodAction { viewModel.projectRepositoryPage() }, R.drawable.lucide_link_2)
        fragment.addButton("Discord server", "discord.gg/FTfSJfHErX", MethodAction { viewModel.discordServerPage() }, R.drawable.lucide_link_2)

        fragment.addSection(parent, "Contributors")
        fragment.addButton("Java", "Creator", MethodAction { viewModel.javaPage() }, R.drawable.lucide_user)
        fragment.addButton("mstudio45", "Contributor", MethodAction { viewModel.msPage() }, R.drawable.lucide_user)
        fragment.addButton("proto-pawz", "Larper, 0 contributions, wife", MethodAction { viewModel.protoPawzPage() }, R.drawable.lucide_user)
        
        fragment.addSection(parent, "Special thanks")
        fragment.addButton("Chevstrap", "Original project", MethodAction { viewModel.bsPage() }, R.drawable.lucide_gamepad_2)
        fragment.addButton("Bloxstrap contributors", "Inspiration and foundation", MethodAction { viewModel.bsPage() }, R.drawable.lucide_gamepad_2)
        fragment.addButton("RoValra", "APIs and server data", MethodAction { viewModel.roValraPage() }, R.drawable.lucide_link_2)
    }
}