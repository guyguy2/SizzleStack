package com.happypuppy.sizzlestack.sim

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Deterministic arcade enemy AI for all 4 original Sizzle Stack archetypes:
 *  - PRETZEL (CHASER): Manhattan shortest path to Chef Benny.
 *  - CHILI (AMBUSHER): Prioritizes vertical ladder intercepts near Benny's floor/column.
 *  - ONION (FLANKER): Targets 96 u ahead of Benny's facing direction (pincer).
 *  - MUSTARD (PATROL): Moves 12% faster horizontally across active burger columns; climbs every 2nd junction.
 */
object EnemyAi {

    fun shiftSpeedMultiplier(shift: Int): Float =
        (1f + (shift - 1).coerceAtLeast(0) * SizzleConstants.ENEMY_SPEED_SHIFT_STEP)
            .coerceAtMost(SizzleConstants.ENEMY_SPEED_SHIFT_CAP)

    fun stunDurationForShift(shift: Int): Float =
        (SizzleConstants.SPICE_STUN_BASE_SECONDS - (shift - 1).coerceAtLeast(0) * 0.25f)
            .coerceAtLeast(SizzleConstants.SPICE_STUN_MIN_SECONDS)

    fun chooseSafeSpawnDoorIndex(
        stage: StageDef,
        chef: ChefEntity,
        preferredIndex: Int,
    ): Int {
        if (stage.spawnDoors.isEmpty()) return 0
        var bestIdx = preferredIndex % stage.spawnDoors.size
        var bestDist = -1f
        for (i in stage.spawnDoors.indices) {
            val idx = (preferredIndex + i) % stage.spawnDoors.size
            val door = stage.spawnDoors[idx]
            val dist = hypot(door.x - chef.x, door.y - chef.y)
            if (dist >= SizzleConstants.ENEMY_MIN_RESPAWN_DIST) {
                return idx
            }
            if (dist > bestDist) {
                bestDist = dist
                bestIdx = idx
            }
        }
        return bestIdx
    }

    fun baseSpeedFor(kind: EnemyKind, shift: Int, stageNumber: Int): Float {
        val stageRamp = 0.72f + ((stageNumber - 1).coerceAtMost(7) * 0.022f)
        val archMult = if (kind == EnemyKind.MUSTARD) SizzleConstants.MUSTARD_SPEED_MULT else 1f
        return SizzleConstants.CHEF_SPEED_WALK * stageRamp * archMult * shiftSpeedMultiplier(shift)
    }

    fun computeTarget(
        enemy: EnemyEntity,
        chef: ChefEntity,
        ingredients: List<IngredientEntity>,
        stage: StageDef,
    ): Pair<Float, Float> = when (enemy.kind) {
        EnemyKind.PRETZEL -> chef.x to chef.y
        EnemyKind.CHILI -> {
            // Ambush: aim at nearest ladder X to Chef Benny on Benny's floor or upper floor.
            val targetX = nearestLadderX(stage, chef.x, chef.floorIndex) ?: chef.x
            targetX to chef.y
        }
        EnemyKind.ONION -> {
            // Flanker: lead 96 u ahead of Benny's facing vector (clamped into playfield).
            val offset = if (chef.facingRight) 96f else -96f
            val tx = (chef.x + offset).coerceIn(SizzleConstants.PLAYFIELD_LEFT + 20f, SizzleConstants.PLAYFIELD_RIGHT - 20f)
            tx to chef.y
        }
        EnemyKind.MUSTARD -> {
            // Patrol: seek a partially stepped ingredient if one exists, otherwise flank Benny.
            var bestIng: IngredientEntity? = null
            var bestDist = Float.MAX_VALUE
            for (i in ingredients.indices) {
                val ing = ingredients[i]
                if (ing.state == IngredientState.RESTING && ing.steppedCount() in 1..3) {
                    val d = abs(ing.x - enemy.x) + abs(ing.y - enemy.y)
                    if (d < bestDist) {
                        bestDist = d
                        bestIng = ing
                    }
                }
            }
            if (bestIng != null) bestIng.x to bestIng.y else chef.x to chef.y
        }
    }

