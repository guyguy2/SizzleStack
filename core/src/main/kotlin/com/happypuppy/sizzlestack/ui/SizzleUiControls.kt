package com.happypuppy.sizzlestack.ui

import com.happypuppy.sizzlestack.sim.GamePhase
import com.happypuppy.sizzlestack.sim.ModalScreen

/**
 * Pure-Kotlin control registry, responsive layout calculators, and UI policy helpers
 * for Sizzle Stack (zero libGDX/Android imports).
 * Records every icon-bearing UI control's unique ID, accessible description,
 * presentation tier, screen scope, and virtual bounds for JVM verification.
 */
enum class ControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
}

enum class SizzleControlScreen {
    HUD,
    READY,
    PAUSED,
    GAME_OVER,
    SETTINGS,
    ABOUT,
}

data class ControlBounds(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    val right: Float get() = x + w
    val top: Float get() = y + h
    val centerX: Float get() = x + w * 0.5f
    val centerY: Float get() = y + h * 0.5f
}

data class UiIconControlSpec(
    val id: String,
    val screen: SizzleControlScreen,
    val contentDescription: String,
    val tier: ControlTier,
    val bounds: ControlBounds,
)

data class HudLayoutSpec(
    val barTop: Float,
    val barBottom: Float,
    val centerY: Float,
    val pauseBtn: ControlBounds,
    val muteBtn: ControlBounds,
    val stagePill: ControlBounds,
    val scoreCenterX: Float,
)

data class ReadyLayoutSpec(
    val card: ControlBounds,
    val primaryBtn: ControlBounds,
    val secondaryBtn: ControlBounds,
    val settingsGearBtn: ControlBounds,
)

data class PausedLayoutSpec(
    val card: ControlBounds,
    val primaryBtn: ControlBounds,
    val secondaryBtn: ControlBounds,
    val settingsGearBtn: ControlBounds,
    val tertiaryBtn: ControlBounds,
)

data class StageClearLayoutSpec(
    val card: ControlBounds,
)

data class GameOverLayoutSpec(
    val card: ControlBounds,
    val primaryBtn: ControlBounds,
    val secondaryBtn: ControlBounds,
)

data class SettingsLayoutSpec(
    val card: ControlBounds,
    val sfxToggleBtn: ControlBounds,
    val bgmToggleBtn: ControlBounds,
    val hapToggleBtn: ControlBounds,
    val rmToggleBtn: ControlBounds,
    val modeBtn: ControlBounds,
    val ctrlBtn: ControlBounds,
    val handBtn: ControlBounds,
    val apronBtn: ControlBounds,
    val aboutBtn: ControlBounds,
    val resetScoreBtn: ControlBounds,
    val closeModalBtn: ControlBounds,
)

data class AboutLayoutSpec(
    val card: ControlBounds,
    val topCloseBtn: ControlBounds,
    val trustPill: ControlBounds,
    val privacyBtn: ControlBounds,
    val rateBtn: ControlBounds,
    val closeModalBtn: ControlBounds,
)

data class ResetConfirmLayoutSpec(
    val card: ControlBounds,
    val primaryBtn: ControlBounds,
    val secondaryBtn: ControlBounds,
)

object SizzleUiControls {
    const val MIN_TOUCH_SIZE: Float = 72f
    const val MIN_TOUCH_GAP: Float = 8f

    const val WORLD_WIDTH: Float = 540f
    const val WORLD_HEIGHT: Float = 960f

    const val HUD_BAR_HEIGHT: Float = 80f
    const val HUD_BTN_SIZE: Float = 72f
    const val STAGE_PILL_WIDTH: Float = 56f
    const val STAGE_PILL_HEIGHT: Float = 28f

    fun shouldInterceptBack(
        splashActive: Boolean,
        modalScreen: ModalScreen,
        phase: GamePhase,
    ): Boolean = !splashActive && (modalScreen != ModalScreen.NONE || phase != GamePhase.READY)

    fun resolveEffectiveReducedMotion(
        userReducedMotion: Boolean,
        systemReducedMotion: Boolean,
    ): Boolean = userReducedMotion || systemReducedMotion

