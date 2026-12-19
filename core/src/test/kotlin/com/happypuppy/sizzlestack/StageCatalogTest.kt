package com.happypuppy.sizzlestack

import com.happypuppy.sizzlestack.sim.KitchenNavigator
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.StageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageCatalogTest {

    @Test
    fun allEightStagesHaveUniqueNamesAndValidGeometry() {
        val stages = StageCatalog.allStages()
        assertEquals(8, stages.size)
        val names = stages.map { it.name }.toSet()
        assertEquals(8, names.size)

        for (stage in stages) {
            // Zero orphaned ladders: both ends must touch a valid floor segment.
            for (ladder in stage.ladders) {
                assertTrue("Stage ${stage.number} ladder must go up", ladder.topFloor > ladder.bottomFloor)
                assertNotNull(
                    "Stage ${stage.number} ladder bottom at x=${ladder.x} f=${ladder.bottomFloor} orphaned",
                    KitchenNavigator.floorSegmentAt(stage, ladder.bottomFloor, ladder.x, margin = 12f),
                )
                assertNotNull(
                    "Stage ${stage.number} ladder top at x=${ladder.x} f=${ladder.topFloor} orphaned",
                    KitchenNavigator.floorSegmentAt(stage, ladder.topFloor, ladder.x, margin = 12f),
                )
            }

            // Every burger ingredient must rest on a floor segment and align with a column.
            for (ing in stage.ingredients) {
                val colX = stage.columnXs[ing.column]
                assertNotNull(
                    "Stage ${stage.number} ingredient col=${ing.column} f=${ing.floorIndex} missing floor",
                    KitchenNavigator.floorSegmentAt(stage, ing.floorIndex, colX, margin = 6f),
                )
                assertTrue(
                    "Stage ${stage.number} floorY within playfield",
                    stage.floorY(ing.floorIndex) in SizzleConstants.PLAYFIELD_BOTTOM..SizzleConstants.PLAYFIELD_TOP,
                )
            }

            // Every spawn door must sit on a valid floor segment.
            for (door in stage.spawnDoors) {
                assertNotNull(
                    "Stage ${stage.number} spawn door missing floor",
                    KitchenNavigator.floorSegmentAt(stage, door.floorIndex, door.x, margin = 12f),
                )
            }

            // Every floor level must be reachable via BFS from chef spawn floor.
            val visited = mutableSetOf(stage.chefSpawnFloor)
            val queue = ArrayDeque<Int>()
            queue.add(stage.chefSpawnFloor)
            while (queue.isNotEmpty()) {
                val f = queue.removeFirst()
                for (l in stage.ladders) {
                    if (f in l.bottomFloor..l.topFloor) {
                        for (nf in l.bottomFloor..l.topFloor) {
                            if (nf != f && nf !in visited &&
                                KitchenNavigator.floorSegmentAt(stage, nf, l.x, margin = 12f) != null
                            ) {
                                visited.add(nf)
                                queue.add(nf)
                            }
                        }
                    }
                }
            }
            for (f in stage.floorYs.indices) {
                assertTrue("Stage ${stage.number} floor $f unreachable from chef spawn", f in visited)
            }
        }
    }

    @Test
    fun stage6HasFiveMiniBurgersAndStage4IntroducesMustard() {
        val s6 = StageCatalog.stageByNumber(6)
        assertEquals(5, s6.burgerCount)
        assertEquals(SizzleConstants.MINI_INGREDIENT_WIDTH, s6.ingredientWidth, 0.01f)

        val s4 = StageCatalog.stageByNumber(4)
        assertTrue(s4.enemyRoster.any { it.name == "MUSTARD" })
    }
}
