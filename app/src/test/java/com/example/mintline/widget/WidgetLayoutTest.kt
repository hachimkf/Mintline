package com.example.mintline.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLayoutTest {
    @Test fun smallSquareUsesCompactLayout() {
        assertEquals(WidgetLayout.COMPACT, widgetLayout(160, 160))
    }
    @Test fun wideWidgetUsesScoreRows() {
        assertEquals(WidgetLayout.WIDE, widgetLayout(300, 160))
    }
    @Test fun oneRowHeightUsesShortLayoutAtEveryWidth() {
        assertEquals(WidgetLayout.SHORT, widgetLayout(110, 64))
        assertEquals(WidgetLayout.SHORT, widgetLayout(300, 90))
    }
}
