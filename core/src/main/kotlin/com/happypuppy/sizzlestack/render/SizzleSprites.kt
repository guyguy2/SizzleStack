package com.happypuppy.sizzlestack.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.happypuppy.sizzlestack.sim.BonusKind
import com.happypuppy.sizzlestack.sim.EnemyKind
import com.happypuppy.sizzlestack.sim.IngredientKind

/**
 * Holds and disposes all 16-bit diner textures and pre-sliced 4-quarter ingredient regions
 * so render() performs zero heap allocations.
 */
class SizzleSprites {
    private val allTextures: MutableList<Texture> = ArrayList(32)

    lateinit var bgDay: Texture
    lateinit var bgMidnight: Texture
    lateinit var happyPuppyLogo: Texture

    lateinit var chefIdle: Texture
    lateinit var chefWalk1: Texture
    lateinit var chefWalk2: Texture
    lateinit var chefClimb1: Texture
    lateinit var chefClimb2: Texture
    lateinit var chefPuff: Texture

    lateinit var pretzel1: Texture
    lateinit var pretzel2: Texture
    lateinit var chili1: Texture
    lateinit var chili2: Texture
    lateinit var onion1: Texture
    lateinit var onion2: Texture
    lateinit var mustard1: Texture
    lateinit var mustard2: Texture

    lateinit var bunTop: Texture
    lateinit var lettuce: Texture
    lateinit var patty: Texture
    lateinit var cheddar: Texture
    lateinit var tomato: Texture
    lateinit var bunBottom: Texture

    lateinit var plate: Texture
    lateinit var spiceShaker: Texture

    lateinit var milkshake: Texture
    lateinit var fries: Texture
    lateinit var sundae: Texture
    lateinit var pie: Texture

    private val ingredientSlices: MutableMap<IngredientKind, Array<TextureRegion>> = HashMap(6)

    fun load() {
        bgDay = loadTex("sprites/bg_diner_day.png", Texture.TextureFilter.Linear)
        bgMidnight = loadTex("sprites/bg_diner_midnight.png", Texture.TextureFilter.Linear)
        happyPuppyLogo = loadTex("images/happy_puppy_logo.png", Texture.TextureFilter.Linear)

        chefIdle = loadTex("sprites/chef_idle.png", Texture.TextureFilter.Nearest)
        chefWalk1 = loadTex("sprites/chef_walk_1.png", Texture.TextureFilter.Nearest)
        chefWalk2 = loadTex("sprites/chef_walk_2.png", Texture.TextureFilter.Nearest)
        chefClimb1 = loadTex("sprites/chef_climb_1.png", Texture.TextureFilter.Nearest)
        chefClimb2 = loadTex("sprites/chef_climb_2.png", Texture.TextureFilter.Nearest)
        chefPuff = loadTex("sprites/chef_puff.png", Texture.TextureFilter.Nearest)

        pretzel1 = loadTex("sprites/enemy_pretzel_1.png", Texture.TextureFilter.Nearest)
        pretzel2 = loadTex("sprites/enemy_pretzel_2.png", Texture.TextureFilter.Nearest)
        chili1 = loadTex("sprites/enemy_chili_1.png", Texture.TextureFilter.Nearest)
        chili2 = loadTex("sprites/enemy_chili_2.png", Texture.TextureFilter.Nearest)
        onion1 = loadTex("sprites/enemy_onion_1.png", Texture.TextureFilter.Nearest)
        onion2 = loadTex("sprites/enemy_onion_2.png", Texture.TextureFilter.Nearest)
        mustard1 = loadTex("sprites/enemy_mustard_1.png", Texture.TextureFilter.Nearest)
        mustard2 = loadTex("sprites/enemy_mustard_2.png", Texture.TextureFilter.Nearest)

        bunTop = loadTex("sprites/ing_bun_top.png", Texture.TextureFilter.Nearest)
        lettuce = loadTex("sprites/ing_lettuce.png", Texture.TextureFilter.Nearest)
        patty = loadTex("sprites/ing_patty.png", Texture.TextureFilter.Nearest)
        cheddar = loadTex("sprites/ing_cheddar.png", Texture.TextureFilter.Nearest)
        tomato = loadTex("sprites/ing_tomato.png", Texture.TextureFilter.Nearest)
        bunBottom = loadTex("sprites/ing_bun_bottom.png", Texture.TextureFilter.Nearest)

        plate = loadTex("sprites/prop_plate.png", Texture.TextureFilter.Nearest)
        spiceShaker = loadTex("sprites/prop_spice_shaker.png", Texture.TextureFilter.Nearest)

        milkshake = loadTex("sprites/pickup_milkshake.png", Texture.TextureFilter.Nearest)
        fries = loadTex("sprites/pickup_fries.png", Texture.TextureFilter.Nearest)
        sundae = loadTex("sprites/pickup_sundae.png", Texture.TextureFilter.Nearest)
        pie = loadTex("sprites/pickup_pie.png", Texture.TextureFilter.Nearest)

        ingredientSlices[IngredientKind.BUN_TOP] = sliceQuarters(bunTop)
        ingredientSlices[IngredientKind.LETTUCE] = sliceQuarters(lettuce)
        ingredientSlices[IngredientKind.PATY] = sliceQuarters(patty)
        ingredientSlices[IngredientKind.CHEDDAR] = sliceQuarters(cheddar)
        ingredientSlices[IngredientKind.TOMATO] = sliceQuarters(tomato)
        ingredientSlices[IngredientKind.BUN_BOTTOM] = sliceQuarters(bunBottom)
    }

    private fun loadTex(path: String, filter: Texture.TextureFilter): Texture {
        val tex = Texture(Gdx.files.internal(path))
        tex.setFilter(filter, filter)
        allTextures.add(tex)
        return tex
    }

    private fun sliceQuarters(tex: Texture): Array<TextureRegion> {
        val w = tex.width
        val h = tex.height
        val qw = w / 4
        return Array(4) { i ->
            val x0 = i * qw
            val segW = if (i == 3) w - x0 else qw
            TextureRegion(tex, x0, 0, segW, h)
        }
    }

    fun ingredientSlice(kind: IngredientKind, segIdx: Int): TextureRegion =
        ingredientSlices[kind]!![segIdx]

    fun ingredientTexture(kind: IngredientKind): Texture = when (kind) {
        IngredientKind.BUN_TOP -> bunTop
        IngredientKind.LETTUCE -> lettuce
        IngredientKind.PATY -> patty
        IngredientKind.CHEDDAR -> cheddar
        IngredientKind.TOMATO -> tomato
        IngredientKind.BUN_BOTTOM -> bunBottom
    }

    fun enemyTexture(kind: EnemyKind, frame2: Boolean): Texture = when (kind) {
        EnemyKind.PRETZEL -> if (frame2) pretzel2 else pretzel1
        EnemyKind.CHILI -> if (frame2) chili2 else chili1
        EnemyKind.ONION -> if (frame2) onion2 else onion1
        EnemyKind.MUSTARD -> if (frame2) mustard2 else mustard1
    }

    fun bonusTexture(kind: BonusKind): Texture = when (kind) {
        BonusKind.MILKSHAKE -> milkshake
        BonusKind.FRIES -> fries
        BonusKind.SUNDAE -> sundae
        BonusKind.PIE -> pie
    }

    fun dispose() {
        for (i in allTextures.indices) {
            allTextures[i].dispose()
        }
        allTextures.clear()
        ingredientSlices.clear()
    }
}
