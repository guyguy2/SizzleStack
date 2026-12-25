package com.happypuppy.sizzlestack.sim

/**
 * 8 handcrafted, IP-safe Sunbeam Chrome Diner stages.
 * Every stage guarantees:
 *  - Every burger ingredient rests on an actual FloorSegment covering its full width.
 *  - Every FloorSegment is reachable from Chef Benny's spawn via LadderSpans.
 *  - Zero orphaned ladders (both top and bottom ladder endpoints land on FloorSegments).
 */
object StageCatalog {
    const val STAGE_COUNT = 8

    private val COLS_4 = floatArrayOf(84f, 208f, 332f, 456f)
    private val COLS_5 = floatArrayOf(66f, 168f, 270f, 372f, 474f)

    // Floor Y coordinates inside playfield (y = 216..888; plate bay at y = 236).
    private val FLOORS_5 = floatArrayOf(342f, 452f, 562f, 672f, 782f)
    private val FLOORS_6 = floatArrayOf(336f, 424f, 512f, 600f, 688f, 776f)

    private val stages: List<StageDef> = listOf(
        stage1MorningGrill(),
        stage2DoubleCounter(),
        stage3MidnightDiner(),
        stage4ChromeMezzanine(),
        stage5SkywayKitchen(),
        stage6RushHour(),
        stage7PenthousePrep(),
        stage8GrandStack(),
    )

    fun stageForIndex(indexZeroBased: Int): StageDef {
        val wrapped = ((indexZeroBased % STAGE_COUNT) + STAGE_COUNT) % STAGE_COUNT
        return stages[wrapped]
    }

    fun stageByNumber(numberOneBased: Int): StageDef = stageForIndex(numberOneBased - 1)

    fun allStages(): List<StageDef> = stages

    private fun floor(ys: FloatArray, idx: Int, x0: Float = 20f, x1: Float = 520f) =
        FloorSegment(floorIndex = idx, y = ys[idx], xStart = x0, xEnd = x1)

    private fun ladder(ys: FloatArray, x: Float, bot: Int, top: Int) =
        LadderSpan(x = x, bottomFloor = bot, topFloor = top, bottomY = ys[bot], topY = ys[top])

    private fun door(ys: FloatArray, x: Float, floorIdx: Int, facesRight: Boolean) =
        SpawnDoor(x = x, floorIndex = floorIdx, y = ys[floorIdx], facesRight = facesRight)

    private fun ing(col: Int, floorIdx: Int, kind: IngredientKind) =
        StageIngredientSpec(col, floorIdx, kind)

    private fun burger4(col: Int, f0: Int, f1: Int, f2: Int, f3: Int): List<StageIngredientSpec> = listOf(
        ing(col, f0, IngredientKind.BUN_BOTTOM),
        ing(col, f1, IngredientKind.PATY),
        ing(col, f2, IngredientKind.LETTUCE),
        ing(col, f3, IngredientKind.BUN_TOP),
    )

    private fun burger5(
        col: Int,
        f0: Int,
        f1: Int,
        f2: Int,
        f3: Int,
        f4: Int,
        extra: IngredientKind,
    ): List<StageIngredientSpec> = listOf(
        ing(col, f0, IngredientKind.BUN_BOTTOM),
        ing(col, f1, IngredientKind.PATY),
        ing(col, f2, extra),
        ing(col, f3, IngredientKind.LETTUCE),
        ing(col, f4, IngredientKind.BUN_TOP),
    )

    // Stage 1: Symmetric catwalks, 5 full ladders + 2 side loops; 3 enemies (2 Pretzel, 1 Chili).
    private fun stage1MorningGrill(): StageDef {
        val ys = FLOORS_5
        val floors = (0..4).map { floor(ys, it, 20f, 520f) }
        val ladders = listOf(
            ladder(ys, 30f, 0, 4),
            ladder(ys, 146f, 0, 4),
            ladder(ys, 270f, 0, 4),
            ladder(ys, 394f, 0, 4),
            ladder(ys, 510f, 0, 4),
        )

        val ings = buildList {
            for (c in 0..3) addAll(burger4(c, 0, 1, 2, 3))
        }
        return StageDef(
            number = 1,
            name = "Morning Grill",
            isMidnightTheme = false,
            floorYs = ys,
            floors = floors,
            ladders = ladders,
            columnXs = COLS_4,
            ingredientWidth = SizzleConstants.DEFAULT_INGREDIENT_WIDTH,
            ingredients = ings,
            spawnDoors = listOf(
                door(ys, 28f, 4, true),
                door(ys, 512f, 4, false),
            ),
            enemyRoster = listOf(EnemyKind.PRETZEL, EnemyKind.PRETZEL, EnemyKind.CHILI),
            chefSpawnX = 270f,
            chefSpawnFloor = 0,
            bonusSpawnX = 270f,
            bonusSpawnFloor = 2,
        )
    }

