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

        // 24 u off ladder center: Deluxe (30 u) snaps, Classic (16 u) does not.
        val deluxeChef = ChefEntity(x = ladderX + 24f, y = stage.floorY(0), floorIndex = 0)
        KitchenNavigator.updateChefMovement(deluxeChef, stage, MoveDir.UP, GameMode.DELUXE, 1f / 60f)
        assertNotNull("Deluxe should snap within 30 u", deluxeChef.onLadder)
        assertEquals(ladderX, deluxeChef.x, 0.01f)

        val classicSnapChef = ChefEntity(x = ladderX + 12f, y = stage.floorY(0), floorIndex = 0)
        KitchenNavigator.updateChefMovement(classicSnapChef, stage, MoveDir.UP, GameMode.CLASSIC, 1f / 60f)
        assertNotNull("Classic should now snap within 16 u", classicSnapChef.onLadder)
        assertEquals(ladderX, classicSnapChef.x, 0.01f)

        val classicChef = ChefEntity(x = ladderX + 24f, y = stage.floorY(0), floorIndex = 0)
        KitchenNavigator.updateChefMovement(classicChef, stage, MoveDir.UP, GameMode.CLASSIC, 1f / 60f)
        assertNull("Classic should not snap at 24 u (> 16 u)", classicChef.onLadder)
    }

    @Test
    fun ladderSnapWorksWhenPressingDownAndNeverCrossesFloorGaps() {
        val stage1 = StageCatalog.stageByNumber(1)
        val ladderX = 270f

        // Approaching from floor 1 and pressing DOWN at 28 u offset snaps cleanly in Deluxe.
        val chefDown = ChefEntity(x = ladderX - 28f, y = stage1.floorY(1), floorIndex = 1)
        KitchenNavigator.updateChefMovement(chefDown, stage1, MoveDir.DOWN, GameMode.DELUXE, 1f / 60f)
        assertNotNull("Deluxe should snap going DOWN within 30 u", chefDown.onLadder)
        assertEquals(ladderX, chefDown.x, 0.01f)
        assertTrue(chefDown.y < stage1.floorY(1))

        // On Stage 4 floor 4 (gap between x=260 and x=280), chef near right edge of left segment
        // must not snap across the chasm to a ladder on the right segment.
        val stage2 = StageCatalog.stageByNumber(2)
        val gapChef = ChefEntity(x = 258f, y = stage2.floorY(1), floorIndex = 1)
        // Only the left-segment ladder (248) is valid; right-segment ladder (292) is unreachable.
        val chosen = KitchenNavigator.findLadderForClimb(stage2, gapChef.x, 1, MoveDir.UP, snapTolerance = 45f)
        assertNotNull(chosen)
        assertEquals(248f, chosen!!.x, 0.01f)

        // Farther across a gap: if no ladder exists on the chef's own segment within tolerance, return null.
        val isolated = KitchenNavigator.findLadderForClimb(
            stage = stage2,
            x = 264f,
            floorIndex = 1,
            dir = MoveDir.UP,
            snapTolerance = 40f,
        )
        // 264 is within margin=10 of left segment (20..260), so left ladder 248 is valid.
        assertEquals(248f, isolated?.x ?: -1f, 0.01f)
    }

    @Test
    fun ladderSnapRejectsLadderAcrossFloorGapWhenOwnSegmentHasNone() {
        val base = StageCatalog.stageByNumber(5)
        // Keep only the right-side ladder (292) on floor 2 (gap 260..280) so the left segment has no ladder.
        val modified = base.copy(ladders = base.ladders.filterNot { it.x == 248f })

        // Chef near right edge of left segment (x=254) must NOT snap across the chasm to 292 (38 u away, even with 50 u tolerance).
        assertNull(
            "Chef must not snap across a floor gap to a ladder on a different segment",
            KitchenNavigator.findLadderForClimb(modified, 254f, 2, MoveDir.UP, snapTolerance = 50f),
        )
        // Chef on the right segment (x=286) reaches 292 normally.
        assertEquals(292f, KitchenNavigator.findLadderForClimb(modified, 286f, 2, MoveDir.UP, snapTolerance = 50f)?.x ?: -1f, 0.01f)
    }

    @Test
    fun cornerTurnExitAssistSnapsOffLadderOntoIntersectingFloor() {
        val stage = StageCatalog.stageByNumber(1)
        val ladder = stage.ladders.first { it.x == 270f && it.bottomFloor == 0 }
        val floor1Y = stage.floorY(1)

        // Chef is 24 u below floor 1 while climbing; pressing RIGHT should snap cleanly onto floor 1 in Deluxe.
        val deluxeChef = ChefEntity(x = ladder.x, y = floor1Y - 24f, floorIndex = 1, onLadder = ladder)
        KitchenNavigator.updateChefMovement(deluxeChef, stage, MoveDir.RIGHT, GameMode.DELUXE, 1f / 60f)

        assertNull("Deluxe chef should exit ladder onto floor 1 within 28 u", deluxeChef.onLadder)
        assertEquals(1, deluxeChef.floorIndex)
        assertEquals(floor1Y, deluxeChef.y, 0.01f)
        assertTrue(deluxeChef.x > ladder.x)

        // Classic mode exits within 16 u (e.g. 14 u) going LEFT, but not at 24 u.
        val classicOk = ChefEntity(x = ladder.x, y = floor1Y + 14f, floorIndex = 1, onLadder = ladder)
        KitchenNavigator.updateChefMovement(classicOk, stage, MoveDir.LEFT, GameMode.CLASSIC, 1f / 60f)
        assertNull("Classic chef should exit ladder onto floor 1 within 16 u", classicOk.onLadder)
        assertEquals(floor1Y, classicOk.y, 0.01f)
        assertTrue(classicOk.x < ladder.x)

        val classicFar = ChefEntity(x = ladder.x, y = floor1Y - 24f, floorIndex = 1, onLadder = ladder)
        KitchenNavigator.updateChefMovement(classicFar, stage, MoveDir.RIGHT, GameMode.CLASSIC, 1f / 60f)
        assertNotNull("Classic chef should not exit at 24 u (> 16 u)", classicFar.onLadder)
    }

    @Test
    fun cornerTurnExitAssistSnapsCleanlyOnTightSixFloorStages() {
        val stage = StageCatalog.stageByNumber(7) // 6 floors, 88 u apart
        val ladder = stage.ladders.first { it.x == 270f }
        val floor2Y = stage.floorY(2)
        val chef = ChefEntity(x = ladder.x, y = floor2Y - 26f, floorIndex = 2, onLadder = ladder)

        KitchenNavigator.updateChefMovement(chef, stage, MoveDir.LEFT, GameMode.DELUXE, 1f / 60f)
        assertNull(chef.onLadder)
        assertEquals(2, chef.floorIndex)
        assertEquals(floor2Y, chef.y, 0.01f)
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

    @Test
    fun stage4Floor2LadderExitsLandOnOuterBalconiesNotCenterSegment() {
        val stage = StageCatalog.stageByNumber(4)
        val leftLadder = stage.ladders.first { it.x == 146f }
        val leftChef = ChefEntity(
            x = leftLadder.x,
            y = stage.floorY(2),
            floorIndex = 2,
            onLadder = leftLadder,
        )
        KitchenNavigator.updateChefMovement(leftChef, stage, MoveDir.LEFT, GameMode.DELUXE, 1f / 60f)
        assertNull("Chef should exit left ladder onto floor 2 outer balcony", leftChef.onLadder)
        assertEquals(2, leftChef.floorIndex)
        assertTrue(
            "Chef x=${leftChef.x} should move onto left outer balcony (< 146f), not teleport to center",
            leftChef.x < 146f,
        )

        val rightLadder = stage.ladders.first { it.x == 394f }
        val rightChef = ChefEntity(
            x = rightLadder.x,
            y = stage.floorY(2),
            floorIndex = 2,
            onLadder = rightLadder,
        )
        KitchenNavigator.updateChefMovement(rightChef, stage, MoveDir.RIGHT, GameMode.DELUXE, 1f / 60f)
        assertNull("Chef should exit right ladder onto floor 2 outer balcony", rightChef.onLadder)
        assertEquals(2, rightChef.floorIndex)
        assertTrue(
            "Chef x=${rightChef.x} should move onto right outer balcony (> 394f), not teleport to center",
            rightChef.x > 394f,
        )
    }
}
