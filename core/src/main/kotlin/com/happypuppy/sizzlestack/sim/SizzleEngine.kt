package com.happypuppy.sizzlestack.sim

import kotlin.math.abs

/**
 * Pure-Kotlin deterministic simulation engine for Sizzle Stack.
 * Fixed timestep 1/60s, dt clamped <= 0.05s, max 4 substeps per frame.
 * ZERO com.badlogic.gdx.* or android.* imports.
 */
class SizzleEngine(
    seed: Long = 0x5122_1E57_CAFE_BABEL,
    val settings: SizzleSettings = SizzleSettings(),
    initialHighScore: Int = 0,
) {
    private val rng = SplitMix64(seed)

    var phase: GamePhase = GamePhase.READY
        private set
    var score: Int = 0
        private set
    var highScore: Int = initialHighScore
        private set
    var newBestAchieved: Boolean = false
        private set
    var lives: Int = SizzleConstants.START_LIVES
        private set
    var spicePuffs: Int = SizzleConstants.START_SPICE_PUFFS
        private set
    var stageNumber: Int = 1
        private set
    var shift: Int = 1
        private set
    var currentStage: StageDef = StageCatalog.stageByNumber(1)
        private set

    var stageTime: Float = 0f
        private set
    var comboCount: Int = 0
        private set
    var comboTimer: Float = 0f

    val chef = ChefEntity()
    val ingredients: MutableList<IngredientEntity> = ArrayList(24)
    val enemies: MutableList<EnemyEntity> = ArrayList(8)
    val spiceCloud = SpiceCloudEntity()
    val bonusPickup = BonusPickupEntity()
    val pendingEvents: MutableList<SimEvent> = ArrayList(16)

    private var accumulator: Float = 0f
    private var nextExtraLifeScore: Int = SizzleConstants.FIRST_EXTRA_LIFE_SCORE
    private var dropsSinceBonus: Int = 0
    private var nextBonusThreshold: Int = SizzleConstants.BONUS_DROP_MIN
    private var stageClearTimer: Float = 0f
    private var heldDir: MoveDir = MoveDir.NONE
    private var puffQueued: Boolean = false

    init {
        loadStage(1, keepRunStats = false)
    }

    fun startNewRun() {
        score = 0
        newBestAchieved = false
        lives = SizzleConstants.START_LIVES
        spicePuffs = SizzleConstants.START_SPICE_PUFFS
        shift = 1
        stageNumber = 1
        nextExtraLifeScore = SizzleConstants.FIRST_EXTRA_LIFE_SCORE
        dropsSinceBonus = 0
        nextBonusThreshold = nextBonusDropGoal()
        comboCount = 0
        comboTimer = 0f
        accumulator = 0f
        pendingEvents.clear()
        loadStage(1, keepRunStats = true)
        phase = GamePhase.PLAYING
    }

    fun loadStage(numberOneBased: Int, keepRunStats: Boolean = true) {
        stageNumber = ((numberOneBased - 1) % StageCatalog.STAGE_COUNT) + 1
        currentStage = StageCatalog.stageByNumber(stageNumber)
        stageTime = 0f
        stageClearTimer = 0f
        spiceCloud.active = false
        bonusPickup.active = false
        heldDir = MoveDir.NONE
        puffQueued = false

        if (!keepRunStats) {
            score = 0
            lives = SizzleConstants.START_LIVES
            spicePuffs = SizzleConstants.START_SPICE_PUFFS
            shift = 1
            nextExtraLifeScore = SizzleConstants.FIRST_EXTRA_LIFE_SCORE
        }

        // Spawn Chef Benny
        chef.x = currentStage.chefSpawnX
        chef.y = currentStage.floorY(currentStage.chefSpawnFloor)
        chef.floorIndex = currentStage.chefSpawnFloor
        chef.onLadder = null
        chef.facingRight = true
        chef.moving = false
        chef.walkAnimTime = 0f
        chef.puffAnimTimer = 0f
        chef.invulnTimer = SizzleConstants.SPAWN_INVULN_SECONDS * 0.6f
        chef.spinOutTimer = 0f
        chef.bufferedDir = MoveDir.NONE
        chef.bufferedDirTimer = 0f

        // Spawn ingredients
        ingredients.clear()
        var nextId = 1
        for (spec in currentStage.ingredients) {
            ingredients.add(
                IngredientEntity(
                    id = nextId++,
                    column = spec.column,
                    kind = spec.kind,
                    width = currentStage.ingredientWidth,
                    x = currentStage.columnXs[spec.column],
                    y = currentStage.floorY(spec.floorIndex),
                    floorIndex = spec.floorIndex,
                )
            )
        }

        // Spawn enemies staggered at kitchen doors
        resetEnemiesToDoors(initialStagger = true)
    }

    private fun resetEnemiesToDoors(initialStagger: Boolean) {
        enemies.clear()
        val doors = currentStage.spawnDoors
        for (i in currentStage.enemyRoster.indices) {
            val kind = currentStage.enemyRoster[i]
            val doorIdx = i % doors.size
            val door = doors[doorIdx]
            val delay = if (initialStagger) 0.5f + i * 1.35f else 0.7f + i * 0.9f
            enemies.add(
                EnemyEntity(
                    id = i + 1,
                    kind = kind,
                    x = door.x,
                    y = door.y,
                    floorIndex = door.floorIndex,
                    dir = if (door.facesRight) MoveDir.RIGHT else MoveDir.LEFT,
                    facingRight = door.facesRight,
                    state = EnemyState.WAITING_SPAWN,
                    stateTimer = delay,
                    spawnDoorIndex = doorIdx,
                )
            )
        }
    }

    fun setHeldDirection(dir: MoveDir) {
        heldDir = dir
    }

    fun requestSpicePuff() {
        if (phase == GamePhase.PLAYING) {
            puffQueued = true
        }
    }

    fun pause() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
            heldDir = MoveDir.NONE
            puffQueued = false
        }
    }

    fun resume() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun returnToMenu() {
        phase = GamePhase.READY
        heldDir = MoveDir.NONE
        puffQueued = false
        accumulator = 0f
    }

    fun drainEvents(out: MutableList<SimEvent>) {
        if (pendingEvents.isEmpty()) return
        out.addAll(pendingEvents)
        pendingEvents.clear()
    }

    fun step(rawDt: Float) {
        val clamped = rawDt.coerceIn(0f, SizzleConstants.MAX_DT)
        if (phase != GamePhase.PLAYING && phase != GamePhase.STAGE_CLEAR) {
            return
        }
        accumulator += clamped
        var substeps = 0
        while (accumulator >= SizzleConstants.FIXED_STEP && substeps < SizzleConstants.MAX_SUBSTEPS) {
            stepFixed(SizzleConstants.FIXED_STEP)
            accumulator -= SizzleConstants.FIXED_STEP
            substeps++
        }
        if (substeps == SizzleConstants.MAX_SUBSTEPS) {
            accumulator = 0f
        }
    }

    fun stepFixed(dt: Float) {
        if (phase == GamePhase.STAGE_CLEAR) {
            stageClearTimer -= dt
            if (stageClearTimer <= 0f) {
                advanceToNextStage()
            }
            return
        }
        if (phase != GamePhase.PLAYING) return

        stageTime += dt
        if (comboTimer > 0f) {
            comboTimer = (comboTimer - dt).coerceAtLeast(0f)
            if (comboTimer == 0f) comboCount = 0
        }

        // Handle chef spin-out (life loss animation)
        if (chef.spinOutTimer > 0f) {
            chef.spinOutTimer = (chef.spinOutTimer - dt).coerceAtLeast(0f)
            if (chef.spinOutTimer == 0f) {
                finishLifeLoss()
            }
            return
        }

        if (chef.invulnTimer > 0f) {
            chef.invulnTimer = (chef.invulnTimer - dt).coerceAtLeast(0f)
        }
        if (chef.puffAnimTimer > 0f) {
            chef.puffAnimTimer = (chef.puffAnimTimer - dt).coerceAtLeast(0f)
        }

        // Handle queued Spice Puff ability
        if (puffQueued) {
            puffQueued = false
            triggerSpicePuff()
        }

        // Move Chef Benny
        KitchenNavigator.updateChefMovement(chef, currentStage, heldDir, settings.mode, dt)

        // Check 4-segment ingredient stepping
        val drops = BurgerPhysics.checkChefStepping(chef, ingredients, enemies, pendingEvents)
        if (drops > 0) {
            registerDrops(drops)
        }

        // Update active Spice Puff cloud
        updateSpiceCloud(dt)

        // Update falling ingredients, cascades, direct crushes, and ride-downs
        val landed = BurgerPhysics.updateFallingIngredients(
            stage = currentStage,
            ingredients = ingredients,
            enemies = enemies,
            mode = settings.mode,
            dt = dt,
            events = pendingEvents,
            onScore = { addScore(it) },
            onEnemyEliminated = { enemy ->
                enemy.state = EnemyState.RESPAWNING
                enemy.stateTimer = SizzleConstants.ENEMY_RESPAWN_COOLDOWN
                enemy.ridingIngredientId = -1
                enemy.onLadder = null
                enemy.spawnDoorIndex = (enemy.spawnDoorIndex + 1) % currentStage.spawnDoors.size
            },
        )
        if (landed > 0) {
            registerDrops(landed)
        }

        // Update enemies
        for (i in enemies.indices) {
            EnemyAi.updateEnemy(enemies[i], currentStage, chef, ingredients, shift, dt)
        }

        // Check enemy vs chef collision
        checkChefEnemyCollision()

        // Update bonus pickup
        updateBonusPickup(dt)

        // Check stage win condition
        if (BurgerPhysics.areAllColumnsComplete(currentStage, ingredients)) {
            onStageCleared()
        }
    }

    private fun triggerSpicePuff() {
        if (spicePuffs <= 0 || spiceCloud.active) return
        spicePuffs--
        chef.puffAnimTimer = 0.25f
        val offsetX = if (chef.facingRight) 32f else -32f
        spiceCloud.active = true
        spiceCloud.facingRight = chef.facingRight
        spiceCloud.x = chef.x + offsetX
        spiceCloud.y = chef.y + 18f
        spiceCloud.timer = SizzleConstants.SPICE_CLOUD_SECONDS
        pendingEvents.add(SimEvent.SpicePuffed)
    }

    private fun updateSpiceCloud(dt: Float) {
        if (!spiceCloud.active) return
        spiceCloud.timer -= dt
        val halfW = SizzleConstants.SPICE_CLOUD_WIDTH * 0.5f
        val halfH = SizzleConstants.SPICE_CLOUD_HEIGHT * 0.5f
        val stunSec = EnemyAi.stunDurationForShift(shift)
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.state != EnemyState.ACTIVE && e.state != EnemyState.STUNNED) continue
            if (abs(e.x - spiceCloud.x) <= halfW + 10f && abs((e.y + 16f) - spiceCloud.y) <= halfH + 12f) {
                if (e.state != EnemyState.STUNNED) {
                    pendingEvents.add(SimEvent.EnemySneezed)
                }
                e.state = EnemyState.STUNNED
                e.stateTimer = stunSec
            }
        }
        if (spiceCloud.timer <= 0f) {
            spiceCloud.active = false
        }
    }

    private fun checkChefEnemyCollision() {
        if (chef.invulnTimer > 0f || chef.spinOutTimer > 0f) return
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.state != EnemyState.ACTIVE) continue // Stunned/riding/squashed/telegraphing are harmless
            val dx = abs(e.x - chef.x)
            val dy = abs(e.y - chef.y)
            if (dx <= SizzleConstants.CHEF_HIT_RADIUS_X + 6f && dy <= SizzleConstants.CHEF_HIT_RADIUS_Y + 6f) {
                chef.spinOutTimer = SizzleConstants.LIFE_LOSS_SPIN_SECONDS
                heldDir = MoveDir.NONE
                spiceCloud.active = false
                pendingEvents.add(SimEvent.LifeLost)
                pendingEvents.add(SimEvent.Shake(0.6f))
                return
            }
        }
    }

    private fun finishLifeLoss() {
        lives--
        if (lives <= 0) {
            lives = 0
            phase = GamePhase.GAME_OVER
            pendingEvents.add(SimEvent.GameOver)
            return
        }
        // Preserve ALL dropped and plated burger progress! Reset chef and enemies cleanly.
        chef.x = currentStage.chefSpawnX
        chef.y = currentStage.floorY(currentStage.chefSpawnFloor)
        chef.floorIndex = currentStage.chefSpawnFloor
        chef.onLadder = null
        chef.invulnTimer = SizzleConstants.SPAWN_INVULN_SECONDS
        chef.bufferedDir = MoveDir.NONE
        chef.bufferedDirTimer = 0f
        for (i in ingredients.indices) {
            val ing = ingredients[i]
            ing.riderIds.clear()
            ing.ridersCount = 0
            ing.dropGraceTimer = 0f
        }
        resetEnemiesToDoors(initialStagger = false)
    }

    private fun registerDrops(count: Int) {
        comboCount += count
        comboTimer = 4.0f
        dropsSinceBonus += count
        if (!bonusPickup.active && dropsSinceBonus >= nextBonusThreshold) {
            dropsSinceBonus = 0
            nextBonusThreshold = nextBonusDropGoal()
            spawnBonusPickup()
        }
    }

    private fun spawnBonusPickup() {
        val kind = when {
            stageNumber <= 2 -> if (rng.nextFloat() < 0.65f) BonusKind.MILKSHAKE else BonusKind.FRIES
            stageNumber <= 5 -> when (rng.nextInt(3)) {
                0 -> BonusKind.MILKSHAKE
                1 -> BonusKind.FRIES
                else -> BonusKind.SUNDAE
            }
            else -> when (rng.nextInt(4)) {
                0 -> BonusKind.FRIES
                1 -> BonusKind.SUNDAE
                else -> BonusKind.PIE
            }
        }
        bonusPickup.active = true
        bonusPickup.kind = kind
        bonusPickup.x = currentStage.bonusSpawnX
        bonusPickup.y = currentStage.floorY(currentStage.bonusSpawnFloor)
        bonusPickup.timer = SizzleConstants.BONUS_LIFETIME_SECONDS
    }

    private fun updateBonusPickup(dt: Float) {
        if (!bonusPickup.active) return
        bonusPickup.timer -= dt
        if (bonusPickup.timer <= 0f) {
            bonusPickup.active = false
            return
        }
        val dx = abs(chef.x - bonusPickup.x)
        val dy = abs(chef.y - bonusPickup.y)
        if (dx <= SizzleConstants.BONUS_PICKUP_RADIUS && dy <= SizzleConstants.BONUS_PICKUP_RADIUS) {
            val k = bonusPickup.kind
            bonusPickup.active = false
            addScore(k.points)
            spicePuffs = (spicePuffs + k.puffRefill).coerceAtMost(SizzleConstants.MAX_SPICE_PUFFS)
            pendingEvents.add(SimEvent.BonusCollected(k, k.points))
            pendingEvents.add(SimEvent.Popup(bonusPickup.x, bonusPickup.y + 30f, "+${k.points}", true))
        }
    }

    private fun onStageCleared() {
        phase = GamePhase.STAGE_CLEAR
        stageClearTimer = SizzleConstants.STAGE_CLEAR_DELAY
        heldDir = MoveDir.NONE
        spiceCloud.active = false
        if (settings.mode == GameMode.DELUXE) {
            spicePuffs = (spicePuffs + 1).coerceAtMost(SizzleConstants.MAX_SPICE_PUFFS)
        }
        if (stageNumber == StageCatalog.STAGE_COUNT) {
            addScore(SizzleConstants.SCORE_SUPER_CHEF_BONUS)
            pendingEvents.add(SimEvent.Popup(270f, 560f, "SUPER CHEF +5000", true))
        }
        pendingEvents.add(SimEvent.StageCleared(stageNumber, shift))
    }

    fun advanceToNextStage() {
        val next = stageNumber + 1
        if (next > StageCatalog.STAGE_COUNT) {
            shift++
            loadStage(1, keepRunStats = true)
        } else {
            loadStage(next, keepRunStats = true)
        }
        phase = GamePhase.PLAYING
    }

    fun addScore(points: Int) {
        if (points <= 0) return
        score += points
        if (score > highScore) {
            highScore = score
            newBestAchieved = true
        }
        while (score >= nextExtraLifeScore) {
            nextExtraLifeScore += SizzleConstants.EXTRA_LIFE_INTERVAL
            if (lives < SizzleConstants.MAX_LIVES) {
                lives++
                pendingEvents.add(SimEvent.ExtraLife)
                pendingEvents.add(SimEvent.Popup(chef.x, chef.y + 44f, "1-UP!", true))
            }
        }
    }

    private fun nextBonusDropGoal(): Int =
        SizzleConstants.BONUS_DROP_MIN +
            rng.nextInt(SizzleConstants.BONUS_DROP_MAX - SizzleConstants.BONUS_DROP_MIN + 1)

    fun resetHighScore() {
        highScore = 0
        newBestAchieved = false
    }
}