    // Stage 2: Split central atrium + twin express ladders; 4 enemies (2 Pretzel, 1 Chili, 1 Onion).
    private fun stage2DoubleCounter(): StageDef {
        val ys = FLOORS_5
        val floors = listOf(
            floor(ys, 0, 20f, 520f),
            floor(ys, 1, 20f, 260f),
            floor(ys, 1, 280f, 520f),
            floor(ys, 2, 20f, 520f),
            floor(ys, 3, 20f, 260f),
            floor(ys, 3, 280f, 520f),
            floor(ys, 4, 20f, 520f),
        )
        val ladders = listOf(
            ladder(ys, 30f, 0, 4),
            ladder(ys, 146f, 0, 4),
            ladder(ys, 248f, 1, 4),
            ladder(ys, 292f, 1, 4),
            ladder(ys, 394f, 0, 4),
            ladder(ys, 510f, 0, 4),
            ladder(ys, 270f, 0, 0), // removed below
        ).filter { it.topFloor > it.bottomFloor }

        val ings = buildList {
            addAll(burger4(0, 0, 1, 3, 4))
            addAll(burger4(1, 0, 1, 2, 4))
            addAll(burger4(2, 0, 1, 2, 4))
            addAll(burger4(3, 0, 1, 3, 4))
        }
        return StageDef(
            number = 2,
            name = "Double Counter",
            isMidnightTheme = false,
            floorYs = ys,
            floors = floors,
            ladders = ladders,
            columnXs = COLS_4,
            ingredientWidth = SizzleConstants.DEFAULT_INGREDIENT_WIDTH,
            ingredients = ings,
            spawnDoors = listOf(
                door(ys, 28f, 4, true),
                door(ys, 512f, 4, false),
            ),
            enemyRoster = listOf(EnemyKind.PRETZEL, EnemyKind.PRETZEL, EnemyKind.CHILI, EnemyKind.ONION),
            chefSpawnX = 270f,
            chefSpawnFloor = 2,
            bonusSpawnX = 270f,
            bonusSpawnFloor = 2,
        )
    }

    // Stage 3: 5-layer burgers (+ Cheddar) with staggered catwalks; 4 enemies.
    private fun stage3MidnightDiner(): StageDef {
        val ys = FLOORS_5
        val floors = listOf(
            floor(ys, 0, 20f, 520f),
            floor(ys, 1, 20f, 520f),
            floor(ys, 2, 20f, 520f),
            floor(ys, 3, 20f, 520f),
            floor(ys, 4, 20f, 520f),
        )
        val ladders = listOf(
            ladder(ys, 30f, 0, 2),
            ladder(ys, 30f, 2, 4),
            ladder(ys, 146f, 0, 3),
            ladder(ys, 146f, 3, 4),
            ladder(ys, 270f, 0, 1),
            ladder(ys, 270f, 1, 4),
            ladder(ys, 394f, 0, 2),
            ladder(ys, 394f, 2, 4),
            ladder(ys, 510f, 0, 3),
            ladder(ys, 510f, 3, 4),
        )
        val ings = buildList {
            for (c in 0..3) addAll(burger5(c, 0, 1, 2, 3, 4, IngredientKind.CHEDDAR))
        }
        return StageDef(
            number = 3,
            name = "Midnight Diner",
            isMidnightTheme = false,
            floorYs = ys,
            floors = floors,
            ladders = ladders,
            columnXs = COLS_4,
            ingredientWidth = SizzleConstants.DEFAULT_INGREDIENT_WIDTH,
            ingredients = ings,
            spawnDoors = listOf(
                door(ys, 28f, 4, true),
                door(ys, 512f, 4, false),
                door(ys, 28f, 2, true),
            ),
            enemyRoster = listOf(EnemyKind.PRETZEL, EnemyKind.CHILI, EnemyKind.CHILI, EnemyKind.ONION),
            chefSpawnX = 270f,
            chefSpawnFloor = 0,
            bonusSpawnX = 270f,
            bonusSpawnFloor = 2,
        )
    }

