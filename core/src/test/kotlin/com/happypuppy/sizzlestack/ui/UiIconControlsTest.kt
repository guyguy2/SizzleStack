package com.happypuppy.sizzlestack.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

class UiIconControlsTest {

    @Test
    fun allIconControlsHaveUniqueIdsAndContentDescriptions() {
        val controls = SizzleUiControls.controlsForDefaultPortrait()
        val ids = controls.map { it.id }
        assertEquals("Control IDs must be unique", ids.size, ids.toSet().size)
        for (c in controls) {
            assertTrue("Control ${c.id} needs a non-blank contentDescription", c.contentDescription.isNotBlank())
        }
    }

    @Test
    fun allIconControlsMeetMinimum48uTouchTarget() {
        val controls = SizzleUiControls.controlsForDefaultPortrait()
        for (c in controls) {
            assertTrue("${c.id} width ${c.bounds.w} < ${SizzleUiControls.MIN_TOUCH_SIZE}", c.bounds.w >= SizzleUiControls.MIN_TOUCH_SIZE)
            assertTrue("${c.id} height ${c.bounds.h} < ${SizzleUiControls.MIN_TOUCH_SIZE}", c.bounds.h >= SizzleUiControls.MIN_TOUCH_SIZE)
        }
    }

    @Test
    fun allIconControlsMapToAtLeast48DpOn360DpAnd411DpPortraitPhones() {
        val controls = SizzleUiControls.controlsForDefaultPortrait()
        for (phoneWidthDp in listOf(360f, 411f)) {
            val dpPerUnit = phoneWidthDp / SizzleUiControls.WORLD_WIDTH
            for (c in controls) {
                val widthDp = c.bounds.w * dpPerUnit
                val heightDp = c.bounds.h * dpPerUnit
                assertTrue(
                    "${c.id} width ${"%.1f".format(widthDp)}dp < 48dp on ${phoneWidthDp}dp phone",
                    widthDp >= 48f - 0.01f,
                )
                assertTrue(
                    "${c.id} height ${"%.1f".format(heightDp)}dp < 48dp on ${phoneWidthDp}dp phone",
                    heightDp >= 48f - 0.01f,
                )
            }
        }
    }

    @Test
    fun controlsOnSameScreenDoNotOverlapAndRespect8uGap() {
        val byScreen = SizzleUiControls.controlsForDefaultPortrait().groupBy { it.screen }
        for ((screen, controls) in byScreen) {
            for (i in controls.indices) {
                for (j in i + 1 until controls.size) {
                    val a = controls[i]
                    val b = controls[j]
                    val dx = max(0f, max(a.bounds.x - b.bounds.right, b.bounds.x - a.bounds.right))
                    val dy = max(0f, max(a.bounds.y - b.bounds.top, b.bounds.y - a.bounds.top))
                    val gap = max(dx, dy)
                    assertTrue(
                        "[$screen] ${a.id} and ${b.id} gap ($gap) must be >= ${SizzleUiControls.MIN_TOUCH_GAP}",
                        gap >= SizzleUiControls.MIN_TOUCH_GAP,
                    )
                }
            }
        }
    }

    @Test
    fun settingsAndAboutUtilityControlsPresentWithExpectedTiers() {
        val map = SizzleUiControls.controlsForDefaultPortrait().associateBy { it.id }
        assertEquals(ControlTier.ICON_ONLY, map["hud_mute"]?.tier)
        assertEquals(ControlTier.ICON_ONLY, map["hud_pause"]?.tier)
        assertEquals(ControlTier.ICON_ONLY, map["ready_settings"]?.tier)
        assertEquals(ControlTier.ICON_AND_LABEL, map["paused_main_menu"]?.tier)
        assertEquals(ControlTier.ICON_AND_LABEL, map["gameover_play_again"]?.tier)
        assertEquals(ControlTier.ICON_AND_LABEL, map["gameover_main_menu"]?.tier)
        assertEquals(ControlTier.ICON_AND_LABEL, map["settings_about"]?.tier)
        assertEquals(ControlTier.ICON_ONLY, map["about_close_x"]?.tier)
        assertEquals(ControlTier.ICON_AND_LABEL, map["about_back"]?.tier)
    }
}
