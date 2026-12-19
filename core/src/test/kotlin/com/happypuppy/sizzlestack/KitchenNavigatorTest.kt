package com.happypuppy.sizzlestack

import com.happypuppy.sizzlestack.sim.ChefEntity
import com.happypuppy.sizzlestack.sim.GameMode
import com.happypuppy.sizzlestack.sim.KitchenNavigator
import com.happypuppy.sizzlestack.sim.MoveDir
import com.happypuppy.sizzlestack.sim.StageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenNavigatorTest {

    @Test
    fun ladderSnapIsGenerousInDeluxeAndTightInClassic() {
        val stage = StageCatalog.stageByNumber(1)
        val ladderX = 270f

        // 12 u off ladder center: Deluxe (16 u) snaps, Classic (8 u) does not.
        val deluxeChef = ChefEntity(x = ladderX + 12f, y = stage.floorY(0), floorIndex = 0)
        KitchenNavigator.updateChefMovement(deluxeChef, stage, MoveDir.UP, GameMode.DELUXE, 1f / 60f)
        assertNotNull("Deluxe should snap within 16 u", deluxeChef.onLadder)
        assertEquals(ladderX, deluxeChef.x, 0.01f)

        val classicChef = ChefEntity(x = ladderX + 12f, y = stage.floorY(0), floorIndex = 0)
        KitchenNavigator.updateChefMovement(classicChef, stage, MoveDir.UP, GameMode.CLASSIC, 1f / 60f)
        assertNull("Classic should not snap at 12 u (> 8 u)", classicChef.onLadder)
    }

    @Test
    fun cornerTurnExitAssistSnapsOffLadderOntoIntersectingFloor() {
        val stage = StageCatalog.stageByNumber(1)
        val ladder = stage.ladders.first { it.x == 270f && it.bottomFloor == 0 }
        val floor1Y = stage.floorY(1)

        // Chef is 10 u below floor 1 while climbing; pressing RIGHT should snap cleanly onto floor 1.
        val chef = ChefEntity(x = ladder.x, y = floor1Y - 10f, floorIndex = 1, onLadder = ladder)
        KitchenNavigator.updateChefMovement(chef, stage, MoveDir.RIGHT, GameMode.DELUXE, 1f / 60f)

        assertNull("Chef should exit ladder onto floor 1", chef.onLadder)
        assertEquals(1, chef.floorIndex)
        assertEquals(floor1Y, chef.y, 0.01f)
        assertTrue(chef.x > ladder.x)
    }

    @Test
    fun inputBufferRemembersRecentDirectionFor110Ms() {
        val stage = StageCatalog.stageByNumber(1)
        val chef = ChefEntity(x = 250f, y = stage.floorY(0), floorIndex = 0)
        KitchenNavigator.updateChefMovement(chef, stage, MoveDir.RIGHT, GameMode.DELUXE, 1f / 60f)
        val xAfterPress = chef.x
        // Release immediately; buffered direction should still move Benny briefly.
        KitchenNavigator.updateChefMovement(chef, stage, MoveDir.NONE, GameMode.DELUXE, 1f / 60f)
        assertTrue(chef.x > xAfterPress)
    }
}