    fun updateEnemy(
        enemy: EnemyEntity,
        stage: StageDef,
        chef: ChefEntity,
        ingredients: List<IngredientEntity>,
        shift: Int,
        dt: Float,
    ) {
        when (enemy.state) {
            EnemyState.WAITING_SPAWN, EnemyState.RESPAWNING -> {
                enemy.stateTimer -= dt
                if (enemy.stateTimer <= 0f) {
                    val safeIdx = chooseSafeSpawnDoorIndex(stage, chef, enemy.spawnDoorIndex)
                    enemy.spawnDoorIndex = safeIdx
                    val door = stage.spawnDoors[safeIdx]
                    enemy.x = door.x
                    enemy.y = door.y
                    enemy.floorIndex = door.floorIndex
                    enemy.facingRight = door.facesRight
                    enemy.dir = if (door.facesRight) MoveDir.RIGHT else MoveDir.LEFT
                    enemy.onLadder = null
                    enemy.state = EnemyState.TELEGRAPHING
                    enemy.stateTimer = SizzleConstants.ENEMY_DOOR_TELEGRAPH
                }
                return
            }
            EnemyState.TELEGRAPHING -> {
                enemy.stateTimer -= dt
                if (enemy.stateTimer <= 0f) {
                    enemy.state = EnemyState.ACTIVE
                    enemy.lastDecisionKey = -1
                }
                return
            }
            EnemyState.STUNNED -> {
                enemy.stateTimer -= dt
                if (enemy.stateTimer <= 0f) {
                    enemy.state = EnemyState.ACTIVE
                }
                return
            }
            EnemyState.SQUASHED -> {
                enemy.stateTimer -= dt
                if (enemy.stateTimer <= 0f) {
                    enemy.state = EnemyState.RESPAWNING
                    enemy.stateTimer = SizzleConstants.ENEMY_RESPAWN_COOLDOWN
                    enemy.spawnDoorIndex = (enemy.spawnDoorIndex + 1) % stage.spawnDoors.size
                }
                return
            }
            EnemyState.RIDING -> return // Moved by BurgerPhysics while riding.
            EnemyState.ACTIVE -> Unit
        }

        val speed = baseSpeedFor(enemy.kind, shift, stage.number)
        val climbSpeed = speed * 0.82f
        val (tx, ty) = computeTarget(enemy, chef, ingredients, stage)

        val ladder = enemy.onLadder
        if (ladder != null) {
            enemy.x = ladder.x
            val movingUp = enemy.dir == MoveDir.UP
            val prevY = enemy.y
            val nextY = enemy.y + (if (movingUp) 1f else -1f) * climbSpeed * dt
            enemy.walkAnimTime += dt

            enemy.y = nextY.coerceIn(ladder.bottomY, ladder.topY)

            val reachedTop = enemy.y >= ladder.topY - 1f
            val reachedBottom = enemy.y <= ladder.bottomY + 1f
            if (reachedTop || reachedBottom) {
                enemy.y = if (reachedTop) ladder.topY else ladder.bottomY
                enemy.floorIndex = if (reachedTop) ladder.topFloor else ladder.bottomFloor
                enemy.onLadder = null
                enemy.dir = if (tx >= enemy.x) MoveDir.RIGHT else MoveDir.LEFT
                enemy.facingRight = enemy.dir == MoveDir.RIGHT
                enemy.lastDecisionKey = -1
            } else {
                // Check if crossing any intermediate floor junction along this ladder.
                for (f in (ladder.bottomFloor + 1) until ladder.topFloor) {
                    val fy = stage.floorY(f)
                    val crossed = (movingUp && prevY < fy && enemy.y >= fy) ||
                        (!movingUp && prevY > fy && enemy.y <= fy)
                    if (!crossed) continue
                    KitchenNavigator.floorSegmentAt(stage, f, enemy.x, margin = 8f) ?: continue
                    val shouldExit = when (enemy.kind) {
                        EnemyKind.CHILI -> abs(fy - ty) < 20f
                        else -> abs(fy - ty) < 16f && abs(tx - enemy.x) > 12f
                    }
                    if (shouldExit) {
                        enemy.y = fy
                        enemy.floorIndex = f
                        enemy.onLadder = null
                        enemy.dir = if (tx >= enemy.x) MoveDir.RIGHT else MoveDir.LEFT
                        enemy.facingRight = enemy.dir == MoveDir.RIGHT
                        enemy.lastDecisionKey = -1
                        break
                    }
                }
            }
            return
        }

        // On a catwalk floor: check ladder decision when crossing a ladder X.
        val seg = KitchenNavigator.floorSegmentAt(stage, enemy.floorIndex, enemy.x, margin = 8f)
        val (minX, maxX) = KitchenNavigator.floorBoundsFor(stage, enemy.floorIndex, enemy.x)
        val wantUp = ty > enemy.y + 24f
        val wantDown = ty < enemy.y - 24f
        val targetAcrossGap = seg != null && (tx < seg.xStart || tx > seg.xEnd)

        if (wantUp || wantDown) {
            val climbDir = if (wantUp) MoveDir.UP else MoveDir.DOWN
            val nearLadder = KitchenNavigator.findLadderForClimb(
                stage = stage,
                x = enemy.x,
                floorIndex = enemy.floorIndex,
                dir = climbDir,
                snapTolerance = 8f,
            )
            if (nearLadder != null) {
                val key = (nearLadder.x.toInt() shl 4) xor enemy.floorIndex
                if (key != enemy.lastDecisionKey) {
                    enemy.lastDecisionKey = key
                    enemy.junctionCount++
                    val shouldClimb = when (enemy.kind) {
                        EnemyKind.MUSTARD -> enemy.junctionCount % 2 == 0
                        EnemyKind.CHILI -> true
                        else -> true
                    }
                    if (shouldClimb) {
                        enemy.onLadder = nearLadder
                        enemy.x = nearLadder.x
                        enemy.dir = climbDir
                        return
                    }
                }
            }
        } else if (targetAcrossGap) {
            val upLadder = KitchenNavigator.findLadderForClimb(
                stage = stage,
                x = enemy.x,
                floorIndex = enemy.floorIndex,
                dir = MoveDir.UP,
                snapTolerance = 8f,
            )
            val downLadder = KitchenNavigator.findLadderForClimb(
                stage = stage,
                x = enemy.x,
                floorIndex = enemy.floorIndex,
                dir = MoveDir.DOWN,
                snapTolerance = 8f,
            )
            val chosenLadder: LadderSpan?
            val chosenDir: MoveDir
            if (upLadder != null && downLadder != null) {
                val upConnects = KitchenNavigator.floorSegmentAt(stage, enemy.floorIndex + 1, upLadder.x, margin = 8f)
                    ?.let { tx >= it.xStart && tx <= it.xEnd } == true
                val downConnects = KitchenNavigator.floorSegmentAt(stage, enemy.floorIndex - 1, downLadder.x, margin = 8f)
                    ?.let { tx >= it.xStart && tx <= it.xEnd } == true
                if (!upConnects && downConnects) {
                    chosenLadder = downLadder
                    chosenDir = MoveDir.DOWN
                } else {
                    chosenLadder = upLadder
                    chosenDir = MoveDir.UP
                }
            } else if (upLadder != null) {
                chosenLadder = upLadder
                chosenDir = MoveDir.UP
            } else if (downLadder != null) {
                chosenLadder = downLadder
                chosenDir = MoveDir.DOWN
            } else {
                chosenLadder = null
                chosenDir = MoveDir.NONE
            }
            if (chosenLadder != null) {
                enemy.lastDecisionKey = (chosenLadder.x.toInt() shl 4) xor enemy.floorIndex
                enemy.onLadder = chosenLadder
                enemy.x = chosenLadder.x
                enemy.dir = chosenDir
                return
            }
        }

        // Choose horizontal steering target: steer to a reachable ladder when changing floors or crossing gaps.
        val steerX = when {
            wantUp || wantDown -> {
                val climbDir = if (wantUp) MoveDir.UP else MoveDir.DOWN
                nearestReachableLadderX(stage, enemy.floorIndex, seg, enemy.x, climbDir, enemy.lastDecisionKey)
                    ?: (if (targetAcrossGap) nearestAnyLadderX(stage, enemy.floorIndex, seg, enemy.x, enemy.lastDecisionKey) else null)
                    ?: tx
            }
            targetAcrossGap -> nearestAnyLadderX(stage, enemy.floorIndex, seg, enemy.x, enemy.lastDecisionKey) ?: tx
            else -> tx
        }
        val steerTol = if (steerX != tx) 2f else 8f
        if (abs(steerX - enemy.x) > steerTol) {
            enemy.dir = if (steerX > enemy.x) MoveDir.RIGHT else MoveDir.LEFT
        }
        val sign = if (enemy.dir == MoveDir.RIGHT) 1f else -1f
        val nextX = enemy.x + sign * speed * dt
        if (nextX <= minX) {
            enemy.x = minX
            enemy.dir = MoveDir.RIGHT
            enemy.lastDecisionKey = -1
        } else if (nextX >= maxX) {
            enemy.x = maxX
            enemy.dir = MoveDir.LEFT
            enemy.lastDecisionKey = -1
        } else {
            enemy.x = nextX
        }
        enemy.facingRight = enemy.dir == MoveDir.RIGHT
        enemy.y = stage.floorY(enemy.floorIndex)
        enemy.walkAnimTime += dt
    }

