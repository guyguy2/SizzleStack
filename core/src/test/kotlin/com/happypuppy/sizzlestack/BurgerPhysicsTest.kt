package com.happypuppy.sizzlestack

import com.happypuppy.sizzlestack.sim.BurgerPhysics
import com.happypuppy.sizzlestack.sim.ChefEntity
import com.happypuppy.sizzlestack.sim.EnemyEntity
import com.happypuppy.sizzlestack.sim.EnemyKind
import com.happypuppy.sizzlestack.sim.EnemyState
import com.happypuppy.sizzlestack.sim.GameMode
import com.happypuppy.sizzlestack.sim.IngredientState
import com.happypuppy.sizzlestack.sim.SimEvent
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.StageCatalog
import com.happypuppy.sizzlestack.sim.IngredientEntity
import com.happypuppy.sizzlestack.sim.IngredientKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BurgerPhysicsTest {

    @Test
    fun steppingAllFourSegmentsDetachesIngredient() {
        val stage = StageCatalog.stageByNumber(1)
        val ing = IngredientEntity(
            id = 1,
            column = 0,
            kind = IngredientKind.BUN_TOP,
            width = SizzleConstants.DEFAULT_INGREDIENT_WIDTH,
            x = stage.columnXs[0],
            y = stage.floorY(3),
            floorIndex = 3,
        )
        val events = mutableListOf<SimEvent>()
        val chef = ChefEntity(floorIndex = 3, y = stage.floorY(3))

        for (seg in 0 until 4) {
            chef.x = ing.segmentCenterX(seg)
            BurgerPhysics.checkChefStepping(chef, listOf(ing), emptyList(), events)
        }
        assertEquals(IngredientState.FALLING, ing.state)
        assertTrue(events.any { it is SimEvent.IngredientDropped })
    }

    @Test
    fun rideDownTiersAndScoresMatchSpecification() {
        assertEquals(500, BurgerPhysics.rideDownPoints(1))
        assertEquals(1_000, BurgerPhysics.rideDownPoints(2))
        assertEquals(2_000, BurgerPhysics.rideDownPoints(3))
        assertEquals(4_000, BurgerPhysics.rideDownPoints(4))

        assertEquals(300, BurgerPhysics.directCrushPoints(1))
        assertEquals(600, BurgerPhysics.directCrushPoints(2))
        assertEquals(1_200, BurgerPhysics.directCrushPoints(3))
    }

    @Test
    fun cascadeDislodgesLowerIngredientAndRideDownAwardsBonus() {
        val stage = StageCatalog.stageByNumber(1)
        val colX = stage.columnXs[0]
        val top = IngredientEntity(
            id = 1, column = 0, kind = IngredientKind.BUN_TOP,
            width = 88f, x = colX, y = stage.floorY(2), floorIndex = 2,
        )
        val lower = IngredientEntity(
            id = 2, column = 0, kind = IngredientKind.LETTUCE,
            width = 88f, x = colX, y = stage.floorY(1), floorIndex = 1,
        )
        val rider = EnemyEntity(
            id = 10, kind = EnemyKind.PRETZEL, x = colX, y = stage.floorY(2),
            floorIndex = 2, state = EnemyState.ACTIVE,
        )
        val events = mutableListOf<SimEvent>()
        var score = 0
        val eliminated = mutableListOf<Int>()

        BurgerPhysics.detachIngredient(top, listOf(rider), cascadeTriggered = false, events = events)
        assertEquals(1, top.ridersCount)
        assertEquals(EnemyState.RIDING, rider.state)

        repeat(120) {
            BurgerPhysics.updateFallingIngredients(
                stage = stage,
                ingredients = listOf(top, lower),
                enemies = listOf(rider),
                mode = GameMode.DELUXE,
                dt = 1f / 60f,
                events = events,
                onScore = { score += it },
                onEnemyEliminated = { eliminated.add(it.id) },
            )
        }

        assertTrue("Lower ingredient should have been cascaded", events.any { it is SimEvent.CascadeChain })
        assertTrue("Ride-down bonus should have fired", events.any { it is SimEvent.RideDownBonus })
        assertTrue("Rider should have been eliminated", 10 in eliminated)
        assertTrue("Score should include ride-down + drops", score >= 500)
    }

    @Test
    fun columnCompletionAndPlateStackingWork() {
        val stage = StageCatalog.stageByNumber(1)
        val colX = stage.columnXs[0]
        val bot = IngredientEntity(
            id = 1, column = 0, kind = IngredientKind.BUN_BOTTOM,
            width = 88f, x = colX, y = stage.floorY(0), floorIndex = 0,
        )
        val events = mutableListOf<SimEvent>()
        var score = 0
        BurgerPhysics.detachIngredient(bot, emptyList(), cascadeTriggered = false, events = events)

        repeat(60) {
            BurgerPhysics.updateFallingIngredients(
                stage, listOf(bot), emptyList(), GameMode.DELUXE, 1f / 60f, events,
                onScore = { score += it }, onEnemyEliminated = {},
            )
        }

        assertEquals(IngredientState.PLATED, bot.state)
        assertEquals(SizzleConstants.PLATE_FLOOR_Y, bot.y, 0.01f)
        assertTrue(BurgerPhysics.isColumnComplete(stage, listOf(bot), 0))
        assertTrue(score >= SizzleConstants.SCORE_BURGER_COMPLETE)
    }
}