    fun hudLayout(
        leftX: Float,
        worldTopY: Float,
        worldW: Float,
        topInset: Float,
    ): HudLayoutSpec {
        val rightX = leftX + worldW
        val barTop = worldTopY - topInset
        val barBottom = barTop - HUD_BAR_HEIGHT
        val centerY = barBottom + HUD_BAR_HEIGHT * 0.5f
        val btnY = barBottom + (HUD_BAR_HEIGHT - HUD_BTN_SIZE) * 0.5f
        val pauseBtn = ControlBounds(rightX - HUD_BTN_SIZE - 6f, btnY, HUD_BTN_SIZE, HUD_BTN_SIZE)
        val muteBtn = ControlBounds(pauseBtn.x - HUD_BTN_SIZE - MIN_TOUCH_GAP, btnY, HUD_BTN_SIZE, HUD_BTN_SIZE)
        val stagePillX = muteBtn.x - STAGE_PILL_WIDTH - MIN_TOUCH_GAP
        val stagePill = ControlBounds(
            x = stagePillX,
            y = centerY - STAGE_PILL_HEIGHT * 0.5f,
            w = STAGE_PILL_WIDTH,
            h = STAGE_PILL_HEIGHT,
        )
        val scoreCenterX = ((leftX + 128f) + stagePillX) * 0.5f
        return HudLayoutSpec(
            barTop = barTop,
            barBottom = barBottom,
            centerY = centerY,
            pauseBtn = pauseBtn,
            muteBtn = muteBtn,
            stagePill = stagePill,
            scoreCenterX = scoreCenterX,
        )
    }