    private fun nearestReachableLadderX(
        stage: StageDef,
        floorIndex: Int,
        seg: FloorSegment?,
        x: Float,
        dir: MoveDir,
        skipDecisionKey: Int,
    ): Float? {
        if (dir != MoveDir.UP && dir != MoveDir.DOWN) return null
        var bestX: Float? = null
        var bestDist = Float.MAX_VALUE
        var fallbackX: Float? = null
        var fallbackDist = Float.MAX_VALUE
        for (i in stage.ladders.indices) {
            val l = stage.ladders[i]
            val canClimb = if (dir == MoveDir.UP) {
                floorIndex >= l.bottomFloor && floorIndex < l.topFloor
            } else {
                floorIndex > l.bottomFloor && floorIndex <= l.topFloor
            }
            if (!canClimb) continue
            if (seg != null && (l.x < seg.xStart || l.x > seg.xEnd)) continue
            val d = abs(l.x - x)
            val key = (l.x.toInt() shl 4) xor floorIndex
            if (key == skipDecisionKey) {
                if (d < fallbackDist) {
                    fallbackDist = d
                    fallbackX = l.x
                }
            } else if (d < bestDist) {
                bestDist = d
                bestX = l.x
            }
        }
        return bestX ?: fallbackX
    }

    private fun nearestAnyLadderX(
        stage: StageDef,
        floorIndex: Int,
        seg: FloorSegment?,
        x: Float,
        skipDecisionKey: Int,
    ): Float? {
        var bestX: Float? = null
        var bestDist = Float.MAX_VALUE
        var fallbackX: Float? = null
        var fallbackDist = Float.MAX_VALUE
        for (i in stage.ladders.indices) {
            val l = stage.ladders[i]
            val canClimb = (floorIndex >= l.bottomFloor && floorIndex < l.topFloor) ||
                (floorIndex > l.bottomFloor && floorIndex <= l.topFloor)
            if (!canClimb) continue
            if (seg != null && (l.x < seg.xStart || l.x > seg.xEnd)) continue
            val d = abs(l.x - x)
            val key = (l.x.toInt() shl 4) xor floorIndex
            if (key == skipDecisionKey) {
                if (d < fallbackDist) {
                    fallbackDist = d
                    fallbackX = l.x
                }
            } else if (d < bestDist) {
                bestDist = d
                bestX = l.x
            }
        }
        return bestX ?: fallbackX
    }

    private fun nearestLadderX(stage: StageDef, x: Float, floorIndex: Int): Float? {
        var bestX: Float? = null
        var bestDist = Float.MAX_VALUE
        for (i in stage.ladders.indices) {
            val l = stage.ladders[i]
            if (floorIndex in l.bottomFloor..l.topFloor) {
                val d = abs(l.x - x)
                if (d < bestDist) {
                    bestDist = d
                    bestX = l.x
                }
            }
        }
        return bestX
    }
}
