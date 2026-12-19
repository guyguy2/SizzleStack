package com.happypuppy.sizzlestack.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.happypuppy.sizzlestack.HapticDriver
import com.happypuppy.sizzlestack.sim.SimEvent
import com.happypuppy.sizzlestack.sim.SizzleSettings

/**
 * Cooldown-throttled SFX, looping swing-chiptune BGM, and haptics controller.
 * Disposes every GPU/audio handle cleanly in dispose().
 */
class SizzleAudioController(
    private val haptics: HapticDriver,
    private val settings: SizzleSettings,
) {
    private var stepSfx: Sound? = null
    private var dropSfx: Sound? = null
    private var landSfx: Sound? = null
    private var cascadeSfx: Sound? = null
    private var plateSfx: Sound? = null
    private var burgerCompleteSfx: Sound? = null
    private var squashSfx: Sound? = null
    private var rideDownSfx: Sound? = null
    private var spicePuffSfx: Sound? = null
    private var sneezeSfx: Sound? = null
    private var bonusSfx: Sound? = null
    private var extraLifeSfx: Sound? = null
    private var stageClearSfx: Sound? = null
    private var lifeLostSfx: Sound? = null
    private var gameOverSfx: Sound? = null
    private var uiTapSfx: Sound? = null
    private var bgm: Music? = null

    private var lastStepMs: Long = 0L
    private var lastLandMs: Long = 0L

    fun load() {
        stepSfx = loadSound("sfx/step_segment.wav")
        dropSfx = loadSound("sfx/ingredient_drop.wav")
        landSfx = loadSound("sfx/ingredient_land.wav")
        cascadeSfx = loadSound("sfx/cascade_chain.wav")
        plateSfx = loadSound("sfx/plate_stack.wav")
        burgerCompleteSfx = loadSound("sfx/burger_complete.wav")
        squashSfx = loadSound("sfx/enemy_squash.wav")
        rideDownSfx = loadSound("sfx/ridedown_bonus.wav")
        spicePuffSfx = loadSound("sfx/spice_puff.wav")
        sneezeSfx = loadSound("sfx/enemy_sneeze.wav")
        bonusSfx = loadSound("sfx/bonus_pickup.wav")
        extraLifeSfx = loadSound("sfx/extra_life.wav")
        stageClearSfx = loadSound("sfx/stage_clear.wav")
        lifeLostSfx = loadSound("sfx/life_lost.wav")
        gameOverSfx = loadSound("sfx/game_over.wav")
        uiTapSfx = loadSound("sfx/ui_tap.wav")

        bgm = try {
            Gdx.audio.newMusic(Gdx.files.internal("music/bgm_diner_main.wav")).apply {
                isLooping = true
                volume = 0.48f
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun loadSound(path: String): Sound? = try {
        Gdx.audio.newSound(Gdx.files.internal(path))
    } catch (_: Exception) {
        null
    }

    fun syncBgm(playing: Boolean) {
        val m = bgm ?: return
        if (playing && settings.musicEnabled) {
            if (!m.isPlaying) m.play()
        } else {
            if (m.isPlaying) m.pause()
        }
    }

    fun pauseAll() {
        bgm?.let { if (it.isPlaying) it.pause() }
    }

    fun playUiTap() {
        if (settings.soundEnabled) uiTapSfx?.play(0.7f)
        if (settings.hapticsEnabled) haptics.tick()
    }

    fun handleEvent(event: SimEvent) {
        val now = System.currentTimeMillis()
        when (event) {
            SimEvent.SegmentStepped -> {
                if (now - lastStepMs >= 55L) {
                    lastStepMs = now
                    if (settings.soundEnabled) stepSfx?.play(0.75f)
                    if (settings.hapticsEnabled) haptics.tick()
                }
            }
            SimEvent.IngredientDropped -> {
                if (settings.soundEnabled) dropSfx?.play(0.85f)
            }
            SimEvent.IngredientLanded -> {
                if (now - lastLandMs >= 50L) {
                    lastLandMs = now
                    if (settings.soundEnabled) landSfx?.play(0.9f)
                    if (settings.hapticsEnabled) haptics.thump()
                }
            }
            SimEvent.CascadeChain -> {
                if (settings.soundEnabled) cascadeSfx?.play(0.9f)
            }
            SimEvent.PlateStacked -> {
                if (settings.soundEnabled) plateSfx?.play(0.9f)
                if (settings.hapticsEnabled) haptics.thump()
            }
            is SimEvent.BurgerCompleted -> {
                if (settings.soundEnabled) burgerCompleteSfx?.play(0.95f)
                if (settings.hapticsEnabled) haptics.thump()
            }
            is SimEvent.EnemySquashed -> {
                if (settings.soundEnabled) squashSfx?.play(0.95f)
                if (settings.hapticsEnabled) haptics.heavy()
            }
            is SimEvent.RideDownBonus -> {
                if (settings.soundEnabled) rideDownSfx?.play(1.0f)
                if (settings.hapticsEnabled) haptics.heavy()
            }
            SimEvent.SpicePuffed -> {
                if (settings.soundEnabled) spicePuffSfx?.play(0.9f)
                if (settings.hapticsEnabled) haptics.tick()
            }
            SimEvent.EnemySneezed -> {
                if (settings.soundEnabled) sneezeSfx?.play(0.85f)
            }
            is SimEvent.BonusCollected -> {
                if (settings.soundEnabled) bonusSfx?.play(0.95f)
                if (settings.hapticsEnabled) haptics.thump()
            }
            SimEvent.ExtraLife -> {
                if (settings.soundEnabled) extraLifeSfx?.play(0.95f)
                if (settings.hapticsEnabled) haptics.heavy()
            }
            is SimEvent.StageCleared -> {
                pauseAll()
                if (settings.soundEnabled) stageClearSfx?.play(0.95f)
                if (settings.hapticsEnabled) haptics.heavy()
            }
            SimEvent.LifeLost -> {
                pauseAll()
                if (settings.soundEnabled) lifeLostSfx?.play(0.95f)
                if (settings.hapticsEnabled) haptics.heavy()
            }
            SimEvent.GameOver -> {
                pauseAll()
                if (settings.soundEnabled) gameOverSfx?.play(0.95f)
                if (settings.hapticsEnabled) haptics.heavy()
            }
            is SimEvent.Popup, is SimEvent.Shake -> Unit
        }
    }

    fun dispose() {
        stepSfx?.dispose()
        dropSfx?.dispose()
        landSfx?.dispose()
        cascadeSfx?.dispose()
        plateSfx?.dispose()
        burgerCompleteSfx?.dispose()
        squashSfx?.dispose()
        rideDownSfx?.dispose()
        spicePuffSfx?.dispose()
        sneezeSfx?.dispose()
        bonusSfx?.dispose()
        extraLifeSfx?.dispose()
        stageClearSfx?.dispose()
        lifeLostSfx?.dispose()
        gameOverSfx?.dispose()
        uiTapSfx?.dispose()
        bgm?.dispose()
    }
}
