package com.happypuppy.sizzlestack.sim

/**
 * Pure-Kotlin simulation models for Sizzle Stack.
 * ZERO com.badlogic.gdx.* or android.* imports allowed in sim/.
 */

object SizzleConstants {
    const val WORLD_WIDTH = 540f
    const val WORLD_HEIGHT = 960f

    const val HUD_BOTTOM_Y = 896f
    const val PLAYFIELD_LEFT = 10f
    const val PLAYFIELD_RIGHT = 530f
    const val PLAYFIELD_BOTTOM = 216f
    const val PLAYFIELD_TOP = 888f
    const val DECK_TOP_Y = 208f

    const val PLATE_FLOOR_Y = 236f
    const val PLATE_STACK_STEP = 12f
    const val PLATE_WIDTH = 96f

    const val FIXED_STEP = 1f / 60f
    const val MAX_DT = 0.05f
    const val MAX_SUBSTEPS = 4

    const val DEFAULT_INGREDIENT_WIDTH = 88f
    const val MINI_INGREDIENT_WIDTH = 72f
    const val INGREDIENT_SEGMENTS = 4
    const val SEGMENT_STEP_TOLERANCE = 14f
    const val SEGMENT_DIP_Y = 6f

    const val FALL_SPEED_START = 340f
    const val FALL_SPEED_MAX = 520f
    const val FALL_ACCEL = 420f
    const val RIDER_GRACE_SECONDS = 0.12f

    const val CHEF_SPEED_WALK = 136f
    const val CHEF_SPEED_CLIMB = 108f
    const val CHEF_WIDTH = 28f
    const val CHEF_HEIGHT = 38f
    const val CHEF_HIT_RADIUS_X = 14f
    const val CHEF_HIT_RADIUS_Y = 18f

    const val LADDER_SNAP_DELUXE = 30f
    const val LADDER_SNAP_CLASSIC = 16f
    const val CORNER_EXIT_ASSIST = 28f
    const val CORNER_EXIT_ASSIST_CLASSIC = 16f
    const val INPUT_BUFFER_SECONDS = 0.11f

    const val START_LIVES = 3
    const val MAX_LIVES = 5
    const val FIRST_EXTRA_LIFE_SCORE = 20_000
    const val EXTRA_LIFE_INTERVAL = 50_000
    const val LIFE_LOSS_SPIN_SECONDS = 1.2f
    const val SPAWN_INVULN_SECONDS = 1.6f

    const val START_SPICE_PUFFS = 5
    const val MAX_SPICE_PUFFS = 9
    const val SPICE_CLOUD_WIDTH = 56f
    const val SPICE_CLOUD_HEIGHT = 40f
    const val SPICE_CLOUD_SECONDS = 0.45f
    const val SPICE_STUN_BASE_SECONDS = 3.8f
    const val SPICE_STUN_MIN_SECONDS = 2.8f

    const val ENEMY_WIDTH = 28f
    const val ENEMY_HEIGHT = 34f
    const val ENEMY_RESPAWN_COOLDOWN = 2.8f
    const val ENEMY_DOOR_TELEGRAPH = 0.6f
    const val ENEMY_SQUASH_SECONDS = 0.6f
    const val ENEMY_MIN_RESPAWN_DIST = 110f
    const val ENEMY_SPEED_SHIFT_STEP = 0.08f
    const val ENEMY_SPEED_SHIFT_CAP = 1.32f
    const val MUSTARD_SPEED_MULT = 1.12f

    const val BONUS_LIFETIME_SECONDS = 11.0f
    const val BONUS_DROP_MIN = 5
    const val BONUS_DROP_MAX = 8
    const val BONUS_PICKUP_RADIUS = 22f

    const val SCORE_STEP_DROP = 50
    const val SCORE_CASCADE_BONUS_DELUXE = 100
    const val SCORE_BURGER_COMPLETE = 500
    const val SCORE_SUPER_CHEF_BONUS = 5_000

    const val STAGE_CLEAR_DELAY = 2.2f
}

