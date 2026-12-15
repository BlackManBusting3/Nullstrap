package com.chevstrap.rbx.ui.components.composers

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.MarginLayoutParams
import androidx.core.graphics.toColorInt
import com.chevstrap.rbx.ui.components.FluentTheme
import com.chevstrap.rbx.ui.components.holders.DividerResult

object DividerBuilder {
    fun addDivider(context: Context?): DividerResult {
        val divider = View(context)

        val density = context?.resources?.displayMetrics?.density ?: 1f
        val dp = { value: Float -> (value * density + 0.5f).toInt() }
        val params = MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1f))
        params.setMargins(dp(12f), dp(8f), dp(12f), dp(8f))

        divider.layoutParams = params

        divider.setBackgroundColor(FluentTheme.BORDER.toColorInt())

        return DividerResult(divider)
    }
}
