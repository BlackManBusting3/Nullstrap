package com.chevstrap.rbx.ui.components.composers

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.components.holders.SectionResult

object SectionBuilder {
    fun addSection(context: Context?, text: String?): SectionResult {
        val container = context?.let { FrameLayout(it) }

        var height = ViewGroup.LayoutParams.WRAP_CONTENT

        if (text == null) {
            height = 0
        }

        container?.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            height
        )

        val sectionText = TextView(context)

        val params =
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

        val density = context?.resources?.displayMetrics?.density ?: 1f
        val dp = { value: Float -> (value * density + 0.5f).toInt() }
        params.setMargins(dp(14f), dp(18f), dp(14f), dp(8f))

        sectionText.layoutParams = params
        sectionText.text = text
        sectionText.textSize = 14f
        sectionText.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)

        sectionText.setTextColor(FluentTheme.TEXT.toColorInt())

        container?.addView(sectionText)

        return SectionResult(container, sectionText)
    }
}
