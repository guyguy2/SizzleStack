package com.happypuppy.sizzlestack

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.Preferences
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.sizzlestack.audio.SizzleAudioController
import com.happypuppy.sizzlestack.render.SizzleRenderer
import com.happypuppy.sizzlestack.render.SizzleSprites
import com.happypuppy.sizzlestack.sim.ApronTheme
import com.happypuppy.sizzlestack.sim.ControlLayout
import com.happypuppy.sizzlestack.sim.GameMode
import com.happypuppy.sizzlestack.sim.GamePhase
import com.happypuppy.sizzlestack.sim.Handedness
import com.happypuppy.sizzlestack.sim.ModalScreen
import com.happypuppy.sizzlestack.sim.MoveDir
import com.happypuppy.sizzlestack.sim.SimEvent
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.SizzleEngine
import com.happypuppy.sizzlestack.sim.SizzleSaveCodec
import com.happypuppy.sizzlestack.sim.SizzleSaveData
import com.happypuppy.sizzlestack.ui.SizzleHudAndModals
import com.happypuppy.sizzlestack.ui.SizzleTheme
import com.happypuppy.sizzlestack.ui.SizzleUiControls
import com.happypuppy.sizzlestack.ui.StartupSplashController
import com.happypuppy.sizzlestack.ui.VirtualControls

/**
 * Main libGDX ApplicationAdapter for Sizzle Stack.
 * Owns lifecycle, viewport, input routing, persistence, and clean resource disposal.
 */
