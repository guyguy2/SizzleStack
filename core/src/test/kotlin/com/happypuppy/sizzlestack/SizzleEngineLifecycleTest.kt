package com.happypuppy.sizzlestack

import com.happypuppy.sizzlestack.sim.ApronTheme
import com.happypuppy.sizzlestack.sim.BurgerPhysics
import com.happypuppy.sizzlestack.sim.ControlLayout
import com.happypuppy.sizzlestack.sim.EnemyState
import com.happypuppy.sizzlestack.sim.GameMode
import com.happypuppy.sizzlestack.sim.GamePhase
import com.happypuppy.sizzlestack.sim.Handedness
import com.happypuppy.sizzlestack.sim.IngredientState
import com.happypuppy.sizzlestack.sim.SimEvent
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.SizzleEngine
import com.happypuppy.sizzlestack.sim.SizzleSaveCodec
import com.happypuppy.sizzlestack.sim.SizzleSaveData
import com.happypuppy.sizzlestack.sim.SizzleSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SizzleEngineLifecycleTest {

    @Test
    fun dtIsClampedAndExtraLivesFireAt20kAnd70k() {
        val engine = SizzleEngine()
        engine.startNewRun()
        assertEquals(SizzleConstants.START_LIVES, engine.lives)

        // Large dt spike must not crash or teleport excessively
        engine.step(5.0f)
        assertEquals(GamePhase.PLAYING, engine.phase)

        engine.addScore(20_000)
        assertEquals(4, engine.lives)
        engine.addScore(50_000)
        assertEquals(5, engine.lives)
        // Capped at MAX_LIVES
        engine.addScore(50_000)
        assertEquals(SizzleConstants.MAX_LIVES, engine.lives)
    }

    @Test
    fun autoPauseStopsSimulationAndResumeRestoresIt() {
        val engine = SizzleEngine()
        engine.startNewRun()
        val t0 = engine.stageTime
        engine.pause()
        assertEquals(GamePhase.PAUSED, engine.phase)
        engine.step(0.5f)
        assertEquals(t0, engine.stageTime, 0.0001f)
        engine.resume()
        assertEquals(GamePhase.PLAYING, engine.phase)
        engine.step(0.05f)
        assertTrue(engine.stageTime > t0)
    }

    @Test
    fun lifeLossPreservesPlatedBurgerProgress() {
        val engine = SizzleEngine()
        engine.startNewRun()
        // Mark first ingredient as plated
        val first = engine.ingredients.first()
        first.state = IngredientState.PLATED
        first.y = SizzleConstants.PLATE_FLOOR_Y

        // Trigger collision with an active enemy
        engine.chef.invulnTimer = 0f
        val enemy = engine.enemies.first()
        enemy.state = EnemyState.ACTIVE
        enemy.floorIndex = engine.chef.floorIndex
        enemy.x = engine.chef.x
        enemy.y = engine.chef.y

        // Advance through spin-out
        repeat(100) {
            engine.stepFixed(SizzleConstants.FIXED_STEP)
        }
        assertEquals(SizzleConstants.START_LIVES - 1, engine.lives)
        assertEquals("Plated progress must be preserved on life loss", IngredientState.PLATED, first.state)
    }

    @Test
    fun spicePuffStunsNearbyEnemyAndConsumesAmmo() {
        val engine = SizzleEngine()
        engine.startNewRun()
        val puffs0 = engine.spicePuffs
        val enemy = engine.enemies.first()
        enemy.state = EnemyState.ACTIVE
        enemy.x = engine.chef.x + 28f
        enemy.y = engine.chef.y
        engine.chef.facingRight = true

        engine.requestSpicePuff()
        engine.stepFixed(SizzleConstants.FIXED_STEP)

        assertEquals(puffs0 - 1, engine.spicePuffs)
        assertEquals(EnemyState.STUNNED, enemy.state)
    }

    @Test
    fun saveCodecRoundTripsAndFallsBackSafelyOnCorruption() {
        val original = SizzleSaveData(
            highScore = 12345,
            settings = SizzleSettings(
                soundEnabled = false,
                musicEnabled = true,
                hapticsEnabled = false,
                reducedMotion = true,
                mode = GameMode.CLASSIC,
                controlLayout = ControlLayout.THUMBSTICK,
                handedness = Handedness.RIGHT_DPAD,
                apronTheme = ApronTheme.ROSIE,
            ),
        )
        val encoded = SizzleSaveCodec.encode(original)
        val decoded = SizzleSaveCodec.decode(encoded)
        assertEquals(original, decoded)

        val fallback = SizzleSaveCodec.decode("corrupt|||garbage==??")
        assertEquals(0, fallback.highScore)
        assertEquals(GameMode.DELUXE, fallback.settings.mode)
        assertTrue(fallback.settings.soundEnabled)
        assertFalse(fallback.settings.reducedMotion)
    }

    @Test
    fun lifeLossDuringMidAirRideDownDoesNotEliminateResetEnemyOrAwardPhantomBonus() {
        val engine = SizzleEngine()
        engine.startNewRun()
        engine.chef.invulnTimer = 0f

        val topIng = engine.ingredients.first { it.column == 0 && it.floorIndex == 3 }
        val rider = engine.enemies[0]
        assertEquals(1, rider.id)
        rider.state = EnemyState.ACTIVE
        rider.onLadder = null
        rider.x = topIng.x
        rider.y = topIng.y
        rider.floorIndex = topIng.floorIndex

        BurgerPhysics.detachIngredient(topIng, engine.enemies, cascadeTriggered = false, events = engine.pendingEvents)
        assertEquals(IngredientState.FALLING, topIng.state)
        assertTrue("Enemy 1 should be riding the falling ingredient", topIng.riderIds.contains(1))

        val killer = engine.enemies[1]
        assertEquals(2, killer.id)
        killer.state = EnemyState.ACTIVE
        killer.onLadder = null
        killer.x = engine.chef.x
        killer.y = engine.chef.y
        killer.floorIndex = engine.chef.floorIndex

        engine.drainEvents(mutableListOf())

        val events = mutableListOf<SimEvent>()
        repeat(180) {
            engine.stepFixed(SizzleConstants.FIXED_STEP)
            engine.drainEvents(events)
        }

        assertTrue(
            "Life loss during mid-air ride-down must not award phantom RideDownBonus",
            events.none { it is SimEvent.RideDownBonus },
        )
        assertNotEquals(
            "Reset enemy 1 must not be eliminated into RESPAWNING by stale riderId",
            EnemyState.RESPAWNING,
            engine.enemies.first { it.id == 1 }.state,
        )
    }
}
