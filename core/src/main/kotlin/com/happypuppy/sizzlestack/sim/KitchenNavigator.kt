package com.happypuppy.sizzlestack.sim

import kotlin.math.abs

/**
 * Pure-Kotlin catwalk & ladder navigation helpers.
 * Handles 4-way movement, generous ladder snap (30 u Deluxe / 16 u Classic),
 * corner-turn floor exit assist (28 u Deluxe / 16 u Classic), and 110 ms input buffering.
 */
object KitchenNavigator {

    fun floorSegmentAt(stage: StageDef, floorIndex: Int, x: Float, margin: Float = 2f): FloorSegment? {
        var closest: FloorSegment? = null
        var closestDist = Float.MAX_VALUE
        for (i in stage.floors.indices) {
            val seg = stage.floors[i]
            if (seg.floorIndex != floorIndex) continue
            if (x >= seg.xStart && x <= seg.xEnd) {
                return seg
            }
            if (x >= seg.xStart - margin && x <= seg.xEnd + margin) {
                val dist = if (x < seg.xStart) seg.xStart - x else x - seg.xEnd
                if (dist < closestDist) {
                    closestDist = dist
                    closest = seg
                }
            }
        }
        return closest
    }

    fun floorBoundsFor(stage: StageDef, floorIndex: Int, x: Float): Pair<Float, Float> {
        val seg = floorSegmentAt(stage, floorIndex, x, margin = 8f)
            ?: return SizzleConstants.PLAYFIELD_LEFT + 12f to SizzleConstants.PLAYFIELD_RIGHT - 12f
        return seg.xStart + 6f to seg.xEnd - 6f
    }

    private fun sharesFloorSegment(
        stage: StageDef,
        floorIndex: Int,
        x1: Float,
        x2: Float,
        margin: Float = 10f,
    ): Boolean {
        val seg1 = floorSegmentAt(stage, floorIndex, x1, margin) ?: return false
        val seg2 = floorSegmentAt(stage, floorIndex, x2, margin) ?: return false
        return seg1 == seg2
    }

    fun findLadderForClimb(
        stage: StageDef,
        x: Float,
        floorIndex: Int,
        dir: MoveDir,
        snapTolerance: Float,
    ): LadderSpan? {
        if (dir != MoveDir.UP && dir != MoveDir.DOWN) return null
        var best: LadderSpan? = null
        var bestDist = snapTolerance + 0.001f
        for (i in stage.ladders.indices) {
            val ladder = stage.ladders[i]
            val canClimb = if (dir == MoveDir.UP) {
                floorIndex >= ladder.bottomFloor && floorIndex < ladder.topFloor
            } else {
                floorIndex > ladder.bottomFloor && floorIndex <= ladder.topFloor
            }
            if (!canClimb) continue
            // Verify the ladder lies on the same connected floor segment as the chef
            if (!sharesFloorSegment(stage, floorIndex, x, ladder.x, margin = 10f)) continue
            val dist = abs(x - ladder.x)
            if (dist < bestDist) {
                bestDist = dist
                best = ladder
            }
        }
        return best
    }

    fun nearestFloorIndexForExit(
        stage: StageDef,
        x: Float,
        y: Float,
        exitDir: MoveDir,
        tolerance: Float = SizzleConstants.CORNER_EXIT_ASSIST,
    ): Int? {
        if (exitDir != MoveDir.LEFT && exitDir != MoveDir.RIGHT) return null
        var bestFloor: Int? = null
        var bestDist = tolerance + 0.001f
        for (i in stage.floors.indices) {
            val seg = stage.floors[i]
            val distY = abs(y - seg.y)
            if (distY > bestDist) continue
            if (seg != floorSegmentAt(stage, seg.floorIndex, x, margin = 6f)) continue
            val canWalkDir = if (exitDir == MoveDir.LEFT) {
                x >= seg.xStart && x <= seg.xEnd + 6f && x > seg.xStart + 4f
            } else {
                x >= seg.xStart - 6f && x <= seg.xEnd && x < seg.xEnd - 4f
            }
            if (canWalkDir) {
                bestDist = distY
                bestFloor = seg.floorIndex
            }
        }
        return bestFloor
    }

