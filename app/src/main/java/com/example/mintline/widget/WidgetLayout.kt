package com.example.mintline.widget

internal enum class WidgetLayout { COMPACT, WIDE, SHORT }
internal fun widgetLayout(widthDp: Int, heightDp: Int): WidgetLayout = when {
    heightDp < 115 -> WidgetLayout.SHORT
    widthDp >= 250 -> WidgetLayout.WIDE
    else -> WidgetLayout.COMPACT
}
