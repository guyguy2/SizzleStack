package com.happypuppy.sizzlestack.sim

import kotlin.math.abs

/**
 * Pure-Kotlin burger stepping, cascade drops, enemy direct crush,
 * 1-4+ rider weight-drop bonus scoring, and serving plate completion.
 */
object BurgerPhysics {

    fun rideDownPoints(riders: Int): Int = when {
        riders <= 0 -> 0
        riders == 1 -> 500
        riders == 2 -> 1_000
        riders == 3 -> 2_000
        else -> 4_000
    }

    fun directCrushPoints(crushCount: Int): Int = when {
        crushCount <= 0 -> 0
        crushCount == 1 -> 300
        crushCount == 2 -> 600
        else -> 1_200
    }

    fun checkChefStepping(
        chef: ChefEntity,
        ingredients: List<IngredientEntity>,
        enemies: List<EnemyEntity>,
        events: MutableList<SimEvent>,
    ): Int {
        if (chef.onLadder != null || chef.spinOutTimer > 0f) return 0
        var dropsTriggered = 0

        for (i in ingredients.indices) {
            val ing = ingredients[i]
            if (ing.state != IngredientState.RESTING) continue
            if (ing.floorIndex != chef.floorIndex) continue
            if (abs(chef.x - ing.x) > ing.halfWidth + SizzleConstants.SEGMENT_STEP_TOLERANCE) continue

            for (seg in 0 until SizzleConstants.INGREDIENT_SEGMENTS) {
                if (ing.segmentsStepped[seg]) continue
                val cx = ing.segmentCenterX(seg)
                if (abs(chef.x - cx) <= SizzleConstants.SEGMENT_STEP_TOLERANCE) {
                    ing.segmentsStepped[seg] = true
                    events.add(SimEvent.SegmentStepped)
                }
            }

            if (ing.allSegmentsStepped) {
                detachIngredient(ing, enemies, cascadeTriggered = false, events = events)
                dropsTriggered++
            }
        }
        return dropsTriggered
    }

    fun detachIngredient(
        ing: IngredientEntity,
        enemies: List<EnemyEntity>,
        cascadeTriggered: Boolean,
        events: MutableList<SimEvent>,
    ) {
        if (ing.state != IngredientState.RESTING) return
        ing.state = IngredientState.FALLING
        ing.vy = -SizzleConstants.FALL_SPEED_START
        ing.isCascadeTriggered = cascadeTriggered
        ing.dropGraceTimer = if (cascadeTriggered) 0f else SizzleConstants.RIDER_GRACE_SECONDS
        ing.extraDropFloors = 0
        ing.ridersCount = 0
        ing.crushesCount = 0
        ing.riderIds.clear()

        attachRidersOnIngredient(ing, enemies)

        if (cascadeTriggered) {
            events.add(SimEvent.CascadeChain)
        } else {
            events.add(SimEvent.IngredientDropped)
        }
    }

