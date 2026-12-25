package com.happypuppy.sizzlestack.ui

import com.badlogic.gdx.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

class SizzleThemeContrastTest {

    private fun linearize(channel: Float): Double {
        val c = channel.toDouble().coerceIn(0.0, 1.0)
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun relativeLuminance(color: Color): Double =
        0.2126 * linearize(color.r) + 0.7152 * linearize(color.g) + 0.0722 * linearize(color.b)

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun textForegroundsMeetWcagAa4Point5To1OnAllSurfaces() {
        val textPairs = listOf(
            "TEXT_PRIMARY on BG_CANVAS" to (SizzleTheme.TEXT_PRIMARY to SizzleTheme.BG_CANVAS),
            "TEXT_PRIMARY on SURFACE_CARD" to (SizzleTheme.TEXT_PRIMARY to SizzleTheme.SURFACE_CARD),
            "TEXT_PRIMARY on SURFACE_ELEVATED" to (SizzleTheme.TEXT_PRIMARY to SizzleTheme.SURFACE_ELEVATED),
            "TEXT_PRIMARY on SURFACE_HUD" to (SizzleTheme.TEXT_PRIMARY to SizzleTheme.SURFACE_HUD),
            "TEXT_PRIMARY on BORDER_SUBTLE (empty puff badge)" to (SizzleTheme.TEXT_PRIMARY to SizzleTheme.BORDER_SUBTLE),
            "TEXT_SECONDARY on BG_CANVAS" to (SizzleTheme.TEXT_SECONDARY to SizzleTheme.BG_CANVAS),
            "TEXT_SECONDARY on SURFACE_CARD" to (SizzleTheme.TEXT_SECONDARY to SizzleTheme.SURFACE_CARD),
            "TEXT_SECONDARY on SURFACE_ELEVATED" to (SizzleTheme.TEXT_SECONDARY to SizzleTheme.SURFACE_ELEVATED),
            "BG_CANVAS on ACCENT_PRIMARY" to (SizzleTheme.BG_CANVAS to SizzleTheme.ACCENT_PRIMARY),
            "BG_CANVAS on ACCENT_WARN" to (SizzleTheme.BG_CANVAS to SizzleTheme.ACCENT_WARN),
            "ACCENT_PRIMARY on SURFACE_CARD" to (SizzleTheme.ACCENT_PRIMARY to SizzleTheme.SURFACE_CARD),
            "ACCENT_PRIMARY on SURFACE_ELEVATED" to (SizzleTheme.ACCENT_PRIMARY to SizzleTheme.SURFACE_ELEVATED),
            "ACCENT_WARN on SURFACE_ELEVATED" to (SizzleTheme.ACCENT_WARN to SizzleTheme.SURFACE_ELEVATED),
            "ACCENT_DANGER on SURFACE_ELEVATED" to (SizzleTheme.ACCENT_DANGER to SizzleTheme.SURFACE_ELEVATED),
            "ACCENT_SUCCESS on SURFACE_ELEVATED" to (SizzleTheme.ACCENT_SUCCESS to SizzleTheme.SURFACE_ELEVATED),
        )
        for ((label, pair) in textPairs) {
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue("$label contrast ${"%.2f".format(ratio)}:1 must be >= 4.5:1", ratio >= 4.5)
        }
    }

    @Test
    fun emptyPuffBadgeUsesHighContrastTextAndControlBordersMeet3To1() {
        // Pinning check against F12: BORDER_SUBTLE vs BG_CANVAS is 1.68:1 (unreadable);
        // VirtualControls must use high-contrast badge text when spicePuffs == 0 and
        // SizzleTheme must expose an interactive border token >= 3.0:1 on modal surfaces.
        val controlBorderField = SizzleTheme::class.java.declaredFields.firstOrNull {
            it.name == "BORDER_CONTROL"
        }
        assertTrue(
            "SizzleTheme must define BORDER_CONTROL token with >= 3.0:1 non-text contrast",
            controlBorderField != null,
        )
        controlBorderField!!.isAccessible = true
        val controlBorder = controlBorderField.get(SizzleTheme) as Color

        val surfacePairs = listOf(
            "BORDER_CONTROL on SURFACE_CARD" to (controlBorder to SizzleTheme.SURFACE_CARD),
            "BORDER_CONTROL on SURFACE_ELEVATED" to (controlBorder to SizzleTheme.SURFACE_ELEVATED),
            "BORDER_CONTROL on SURFACE_HUD" to (controlBorder to SizzleTheme.SURFACE_HUD),
            "BORDER_CONTROL on BG_CANVAS" to (controlBorder to SizzleTheme.BG_CANVAS),
        )
        for ((label, pair) in surfacePairs) {
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue("$label contrast ${"%.2f".format(ratio)}:1 must be >= 3.0:1", ratio >= 3.0)
        }
    }
}
