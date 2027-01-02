package com.watrooshkadev.musichub

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class FlowThemeTest {
    @Test fun storedThemesKeepTheirNamesAndFallback() {
        for (theme in HubAppearance.entries) assertEquals(theme, HubAppearance.fromPreference(theme.name))
        assertEquals(HubAppearance.FLOW, HubAppearance.fromPreference("FLOW"))
        assertEquals(HubAppearance.GLASS, HubAppearance.fromPreference(null))
        assertEquals(HubAppearance.GLASS, HubAppearance.fromPreference("unknown"))
        assertFalse(HubAppearance.FLOW.classic)
    }

    @Test fun flowControlsAndTextHaveReadableContrast() {
        fun checkPair(text: Color, fill: Color) {
            val a = text.luminance() + 0.05f
            val b = fill.luminance() + 0.05f
            assertTrue(maxOf(a,b) / minOf(a,b) >= 4.5f)
        }
        with(flowPalette) {
            checkPair(onPrimary, primary)
            checkPair(onSurface, surface)
            checkPair(onSurfaceVariant, surfaceVariant)
            checkPair(primary, surface)
            checkPair(FlowInk, FlowLilac)
            checkPair(FlowAqua, primaryContainer)
        }
    }
}
