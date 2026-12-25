package com.happypuppy.sizzlestack.ui

import com.badlogic.gdx.graphics.Color
import com.happypuppy.sizzlestack.sim.ApronTheme

/**
 * Option A HappyPuppyApps + Sunbeam Chrome Diner palette tokens.
 */
object SizzleTheme {
    val BG_CANVAS: Color = Color.valueOf("0B1020")
    val SURFACE_HUD: Color = Color(0.067f, 0.094f, 0.173f, 1.0f)
    val SURFACE_CARD: Color = Color(0.067f, 0.094f, 0.173f, 1.0f)
    val SURFACE_ELEVATED: Color = Color.valueOf("18223D")
    val BORDER_SUBTLE: Color = Color.valueOf("2B3A5C")
    val BORDER_CONTROL: Color = Color.valueOf("6078A6")
    val SCRIM_MODAL: Color = Color(0.027f, 0.043f, 0.086f, 0.72f)

    val TEXT_PRIMARY: Color = Color.valueOf("F8FAFC")
    val TEXT_SECONDARY: Color = Color.valueOf("94A3B8")

    val ACCENT_PRIMARY: Color = Color.valueOf("22D3EE")
    val ACCENT_WARN: Color = Color.valueOf("F59E0B")
    val ACCENT_DANGER: Color = Color.valueOf("FB7185")
    val ACCENT_SUCCESS: Color = Color.valueOf("34D399")

    // Diner stage geometry colors (high figure-ground contrast)
    val GIRDER_DARK: Color = Color.valueOf("163347")
    val GIRDER_MID: Color = Color.valueOf("235773")
    val GIRDER_RIM: Color = Color.valueOf("38BDF8")
    val LADDER_BRASS: Color = Color.valueOf("F59E0B")
    val LADDER_HIGHLIGHT: Color = Color.valueOf("FDE68A")
    val LADDER_SHADOW: Color = Color.valueOf("92400E")
    val SPICE_GOLD: Color = Color.valueOf("F97316")
    val SPICE_GLOW: Color = Color(1f, 0.65f, 0.15f, 0.68f)

    fun apronTint(theme: ApronTheme): Color = when (theme) {
        ApronTheme.BENNY -> Color.WHITE
        ApronTheme.ROSIE -> Color.valueOf("FFD6D0")
        ApronTheme.GUS -> Color.valueOf("FFF0B8")
        ApronTheme.MINA -> Color.valueOf("CCFBF1")
    }
}