    // Stage 4: Elevated outer balconies + central hub; introduces Spicy Mustard (1 of each).
    private fun stage4ChromeMezzanine(): StageDef {
        val ys = FLOORS_5
        val floors = listOf(
            floor(ys, 0, 20f, 520f),
            floor(ys, 1, 20f, 520f),
            floor(ys, 2, 20f, 146f),
            floor(ys, 2, 150f, 390f),
            floor(ys, 2, 394f, 520f),
            floor(ys, 3, 20f, 520f),
            floor(ys, 4, 20f, 260f),
            floor(ys, 4, 280f, 520f),
        )
        val ladders = listOf(
            ladder(ys, 30f, 0, 4),
            ladder(ys, 146f, 0, 4),
            ladder(ys, 270f, 0, 3),
            ladder(ys, 394f, 0, 4),
            ladder(ys, 510f, 0, 4),
        )
        val ings = buildList {
            addAll(burger4(0, 0, 1, 2, 4))
            addAll(burger4(1, 0, 1, 2, 3))
            addAll(burger4(2, 0, 1, 2, 3))
            addAll(burger4(3, 0, 1, 2, 4))
        }
        return StageDef(
            number = 4,
            name = "Chrome Mezzanine",
            isMidnightTheme = false,
            floorYs = ys,
            floors = floors,
            ladders = ladders,
            columnXs = COLS_4,
            ingredientWidth = SizzleConstants.DEFAULT_INGREDIENT_WIDTH,
            ingredients = ings,
            spawnDoors = listOf(
                door(ys, 28f, 4, true),
                door(ys, 512f, 4, false),
            ),
            enemyRoster = listOf(EnemyKind.PRETZEL, EnemyKind.CHILI, EnemyKind.ONION, EnemyKind.MUSTARD),
            chefSpawnX = 270f,
            chefSpawnFloor = 1,
            bonusSpawnX = 270f,
            bonusSpawnFloor = 2,
        )
    }

    // Stage 5: Midnight theme starts! 5-layer burgers (+ Tomato) with broken center spans; 5 enemies.
    private fun stage5SkywayKitchen(): StageDef {
        val ys = FLOORS_5
        val floors = listOf(
            floor(ys, 0, 20f, 520f),
            floor(ys, 1, 20f, 520f),
            floor(ys, 2, 20f, 260f),
            floor(ys, 2, 280f, 520f),
            floor(ys, 3, 20f, 520f),
            floor(ys, 4, 20f, 520f),
        )
        val ladders = listOf(
            ladder(ys, 30f, 0, 4),
            ladder(ys, 146f, 0, 4),
            ladder(ys, 248f, 0, 3),
            ladder(ys, 292f, 1, 4),
            ladder(ys, 394f, 0, 4),
            ladder(ys, 510f, 0, 4),
        )
        val ings = buildList {
            for (c in 0..3) addAll(burger5(c, 0, 1, 2, 3, 4, IngredientKind.TOMATO))
        }
        return StageDef(
            number = 5,
            name = "Skyway Kitchen",
            isMidnightTheme = true,
            floorYs = ys,
            floors = floors,
            ladders = ladders,
            columnXs = COLS_4,
            ingredientWidth = SizzleConstants.DEFAULT_INGREDIENT_WIDTH,
            ingredients = ings,
            spawnDoors = listOf(
                door(ys, 28f, 4, true),
                door(ys, 512f, 4, false),
                door(ys, 28f, 1, true),
            ),
            enemyRoster = listOf(
                EnemyKind.PRETZEL,
                EnemyKind.PRETZEL,
                EnemyKind.CHILI,
                EnemyKind.ONION,
                EnemyKind.MUSTARD,
            ),
            chefSpawnX = 270f,
            chefSpawnFloor = 0,
            bonusSpawnX = 146f,
            bonusSpawnFloor = 2,
        )
    }

    // Stage 6: 5 narrow mini-burgers x 4 layers, dense ladder weave; 5 enemies.
    private fun stage6RushHour(): StageDef {
        val ys = FLOORS_5
        val floors = (0..4).map { floor(ys, it, 16f, 524f) }
        val ladders = listOf(
            ladder(ys, 24f, 0, 4),
            ladder(ys, 117f, 0, 4),
            ladder(ys, 219f, 0, 4),
            ladder(ys, 321f, 0, 4),
            ladder(ys, 423f, 0, 4),
            ladder(ys, 516f, 0, 4),
        )
        val ings = buildList {
            for (c in 0..4) addAll(burger4(c, 0, 1, 2, 4))
        }
        return StageDef(
            number = 6,
            name = "Rush Hour",
            isMidnightTheme = true,
            floorYs = ys,
            floors = floors,
            ladders = ladders,
            columnXs = COLS_5,
            ingredientWidth = SizzleConstants.MINI_INGREDIENT_WIDTH,
            ingredients = ings,
            spawnDoors = listOf(
                door(ys, 24f, 4, true),
                door(ys, 516f, 4, false),
            ),
            enemyRoster = listOf(
                EnemyKind.PRETZEL,
                EnemyKind.PRETZEL,
                EnemyKind.CHILI,
                EnemyKind.ONION,
                EnemyKind.MUSTARD,
            ),
            chefSpawnX = 270f,
            chefSpawnFloor = 0,
            bonusSpawnX = 270f,
            bonusSpawnFloor = 2,
        )
    }