    fun updateChefMovement(
        chef: ChefEntity,
        stage: StageDef,
        heldDir: MoveDir,
        mode: GameMode,
        dt: Float,
    ) {
        if (chef.spinOutTimer > 0f) {
            chef.moving = false
            return
        }

        // Update input buffer so turning slightly early into a ladder or floor feels crisp.
        if (heldDir != MoveDir.NONE) {
            chef.bufferedDir = heldDir
            chef.bufferedDirTimer = SizzleConstants.INPUT_BUFFER_SECONDS
        } else if (chef.bufferedDirTimer > 0f) {
            chef.bufferedDirTimer = (chef.bufferedDirTimer - dt).coerceAtLeast(0f)
            if (chef.bufferedDirTimer == 0f) {
                chef.bufferedDir = MoveDir.NONE
            }
        }

        val activeDir = if (heldDir != MoveDir.NONE) heldDir else chef.bufferedDir
        val ladderSnap = if (mode == GameMode.DELUXE) {
            SizzleConstants.LADDER_SNAP_DELUXE
        } else {
            SizzleConstants.LADDER_SNAP_CLASSIC
        }
        val cornerAssist = if (mode == GameMode.DELUXE) {
            SizzleConstants.CORNER_EXIT_ASSIST
        } else {
            SizzleConstants.CORNER_EXIT_ASSIST_CLASSIC
        }

        val activeLadder = chef.onLadder
        if (activeLadder != null) {
            // Currently climbing a ladder: check for horizontal corner-turn exit.
            if (activeDir == MoveDir.LEFT || activeDir == MoveDir.RIGHT) {
                val exitFloor = nearestFloorIndexForExit(
                    stage = stage,
                    x = chef.x,
                    y = chef.y,
                    exitDir = activeDir,
                    tolerance = cornerAssist,
                )
                if (exitFloor != null) {
                    chef.onLadder = null
                    chef.floorIndex = exitFloor
                    chef.y = stage.floorY(exitFloor)
                    chef.facingRight = activeDir == MoveDir.RIGHT
                    val sign = if (activeDir == MoveDir.RIGHT) 1f else -1f
                    val (minX, maxX) = floorBoundsFor(stage, exitFloor, chef.x)
                    chef.x = (chef.x + sign * SizzleConstants.CHEF_SPEED_WALK * dt).coerceIn(minX, maxX)
                    chef.moving = true
                    chef.walkAnimTime += dt
                    return
                }
            }

            if (activeDir == MoveDir.UP || activeDir == MoveDir.DOWN) {
                chef.x = activeLadder.x
                val sign = if (activeDir == MoveDir.UP) 1f else -1f
                val nextY = chef.y + sign * SizzleConstants.CHEF_SPEED_CLIMB * dt
                chef.moving = true
                chef.walkAnimTime += dt
                if (nextY >= activeLadder.topY) {
                    chef.y = activeLadder.topY
                    chef.floorIndex = activeLadder.topFloor
                    chef.onLadder = null
                } else if (nextY <= activeLadder.bottomY) {
                    chef.y = activeLadder.bottomY
                    chef.floorIndex = activeLadder.bottomFloor
                    chef.onLadder = null
                } else {
                    chef.y = nextY
                    // Track nearest floor index for accurate checks
                    chef.floorIndex = closestFloorIndex(stage, chef.y)
                }
            } else {
                chef.moving = false
            }
            return
        }

        // Currently on a catwalk floor.
        if (activeDir == MoveDir.UP || activeDir == MoveDir.DOWN) {
            val ladder = findLadderForClimb(stage, chef.x, chef.floorIndex, activeDir, ladderSnap)
            if (ladder != null) {
                chef.onLadder = ladder
                chef.x = ladder.x
                val sign = if (activeDir == MoveDir.UP) 1f else -1f
                val nextY = (chef.y + sign * SizzleConstants.CHEF_SPEED_CLIMB * dt)
                    .coerceIn(ladder.bottomY, ladder.topY)
                chef.y = nextY
                chef.moving = true
                chef.walkAnimTime += dt
                if (nextY >= ladder.topY) {
                    chef.floorIndex = ladder.topFloor
                    chef.onLadder = null
                } else if (nextY <= ladder.bottomY) {
                    chef.floorIndex = ladder.bottomFloor
                    chef.onLadder = null
                }
                return
            }
        }

        // Horizontal movement along the current catwalk floor segment.
        val horizDir = when (heldDir) {
            MoveDir.LEFT, MoveDir.RIGHT -> heldDir
            else -> if (activeDir == MoveDir.LEFT || activeDir == MoveDir.RIGHT) activeDir else MoveDir.NONE
        }
        if (horizDir != MoveDir.NONE) {
            val (minX, maxX) = floorBoundsFor(stage, chef.floorIndex, chef.x)
            val sign = if (horizDir == MoveDir.RIGHT) 1f else -1f
            chef.facingRight = horizDir == MoveDir.RIGHT
            val nextX = (chef.x + sign * SizzleConstants.CHEF_SPEED_WALK * dt).coerceIn(minX, maxX)
            chef.moving = abs(nextX - chef.x) > 0.01f
            chef.x = nextX
            chef.y = stage.floorY(chef.floorIndex)
            if (chef.moving) chef.walkAnimTime += dt
        } else {
            chef.moving = false
        }
    }

    fun closestFloorIndex(stage: StageDef, y: Float): Int {
        var bestIdx = 0
        var bestDist = Float.MAX_VALUE
        for (i in stage.floorYs.indices) {
            val d = abs(y - stage.floorYs[i])
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return bestIdx
    }
}
