package com.happypuppy.sizzlestack.ui

/**
 * Pure-Kotlin control registry for Sizzle Stack (zero libGDX/Android imports).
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
}

data class UiIconControlSpec(
    val id: String,
    val screen: SizzleControlScreen,
    val contentDescription: String,
    val tier: ControlTier,
    val bounds: ControlBounds,
)

object SizzleUiControls {
    const val MIN_TOUCH_SIZE: Float = 48f
    const val MIN_TOUCH_GAP: Float = 8f

    const val WORLD_WIDTH: Float = 540f
    const val WORLD_HEIGHT: Float = 960f

    fun controlsForDefaultPortrait(worldTopY: Float = WORLD_HEIGHT, topInset: Float = 0f): List<UiIconControlSpec> {
        val barTop = worldTopY - topInset
        val hudBtnY = barTop - 56f
        val hudPause = ControlBounds(WORLD_WIDTH - 60f, hudBtnY, 48f, 48f)
        val hudMute = ControlBounds(hudPause.x - 56f, hudBtnY, 48f, 48f)

        val settingsX0 = 68f
        val settingsRowH = 48f

        val aboutCardX = 60f
        val aboutCardY = 224f
        val aboutCardW = 420f
        val aboutCardH = 540f

        return listOf(
            // HUD (top-right utility buttons)
            UiIconControlSpec("hud_mute", SizzleControlScreen.HUD, "Toggle sound effects", ControlTier.ICON_ONLY, hudMute),
            UiIconControlSpec("hud_pause", SizzleControlScreen.HUD, "Pause game", ControlTier.ICON_ONLY, hudPause),

            // Ready / Title modal
            UiIconControlSpec("ready_play", SizzleControlScreen.READY, "Play game", ControlTier.ICON_AND_LABEL, ControlBounds(120f, 386f, 300f, 64f)),
            UiIconControlSpec("ready_settings", SizzleControlScreen.READY, "Open settings", ControlTier.ICON_ONLY, ControlBounds(276f, 306f, 144f, 52f)),

            // Paused modal
            UiIconControlSpec("paused_resume", SizzleControlScreen.PAUSED, "Resume game", ControlTier.ICON_AND_LABEL, ControlBounds(120f, 490f, 300f, 58f)),
            UiIconControlSpec("paused_retry", SizzleControlScreen.PAUSED, "Restart stage", ControlTier.ICON_AND_LABEL, ControlBounds(120f, 416f, 144f, 54f)),
            UiIconControlSpec("paused_settings", SizzleControlScreen.PAUSED, "Open settings", ControlTier.ICON_ONLY, ControlBounds(276f, 416f, 144f, 54f)),
            UiIconControlSpec("paused_main_menu", SizzleControlScreen.PAUSED, "Return to main menu", ControlTier.ICON_AND_LABEL, ControlBounds(120f, 344f, 300f, 52f)),

            // Game Over modal
            UiIconControlSpec("gameover_play_again", SizzleControlScreen.GAME_OVER, "Play again", ControlTier.ICON_AND_LABEL, ControlBounds(120f, 404f, 300f, 58f)),
            UiIconControlSpec("gameover_main_menu", SizzleControlScreen.GAME_OVER, "Return to main menu", ControlTier.ICON_AND_LABEL, ControlBounds(120f, 332f, 300f, 52f)),

            // Settings modal
            UiIconControlSpec("settings_sfx", SizzleControlScreen.SETTINGS, "Toggle sound effects", ControlTier.ICON_ONLY, ControlBounds(settingsX0, 690f, 196f, settingsRowH)),
            UiIconControlSpec("settings_bgm", SizzleControlScreen.SETTINGS, "Toggle background music", ControlTier.ICON_ONLY, ControlBounds(settingsX0 + 208f, 690f, 196f, settingsRowH)),
            UiIconControlSpec("settings_haptics", SizzleControlScreen.SETTINGS, "Toggle haptic feedback", ControlTier.ICON_ONLY, ControlBounds(settingsX0, 632f, 196f, settingsRowH)),
            UiIconControlSpec("settings_motion", SizzleControlScreen.SETTINGS, "Toggle calm reduced motion", ControlTier.ICON_AND_LABEL, ControlBounds(settingsX0 + 208f, 632f, 196f, settingsRowH)),
            UiIconControlSpec("settings_about", SizzleControlScreen.SETTINGS, "About Sizzle Stack", ControlTier.ICON_AND_LABEL, ControlBounds(settingsX0, 314f, 196f, settingsRowH)),

            // About modal
            UiIconControlSpec(
                "about_close_x",
                SizzleControlScreen.ABOUT,
                "Close about dialog",
                ControlTier.ICON_ONLY,
                ControlBounds(aboutCardX + aboutCardW - 60f, aboutCardY + aboutCardH - 60f, 48f, 48f),
            ),
            UiIconControlSpec(
                "about_back",
                SizzleControlScreen.ABOUT,
                "Back to settings",
                ControlTier.ICON_AND_LABEL,
                ControlBounds(120f, 290f, 300f, 52f),
            ),
        )
    }
}