    // Stage 7: 4 burgers x 5 layers across 6 tight tiers with asymmetric flanking corridors; 6 enemies.
    private fun stage7PenthousePrep(): StageDef {
        val ys = FLOORS_6
        val floors = listOf(
            floor(ys, 0, 20f, 520f),
            floor(ys, 1, 20f, 520f),
            floor(ys, 2, 20f, 520f),
            floor(ys, 3, 20f, 520f),
            floor(ys, 4, 20f, 520f),
            floor(ys, 5, 20f, 520f),
        )
        val ladders = listOf(
            ladder(ys, 30f, 0, 5),
            ladder(ys, 146f, 0, 5),
            ladder(ys, 270f, 1, 5),
            ladder(ys, 394f, 0, 5),
            ladder(ys, 510f, 0, 5),
        )
        val ings = buildList {
            addAll(burger5(0, 0, 1, 2, 4, 5, IngredientKind.CHEDDAR))
            addAll(burger5(1, 0, 1, 3, 4, 5, IngredientKind.TOMATO))
            addAll(burger5(2, 0, 1, 3, 4, 5, IngredientKind.CHEDDAR))
            addAll(burger5(3, 0, 1, 2, 4, 5, IngredientKind.TOMATO))
        }
        return StageDef(
            number = 7,
            name = "Penthouse Prep",
            isMidnightTheme = true,
            floorYs = ys,
            floors = floors,
            ladders = ladders,
            columnXs = COLS_4,
            ingredientWidth = SizzleConstants.DEFAULT_INGREDIENT_WIDTH,
            ingredients = ings,
            spawnDoors = listOf(
                door(ys, 28f, 5, true),
                door(ys, 512f, 5, false),
                door(ys, 28f, 2, true),
                door(ys, 512f, 2, false),
            ),
            enemyRoster = listOf(
                EnemyKind.PRETZEL,
                EnemyKind.PRETZEL,
                EnemyKind.CHILI,
                EnemyKind.CHILI,
                EnemyKind.ONION,
                EnemyKind.MUSTARD,
            ),
            chefSpawnX = 270f,
            chefSpawnFloor = 1,
            bonusSpawnX = 270f,
            bonusSpawnFloor = 3,
        )
    }

    // Stage 8: Mega-burgers finale combining express chutes and corner loops; full 6-enemy squad.
    private fun stage8GrandStack(): StageDef {
        val ys = FLOORS_6
        val floors = listOf(
            floor(ys, 0, 20f, 520f),
            floor(ys, 1, 20f, 520f),
            floor(ys, 2, 20f, 260f),
            floor(ys, 2, 280f, 520f),
            floor(ys, 3, 20f, 520f),
            floor(ys, 4, 20f, 520f),
            floor(ys, 5, 20f, 520f),
        )
        val ladders = listOf(
            ladder(ys, 30f, 0, 5),
            ladder(ys, 146f, 0, 5),
            ladder(ys, 248f, 0, 4),
            ladder(ys, 292f, 1, 5),
            ladder(ys, 394f, 0, 5),
            ladder(ys, 510f, 0, 5),
        )
        val ings = buildList {
            addAll(burger5(0, 0, 1, 2, 3, 5, IngredientKind.CHEDDAR))
            addAll(burger5(1, 0, 1, 3, 4, 5, IngredientKind.TOMATO))
            addAll(burger5(2, 0, 1, 3, 4, 5, IngredientKind.CHEDDAR))
            addAll(burger5(3, 0, 1, 2, 3, 5, IngredientKind.TOMATO))
        }
        return StageDef(
            number = 8,
            name = "The Grand Stack",
            isMidnightTheme = true,
            floorYs = ys,
            floors = floors,
            ladders = ladders,
            columnXs = COLS_4,
            ingredientWidth = SizzleConstants.DEFAULT_INGREDIENT_WIDTH,
            ingredients = ings,
            spawnDoors = listOf(
                door(ys, 28f, 5, true),
                door(ys, 512f, 5, false),
                door(ys, 28f, 3, true),
                door(ys, 512f, 3, false),
            ),
            enemyRoster = listOf(
                EnemyKind.PRETZEL,
                EnemyKind.PRETZEL,
                EnemyKind.CHILI,
                EnemyKind.CHILI,
                EnemyKind.ONION,
                EnemyKind.MUSTARD,
            ),
            chefSpawnX = 270f,
            chefSpawnFloor = 0,
            bonusSpawnX = 146f,
            bonusSpawnFloor = 3,
        )
    }
}
