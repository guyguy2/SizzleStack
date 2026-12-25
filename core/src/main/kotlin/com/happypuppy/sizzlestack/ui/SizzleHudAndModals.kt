package com.happypuppy.sizzlestack.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.sizzlestack.PlatformBridge
import com.happypuppy.sizzlestack.render.SizzleSprites
import com.happypuppy.sizzlestack.sim.ApronTheme
import com.happypuppy.sizzlestack.sim.ControlLayout
import com.happypuppy.sizzlestack.sim.GameMode
import com.happypuppy.sizzlestack.sim.GamePhase
import com.happypuppy.sizzlestack.sim.Handedness
import com.happypuppy.sizzlestack.sim.ModalScreen
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.SizzleEngine

/**
 * Option A HUD bar, Startup Intro, and Modals (READY, PAUSED, STAGE_CLEAR, GAME_OVER,
 * SETTINGS, ABOUT, RESET_CONFIRM). Follows Icons Over Text standard (>= 48 u targets).
 */
class SizzleHudAndModals(
    private val sprites: SizzleSprites,
    private val bridge: PlatformBridge,
) {
    // Reusable HitRects (zero allocations in render)
    val hudMuteBtn = HitRect()
    val hudPauseBtn = HitRect()

    val modalCard = HitRect()
    val primaryBtn = HitRect()
    val secondaryBtn = HitRect()
    val tertiaryBtn = HitRect()
    val settingsGearBtn = HitRect()

    // Settings rows
    val sfxToggleBtn = HitRect()
    val bgmToggleBtn = HitRect()
    val hapToggleBtn = HitRect()
    val rmToggleBtn = HitRect()
    val modeBtn = HitRect()
    val ctrlBtn = HitRect()
    val handBtn = HitRect()
    val apronBtn = HitRect()
    val aboutBtn = HitRect()
    val resetScoreBtn = HitRect()
    val closeModalBtn = HitRect()
    val aboutTopCloseBtn = HitRect()
    val privacyBtn = HitRect()
    val rateBtn = HitRect()

    fun updateHudLayout(worldTopY: Float, topInset: Float) {
        val barTop = worldTopY - topInset
        val btnY = barTop - 56f
        hudPauseBtn.set(SizzleConstants.WORLD_WIDTH - 60f, btnY, 48f, 48f)
        hudMuteBtn.set(hudPauseBtn.x - 56f, btnY, 48f, 48f)
    }

    fun renderHud(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        engine: SizzleEngine,
        leftX: Float,
        worldTopY: Float,
        worldW: Float,
        topInset: Float,
    ) {
        updateHudLayout(worldTopY, topInset)
        val barTop = worldTopY - topInset
        val barBottom = barTop - 64f
        val cy = barBottom + 32f

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = SizzleTheme.SURFACE_HUD
        shapes.rect(leftX, barBottom, worldW, worldTopY - barBottom)
        shapes.color = SizzleTheme.BORDER_SUBTLE
        shapes.rect(leftX, barBottom, worldW, 2f)

        // Chef hat icon (lives)
        GameUiPrimitives.drawChefHatIcon(shapes, 30f, cy, 26f, SizzleTheme.TEXT_PRIMARY)

        // Mute & Pause icon buttons (>= 48 u)
        GameUiPrimitives.drawButtonFilled(shapes, hudMuteBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 10f)
        GameUiPrimitives.drawSpeakerIcon(shapes, hudMuteBtn.x + 24f, hudMuteBtn.y + 24f, 24f, !engine.settings.soundEnabled, SizzleTheme.TEXT_PRIMARY)

        GameUiPrimitives.drawButtonFilled(shapes, hudPauseBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 10f)
        GameUiPrimitives.drawPauseIcon(shapes, hudPauseBtn.x + 24f, hudPauseBtn.y + 24f, 24f, SizzleTheme.ACCENT_PRIMARY)

        // Stage pill
        val stagePillX = hudMuteBtn.x - 58f
        GameUiPrimitives.drawRoundedRectFilled(shapes, stagePillX, cy - 13f, 50f, 26f, 13f, SizzleTheme.SURFACE_ELEVATED)

        shapes.end()

        batch.begin()
        // Lives count
        GameUiPrimitives.drawLeftText(batch, font, layout, "${engine.lives}", 48f, cy, 0.72f, SizzleTheme.TEXT_PRIMARY)

        // Spice shaker icon + count
        val sh = sprites.spiceShaker
        val shH = 28f
        val shW = shH * (sh.width.toFloat() / sh.height.toFloat())
        batch.draw(sh, 82f, cy - shH * 0.5f, shW, shH)
        GameUiPrimitives.drawLeftText(batch, font, layout, "${engine.spicePuffs}", 104f, cy, 0.72f, SizzleTheme.ACCENT_WARN)

        // Tabular score
        val scoreStr = engine.score.toString().padStart(6, '0')
        GameUiPrimitives.drawCenteredText(batch, font, layout, scoreStr, 256f, cy, 0.82f, SizzleTheme.TEXT_PRIMARY)

        // Stage pill label
        val stageStr = if (engine.shift > 1) "S${engine.stageNumber}·${engine.shift}" else "S${engine.stageNumber}"
        GameUiPrimitives.drawCenteredText(batch, font, layout, stageStr, stagePillX + 25f, cy, 0.56f, SizzleTheme.ACCENT_PRIMARY)
        batch.end()
    }

    fun renderOverlay(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        engine: SizzleEngine,
        modal: ModalScreen,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        when (modal) {
            ModalScreen.SETTINGS -> renderSettings(shapes, batch, font, layout, engine, leftX, bottomY, worldW, worldH)
            ModalScreen.ABOUT -> renderAbout(shapes, batch, font, layout, leftX, bottomY, worldW, worldH)
            ModalScreen.RESET_CONFIRM -> renderResetConfirm(shapes, batch, font, layout, leftX, bottomY, worldW, worldH)
            ModalScreen.NONE -> when (engine.phase) {
                GamePhase.READY -> renderReadyTitle(shapes, batch, font, layout, engine, leftX, bottomY, worldW, worldH)
                GamePhase.PAUSED -> renderPaused(shapes, batch, font, layout, engine, leftX, bottomY, worldW, worldH)
                GamePhase.STAGE_CLEAR -> renderStageClear(shapes, batch, font, layout, engine, leftX, bottomY, worldW, worldH)
                GamePhase.GAME_OVER -> renderGameOver(shapes, batch, font, layout, engine, leftX, bottomY, worldW, worldH)
                GamePhase.PLAYING -> Unit
            }
        }
    }

    fun renderSplash(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        splash: StartupSplashController,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val alpha = splash.contentAlpha
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = SizzleTheme.BG_CANVAS
        shapes.rect(leftX, bottomY, worldW, worldH)
        // Progress bar
        val barW = 240f
        val barX = 270f - barW * 0.5f
        val barY = 220f
        shapes.color = SizzleTheme.SURFACE_ELEVATED
        shapes.rect(barX, barY, barW, 8f)
        shapes.color = SizzleTheme.ACCENT_PRIMARY
        shapes.rect(barX, barY, barW * splash.progress, 8f)
        shapes.end()

        batch.begin()
        batch.setColor(1f, 1f, 1f, alpha)
        val logo = sprites.happyPuppyLogo
        val lw = 156f
        val lh = lw * (logo.height.toFloat() / logo.width.toFloat())
        batch.draw(logo, 270f - lw * 0.5f, 520f, lw, lh)

        val bun = sprites.bunTop
        val bw = 132f
        val bh = bw * (bun.height.toFloat() / bun.width.toFloat())
        batch.draw(bun, 270f - bw * 0.5f, 360f, bw, bh)

        val col = Color(SizzleTheme.TEXT_PRIMARY).apply { a = alpha }
        val sub = Color(SizzleTheme.ACCENT_PRIMARY).apply { a = alpha }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "HAPPY PUPPY APPS", 270f, 470f, 0.72f, sub)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SIZZLE STACK", 270f, 315f, 1.15f, col)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "TAP TO SKIP", 270f, 180f, 0.52f, Color(SizzleTheme.TEXT_SECONDARY).apply { a = alpha })
        batch.setColor(1f, 1f, 1f, 1f)
        batch.end()
    }

    private fun renderReadyTitle(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        engine: SizzleEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        modalCard.set(60f, 250f, 420f, 480f)
        primaryBtn.set(120f, 386f, 300f, 64f)
        secondaryBtn.set(120f, 306f, 144f, 52f)
        settingsGearBtn.set(276f, 306f, 144f, 52f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_WARN)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 14f)
        GameUiPrimitives.drawPlayIcon(shapes, primaryBtn.x + 56f, primaryBtn.y + 32f, 26f, SizzleTheme.BG_CANVAS)

        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, settingsGearBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 12f)
        GameUiPrimitives.drawGearIcon(shapes, settingsGearBtn.x + settingsGearBtn.w * 0.5f, settingsGearBtn.y + settingsGearBtn.h * 0.5f, 28f, SizzleTheme.TEXT_PRIMARY)
        shapes.end()

        batch.begin()
        // Showcase hero sprites
        val chef = sprites.chefPuff
        val ch = 84f
        val cw = ch * (chef.width.toFloat() / chef.height.toFloat())
        batch.draw(chef, 150f - cw * 0.5f, 476f, cw, ch)

        val pr = sprites.pretzel1
        val ph = 72f
        val pw = ph * (pr.width.toFloat() / pr.height.toFloat())
        batch.draw(pr, 392f - pw * 0.5f, 480f, pw, ph)

        val bun = sprites.bunTop
        val bw = 110f
        val bh = bw * (bun.height.toFloat() / bun.width.toFloat())
        batch.draw(bun, 270f - bw * 0.5f, 514f, bw, bh)
        val pat = sprites.patty
        val patH = bw * (pat.height.toFloat() / pat.width.toFloat())
        batch.draw(pat, 270f - bw * 0.5f, 492f, bw, patH)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "SIZZLE STACK", 270f, 672f, 1.18f, SizzleTheme.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SUNBEAM CHROME DINER", 270f, 622f, 0.58f, SizzleTheme.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "BEST  ${engine.highScore}", 270f, 582f, 0.62f, SizzleTheme.TEXT_SECONDARY)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "PLAY", primaryBtn.x + 158f, primaryBtn.y + 32f, 0.92f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, engine.settings.mode.name, secondaryBtn.x + 72f, secondaryBtn.y + 26f, 0.62f, SizzleTheme.ACCENT_WARN)
        batch.end()
    }

    private fun renderPaused(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        engine: SizzleEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        modalCard.set(80f, 290f, 380f, 390f)
        primaryBtn.set(120f, 490f, 300f, 58f)
        secondaryBtn.set(120f, 416f, 144f, 54f)
        settingsGearBtn.set(276f, 416f, 144f, 54f)
        tertiaryBtn.set(120f, 344f, 300f, 52f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_PRIMARY)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 12f)
        GameUiPrimitives.drawPlayIcon(shapes, primaryBtn.x + 52f, primaryBtn.y + 29f, 22f, SizzleTheme.BG_CANVAS)

        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 12f)
        GameUiPrimitives.drawRestartIcon(shapes, secondaryBtn.x + 36f, secondaryBtn.y + 27f, 22f, SizzleTheme.ACCENT_WARN)

        GameUiPrimitives.drawButtonFilled(shapes, settingsGearBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 12f)
        GameUiPrimitives.drawGearIcon(shapes, settingsGearBtn.x + settingsGearBtn.w * 0.5f, settingsGearBtn.y + settingsGearBtn.h * 0.5f, 28f, SizzleTheme.TEXT_PRIMARY)

        GameUiPrimitives.drawButtonFilled(shapes, tertiaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 12f)
        GameUiPrimitives.drawHomeIcon(shapes, tertiaryBtn.x + 68f, tertiaryBtn.y + 26f, 22f, SizzleTheme.TEXT_SECONDARY, SizzleTheme.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "PAUSED", 270f, 628f, 1.08f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SCORE ${engine.score}   STAGE ${engine.stageNumber}", 270f, 582f, 0.58f, SizzleTheme.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESUME", primaryBtn.x + 170f, primaryBtn.y + 29f, 0.80f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RETRY", secondaryBtn.x + 88f, secondaryBtn.y + 27f, 0.60f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", tertiaryBtn.x + 164f, tertiaryBtn.y + 26f, 0.64f, SizzleTheme.TEXT_SECONDARY)
        batch.end()
    }

    private fun renderStageClear(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        engine: SizzleEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        modalCard.set(80f, 380f, 380f, 240f)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_SUCCESS)
        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "ORDER UP!", 270f, 560f, 1.06f, SizzleTheme.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, engine.currentStage.name.uppercase(), 270f, 502f, 0.68f, SizzleTheme.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SCORE ${engine.score}", 270f, 444f, 0.72f, SizzleTheme.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderGameOver(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        engine: SizzleEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        modalCard.set(80f, 300f, 380f, 370f)
        primaryBtn.set(120f, 404f, 300f, 58f)
        secondaryBtn.set(120f, 332f, 300f, 52f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_DANGER)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 12f)
        GameUiPrimitives.drawRestartIcon(shapes, primaryBtn.x + 50f, primaryBtn.y + 29f, 24f, SizzleTheme.BG_CANVAS, SizzleTheme.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 12f)
        GameUiPrimitives.drawHomeIcon(shapes, secondaryBtn.x + 68f, secondaryBtn.y + 26f, 22f, SizzleTheme.TEXT_PRIMARY, SizzleTheme.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "GAME OVER", 270f, 616f, 1.08f, SizzleTheme.ACCENT_DANGER)
        if (engine.newBestAchieved) {
            GameUiPrimitives.drawCenteredText(batch, font, layout, "NEW BEST!", 270f, 568f, 0.70f, SizzleTheme.ACCENT_SUCCESS)
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SCORE  ${engine.score}", 270f, 528f, 0.78f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "BEST   ${engine.highScore}", 270f, 488f, 0.64f, SizzleTheme.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "PLAY AGAIN", primaryBtn.x + 166f, primaryBtn.y + 29f, 0.78f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", secondaryBtn.x + 164f, secondaryBtn.y + 26f, 0.64f, SizzleTheme.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderSettings(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        engine: SizzleEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val s = engine.settings
        modalCard.set(44f, 148f, 452f, 668f)
        val x0 = 68f
        val rw = 404f
        val rh = 48f
        sfxToggleBtn.set(x0, 690f, 196f, rh)
        bgmToggleBtn.set(x0 + 208f, 690f, 196f, rh)
        hapToggleBtn.set(x0, 632f, 196f, rh)
        rmToggleBtn.set(x0 + 208f, 632f, 196f, rh)
        modeBtn.set(x0, 560f, rw, rh)
        ctrlBtn.set(x0, 502f, rw, rh)
        handBtn.set(x0, 444f, rw, rh)
        apronBtn.set(x0, 386f, rw, rh)
        aboutBtn.set(x0, 314f, 196f, rh)
        resetScoreBtn.set(x0 + 208f, 314f, 196f, rh)
        closeModalBtn.set(120f, 178f, 300f, 54f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_PRIMARY)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        drawToggle(shapes, sfxToggleBtn, s.soundEnabled)
        GameUiPrimitives.drawSpeakerIcon(
            shapes,
            sfxToggleBtn.x + sfxToggleBtn.w * 0.5f,
            sfxToggleBtn.y + sfxToggleBtn.h * 0.5f,
            34f,
            !s.soundEnabled,
            toggleColor(s.soundEnabled),
        )
        drawToggle(shapes, bgmToggleBtn, s.musicEnabled)
        GameUiPrimitives.drawMusicNoteIcon(
            shapes,
            bgmToggleBtn.x + bgmToggleBtn.w * 0.5f,
            bgmToggleBtn.y + bgmToggleBtn.h * 0.5f,
            34f,
            !s.musicEnabled,
            toggleColor(s.musicEnabled),
        )
        drawToggle(shapes, hapToggleBtn, s.hapticsEnabled)
        GameUiPrimitives.drawHapticsIcon(
            shapes,
            hapToggleBtn.x + hapToggleBtn.w * 0.5f,
            hapToggleBtn.y + hapToggleBtn.h * 0.5f,
            34f,
            !s.hapticsEnabled,
            toggleColor(s.hapticsEnabled),
        )
        drawToggle(shapes, rmToggleBtn, s.reducedMotion)
        GameUiPrimitives.drawMotionIcon(
            shapes,
            rmToggleBtn.x + 62f,
            rmToggleBtn.y + rmToggleBtn.h * 0.5f,
            28f,
            s.reducedMotion,
            toggleColor(s.reducedMotion),
        )
        GameUiPrimitives.drawButtonFilled(shapes, modeBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, ctrlBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, handBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, apronBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, aboutBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.ACCENT_PRIMARY, 10f)
        GameUiPrimitives.drawInfoIcon(shapes, aboutBtn.x + 42f, aboutBtn.y + 24f, 22f, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, resetScoreBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.ACCENT_DANGER, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, closeModalBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SETTINGS", 270f, 774f, 0.96f, SizzleTheme.TEXT_PRIMARY)

        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "CALM",
            rmToggleBtn.x + 118f, rmToggleBtn.y + rmToggleBtn.h * 0.5f, 0.56f,
            toggleColor(s.reducedMotion),
        )

        drawSettingRow(batch, font, layout, modeBtn, "MODE", s.mode.name, SizzleTheme.ACCENT_WARN)
        drawSettingRow(batch, font, layout, ctrlBtn, "CONTROLS", if (s.controlLayout == ControlLayout.DPAD) "D-PAD" else "STICK", SizzleTheme.ACCENT_PRIMARY)
        drawSettingRow(batch, font, layout, handBtn, "HANDEDNESS", if (s.handedness == Handedness.LEFT_DPAD) "LEFT PAD" else "RIGHT PAD", SizzleTheme.ACCENT_PRIMARY)
        drawSettingRow(batch, font, layout, apronBtn, "APRON", s.apronTheme.displayName.uppercase(), SizzleTheme.ACCENT_SUCCESS)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "ABOUT", aboutBtn.x + 114f, aboutBtn.y + 24f, 0.62f, SizzleTheme.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET BEST", resetScoreBtn.x + resetScoreBtn.w * 0.5f, resetScoreBtn.y + 24f, 0.58f, SizzleTheme.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "DONE", closeModalBtn.x + 150f, closeModalBtn.y + 27f, 0.78f, SizzleTheme.BG_CANVAS)
        batch.end()
    }

    private fun renderAbout(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        modalCard.set(60f, 224f, 420f, 540f)
        aboutTopCloseBtn.set(modalCard.x + modalCard.w - 60f, modalCard.y + modalCard.h - 60f, 48f, 48f)
        privacyBtn.set(100f, 424f, 340f, 48f)
        rateBtn.set(100f, 364f, 340f, 48f)
        closeModalBtn.set(120f, 290f, 300f, 52f)
        val pillX = 84f
        val pillW = 372f
        val pillY = 506f
        val pillH = 34f

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_PRIMARY)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, aboutTopCloseBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 12f)
        GameUiPrimitives.drawCloseIcon(shapes, aboutTopCloseBtn.x + 24f, aboutTopCloseBtn.y + 24f, 20f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawRoundedRectFilled(shapes, pillX, pillY, pillW, pillH, 17f, SizzleTheme.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, privacyBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, rateBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_SUBTLE, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, closeModalBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 12f)
        GameUiPrimitives.drawBackArrowIcon(shapes, closeModalBtn.x + 92f, closeModalBtn.y + 26f, 20f, SizzleTheme.BG_CANVAS)
        shapes.end()

        batch.begin()
        val logo = sprites.happyPuppyLogo
        val logoH = 56f
        val logoW = logoH * (logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat())
        batch.draw(logo, 270f - logoW * 0.5f, 694f, logoW, logoH)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "SIZZLE STACK", 270f, 666f, 0.96f, SizzleTheme.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "v${bridge.appVersionName} (${bridge.appVersionCode})", 270f, 622f, 0.58f, SizzleTheme.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "16-bit arcade diner platformer", 270f, 576f, 0.54f, SizzleTheme.TEXT_PRIMARY)
        val trustText = "Offline - Ad-free - No data collected"
        val baseTrustScale = 0.48f
        font.data.setScale(baseTrustScale)
        layout.setText(font, trustText)
        val maxTrustW = pillW - 24f
        val trustScale = if (layout.width > maxTrustW && layout.width > 0f) {
            baseTrustScale * (maxTrustW / layout.width)
        } else {
            baseTrustScale
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, trustText, 270f, pillY + pillH * 0.5f, trustScale, SizzleTheme.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "PRIVACY POLICY", 270f, privacyBtn.y + 24f, 0.60f, SizzleTheme.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, bridge.rateAppSubtitle.uppercase(), 270f, rateBtn.y + 24f, 0.58f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "BACK", closeModalBtn.x + 164f, closeModalBtn.y + 26f, 0.72f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "Happy Puppy Apps", 270f, 256f, 0.46f, SizzleTheme.TEXT_SECONDARY)
        batch.end()
    }

    private fun renderResetConfirm(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        modalCard.set(70f, 360f, 400f, 260f)
        primaryBtn.set(96f, 396f, 168f, 52f) // SAFE DEFAULT: CANCEL
        secondaryBtn.set(276f, 396f, 168f, 52f) // DESTRUCTIVE: RESET

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_DANGER)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.ACCENT_DANGER, 10f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET HIGH SCORE?", 270f, 560f, 0.78f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "This cannot be undone.", 270f, 504f, 0.56f, SizzleTheme.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "CANCEL", primaryBtn.x + 84f, primaryBtn.y + 26f, 0.64f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET", secondaryBtn.x + 84f, secondaryBtn.y + 26f, 0.64f, SizzleTheme.ACCENT_DANGER)
        batch.end()
    }

    private fun drawToggle(shapes: ShapeRenderer, rect: HitRect, on: Boolean) {
        val border = if (on) SizzleTheme.ACCENT_SUCCESS else SizzleTheme.BORDER_SUBTLE
        GameUiPrimitives.drawButtonFilled(shapes, rect, SizzleTheme.SURFACE_ELEVATED, border, 10f)
    }

    private fun toggleColor(on: Boolean): Color =
        if (on) SizzleTheme.ACCENT_SUCCESS else SizzleTheme.TEXT_SECONDARY

    private fun drawSettingRow(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        rect: HitRect,
        label: String,
        value: String,
        valColor: Color,
    ) {
        GameUiPrimitives.drawLeftText(batch, font, layout, label, rect.x + 18f, rect.y + rect.h * 0.5f, 0.58f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawRightText(batch, font, layout, value, rect.x + rect.w - 18f, rect.y + rect.h * 0.5f, 0.58f, valColor)
    }
}
