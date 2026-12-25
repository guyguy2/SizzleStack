package com.happypuppy.sizzlestack.ui

import com.happypuppy.sizzlestack.sim.GamePhase
import com.happypuppy.sizzlestack.sim.Handedness
import com.happypuppy.sizzlestack.sim.ModalScreen
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.SizzleSaveCodec
import com.happypuppy.sizzlestack.sim.SizzleSaveData
import com.happypuppy.sizzlestack.sim.SizzleSettings
import kotlin.math.max
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SizzleLayoutAndControlsTest {

    @Test
    fun backInterceptionReleasesReadyTitleScreenForPredictiveBack() {
        // Splash active never intercepts Back
        for (phase in GamePhase.entries) {
            for (modal in ModalScreen.entries) {
                assertFalse(
                    "Splash active should not intercept Back ($phase, $modal)",
                    SizzleUiControls.shouldInterceptBack(splashActive = true, modalScreen = modal, phase = phase),
                )
            }
        }

        // READY with no modal must NOT intercept Back so Android 16 predictive back-to-home works
        assertFalse(
            SizzleUiControls.shouldInterceptBack(
                splashActive = false,
                modalScreen = ModalScreen.NONE,
                phase = GamePhase.READY,
            ),
        )

        // Any open modal must intercept Back even when phase == READY
        for (modal in listOf(ModalScreen.SETTINGS, ModalScreen.ABOUT, ModalScreen.RESET_CONFIRM)) {
            assertTrue(
                "Modal $modal must intercept Back",
                SizzleUiControls.shouldInterceptBack(
                    splashActive = false,
                    modalScreen = modal,
                    phase = GamePhase.READY,
                ),
            )
        }

        // Active game phases (PLAYING, PAUSED, STAGE_CLEAR, GAME_OVER) intercept Back
        for (phase in listOf(GamePhase.PLAYING, GamePhase.PAUSED, GamePhase.STAGE_CLEAR, GamePhase.GAME_OVER)) {
            assertTrue(
                "Phase $phase must intercept Back",
                SizzleUiControls.shouldInterceptBack(
                    splashActive = false,
                    modalScreen = ModalScreen.NONE,
                    phase = phase,
                ),
            )
        }
    }

    @Test
    fun modalCentersAndHudRightEdgeAdaptAcrossPortraitTallAndTabletViewports() {
        data class ViewportCase(val name: String, val leftX: Float, val bottomY: Float, val w: Float, val h: Float)

        val cases = listOf(
            ViewportCase("9:16 phone", leftX = 0f, bottomY = 0f, w = 540f, h = 960f),
            ViewportCase("20:9 Pixel 10", leftX = 0f, bottomY = -120f, w = 540f, h = 1200f),
            ViewportCase("3:4 tablet", leftX = -90f, bottomY = 0f, w = 720f, h = 960f),
            ViewportCase("uncentered 3:4", leftX = 0f, bottomY = 0f, w = 720f, h = 960f),
        )

        for (vc in cases) {
            val expectedCx = vc.leftX + vc.w * 0.5f
            val expectedCy = vc.bottomY + vc.h * 0.5f
            val rightX = vc.leftX + vc.w

            val ready = SizzleUiControls.readyLayout(vc.leftX, vc.bottomY, vc.w, vc.h)
            val paused = SizzleUiControls.pausedLayout(vc.leftX, vc.bottomY, vc.w, vc.h)
            val stageClear = SizzleUiControls.stageClearLayout(vc.leftX, vc.bottomY, vc.w, vc.h)
            val gameOver = SizzleUiControls.gameOverLayout(vc.leftX, vc.bottomY, vc.w, vc.h)
            val settings = SizzleUiControls.settingsLayout(vc.leftX, vc.bottomY, vc.w, vc.h)
            val about = SizzleUiControls.aboutLayout(vc.leftX, vc.bottomY, vc.w, vc.h)
            val reset = SizzleUiControls.resetConfirmLayout(vc.leftX, vc.bottomY, vc.w, vc.h)

            for ((label, card) in listOf(
                "ready" to ready.card,
                "paused" to paused.card,
                "stageClear" to stageClear.card,
                "gameOver" to gameOver.card,
                "settings" to settings.card,
                "about" to about.card,
                "reset" to reset.card,
            )) {
                assertEquals("${vc.name} $label centerX", expectedCx, card.centerX, 0.01f)
                assertEquals("${vc.name} $label centerY", expectedCy, card.centerY, 0.01f)
            }

            val hud = SizzleUiControls.hudLayout(vc.leftX, vc.bottomY + vc.h, vc.w, topInset = 40f)
            assertEquals("${vc.name} pause right edge", rightX - 6f, hud.pauseBtn.right, 0.01f)
            assertEquals("${vc.name} mute-pause gap", SizzleUiControls.MIN_TOUCH_GAP, hud.pauseBtn.x - hud.muteBtn.right, 0.01f)
            assertEquals("${vc.name} pill width", 56f, hud.stagePill.w, 0.01f)
            assertTrue("${vc.name} stage pill left of mute", hud.stagePill.right <= hud.muteBtn.x - SizzleUiControls.MIN_TOUCH_GAP + 0.01f)
        }
    }

    @Test
    fun allModalInteractiveButtonsMeet48DpFloorWithZeroOverlap() {
        val ready = SizzleUiControls.readyLayout(0f, 0f, 540f, 960f)
        val paused = SizzleUiControls.pausedLayout(0f, 0f, 540f, 960f)
        val gameOver = SizzleUiControls.gameOverLayout(0f, 0f, 540f, 960f)
        val settings = SizzleUiControls.settingsLayout(0f, 0f, 540f, 960f)
        val about = SizzleUiControls.aboutLayout(0f, 0f, 540f, 960f)
        val reset = SizzleUiControls.resetConfirmLayout(0f, 0f, 540f, 960f)
        val hud = SizzleUiControls.hudLayout(0f, 960f, 540f, 0f)

        val screens: List<Pair<String, List<Pair<String, ControlBounds>>>> = listOf(
            "HUD" to listOf("mute" to hud.muteBtn, "pause" to hud.pauseBtn),
            "READY" to listOf(
                "primary" to ready.primaryBtn,
                "secondary" to ready.secondaryBtn,
                "settings" to ready.settingsGearBtn,
            ),
            "PAUSED" to listOf(
                "primary" to paused.primaryBtn,
                "secondary" to paused.secondaryBtn,
                "settings" to paused.settingsGearBtn,
                "tertiary" to paused.tertiaryBtn,
            ),
            "GAME_OVER" to listOf("primary" to gameOver.primaryBtn, "secondary" to gameOver.secondaryBtn),
            "SETTINGS" to listOf(
                "sfx" to settings.sfxToggleBtn,
                "bgm" to settings.bgmToggleBtn,
                "hap" to settings.hapToggleBtn,
                "rm" to settings.rmToggleBtn,
                "mode" to settings.modeBtn,
                "ctrl" to settings.ctrlBtn,
                "hand" to settings.handBtn,
                "apron" to settings.apronBtn,
                "about" to settings.aboutBtn,
                "reset" to settings.resetScoreBtn,
                "done" to settings.closeModalBtn,
            ),
            "ABOUT" to listOf(
                "topClose" to about.topCloseBtn,
                "privacy" to about.privacyBtn,
                "rate" to about.rateBtn,
                "back" to about.closeModalBtn,
            ),
            "RESET_CONFIRM" to listOf("cancel" to reset.primaryBtn, "reset" to reset.secondaryBtn),
        )

        val minDpPerUnit = 360f / SizzleConstants.WORLD_WIDTH
        for ((screen, buttons) in screens) {
            for ((name, rect) in buttons) {
                assertTrue(
                    "[$screen/$name] width ${rect.w * minDpPerUnit}dp < 48dp",
                    rect.w * minDpPerUnit >= 48f - 0.01f,
                )
                assertTrue(
                    "[$screen/$name] height ${rect.h * minDpPerUnit}dp < 48dp",
                    rect.h * minDpPerUnit >= 48f - 0.01f,
                )
            }
            for (i in buttons.indices) {
                for (j in i + 1 until buttons.size) {
                    val (na, a) = buttons[i]
                    val (nb, b) = buttons[j]
                    val dx = max(0f, max(a.x - b.right, b.x - a.right))
                    val dy = max(0f, max(a.y - b.top, b.y - a.top))
                    val gap = max(dx, dy)
                    assertTrue(
                        "[$screen] $na and $nb gap ($gap) must be >= ${SizzleUiControls.MIN_TOUCH_GAP}",
                        gap >= SizzleUiControls.MIN_TOUCH_GAP - 0.01f,
                    )
                }
            }
        }
    }

    @Test
    fun virtualControlsRespectBottomSafeInsetAcrossZeroToSeventyTwoUnits() {
        val controls = VirtualControls()
        val settings = SizzleSettings()

        for (bottomInset in listOf(0f, 24f, 48f, 64f, 72f, 96f)) {
            controls.updateLayout(settings, bottomInset)
            val outerR = controls.padRadius + 4f
            assertTrue(
                "inset=$bottomInset: D-pad bottom (${controls.padCenterY - outerR}) < bottomInset",
                controls.padCenterY - outerR >= bottomInset - 0.01f,
            )
            assertTrue(
                "inset=$bottomInset: D-pad top (${controls.padCenterY + outerR}) > DECK_TOP_Y",
                controls.padCenterY + outerR <= SizzleConstants.DECK_TOP_Y + 0.01f,
            )
            val puffOuter = controls.puffRadius + 3f
            assertTrue(
                "inset=$bottomInset: Puff bottom (${controls.puffCenterY - puffOuter}) < bottomInset",
                controls.puffCenterY - puffOuter >= bottomInset - 0.01f,
            )
            assertTrue(
                "inset=$bottomInset: Puff top (${controls.puffCenterY + puffOuter}) > DECK_TOP_Y",
                controls.puffCenterY + puffOuter <= SizzleConstants.DECK_TOP_Y + 0.01f,
            )
        }

        // Tall 20:9 viewport (bottomY = -120) keeps full padRadius and stays above safeBottom
        controls.updateLayout(settings, bottomSafeInset = 72f, leftX = 0f, bottomY = -120f, worldW = 540f)
        assertEquals(VirtualControls.DEFAULT_PAD_RADIUS, controls.padRadius, 0.01f)
        assertTrue(controls.padCenterY - (controls.padRadius + 4f) >= -120f + 72f)
        assertTrue(controls.padCenterY + (controls.padRadius + 4f) <= SizzleConstants.DECK_TOP_Y)

        // Wide 3:4 tablet viewport anchors controls symmetrically to leftX / rightX
        controls.updateLayout(settings.copy(handedness = Handedness.LEFT_DPAD), 0f, leftX = -90f, bottomY = 0f, worldW = 720f)
        assertEquals(26f, controls.padCenterX, 0.01f)
        assertEquals(524f, controls.puffCenterX, 0.01f)

        // Touch well above the deck is never swallowed
        assertFalse(controls.onTouchDown(0, controls.padCenterX, SizzleConstants.DECK_TOP_Y + 60f) {})
    }

    @Test
    fun systemReducedMotionActivatesEffectiveCalmWithoutMutatingPersistedSettings() {
        val settings = SizzleSettings(reducedMotion = false)
        assertTrue(SizzleUiControls.resolveEffectiveReducedMotion(settings.reducedMotion, systemReducedMotion = true))
        assertFalse("Persisted user reducedMotion must remain false", settings.reducedMotion)

        // Round-trip through save codec preserves user's explicit preference as false
        val encoded = SizzleSaveCodec.encode(SizzleSaveData(highScore = 100, settings = settings))
        val decoded = SizzleSaveCodec.decode(encoded)
        assertFalse(decoded.settings.reducedMotion)
        assertFalse(SizzleUiControls.resolveEffectiveReducedMotion(decoded.settings.reducedMotion, systemReducedMotion = false))
    }
}