    private fun attachRidersOnIngredient(ing: IngredientEntity, enemies: List<EnemyEntity>) {
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.state != EnemyState.ACTIVE && e.state != EnemyState.STUNNED) continue
            if (e.onLadder != null) continue
            if (e.floorIndex != ing.floorIndex && abs(e.y - ing.y) > 16f) continue
            if (abs(e.x - ing.x) <= ing.halfWidth + 8f) {
                e.state = EnemyState.RIDING
                e.ridingIngredientId = ing.id
                e.onLadder = null
                ing.riderIds.add(e.id)
                ing.ridersCount++
                ing.extraDropFloors += 2
            }
        }
    }

    fun updateFallingIngredients(
        stage: StageDef,
        ingredients: List<IngredientEntity>,
        enemies: List<EnemyEntity>,
        mode: GameMode,
        dt: Float,
        events: MutableList<SimEvent>,
        onScore: (Int) -> Unit,
        onEnemyEliminated: (EnemyEntity) -> Unit,
    ): Int {
        var landedOrDroppedEvents = 0

        for (i in ingredients.indices) {
            val ing = ingredients[i]
            if (ing.bounceTimer > 0f) {
                ing.bounceTimer = (ing.bounceTimer - dt).coerceAtLeast(0f)
            }
            if (ing.state != IngredientState.FALLING) continue

            // Brief grace window right after detach lets enemies walking onto the lip count as riders.
            if (ing.dropGraceTimer > 0f) {
                ing.dropGraceTimer = (ing.dropGraceTimer - dt).coerceAtLeast(0f)
                attachRidersOnIngredient(ing, enemies)
            }

            val prevY = ing.y
            ing.vy = (ing.vy - SizzleConstants.FALL_ACCEL * dt).coerceAtLeast(-SizzleConstants.FALL_SPEED_MAX)
            ing.y += ing.vy * dt

            // Carry riders downward with the falling ingredient.
            for (rIdx in ing.riderIds.indices) {
                val riderId = ing.riderIds[rIdx]
                val rider = findEnemyById(enemies, riderId) ?: continue
                if (rider.state == EnemyState.RIDING) {
                    rider.y = ing.y + 10f
                }
            }

            // Direct crush check against active/stunned enemies directly below this falling layer.
            for (eIdx in enemies.indices) {
                val e = enemies[eIdx]
                if (e.state != EnemyState.ACTIVE && e.state != EnemyState.STUNNED) continue
                if (abs(e.x - ing.x) > ing.halfWidth + 6f) continue
                if (e.y <= prevY + 12f && e.y >= ing.y - 18f) {
                    e.state = EnemyState.SQUASHED
                    e.stateTimer = SizzleConstants.ENEMY_SQUASH_SECONDS
                    e.onLadder = null
                    e.ridingIngredientId = -1
                    ing.crushesCount++
                    val pts = directCrushPoints(ing.crushesCount)
                    val delta = pts - directCrushPoints(ing.crushesCount - 1)
                    if (delta > 0) onScore(delta)
                    events.add(SimEvent.EnemySquashed(ing.crushesCount, pts))
                    events.add(SimEvent.Popup(e.x, e.y + 20f, "+$pts", true))
                    events.add(SimEvent.Shake(0.35f))
                }
            }

            // Check plate bay landing first (wait for any falling piece below in the same column to plate first).
            val plateY = nextPlateStackY(ingredients, ing.column)
            if (ing.y <= plateY && !hasFallingIngredientBelow(ingredients, ing)) {
                ing.y = plateY
                ing.vy = 0f
                ing.state = IngredientState.PLATED
                ing.resetSegments()
                ing.plateSlot = countPlatedInColumn(ingredients, ing.column) - 1
                ing.bounceTimer = 0.22f
                finishRidersAndScore(ing, enemies, events, onScore, onEnemyEliminated)
                val stepPts = SizzleConstants.SCORE_STEP_DROP +
                    if (mode == GameMode.DELUXE && ing.isCascadeTriggered) SizzleConstants.SCORE_CASCADE_BONUS_DELUXE else 0
                onScore(stepPts)
                events.add(SimEvent.PlateStacked)
                events.add(SimEvent.Shake(0.28f))
                landedOrDroppedEvents++

                if (isColumnComplete(stage, ingredients, ing.column)) {
                    onScore(SizzleConstants.SCORE_BURGER_COMPLETE)
                    events.add(SimEvent.BurgerCompleted(ing.column))
                    events.add(
                        SimEvent.Popup(
                            stage.columnXs[ing.column],
                            plateY + 54f,
                            "+${SizzleConstants.SCORE_BURGER_COMPLETE}",
                            true,
                        )
                    )
                }
                continue
            } else if (ing.y <= plateY) {
                ing.y = plateY + SizzleConstants.PLATE_STACK_STEP
                for (rIdx in ing.riderIds.indices) {
                    val rider = findEnemyById(enemies, ing.riderIds[rIdx]) ?: continue
                    if (rider.state == EnemyState.RIDING) {
                        rider.y = ing.y + 10f
                    }
                }
            }

            // Check passing a lower resting ingredient or catwalk floor.
            val targetFloor = findNextFloorBelow(stage, ing.floorIndex, prevY, ing.y, ing.x)
            if (targetFloor != null) {
                val floorY = stage.floorY(targetFloor)
                val blockingIng = findRestingIngredientAt(ingredients, ing.column, targetFloor, ing.id)
                if (blockingIng != null) {
                    // Always dislodge lower ingredient into a cascading drop!
                    detachIngredient(blockingIng, enemies, cascadeTriggered = true, events = events)
                }
                if (ing.extraDropFloors > 0) {
                    ing.extraDropFloors--
                    ing.floorIndex = targetFloor
                    // Keep lower cascaded pieces ahead of and strictly below this plunging piece.
                    if (blockingIng != null) {
                        blockingIng.extraDropFloors = maxOf(blockingIng.extraDropFloors, ing.extraDropFloors + 1)
                        blockingIng.vy = minOf(blockingIng.vy, ing.vy)
                        blockingIng.y = minOf(blockingIng.y, ing.y - SizzleConstants.PLATE_STACK_STEP)
                    }
                } else {
                    landOnFloor(ing, targetFloor, floorY, enemies, mode, events, onScore, onEnemyEliminated)
                    landedOrDroppedEvents++
                }
            }
        }
        enforceFallingColumnOrder(ingredients, enemies)
        return landedOrDroppedEvents
    }

    private fun enforceFallingColumnOrder(
        ingredients: List<IngredientEntity>,
        enemies: List<EnemyEntity>,
    ) {
        for (i in ingredients.indices) {
            val upper = ingredients[i]
            if (upper.state != IngredientState.FALLING) continue
            for (j in ingredients.indices) {
                if (i == j) continue
                val lower = ingredients[j]
                if (lower.state != IngredientState.FALLING) continue
                if (lower.column != upper.column) continue
                val isLower = lower.floorIndex < upper.floorIndex ||
                    (lower.floorIndex == upper.floorIndex && lower.y < upper.y)
                if (!isLower) continue
                val minUpperY = lower.y + SizzleConstants.PLATE_STACK_STEP
                if (upper.y < minUpperY) {
                    upper.y = minUpperY
                    upper.vy = maxOf(upper.vy, lower.vy)
                    for (rIdx in upper.riderIds.indices) {
                        val rider = findEnemyById(enemies, upper.riderIds[rIdx]) ?: continue
                        if (rider.state == EnemyState.RIDING) {
                            rider.y = upper.y + 10f
                        }
                    }
                }
            }
        }
    }

    private fun hasFallingIngredientBelow(
        ingredients: List<IngredientEntity>,
        ing: IngredientEntity,
    ): Boolean {
        for (i in ingredients.indices) {
            val other = ingredients[i]
            if (other.id == ing.id || other.column != ing.column) continue
            if (other.state != IngredientState.FALLING) continue
            if (other.floorIndex < ing.floorIndex || (other.floorIndex == ing.floorIndex && other.y < ing.y)) {
                return true
            }
        }
        return false
    }

    private fun landOnFloor(
        ing: IngredientEntity,
        targetFloor: Int,
        floorY: Float,
        enemies: List<EnemyEntity>,
        mode: GameMode,
        events: MutableList<SimEvent>,
        onScore: (Int) -> Unit,
        onEnemyEliminated: (EnemyEntity) -> Unit,
    ) {
        ing.floorIndex = targetFloor
        ing.y = floorY
        ing.vy = 0f
        ing.state = IngredientState.RESTING
        ing.resetSegments()
        ing.bounceTimer = 0.18f
        val pts = SizzleConstants.SCORE_STEP_DROP +
            if (mode == GameMode.DELUXE && ing.isCascadeTriggered) SizzleConstants.SCORE_CASCADE_BONUS_DELUXE else 0
        onScore(pts)
        events.add(SimEvent.IngredientLanded)
        events.add(SimEvent.Popup(ing.x, floorY + 26f, "+$pts", ing.isCascadeTriggered))
        events.add(SimEvent.Shake(0.2f))
        finishRidersAndScore(ing, enemies, events, onScore, onEnemyEliminated)
    }

    private fun finishRidersAndScore(
        ing: IngredientEntity,
        enemies: List<EnemyEntity>,
        events: MutableList<SimEvent>,
        onScore: (Int) -> Unit,
        onEnemyEliminated: (EnemyEntity) -> Unit,
    ) {
        if (ing.riderIds.isNotEmpty()) {
            var validRiders = 0
            for (i in ing.riderIds.indices) {
                val rider = findEnemyById(enemies, ing.riderIds[i]) ?: continue
                if (rider.state == EnemyState.RIDING && rider.ridingIngredientId == ing.id) {
                    validRiders++
                    onEnemyEliminated(rider)
                }
            }
            if (validRiders > 0) {
                val pts = rideDownPoints(validRiders)
                if (pts > 0) {
                    onScore(pts)
                    events.add(SimEvent.RideDownBonus(validRiders, pts))
                    events.add(SimEvent.Popup(ing.x, ing.y + 40f, "RIDE +$pts", true))
                    events.add(SimEvent.Shake(0.55f))
                }
            }
            ing.riderIds.clear()
            ing.ridersCount = 0
        }
        ing.extraDropFloors = 0
        ing.isCascadeTriggered = false
    }

    private fun findNextFloorBelow(
        stage: StageDef,
        currentFloor: Int,
        prevY: Float,
        currY: Float,
        x: Float,
    ): Int? {
        for (f in currentFloor - 1 downTo 0) {
            val fy = stage.floorY(f)
            if (prevY >= fy - 2f && currY <= fy) {
                if (KitchenNavigator.floorSegmentAt(stage, f, x, margin = 12f) != null) {
                    return f
                }
            }
        }
        return null
    }

    private fun findRestingIngredientAt(
        ingredients: List<IngredientEntity>,
        column: Int,
        floorIndex: Int,
        excludeId: Int,
    ): IngredientEntity? {
        for (i in ingredients.indices) {
            val other = ingredients[i]
            if (other.id == excludeId) continue
            if (other.column == column && other.floorIndex == floorIndex && other.state == IngredientState.RESTING) {
                return other
            }
        }
        return null
    }

    fun nextPlateStackY(ingredients: List<IngredientEntity>, column: Int): Float {
        var count = 0
        for (i in ingredients.indices) {
            val ing = ingredients[i]
            if (ing.column == column && ing.state == IngredientState.PLATED) {
                count++
            }
        }
        return SizzleConstants.PLATE_FLOOR_Y + count * SizzleConstants.PLATE_STACK_STEP
    }

    fun countPlatedInColumn(ingredients: List<IngredientEntity>, column: Int): Int {
        var count = 0
        for (i in ingredients.indices) {
            if (ingredients[i].column == column && ingredients[i].state == IngredientState.PLATED) count++
        }
        return count
    }

    fun isColumnComplete(stage: StageDef, ingredients: List<IngredientEntity>, column: Int): Boolean {
        var total = 0
        var plated = 0
        for (i in ingredients.indices) {
            val ing = ingredients[i]
            if (ing.column == column) {
                total++
                if (ing.state == IngredientState.PLATED) plated++
            }
        }
        return total > 0 && plated == total
    }

    fun areAllColumnsComplete(stage: StageDef, ingredients: List<IngredientEntity>): Boolean {
        for (c in 0 until stage.burgerCount) {
            if (!isColumnComplete(stage, ingredients, c)) return false
        }
        return true
    }

    private fun findEnemyById(enemies: List<EnemyEntity>, id: Int): EnemyEntity? {
        for (i in enemies.indices) {
            if (enemies[i].id == id) return enemies[i]
        }
        return null
    }
}
