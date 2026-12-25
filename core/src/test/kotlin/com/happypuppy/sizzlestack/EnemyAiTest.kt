package com.happypuppy.sizzlestack

import com.happypuppy.sizzlestack.sim.ChefEntity
import com.happypuppy.sizzlestack.sim.EnemyAi
import com.happypuppy.sizzlestack.sim.EnemyEntity
import com.happypuppy.sizzlestack.sim.EnemyKind
import com.happypuppy.sizzlestack.sim.EnemyState
import com.happypuppy.sizzlestack.sim.IngredientEntity
import com.happypuppy.sizzlestack.sim.IngredientKind
import com.happypuppy.sizzlestack.sim.MoveDir
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.StageCatalog
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnemyAiTest {

    @Test
    fun shiftScalingCapsSpeedAndTightensStun() {
        assertEquals(1.0f, EnemyAi.shiftSpeedMultiplier(1), 0.001f)
        assertEquals(1.08f, EnemyAi.shiftSpeedMultiplier(2), 0.001f)
        assertEquals(SizzleConstants.ENEMY_SPEED_SHIFT_CAP, EnemyAi.shiftSpeedMultiplier(20), 0.001f)

        assertEquals(3.8f, EnemyAi.stunDurationForShift(1), 0.001f)
        assertEquals(2.8f, EnemyAi.stunDurationForShift(20), 0.001f)
    }

    @Test
    fun safeRespawnDoorNeverSpawnsCloseToChef() {
        val stage = StageCatalog.stageByNumber(1)
        val chefNearLeftDoor = ChefEntity(x = stage.spawnDoors[0].x, y = stage.spawnDoors[0].y, floorIndex = 4)
        val chosenIdx = EnemyAi.chooseSafeSpawnDoorIndex(stage, chefNearLeftDoor, preferredIndex = 0)
        val chosen = stage.spawnDoors[chosenIdx]
        val dist = hypot(chosen.x - chefNearLeftDoor.x, chosen.y - chefNearLeftDoor.y)
        assertTrue("Respawn distance $dist must be >= 110 u", dist >= SizzleConstants.ENEMY_MIN_RESPAWN_DIST)
    }

    @Test
    fun archetypesComputeDistinctTargets() {
        val stage = StageCatalog.stageByNumber(4)
        val chef = ChefEntity(x = 200f, y = stage.floorY(2), floorIndex = 2, facingRight = true)
        val partialIng = IngredientEntity(
            id = 1, column = 3, kind = IngredientKind.PATY,
            width = 88f, x = stage.columnXs[3], y = stage.floorY(1), floorIndex = 1,
        )
        partialIng.segmentsStepped[0] = true

        val pretzel = EnemyEntity(1, EnemyKind.PRETZEL, 50f, stage.floorY(4), 4, state = EnemyState.ACTIVE)
        val onion = EnemyEntity(2, EnemyKind.ONION, 50f, stage.floorY(4), 4, state = EnemyState.ACTIVE)
        val mustard = EnemyEntity(3, EnemyKind.MUSTARD, 50f, stage.floorY(4), 4, state = EnemyState.ACTIVE)

        assertEquals(chef.x, EnemyAi.computeTarget(pretzel, chef, listOf(partialIng), stage).first, 0.01f)
        assertEquals(chef.x + 96f, EnemyAi.computeTarget(onion, chef, listOf(partialIng), stage).first, 0.01f)
        assertEquals(partialIng.x, EnemyAi.computeTarget(mustard, chef, listOf(partialIng), stage).first, 0.01f)
    }

    @Test
    fun mustardIsFasterThanPretzel() {
        assertTrue(
            EnemyAi.baseSpeedFor(EnemyKind.MUSTARD, 1, 4) > EnemyAi.baseSpeedFor(EnemyKind.PRETZEL, 1, 4)
        )
    }

    @Test
    fun enemyExitsMultiFloorLadderOntoIntermediateFloor() {
        val stage = StageCatalog.stageByNumber(1)
        val ladder = stage.ladders.first { it.x == 270f && it.bottomFloor == 0 && it.topFloor == 4 }
        val chef = ChefEntity(x = 84f, y = stage.floorY(2), floorIndex = 2)
        val enemy = EnemyEntity(
            id = 1,
            kind = EnemyKind.PRETZEL,
            x = ladder.x,
            y = stage.floorY(3),
            floorIndex = 3,
            onLadder = ladder,
            dir = MoveDir.DOWN,
            state = EnemyState.ACTIVE,
        )

        repeat(180) {
            if (enemy.onLadder == null) return@repeat
            EnemyAi.updateEnemy(enemy, stage, chef, emptyList(), shift = 1, dt = SizzleConstants.FIXED_STEP)
        }

        assertNull("Enemy should exit ladder onto intermediate floor 2", enemy.onLadder)
        assertEquals(2, enemy.floorIndex)
        assertTrue(
            "Enemy y=${enemy.y} should match floor 2 y=${stage.floorY(2)}",
            abs(enemy.y - stage.floorY(2)) < 1f,
        )
    }

    @Test
    fun enemySteersToReachableLadderInsteadOfOscillatingMidCatwalk() {
        val stage = StageCatalog.stageByNumber(1)
        val chef = ChefEntity(x = 84f, y = stage.floorY(0), floorIndex = 0)
        val enemy = EnemyEntity(
            id = 1,
            kind = EnemyKind.PRETZEL,
            x = 84f,
            y = stage.floorY(4),
            floorIndex = 4,
            state = EnemyState.ACTIVE,
        )

        repeat(120) {
            if (enemy.onLadder != null || enemy.floorIndex < 4) return@repeat
            EnemyAi.updateEnemy(enemy, stage, chef, emptyList(), shift = 1, dt = SizzleConstants.FIXED_STEP)
        }

        assertTrue(
            "Enemy should board a ladder instead of oscillating mid-catwalk (x=${enemy.x}, floor=${enemy.floorIndex}, ladder=${enemy.onLadder})",
            enemy.onLadder != null || enemy.floorIndex < 4,
        )
    }

    @Test
    fun enemyDoesNotPinAgainstSplitFloorGap() {
        val stage = StageCatalog.stageByNumber(2)
        val chef = ChefEntity(x = 400f, y = stage.floorY(1), floorIndex = 1)
        val enemy = EnemyEntity(
            id = 1,
            kind = EnemyKind.PRETZEL,
            x = 240f,
            y = stage.floorY(1),
            floorIndex = 1,
            state = EnemyState.ACTIVE,
        )

        repeat(180) {
            if (enemy.onLadder != null || enemy.floorIndex != 1 || enemy.x > 260f) return@repeat
            EnemyAi.updateEnemy(enemy, stage, chef, emptyList(), shift = 1, dt = SizzleConstants.FIXED_STEP)
        }

        assertTrue(
            "Enemy should climb a ladder or cross gap instead of pinning at maxX=254 (x=${enemy.x}, floor=${enemy.floorIndex}, ladder=${enemy.onLadder})",
            enemy.onLadder != null || enemy.floorIndex != 1 || enemy.x > 260f,
        )
    }
}
