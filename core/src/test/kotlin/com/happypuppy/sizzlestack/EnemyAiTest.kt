package com.happypuppy.sizzlestack

import com.happypuppy.sizzlestack.sim.ChefEntity
import com.happypuppy.sizzlestack.sim.EnemyAi
import com.happypuppy.sizzlestack.sim.EnemyEntity
import com.happypuppy.sizzlestack.sim.EnemyKind
import com.happypuppy.sizzlestack.sim.EnemyState
import com.happypuppy.sizzlestack.sim.IngredientEntity
import com.happypuppy.sizzlestack.sim.IngredientKind
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.StageCatalog
import kotlin.math.hypot
import org.junit.Assert.assertEquals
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
}