class SizzleGdxGame(
    private val bridge: PlatformBridge = PlatformBridge(),
) : ApplicationAdapter() {
    private lateinit var viewport: ExtendViewport
    private lateinit var batch: SpriteBatch
    private lateinit var shapes: ShapeRenderer
    private lateinit var font: BitmapFont
    private lateinit var layout: GlyphLayout
    private lateinit var sprites: SizzleSprites
    private lateinit var renderer: SizzleRenderer
    private lateinit var audio: SizzleAudioController
    private lateinit var controls: VirtualControls
    private lateinit var hud: SizzleHudAndModals
    private lateinit var prefs: Preferences
    private lateinit var engine: SizzleEngine
    private val splash = StartupSplashController()

    private val touchVec = Vector2()
    private val eventBuffer = ArrayList<SimEvent>(16)
    private var modalScreen: ModalScreen = ModalScreen.NONE
    private var firstFrameNotified = false
    private var lastSavedHighScore = -1
    private var catchingBackKey: Boolean? = null

    override fun create() {
        viewport = ExtendViewport(SizzleConstants.WORLD_WIDTH, SizzleConstants.WORLD_HEIGHT)
        batch = SpriteBatch()
        shapes = ShapeRenderer()
        font = BitmapFont(Gdx.files.internal("fonts/arcade_ui.fnt"))
        layout = GlyphLayout()

        prefs = Gdx.app.getPreferences(PREFS_NAME)
        val saved = SizzleSaveCodec.decode(prefs.getString(PREFS_KEY_DATA, null))
        lastSavedHighScore = saved.highScore

        engine = SizzleEngine(settings = saved.settings, initialHighScore = saved.highScore)
        sprites = SizzleSprites().apply { load() }
        renderer = SizzleRenderer(sprites)
        audio = SizzleAudioController(bridge.hapticDriver, engine.settings).apply { load() }
        controls = VirtualControls()
        hud = SizzleHudAndModals(sprites, bridge)

        syncBackCatchKey()
        Gdx.input.inputProcessor = SizzleInputAdapter()
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, false)
        viewport.camera.position.set(
            SizzleConstants.WORLD_WIDTH * 0.5f,
            SizzleConstants.WORLD_HEIGHT * 0.5f,
            0f,
        )
        viewport.camera.update()
    }

    override fun render() {
        val rawDt = Gdx.graphics.deltaTime.coerceIn(0f, SizzleConstants.MAX_DT)
        val systemReducedMotion = bridge.systemReducedMotionProvider()
        val effectiveReducedMotion = SizzleUiControls.resolveEffectiveReducedMotion(
            engine.settings.reducedMotion,
            systemReducedMotion,
        )

        if (!firstFrameNotified) {
            firstFrameNotified = true
            bridge.onFirstFrameRendered()
        }

        val worldW = viewport.worldWidth
        val worldH = viewport.worldHeight
        val leftX = viewport.camera.position.x - worldW * 0.5f
        val bottomY = viewport.camera.position.y - worldH * 0.5f
        val topY = bottomY + worldH

        val (topInsetPx, bottomInsetPx) = bridge.safeInsetsPxProvider()
        val pxToWorld = if (Gdx.graphics.height > 0) worldH / Gdx.graphics.height.toFloat() else 1f
        val topInset = (topInsetPx * pxToWorld).coerceIn(0f, 96f)
        val bottomInset = (bottomInsetPx * pxToWorld).coerceIn(0f, 96f)

        controls.updateLayout(engine.settings, bottomInset, leftX, bottomY, worldW)

        // Update keyboard input while actively playing without modals
        if (!splash.isActive && modalScreen == ModalScreen.NONE && engine.phase == GamePhase.PLAYING) {
            pollKeyboard()
        }

        // Step splash / simulation
        if (splash.isActive) {
            splash.step(rawDt, effectiveReducedMotion)
        } else if (modalScreen == ModalScreen.NONE) {
            engine.step(rawDt)
        }

        syncBackCatchKey()

        // Drain simulation events -> audio, popups, shake
        engine.drainEvents(eventBuffer)
        for (i in eventBuffer.indices) {
            val ev = eventBuffer[i]
            audio.handleEvent(ev)
            when (ev) {
                is SimEvent.Popup -> renderer.spawnPopup(ev.x, ev.y, ev.text, ev.highlight)
                is SimEvent.Shake -> renderer.triggerShake(ev.trauma, effectiveReducedMotion)
                else -> Unit
            }
        }
        eventBuffer.clear()

        if (engine.highScore != lastSavedHighScore) {
            saveState()
        }

        audio.syncBgm(!splash.isActive && modalScreen == ModalScreen.NONE && engine.phase == GamePhase.PLAYING)
        renderer.updateFx(rawDt, effectiveReducedMotion)

        // Clear frame
        Gdx.gl.glClearColor(SizzleTheme.BG_CANVAS.r, SizzleTheme.BG_CANVAS.g, SizzleTheme.BG_CANVAS.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        viewport.apply()
        batch.projectionMatrix = viewport.camera.combined
        shapes.projectionMatrix = viewport.camera.combined

        if (splash.isActive) {
            hud.renderSplash(shapes, batch, font, layout, splash, leftX, bottomY, worldW, worldH)
            return
        }

        renderer.renderWorld(batch, shapes, font, layout, engine, leftX, bottomY, worldW, worldH, effectiveReducedMotion)
        controls.render(shapes, batch, font, layout, sprites, engine.settings, engine.spicePuffs, leftX, bottomY, worldW)
        hud.renderHud(shapes, batch, font, layout, engine, leftX, topY, worldW, topInset)

        if (modalScreen != ModalScreen.NONE || engine.phase != GamePhase.PLAYING) {
            hud.renderOverlay(shapes, batch, font, layout, engine, modalScreen, leftX, bottomY, worldW, worldH, systemReducedMotion)
        }
    }

    private fun syncBackCatchKey() {
        val shouldCatch = SizzleUiControls.shouldInterceptBack(splash.isActive, modalScreen, engine.phase)
        if (catchingBackKey != shouldCatch) {
            catchingBackKey = shouldCatch
            Gdx.input.setCatchKey(Input.Keys.BACK, shouldCatch)
        }
    }

    private fun pollKeyboard() {
        val touchDir = controls.getDirection()
        if (touchDir != MoveDir.NONE) {
            engine.setHeldDirection(touchDir)
            return
        }
        val keyDir = when {
            Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W) -> MoveDir.UP
            Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S) -> MoveDir.DOWN
            Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A) -> MoveDir.LEFT
            Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D) -> MoveDir.RIGHT
            else -> MoveDir.NONE
        }
        engine.setHeldDirection(keyDir)
    }

    private fun saveState() {
        lastSavedHighScore = engine.highScore
        prefs.putString(PREFS_KEY_DATA, SizzleSaveCodec.encode(SizzleSaveData(engine.highScore, engine.settings)))
        prefs.flush()
    }

    override fun pause() {
        if (engine.phase == GamePhase.PLAYING) {
            engine.pause()
        }
        controls.resetPointers()
        audio.pauseAll()
        saveState()
    }

    override fun dispose() {
        saveState()
        audio.dispose()
        sprites.dispose()
        font.dispose()
        shapes.dispose()
        batch.dispose()
    }

    private inner class SizzleInputAdapter : InputAdapter() {
        override fun keyDown(keycode: Int): Boolean {
            if (splash.isActive) {
                if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) {
                    splash.skip()
                    return true
                }
                return false
            }
            if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
                val handled = handleBack()
                syncBackCatchKey()
                return handled
            }
            if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) {
                if (modalScreen == ModalScreen.NONE && engine.phase == GamePhase.PLAYING) {
                    engine.requestSpicePuff()
                    return true
                }
                if (modalScreen == ModalScreen.NONE && (engine.phase == GamePhase.READY || engine.phase == GamePhase.GAME_OVER)) {
                    audio.playUiTap()
                    engine.startNewRun()
                    return true
                }
            }
            return false
        }

        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            touchVec.set(screenX.toFloat(), screenY.toFloat())
            viewport.unproject(touchVec)
            val wx = touchVec.x
            val wy = touchVec.y

            if (splash.isActive) {
                splash.skip()
                return true
            }

            // Modals consume ALL pointer input (zero passthrough).
            if (modalScreen != ModalScreen.NONE) {
                handleModalTap(wx, wy)
                return true
            }

            if (engine.phase != GamePhase.PLAYING) {
                handleOverlayTap(wx, wy)
                return true
            }

            // Top HUD icon buttons
            if (hud.hudMuteBtn.contains(wx, wy)) {
                engine.settings.soundEnabled = !engine.settings.soundEnabled
                saveState()
                audio.playUiTap()
                return true
            }
            if (hud.hudPauseBtn.contains(wx, wy)) {
                audio.playUiTap()
                controls.resetPointers()
                engine.pause()
                return true
            }

            return controls.onTouchDown(pointer, wx, wy) { engine.requestSpicePuff() }
        }

        override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
            if (splash.isActive || modalScreen != ModalScreen.NONE || engine.phase != GamePhase.PLAYING) {
                return false
            }
            touchVec.set(screenX.toFloat(), screenY.toFloat())
            viewport.unproject(touchVec)
            return controls.onTouchDragged(pointer, touchVec.x, touchVec.y)
        }

        override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            return controls.onTouchUp(pointer)
        }
    }

    private fun handleBack(): Boolean {
        val transitioned = when {
            modalScreen == ModalScreen.RESET_CONFIRM -> { modalScreen = ModalScreen.SETTINGS; true }
            modalScreen == ModalScreen.ABOUT -> { modalScreen = ModalScreen.SETTINGS; true }
            modalScreen == ModalScreen.SETTINGS -> { modalScreen = ModalScreen.NONE; true }
            engine.phase == GamePhase.PLAYING -> {
                controls.resetPointers()
                engine.pause()
                true
            }
            engine.phase == GamePhase.PAUSED -> { engine.resume(); true }
            engine.phase == GamePhase.GAME_OVER -> { engine.returnToMenu(); true }
            else -> false
        }
        if (transitioned) {
            audio.playUiTap()
            return true
        }
        return engine.phase == GamePhase.STAGE_CLEAR
    }

    private fun handleOverlayTap(wx: Float, wy: Float) {
        when (engine.phase) {
            GamePhase.READY -> {
                when {
                    hud.primaryBtn.contains(wx, wy) -> {
                        audio.playUiTap()
                        controls.resetPointers()
                        engine.startNewRun()
                    }
                    hud.secondaryBtn.contains(wx, wy) -> {
                        engine.settings.mode = if (engine.settings.mode == GameMode.DELUXE) GameMode.CLASSIC else GameMode.DELUXE
                        saveState()
                        audio.playUiTap()
                    }
                    hud.settingsGearBtn.contains(wx, wy) -> {
                        audio.playUiTap()
                        modalScreen = ModalScreen.SETTINGS
                    }
                }
            }
            GamePhase.PAUSED -> {
                when {
                    hud.primaryBtn.contains(wx, wy) -> {
                        audio.playUiTap()
                        engine.resume()
                    }
                    hud.secondaryBtn.contains(wx, wy) -> {
                        audio.playUiTap()
                        controls.resetPointers()
                        engine.startNewRun()
                    }
                    hud.settingsGearBtn.contains(wx, wy) -> {
                        audio.playUiTap()
                        modalScreen = ModalScreen.SETTINGS
                    }
                    hud.tertiaryBtn.contains(wx, wy) -> {
                        audio.playUiTap()
                        controls.resetPointers()
                        engine.returnToMenu()
                    }
                }
            }
            GamePhase.GAME_OVER -> {
                when {
                    hud.primaryBtn.contains(wx, wy) -> {
                        audio.playUiTap()
                        controls.resetPointers()
                        engine.startNewRun()
                    }
                    hud.secondaryBtn.contains(wx, wy) -> {
                        audio.playUiTap()
                        controls.resetPointers()
                        engine.returnToMenu()
                    }
                }
            }
            else -> Unit
        }
    }

    private fun handleModalTap(wx: Float, wy: Float) {
        when (modalScreen) {
            ModalScreen.SETTINGS -> {
                val s = engine.settings
                when {
                    hud.sfxToggleBtn.contains(wx, wy) -> { s.soundEnabled = !s.soundEnabled; saveState(); audio.playUiTap() }
                    hud.bgmToggleBtn.contains(wx, wy) -> { s.musicEnabled = !s.musicEnabled; saveState(); audio.playUiTap() }
                    hud.hapToggleBtn.contains(wx, wy) -> { s.hapticsEnabled = !s.hapticsEnabled; saveState(); audio.playUiTap() }
                    hud.rmToggleBtn.contains(wx, wy) -> {
                        if (!bridge.systemReducedMotionProvider()) {
                            s.reducedMotion = !s.reducedMotion
                            saveState()
                            audio.playUiTap()
                        }
                    }
                    hud.modeBtn.contains(wx, wy) -> {
                        s.mode = if (s.mode == GameMode.DELUXE) GameMode.CLASSIC else GameMode.DELUXE
                        saveState(); audio.playUiTap()
                    }
                    hud.ctrlBtn.contains(wx, wy) -> {
                        s.controlLayout = if (s.controlLayout == ControlLayout.DPAD) ControlLayout.THUMBSTICK else ControlLayout.DPAD
                        saveState(); audio.playUiTap()
                    }
                    hud.handBtn.contains(wx, wy) -> {
                        s.handedness = if (s.handedness == Handedness.LEFT_DPAD) Handedness.RIGHT_DPAD else Handedness.LEFT_DPAD
                        saveState(); audio.playUiTap()
                    }
                    hud.apronBtn.contains(wx, wy) -> {
                        val vals = ApronTheme.entries
                        s.apronTheme = vals[(s.apronTheme.ordinal + 1) % vals.size]
                        saveState(); audio.playUiTap()
                    }
                    hud.aboutBtn.contains(wx, wy) -> { audio.playUiTap(); modalScreen = ModalScreen.ABOUT }
                    hud.resetScoreBtn.contains(wx, wy) -> { audio.playUiTap(); modalScreen = ModalScreen.RESET_CONFIRM }
                    hud.closeModalBtn.contains(wx, wy) -> { audio.playUiTap(); modalScreen = ModalScreen.NONE }
                }
            }
            ModalScreen.ABOUT -> {
                when {
                    hud.privacyBtn.contains(wx, wy) -> { audio.playUiTap(); bridge.onOpenPrivacyPolicy() }
                    hud.rateBtn.contains(wx, wy) -> { audio.playUiTap(); bridge.onRateApp() }
                    hud.closeModalBtn.contains(wx, wy) || hud.aboutTopCloseBtn.contains(wx, wy) -> { audio.playUiTap(); modalScreen = ModalScreen.SETTINGS }
                }
            }
            ModalScreen.RESET_CONFIRM -> {
                when {
                    hud.primaryBtn.contains(wx, wy) -> { audio.playUiTap(); modalScreen = ModalScreen.SETTINGS }
                    hud.secondaryBtn.contains(wx, wy) -> {
                        engine.resetHighScore()
                        saveState()
                        audio.playUiTap()
                        modalScreen = ModalScreen.SETTINGS
                    }
                }
            }
            ModalScreen.NONE -> Unit
        }
    }

    companion object {
        private const val PREFS_NAME = "sizzle_stack_prefs"
        private const val PREFS_KEY_DATA = "save_v1"
    }
}