enum class GamePhase {
    READY,
    PLAYING,
    PAUSED,
    STAGE_CLEAR,
    GAME_OVER,
}

enum class GameMode {
    DELUXE,
    CLASSIC,
}

enum class ControlLayout {
    DPAD,
    THUMBSTICK,
}

enum class Handedness {
    LEFT_DPAD,
    RIGHT_DPAD,
}

enum class ApronTheme(val displayName: String) {
    BENNY("Benny"),
    ROSIE("Rosie"),
    GUS("Gus"),
    MINA("Mina"),
}

enum class MoveDir {
    NONE,
    LEFT,
    RIGHT,
    UP,
    DOWN,
}

enum class IngredientKind {
    BUN_TOP,
    LETTUCE,
    PATY,
    CHEDDAR,
    TOMATO,
    BUN_BOTTOM,
}

enum class IngredientState {
    RESTING,
    FALLING,
    PLATED,
}

enum class EnemyKind {
    PRETZEL,  // CHASER
    CHILI,    // AMBUSHER
    ONION,    // FLANKER
    MUSTARD,  // PATROL (Stages 4+)
}

enum class EnemyState {
    WAITING_SPAWN,
    TELEGRAPHING,
    ACTIVE,
    STUNNED,
    RIDING,
    SQUASHED,
    RESPAWNING,
}

enum class BonusKind(val points: Int, val puffRefill: Int) {
    MILKSHAKE(500, 1),
    FRIES(1_000, 1),
    SUNDAE(1_500, 2),
    PIE(2_000, 2),
}

enum class ModalScreen {
    NONE,
    SETTINGS,
    ABOUT,
    RESET_CONFIRM,
}

data class FloorSegment(
    val floorIndex: Int,
    val y: Float,
    val xStart: Float,
    val xEnd: Float,
)

data class LadderSpan(
    val x: Float,
    val bottomFloor: Int,
    val topFloor: Int,
    val bottomY: Float,
    val topY: Float,
)

data class SpawnDoor(
    val x: Float,
    val floorIndex: Int,
    val y: Float,
    val facesRight: Boolean,
)

data class StageIngredientSpec(
    val column: Int,
    val floorIndex: Int,
    val kind: IngredientKind,
)

data class StageDef(
    val number: Int,
    val name: String,
    val isMidnightTheme: Boolean,
    val floorYs: FloatArray,
    val floors: List<FloorSegment>,
    val ladders: List<LadderSpan>,
    val columnXs: FloatArray,
    val ingredientWidth: Float,
    val ingredients: List<StageIngredientSpec>,
    val spawnDoors: List<SpawnDoor>,
    val enemyRoster: List<EnemyKind>,
    val chefSpawnX: Float,
    val chefSpawnFloor: Int,
    val bonusSpawnX: Float,
    val bonusSpawnFloor: Int,
) {
    fun floorY(index: Int): Float = floorYs[index]
    val burgerCount: Int get() = columnXs.size
}

data class IngredientEntity(
    val id: Int,
    val column: Int,
    val kind: IngredientKind,
    val width: Float,
    var x: Float,
    var y: Float,
    var floorIndex: Int,
    var state: IngredientState = IngredientState.RESTING,
    val segmentsStepped: BooleanArray = BooleanArray(SizzleConstants.INGREDIENT_SEGMENTS),
    var vy: Float = 0f,
    var extraDropFloors: Int = 0,
    var dropGraceTimer: Float = 0f,
    var ridersCount: Int = 0,
    var crushesCount: Int = 0,
    var isCascadeTriggered: Boolean = false,
    var bounceTimer: Float = 0f,
    var plateSlot: Int = -1,
    val riderIds: MutableList<Int> = ArrayList(4),
) {
    val halfWidth: Float get() = width * 0.5f
    val segmentWidth: Float get() = width / SizzleConstants.INGREDIENT_SEGMENTS
    val allSegmentsStepped: Boolean
        get() = segmentsStepped[0] && segmentsStepped[1] && segmentsStepped[2] && segmentsStepped[3]

    fun resetSegments() {
        segmentsStepped[0] = false
        segmentsStepped[1] = false
        segmentsStepped[2] = false
        segmentsStepped[3] = false
    }

    fun segmentCenterX(segIdx: Int): Float =
        (x - halfWidth) + (segIdx + 0.5f) * segmentWidth

    fun steppedCount(): Int {
        var c = 0
        for (i in 0 until SizzleConstants.INGREDIENT_SEGMENTS) {
            if (segmentsStepped[i]) c++
        }
        return c
    }
}