    fun readyLayout(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): ReadyLayoutSpec {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 420f
        val cardH = 516f
        val card = ControlBounds(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        return ReadyLayoutSpec(
            card = card,
            primaryBtn = ControlBounds(cx - 150f, card.y + 114f, 300f, MIN_TOUCH_SIZE),
            secondaryBtn = ControlBounds(cx - 150f, card.y + 28f, 144f, MIN_TOUCH_SIZE),
            settingsGearBtn = ControlBounds(cx + 6f, card.y + 28f, 144f, MIN_TOUCH_SIZE),
        )
    }

    fun pausedLayout(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): PausedLayoutSpec {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 380f
        val cardH = 456f
        val card = ControlBounds(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        return PausedLayoutSpec(
            card = card,
            primaryBtn = ControlBounds(cx - 150f, card.y + 196f, 300f, MIN_TOUCH_SIZE),
            secondaryBtn = ControlBounds(cx - 150f, card.y + 110f, 144f, MIN_TOUCH_SIZE),
            settingsGearBtn = ControlBounds(cx + 6f, card.y + 110f, 144f, MIN_TOUCH_SIZE),
            tertiaryBtn = ControlBounds(cx - 150f, card.y + 24f, 300f, MIN_TOUCH_SIZE),
        )
    }

    fun stageClearLayout(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): StageClearLayoutSpec {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 380f
        val cardH = 240f
        return StageClearLayoutSpec(
            card = ControlBounds(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH),
        )
    }

    fun gameOverLayout(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): GameOverLayoutSpec {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 380f
        val cardH = 416f
        val card = ControlBounds(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        return GameOverLayoutSpec(
            card = card,
            primaryBtn = ControlBounds(cx - 150f, card.y + 110f, 300f, MIN_TOUCH_SIZE),
            secondaryBtn = ControlBounds(cx - 150f, card.y + 24f, 300f, MIN_TOUCH_SIZE),
        )
    }

    fun settingsLayout(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): SettingsLayoutSpec {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 452f
        val cardH = 740f
        val card = ControlBounds(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        val x0 = cx - 202f
        val col2X = x0 + 208f
        val rw = 404f
        val halfW = 196f
        val rh = MIN_TOUCH_SIZE
        return SettingsLayoutSpec(
            card = card,
            sfxToggleBtn = ControlBounds(x0, card.y + 592f, halfW, rh),
            bgmToggleBtn = ControlBounds(col2X, card.y + 592f, halfW, rh),
            hapToggleBtn = ControlBounds(x0, card.y + 512f, halfW, rh),
            rmToggleBtn = ControlBounds(col2X, card.y + 512f, halfW, rh),
            modeBtn = ControlBounds(x0, card.y + 428f, rw, rh),
            ctrlBtn = ControlBounds(x0, card.y + 348f, rw, rh),
            handBtn = ControlBounds(x0, card.y + 268f, rw, rh),
            apronBtn = ControlBounds(x0, card.y + 188f, rw, rh),
            aboutBtn = ControlBounds(x0, card.y + 104f, halfW, rh),
            resetScoreBtn = ControlBounds(col2X, card.y + 104f, halfW, rh),
            closeModalBtn = ControlBounds(cx - 150f, card.y + 18f, 300f, rh),
        )
    }

    fun aboutLayout(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): AboutLayoutSpec {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 440f
        val cardH = 640f
        val card = ControlBounds(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        return AboutLayoutSpec(
            card = card,
            topCloseBtn = ControlBounds(card.right - 80f, card.top - 80f, MIN_TOUCH_SIZE, MIN_TOUCH_SIZE),
            trustPill = ControlBounds(cx - 186f, card.y + 314f, 372f, 34f),
            privacyBtn = ControlBounds(cx - 170f, card.y + 220f, 340f, MIN_TOUCH_SIZE),
            rateBtn = ControlBounds(cx - 170f, card.y + 138f, 340f, MIN_TOUCH_SIZE),
            closeModalBtn = ControlBounds(cx - 150f, card.y + 54f, 300f, MIN_TOUCH_SIZE),
        )
    }

    fun resetConfirmLayout(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): ResetConfirmLayoutSpec {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 400f
        val cardH = 290f
        val card = ControlBounds(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        return ResetConfirmLayoutSpec(
            card = card,
            primaryBtn = ControlBounds(cx - 174f, card.y + 30f, 168f, MIN_TOUCH_SIZE),
            secondaryBtn = ControlBounds(cx + 6f, card.y + 30f, 168f, MIN_TOUCH_SIZE),
        )
    }

    fun controlsForViewport(
        leftX: Float = 0f,
        bottomY: Float = 0f,
        worldW: Float = WORLD_WIDTH,
        worldH: Float = WORLD_HEIGHT,
        topInset: Float = 0f,
    ): List<UiIconControlSpec> {
        val hud = hudLayout(leftX, bottomY + worldH, worldW, topInset)
        val ready = readyLayout(leftX, bottomY, worldW, worldH)
        val paused = pausedLayout(leftX, bottomY, worldW, worldH)
        val gameOver = gameOverLayout(leftX, bottomY, worldW, worldH)
        val settings = settingsLayout(leftX, bottomY, worldW, worldH)
        val about = aboutLayout(leftX, bottomY, worldW, worldH)

        return listOf(
            // HUD (top-right utility buttons)
            UiIconControlSpec("hud_mute", SizzleControlScreen.HUD, "Toggle sound effects", ControlTier.ICON_ONLY, hud.muteBtn),
            UiIconControlSpec("hud_pause", SizzleControlScreen.HUD, "Pause game", ControlTier.ICON_ONLY, hud.pauseBtn),

            // Ready / Title modal
            UiIconControlSpec("ready_play", SizzleControlScreen.READY, "Play game", ControlTier.ICON_AND_LABEL, ready.primaryBtn),
            UiIconControlSpec("ready_settings", SizzleControlScreen.READY, "Open settings", ControlTier.ICON_ONLY, ready.settingsGearBtn),

            // Paused modal
            UiIconControlSpec("paused_resume", SizzleControlScreen.PAUSED, "Resume game", ControlTier.ICON_AND_LABEL, paused.primaryBtn),
            UiIconControlSpec("paused_retry", SizzleControlScreen.PAUSED, "Restart stage", ControlTier.ICON_AND_LABEL, paused.secondaryBtn),
            UiIconControlSpec("paused_settings", SizzleControlScreen.PAUSED, "Open settings", ControlTier.ICON_ONLY, paused.settingsGearBtn),
            UiIconControlSpec("paused_main_menu", SizzleControlScreen.PAUSED, "Return to main menu", ControlTier.ICON_AND_LABEL, paused.tertiaryBtn),

            // Game Over modal
            UiIconControlSpec("gameover_play_again", SizzleControlScreen.GAME_OVER, "Play again", ControlTier.ICON_AND_LABEL, gameOver.primaryBtn),
            UiIconControlSpec("gameover_main_menu", SizzleControlScreen.GAME_OVER, "Return to main menu", ControlTier.ICON_AND_LABEL, gameOver.secondaryBtn),

            // Settings modal
            UiIconControlSpec("settings_sfx", SizzleControlScreen.SETTINGS, "Toggle sound effects", ControlTier.ICON_ONLY, settings.sfxToggleBtn),
            UiIconControlSpec("settings_bgm", SizzleControlScreen.SETTINGS, "Toggle background music", ControlTier.ICON_ONLY, settings.bgmToggleBtn),
            UiIconControlSpec("settings_haptics", SizzleControlScreen.SETTINGS, "Toggle haptic feedback", ControlTier.ICON_ONLY, settings.hapToggleBtn),
            UiIconControlSpec("settings_motion", SizzleControlScreen.SETTINGS, "Toggle calm reduced motion", ControlTier.ICON_AND_LABEL, settings.rmToggleBtn),
            UiIconControlSpec("settings_about", SizzleControlScreen.SETTINGS, "About Sizzle Stack", ControlTier.ICON_AND_LABEL, settings.aboutBtn),

            // About modal
            UiIconControlSpec("about_close_x", SizzleControlScreen.ABOUT, "Close about dialog", ControlTier.ICON_ONLY, about.topCloseBtn),
            UiIconControlSpec("about_back", SizzleControlScreen.ABOUT, "Back to settings", ControlTier.ICON_AND_LABEL, about.closeModalBtn),
        )
    }

    fun controlsForDefaultPortrait(worldTopY: Float = WORLD_HEIGHT, topInset: Float = 0f): List<UiIconControlSpec> =
        controlsForViewport(
            leftX = 0f,
            bottomY = worldTopY - WORLD_HEIGHT,
            worldW = WORLD_WIDTH,
            worldH = WORLD_HEIGHT,
            topInset = topInset,
        )
}
