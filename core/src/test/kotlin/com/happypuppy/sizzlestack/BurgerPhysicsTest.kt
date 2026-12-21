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

    @Test
    fun oneRiderDropsThreeFloorsAndTwoRidersDropFiveFloors() {
        val stage = StageCatalog.stageByNumber(1) // 5 floors: 0..4
        val colX = stage.columnXs[0]

        val topOne = IngredientEntity(
            id = 1, column = 0, kind = IngredientKind.BUN_TOP,
            width = 88f, x = colX, y = stage.floorY(4), floorIndex = 4,
        )
        val rider1 = EnemyEntity(
            id = 10, kind = EnemyKind.PRETZEL, x = colX, y = stage.floorY(4),
            floorIndex = 4, state = EnemyState.ACTIVE,
        )
        val events1 = mutableListOf<SimEvent>()
        BurgerPhysics.detachIngredient(topOne, listOf(rider1), cascadeTriggered = false, events = events1)
        assertEquals(2, topOne.extraDropFloors)

        repeat(180) {
            BurgerPhysics.updateFallingIngredients(
                stage, listOf(topOne), listOf(rider1), GameMode.DELUXE, 1f / 60f, events1,
                onScore = {}, onEnemyEliminated = {},
            )
        }
        assertEquals(IngredientState.RESTING, topOne.state)
        assertEquals(1, topOne.floorIndex) // 4 - 3 = 1

        val topTwo = IngredientEntity(
            id = 2, column = 1, kind = IngredientKind.BUN_TOP,
            width = 88f, x = stage.columnXs[1], y = stage.floorY(4), floorIndex = 4,
        )
        val r2a = EnemyEntity(
            id = 11, kind = EnemyKind.PRETZEL, x = stage.columnXs[1] - 10f, y = stage.floorY(4),
            floorIndex = 4, state = EnemyState.ACTIVE,
        )
        val r2b = EnemyEntity(
            id = 12, kind = EnemyKind.CHILI, x = stage.columnXs[1] + 10f, y = stage.floorY(4),
            floorIndex = 4, state = EnemyState.ACTIVE,
        )
        val events2 = mutableListOf<SimEvent>()
        BurgerPhysics.detachIngredient(topTwo, listOf(r2a, r2b), cascadeTriggered = false, events = events2)
        assertEquals(4, topTwo.extraDropFloors)

        repeat(240) {
            BurgerPhysics.updateFallingIngredients(
                stage, listOf(topTwo), listOf(r2a, r2b), GameMode.DELUXE, 1f / 60f, events2,
                onScore = {}, onEnemyEliminated = {},
            )
        }
        assertEquals(IngredientState.PLATED, topTwo.state) // 4 - 5 = plate
    }

    @Test
    fun plungingCascadePreservesPlateOrderEvenWhenListIsTopDown() {
        val stage = StageCatalog.stageByNumber(1)
        val colX = stage.columnXs[0]
        // Intentionally ordered top-to-bottom to verify list-order independence.
        val top = IngredientEntity(
            id = 4, column = 0, kind = IngredientKind.BUN_TOP,
            width = 88f, x = colX, y = stage.floorY(3), floorIndex = 3,
        )
        val lettuce = IngredientEntity(
            id = 3, column = 0, kind = IngredientKind.LETTUCE,
            width = 88f, x = colX, y = stage.floorY(2), floorIndex = 2,
        )
        val patty = IngredientEntity(
            id = 2, column = 0, kind = IngredientKind.PATY,
            width = 88f, x = colX, y = stage.floorY(1), floorIndex = 1,
        )
        val bottom = IngredientEntity(
            id = 1, column = 0, kind = IngredientKind.BUN_BOTTOM,
            width = 88f, x = colX, y = stage.floorY(0), floorIndex = 0,
        )
        val riders = listOf(
            EnemyEntity(id = 10, kind = EnemyKind.PRETZEL, x = colX - 16f, y = stage.floorY(3), floorIndex = 3, state = EnemyState.ACTIVE),
            EnemyEntity(id = 11, kind = EnemyKind.CHILI, x = colX, y = stage.floorY(3), floorIndex = 3, state = EnemyState.ACTIVE),
            EnemyEntity(id = 12, kind = EnemyKind.ONION, x = colX + 16f, y = stage.floorY(3), floorIndex = 3, state = EnemyState.ACTIVE),
        )
        val ingredients = listOf(top, lettuce, patty, bottom)
        val events = mutableListOf<SimEvent>()
        BurgerPhysics.detachIngredient(top, riders, cascadeTriggered = false, events = events)

        repeat(240) {
            BurgerPhysics.updateFallingIngredients(
                stage, ingredients, riders, GameMode.DELUXE, 1f / 60f, events,
                onScore = {}, onEnemyEliminated = {},
            )
        }

        assertEquals(IngredientState.PLATED, bottom.state)
        assertEquals(IngredientState.PLATED, patty.state)
        assertEquals(IngredientState.PLATED, lettuce.state)
        assertEquals(IngredientState.PLATED, top.state)
        assertEquals(0, bottom.plateSlot)
        assertEquals(1, patty.plateSlot)
        assertEquals(2, lettuce.plateSlot)
        assertEquals(3, top.plateSlot)
    }

    @Test
    fun plungingOneRiderCascadeKeepsLayerOrderMidBoard() {
        val stage = StageCatalog.stageByNumber(1)
        val colX = stage.columnXs[0]
        val top = IngredientEntity(
            id = 2, column = 0, kind = IngredientKind.BUN_TOP,
            width = 88f, x = colX, y = stage.floorY(4), floorIndex = 4,
        )
        val lettuce = IngredientEntity(
            id = 1, column = 0, kind = IngredientKind.LETTUCE,
            width = 88f, x = colX, y = stage.floorY(3), floorIndex = 3,
        )
        val rider = EnemyEntity(
            id = 10, kind = EnemyKind.PRETZEL, x = colX, y = stage.floorY(4),
            floorIndex = 4, state = EnemyState.ACTIVE,
        )
        val events = mutableListOf<SimEvent>()
        BurgerPhysics.detachIngredient(top, listOf(rider), cascadeTriggered = false, events = events)

        repeat(240) {
            BurgerPhysics.updateFallingIngredients(
                stage, listOf(top, lettuce), listOf(rider), GameMode.DELUXE, 1f / 60f, events,
                onScore = {}, onEnemyEliminated = {},
            )
        }

        assertEquals(IngredientState.RESTING, top.state)
        assertEquals(IngredientState.RESTING, lettuce.state)
        assertEquals(1, top.floorIndex) // 4 - 3 = 1
        assertEquals(0, lettuce.floorIndex) // pushed ahead: 3 - 3 = 0
        assertEquals(2, events.count { it is SimEvent.IngredientLanded })
    }
}
