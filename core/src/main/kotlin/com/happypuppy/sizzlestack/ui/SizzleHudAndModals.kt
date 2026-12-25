package com.happypuppy.sizzlestack.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.sizzlestack.PlatformBridge
import com.happypuppy.sizzlestack.render.SizzleSprites
import com.happypuppy.sizzlestack.sim.ControlLayout
import com.happypuppy.sizzlestack.sim.GamePhase
import com.happypuppy.sizzlestack.sim.Handedness
import com.happypuppy.sizzlestack.sim.ModalScreen
import com.happypuppy.sizzlestack.sim.SizzleEngine

/**
 * Option A HUD bar, Startup Intro, and Modals (READY, PAUSED, STAGE_CLEAR, GAME_OVER,
 * SETTINGS, ABOUT, RESET_CONFIRM). Follows Icons Over Text standard (>= 48 dp physical targets).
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

    private fun HitRect.copyFrom(b: ControlBounds) {
        set(b.x, b.y, b.w, b.h)
    }

    fun updateHudLayout(
        leftX: Float,
        worldTopY: Float,
        worldW: Float,
        topInset: Float,
    ): HudLayoutSpec {
        val spec = SizzleUiControls.hudLayout(leftX, worldTopY, worldW, topInset)
        hudPauseBtn.copyFrom(spec.pauseBtn)
        hudMuteBtn.copyFrom(spec.muteBtn)
        return spec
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
        val spec = updateHudLayout(leftX, worldTopY, worldW, topInset)
        val barBottom = spec.barBottom
        val cy = spec.centerY

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = SizzleTheme.SURFACE_HUD
        shapes.rect(leftX, barBottom, worldW, worldTopY - barBottom)
        shapes.color = SizzleTheme.BORDER_CONTROL
        shapes.rect(leftX, barBottom, worldW, 2f)

        // Chef hat icon (lives)
        GameUiPrimitives.drawChefHatIcon(shapes, leftX + 26f, cy, 26f, SizzleTheme.TEXT_PRIMARY)

        // Mute & Pause icon buttons (>= 48 dp physical targets)
        GameUiPrimitives.drawButtonFilled(shapes, hudMuteBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawSpeakerIcon(
            shapes,
            hudMuteBtn.x + hudMuteBtn.w * 0.5f,
            hudMuteBtn.y + hudMuteBtn.h * 0.5f,
            28f,
            !engine.settings.soundEnabled,
            SizzleTheme.TEXT_PRIMARY,
        )

        GameUiPrimitives.drawButtonFilled(shapes, hudPauseBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawPauseIcon(
            shapes,
            hudPauseBtn.x + hudPauseBtn.w * 0.5f,
            hudPauseBtn.y + hudPauseBtn.h * 0.5f,
            28f,
            SizzleTheme.ACCENT_PRIMARY,
        )

        // Stage pill (56 u wide so two-digit shifts like "S8-10" fit cleanly)
        val pill = spec.stagePill
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            pill.x - 1f,
            pill.y - 1f,
            pill.w + 2f,
            pill.h + 2f,
            pill.h * 0.5f + 1f,
            SizzleTheme.BORDER_CONTROL,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            pill.x,
            pill.y,
            pill.w,
            pill.h,
            pill.h * 0.5f,
            SizzleTheme.SURFACE_ELEVATED,
        )

        shapes.end()

        batch.begin()
        // Lives count
        GameUiPrimitives.drawLeftText(batch, font, layout, "${engine.lives}", leftX + 44f, cy, 0.72f, SizzleTheme.TEXT_PRIMARY)

        // Spice shaker icon + count
        val sh = sprites.spiceShaker
        val shH = 28f
        val shW = shH * (sh.width.toFloat() / sh.height.toFloat())
        batch.draw(sh, leftX + 76f, cy - shH * 0.5f, shW, shH)
        GameUiPrimitives.drawLeftText(batch, font, layout, "${engine.spicePuffs}", leftX + 98f, cy, 0.72f, SizzleTheme.ACCENT_WARN)

        // Tabular score
        val scoreStr = engine.score.toString().padStart(6, '0')
        GameUiPrimitives.drawCenteredText(batch, font, layout, scoreStr, spec.scoreCenterX, cy, 0.80f, SizzleTheme.TEXT_PRIMARY)

        // Stage pill label (strict ASCII hyphen supported by arcade_ui.fnt)
        val stageStr = if (engine.shift > 1) "S${engine.stageNumber}-${engine.shift}" else "S${engine.stageNumber}"
        GameUiPrimitives.drawCenteredText(batch, font, layout, stageStr, pill.centerX, cy, 0.54f, SizzleTheme.ACCENT_PRIMARY)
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
        systemReducedMotion: Boolean = false,
    ) {
        when (modal) {
            ModalScreen.SETTINGS -> renderSettings(shapes, batch, font, layout, engine, leftX, bottomY, worldW, worldH, systemReducedMotion)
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
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = SizzleTheme.BG_CANVAS
        shapes.rect(leftX, bottomY, worldW, worldH)
        // Progress bar
        val barW = 240f
        val barX = cx - barW * 0.5f
        val barY = cy - 260f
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
        batch.draw(logo, cx - lw * 0.5f, cy + 40f, lw, lh)

        val bun = sprites.bunTop
        val bw = 132f
        val bh = bw * (bun.height.toFloat() / bun.width.toFloat())
        batch.draw(bun, cx - bw * 0.5f, cy - 120f, bw, bh)

        val col = Color(SizzleTheme.TEXT_PRIMARY).apply { a = alpha }
        val sub = Color(SizzleTheme.ACCENT_PRIMARY).apply { a = alpha }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "HAPPY PUPPY APPS", cx, cy - 10f, 0.72f, sub)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SIZZLE STACK", cx, cy - 165f, 1.15f, col)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "TAP TO SKIP", cx, cy - 300f, 0.52f, Color(SizzleTheme.TEXT_SECONDARY).apply { a = alpha })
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
        val spec = SizzleUiControls.readyLayout(leftX, bottomY, worldW, worldH)
        val cx = spec.card.centerX
        val cardY = spec.card.y
        modalCard.copyFrom(spec.card)
        primaryBtn.copyFrom(spec.primaryBtn)
        secondaryBtn.copyFrom(spec.secondaryBtn)
        settingsGearBtn.copyFrom(spec.settingsGearBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_WARN)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 14f)
        GameUiPrimitives.drawPlayIcon(shapes, primaryBtn.x + 56f, primaryBtn.y + primaryBtn.h * 0.5f, 26f, SizzleTheme.BG_CANVAS)

        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, settingsGearBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawGearIcon(shapes, settingsGearBtn.x + settingsGearBtn.w * 0.5f, settingsGearBtn.y + settingsGearBtn.h * 0.5f, 30f, SizzleTheme.TEXT_PRIMARY)
        shapes.end()

        batch.begin()
        // Showcase hero sprites
        val chef = sprites.chefPuff
        val ch = 84f
        val cw = ch * (chef.width.toFloat() / chef.height.toFloat())
        batch.draw(chef, cx - 120f - cw * 0.5f, cardY + 214f, cw, ch)

        val pr = sprites.pretzel1
        val ph = 72f
        val pw = ph * (pr.width.toFloat() / pr.height.toFloat())
        batch.draw(pr, cx + 122f - pw * 0.5f, cardY + 218f, pw, ph)

        val bun = sprites.bunTop
        val bw = 110f
        val bh = bw * (bun.height.toFloat() / bun.width.toFloat())
        val pat = sprites.patty
        val patH = bw * (pat.height.toFloat() / pat.width.toFloat())
        batch.draw(pat, cx - bw * 0.5f, cardY + 230f, bw, patH)
        batch.draw(bun, cx - bw * 0.5f, cardY + 252f, bw, bh)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "SIZZLE STACK", cx, cardY + 446f, 1.18f, SizzleTheme.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SUNBEAM CHROME DINER", cx, cardY + 388f, 0.58f, SizzleTheme.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "BEST  ${engine.highScore}", cx, cardY + 344f, 0.62f, SizzleTheme.TEXT_SECONDARY)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "PLAY", primaryBtn.x + 158f, primaryBtn.y + primaryBtn.h * 0.5f, 0.92f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, engine.settings.mode.name, secondaryBtn.x + secondaryBtn.w * 0.5f, secondaryBtn.y + secondaryBtn.h * 0.5f, 0.62f, SizzleTheme.ACCENT_WARN)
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
        val spec = SizzleUiControls.pausedLayout(leftX, bottomY, worldW, worldH)
        val cx = spec.card.centerX
        val cardY = spec.card.y
        modalCard.copyFrom(spec.card)
        primaryBtn.copyFrom(spec.primaryBtn)
        secondaryBtn.copyFrom(spec.secondaryBtn)
        settingsGearBtn.copyFrom(spec.settingsGearBtn)
        tertiaryBtn.copyFrom(spec.tertiaryBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_PRIMARY)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 12f)
        GameUiPrimitives.drawPlayIcon(shapes, primaryBtn.x + 52f, primaryBtn.y + primaryBtn.h * 0.5f, 24f, SizzleTheme.BG_CANVAS)

        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawRestartIcon(shapes, secondaryBtn.x + 36f, secondaryBtn.y + secondaryBtn.h * 0.5f, 24f, SizzleTheme.ACCENT_WARN)

        GameUiPrimitives.drawButtonFilled(shapes, settingsGearBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawGearIcon(shapes, settingsGearBtn.x + settingsGearBtn.w * 0.5f, settingsGearBtn.y + settingsGearBtn.h * 0.5f, 30f, SizzleTheme.TEXT_PRIMARY)

        GameUiPrimitives.drawButtonFilled(shapes, tertiaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawHomeIcon(shapes, tertiaryBtn.x + 68f, tertiaryBtn.y + tertiaryBtn.h * 0.5f, 24f, SizzleTheme.TEXT_SECONDARY, SizzleTheme.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "PAUSED", cx, cardY + 386f, 1.08f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SCORE ${engine.score}   STAGE ${engine.stageNumber}", cx, cardY + 324f, 0.58f, SizzleTheme.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESUME", primaryBtn.x + 170f, primaryBtn.y + primaryBtn.h * 0.5f, 0.80f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RETRY", secondaryBtn.x + 88f, secondaryBtn.y + secondaryBtn.h * 0.5f, 0.60f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", tertiaryBtn.x + 164f, tertiaryBtn.y + tertiaryBtn.h * 0.5f, 0.64f, SizzleTheme.TEXT_SECONDARY)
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
        val spec = SizzleUiControls.stageClearLayout(leftX, bottomY, worldW, worldH)
        val cx = spec.card.centerX
        val cardY = spec.card.y
        modalCard.copyFrom(spec.card)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_SUCCESS)
        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "ORDER UP!", cx, cardY + 180f, 1.06f, SizzleTheme.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, engine.currentStage.name.uppercase(), cx, cardY + 122f, 0.68f, SizzleTheme.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SCORE ${engine.score}", cx, cardY + 64f, 0.72f, SizzleTheme.TEXT_PRIMARY)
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
        val spec = SizzleUiControls.gameOverLayout(leftX, bottomY, worldW, worldH)
        val cx = spec.card.centerX
        val cardY = spec.card.y
        modalCard.copyFrom(spec.card)
        primaryBtn.copyFrom(spec.primaryBtn)
        secondaryBtn.copyFrom(spec.secondaryBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_DANGER)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 12f)
        GameUiPrimitives.drawRestartIcon(shapes, primaryBtn.x + 50f, primaryBtn.y + primaryBtn.h * 0.5f, 24f, SizzleTheme.BG_CANVAS, SizzleTheme.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawHomeIcon(shapes, secondaryBtn.x + 68f, secondaryBtn.y + secondaryBtn.h * 0.5f, 24f, SizzleTheme.TEXT_PRIMARY, SizzleTheme.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "GAME OVER", cx, cardY + 360f, 1.08f, SizzleTheme.ACCENT_DANGER)
        if (engine.newBestAchieved) {
            GameUiPrimitives.drawCenteredText(batch, font, layout, "NEW BEST!", cx, cardY + 308f, 0.70f, SizzleTheme.ACCENT_SUCCESS)
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SCORE  ${engine.score}", cx, cardY + 266f, 0.78f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "BEST   ${engine.highScore}", cx, cardY + 224f, 0.64f, SizzleTheme.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "PLAY AGAIN", primaryBtn.x + 166f, primaryBtn.y + primaryBtn.h * 0.5f, 0.78f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", secondaryBtn.x + 164f, secondaryBtn.y + secondaryBtn.h * 0.5f, 0.64f, SizzleTheme.TEXT_PRIMARY)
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
        systemReducedMotion: Boolean,
    ) {
        val s = engine.settings
        val spec = SizzleUiControls.settingsLayout(leftX, bottomY, worldW, worldH)
        val cx = spec.card.centerX
        val cardY = spec.card.y
        modalCard.copyFrom(spec.card)
        sfxToggleBtn.copyFrom(spec.sfxToggleBtn)
        bgmToggleBtn.copyFrom(spec.bgmToggleBtn)
        hapToggleBtn.copyFrom(spec.hapToggleBtn)
        rmToggleBtn.copyFrom(spec.rmToggleBtn)
        modeBtn.copyFrom(spec.modeBtn)
        ctrlBtn.copyFrom(spec.ctrlBtn)
        handBtn.copyFrom(spec.handBtn)
        apronBtn.copyFrom(spec.apronBtn)
        aboutBtn.copyFrom(spec.aboutBtn)
        resetScoreBtn.copyFrom(spec.resetScoreBtn)
        closeModalBtn.copyFrom(spec.closeModalBtn)

        val effectiveCalm = SizzleUiControls.resolveEffectiveReducedMotion(s.reducedMotion, systemReducedMotion)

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
        drawToggle(shapes, rmToggleBtn, effectiveCalm)
        GameUiPrimitives.drawMotionIcon(
            shapes,
            rmToggleBtn.x + if (systemReducedMotion) 36f else 56f,
            rmToggleBtn.y + rmToggleBtn.h * 0.5f,
            28f,
            effectiveCalm,
            toggleColor(effectiveCalm),
        )
        GameUiPrimitives.drawButtonFilled(shapes, modeBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, ctrlBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, handBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, apronBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, aboutBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.ACCENT_PRIMARY, 10f)
        GameUiPrimitives.drawInfoIcon(shapes, aboutBtn.x + 42f, aboutBtn.y + aboutBtn.h * 0.5f, 24f, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, resetScoreBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.ACCENT_DANGER, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, closeModalBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SETTINGS", cx, cardY + 708f, 0.96f, SizzleTheme.TEXT_PRIMARY)

        val calmLabel = if (systemReducedMotion) "CALM: SYS" else "CALM"
        val calmLabelX = if (systemReducedMotion) rmToggleBtn.x + 122f else rmToggleBtn.x + 118f
        val calmScale = if (systemReducedMotion) 0.48f else 0.56f
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, calmLabel,
            calmLabelX, rmToggleBtn.y + rmToggleBtn.h * 0.5f, calmScale,
            toggleColor(effectiveCalm),
        )

        drawSettingRow(batch, font, layout, modeBtn, "MODE", s.mode.name, SizzleTheme.ACCENT_WARN)
        drawSettingRow(batch, font, layout, ctrlBtn, "CONTROLS", if (s.controlLayout == ControlLayout.DPAD) "D-PAD" else "STICK", SizzleTheme.ACCENT_PRIMARY)
        drawSettingRow(batch, font, layout, handBtn, "HANDEDNESS", if (s.handedness == Handedness.LEFT_DPAD) "LEFT PAD" else "RIGHT PAD", SizzleTheme.ACCENT_PRIMARY)
        drawSettingRow(batch, font, layout, apronBtn, "APRON", s.apronTheme.displayName.uppercase(), SizzleTheme.ACCENT_SUCCESS)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "ABOUT", aboutBtn.x + 114f, aboutBtn.y + aboutBtn.h * 0.5f, 0.62f, SizzleTheme.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET BEST", resetScoreBtn.x + resetScoreBtn.w * 0.5f, resetScoreBtn.y + resetScoreBtn.h * 0.5f, 0.58f, SizzleTheme.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "DONE", closeModalBtn.x + closeModalBtn.w * 0.5f, closeModalBtn.y + closeModalBtn.h * 0.5f, 0.78f, SizzleTheme.BG_CANVAS)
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
        val spec = SizzleUiControls.aboutLayout(leftX, bottomY, worldW, worldH)
        val cx = spec.card.centerX
        val cardY = spec.card.y
        modalCard.copyFrom(spec.card)
        aboutTopCloseBtn.copyFrom(spec.topCloseBtn)
        privacyBtn.copyFrom(spec.privacyBtn)
        rateBtn.copyFrom(spec.rateBtn)
        closeModalBtn.copyFrom(spec.closeModalBtn)
        val pill = spec.trustPill

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_PRIMARY)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, aboutTopCloseBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 12f)
        GameUiPrimitives.drawCloseIcon(shapes, aboutTopCloseBtn.x + aboutTopCloseBtn.w * 0.5f, aboutTopCloseBtn.y + aboutTopCloseBtn.h * 0.5f, 24f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawRoundedRectFilled(shapes, pill.x, pill.y, pill.w, pill.h, 17f, SizzleTheme.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, privacyBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, rateBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.BORDER_CONTROL, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, closeModalBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 12f)
        GameUiPrimitives.drawBackArrowIcon(shapes, closeModalBtn.x + 92f, closeModalBtn.y + closeModalBtn.h * 0.5f, 22f, SizzleTheme.BG_CANVAS)
        shapes.end()

        batch.begin()
        val logo = sprites.happyPuppyLogo
        val logoH = 56f
        val logoW = logoH * (logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat())
        batch.draw(logo, cx - logoW * 0.5f, cardY + 516f, logoW, logoH)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "SIZZLE STACK", cx, cardY + 474f, 0.96f, SizzleTheme.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "v${bridge.appVersionName} (${bridge.appVersionCode})", cx, cardY + 426f, 0.58f, SizzleTheme.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "16-bit arcade diner platformer", cx, cardY + 382f, 0.54f, SizzleTheme.TEXT_PRIMARY)
        val trustText = "Offline - Ad-free - No data collected"
        val baseTrustScale = 0.48f
        font.data.setScale(baseTrustScale)
        layout.setText(font, trustText)
        val maxTrustW = pill.w - 24f
        val trustScale = if (layout.width > maxTrustW && layout.width > 0f) {
            baseTrustScale * (maxTrustW / layout.width)
        } else {
            baseTrustScale
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, trustText, cx, pill.centerY, trustScale, SizzleTheme.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "PRIVACY POLICY", cx, privacyBtn.y + privacyBtn.h * 0.5f, 0.60f, SizzleTheme.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, bridge.rateAppSubtitle.uppercase(), cx, rateBtn.y + rateBtn.h * 0.5f, 0.58f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "BACK", closeModalBtn.x + 164f, closeModalBtn.y + closeModalBtn.h * 0.5f, 0.72f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "Happy Puppy Apps", cx, cardY + 26f, 0.46f, SizzleTheme.TEXT_SECONDARY)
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
        val spec = SizzleUiControls.resetConfirmLayout(leftX, bottomY, worldW, worldH)
        val cx = spec.card.centerX
        val cardY = spec.card.y
        modalCard.copyFrom(spec.card)
        primaryBtn.copyFrom(spec.primaryBtn)
        secondaryBtn.copyFrom(spec.secondaryBtn)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modalCard, SizzleTheme.ACCENT_DANGER)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryBtn, SizzleTheme.ACCENT_PRIMARY, SizzleTheme.TEXT_PRIMARY, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryBtn, SizzleTheme.SURFACE_ELEVATED, SizzleTheme.ACCENT_DANGER, 10f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET HIGH SCORE?", cx, cardY + 220f, 0.78f, SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "This cannot be undone.", cx, cardY + 158f, 0.56f, SizzleTheme.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "CANCEL", primaryBtn.x + primaryBtn.w * 0.5f, primaryBtn.y + primaryBtn.h * 0.5f, 0.64f, SizzleTheme.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET", secondaryBtn.x + secondaryBtn.w * 0.5f, secondaryBtn.y + secondaryBtn.h * 0.5f, 0.64f, SizzleTheme.ACCENT_DANGER)
        batch.end()
    }

    private fun drawToggle(shapes: ShapeRenderer, rect: HitRect, on: Boolean) {
        val border = if (on) SizzleTheme.ACCENT_SUCCESS else SizzleTheme.BORDER_CONTROL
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