data class ChefEntity(
    var x: Float = 270f,
    var y: Float = 324f,
    var floorIndex: Int = 0,
    var onLadder: LadderSpan? = null,
    var facingRight: Boolean = true,
    var moving: Boolean = false,
    var walkAnimTime: Float = 0f,
    var puffAnimTimer: Float = 0f,
    var invulnTimer: Float = 0f,
    var spinOutTimer: Float = 0f,
    var bufferedDir: MoveDir = MoveDir.NONE,
    var bufferedDirTimer: Float = 0f,
)

data class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var floorIndex: Int,
    var onLadder: LadderSpan? = null,
    var dir: MoveDir = MoveDir.RIGHT,
    var facingRight: Boolean = true,
    var state: EnemyState = EnemyState.WAITING_SPAWN,
    var stateTimer: Float = 0f,
    var spawnDoorIndex: Int = 0,
    var walkAnimTime: Float = 0f,
    var ridingIngredientId: Int = -1,
    var junctionCount: Int = 0,
    var lastDecisionKey: Int = -1,
)

data class SpiceCloudEntity(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var facingRight: Boolean = true,
    var timer: Float = 0f,
)

data class BonusPickupEntity(
    var active: Boolean = false,
    var kind: BonusKind = BonusKind.MILKSHAKE,
    var x: Float = 270f,
    var y: Float = 520f,
    var timer: Float = 0f,
)

data class ScorePopup(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var text: String = "",
    var timer: Float = 0f,
    var duration: Float = 0.85f,
    var isHighlight: Boolean = false,
)

data class SizzleSettings(
    var soundEnabled: Boolean = true,
    var musicEnabled: Boolean = true,
    var hapticsEnabled: Boolean = true,
    var reducedMotion: Boolean = false,
    var mode: GameMode = GameMode.DELUXE,
    var controlLayout: ControlLayout = ControlLayout.DPAD,
    var handedness: Handedness = Handedness.LEFT_DPAD,
    var apronTheme: ApronTheme = ApronTheme.BENNY,
)

sealed interface SimEvent {
    data object SegmentStepped : SimEvent
    data object IngredientDropped : SimEvent
    data object IngredientLanded : SimEvent
    data object CascadeChain : SimEvent
    data object PlateStacked : SimEvent
    data class BurgerCompleted(val column: Int) : SimEvent
    data class EnemySquashed(val count: Int, val points: Int) : SimEvent
    data class RideDownBonus(val riders: Int, val points: Int) : SimEvent
    data object SpicePuffed : SimEvent
    data object EnemySneezed : SimEvent
    data class BonusCollected(val kind: BonusKind, val points: Int) : SimEvent
    data object ExtraLife : SimEvent
    data class StageCleared(val stageNumber: Int, val shift: Int) : SimEvent
    data object LifeLost : SimEvent
    data object GameOver : SimEvent
    data class Popup(val x: Float, val y: Float, val text: String, val highlight: Boolean) : SimEvent
    data class Shake(val trauma: Float) : SimEvent
}

/**
 * Deterministic SplitMix64 PRNG for reproducible simulation & tests.
 */
class SplitMix64(seed: Long) {
    private var state: Long = seed

    fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun nextInt(bound: Int): Int {
        if (bound <= 1) return 0
        val raw = (nextLong() ushr 1).toInt()
        return raw % bound
    }

    fun nextFloat(): Float {
        return ((nextLong() ushr 40).toInt()) / (1 shl 24).toFloat()
    }
}
