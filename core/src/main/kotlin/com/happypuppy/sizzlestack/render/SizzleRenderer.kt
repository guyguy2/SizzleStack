package com.happypuppy.sizzlestack.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.sizzlestack.sim.EnemyEntity
import com.happypuppy.sizzlestack.sim.EnemyState
import com.happypuppy.sizzlestack.sim.IngredientState
import com.happypuppy.sizzlestack.sim.ScorePopup
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.SizzleEngine
import com.happypuppy.sizzlestack.ui.GameUiPrimitives
import com.happypuppy.sizzlestack.ui.SizzleTheme
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Zero-allocation 16-bit diner renderer.
 * Strict painter's order: Backdrop -> Stage Geometry -> Sprites -> FX Shapes -> Popups.
 */
class SizzleRenderer(
    private val sprites: SizzleSprites,
) {
    private val tmpColor = Color()
    private val popupPool = Array(20) { ScorePopup() }
    private var shakeTrauma: Float = 0f
    private var shakeOffsetX: Float = 0f
    private var shakeOffsetY: Float = 0f
    private var timeSec: Float = 0f

    fun triggerShake(trauma: Float, reducedMotion: Boolean) {
        if (reducedMotion) return
        shakeTrauma = (shakeTrauma + trauma).coerceAtMost(0.85f)
    }

    fun spawnPopup(x: Float, y: Float, text: String, highlight: Boolean) {
        for (i in popupPool.indices) {
            val p = popupPool[i]
            if (!p.active) {
                p.active = true
                p.x = x
                p.y = y
                p.text = text
                p.timer = 0f
                p.duration = if (highlight) 1.05f else 0.75f
                p.isHighlight = highlight
                return
            }
        }
    }

    fun updateFx(dt: Float, reducedMotion: Boolean) {
        timeSec += dt
        if (shakeTrauma > 0f) {
            shakeTrauma = (shakeTrauma - dt * 2.1f).coerceAtLeast(0f)
            if (reducedMotion) {
                shakeOffsetX = 0f
                shakeOffsetY = 0f
            } else {
                val mag = shakeTrauma * shakeTrauma * 9f
                shakeOffsetX = sin(timeSec * 57f) * mag
                shakeOffsetY = cos(timeSec * 63f) * mag
            }
        } else {
            shakeOffsetX = 0f
            shakeOffsetY = 0f
        }

        for (i in popupPool.indices) {
            val p = popupPool[i]
            if (!p.active) continue
            p.timer += dt
            p.y += dt * 38f
            if (p.timer >= p.duration) {
                p.active = false
            }
        }
    }

    fun renderWorld(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        layout: GlyphLayout,
        engine: SizzleEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        reducedMotion: Boolean = engine.settings.reducedMotion,
    ) {
        val stage = engine.currentStage
        val sx = shakeOffsetX
        val sy = shakeOffsetY

        // 1. Cover-aspect Diner Backdrop (no black pillarboxes on tall/wide screens)
        val bg = if (stage.isMidnightTheme) sprites.bgMidnight else sprites.bgDay
        val scale = max(worldW / bg.width.toFloat(), worldH / bg.height.toFloat())
        val drawW = bg.width * scale
        val drawH = bg.height * scale
        batch.begin()
        batch.setColor(0.95f, 0.95f, 0.98f, 1f)
        batch.draw(bg, leftX + (worldW - drawW) * 0.5f, bottomY + (worldH - drawH) * 0.5f, drawW, drawH)
        batch.setColor(1f, 1f, 1f, 1f)
        batch.end()

        // 2. Stage geometry: subtle playfield contrast backplate, brass ladders, steel-teal girders, spawn doors
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Subtle dark playfield frame tint so sprites pop cleanly
        tmpColor.set(0.03f, 0.05f, 0.11f, 0.42f)
        shapes.color = tmpColor
        shapes.rect(SizzleConstants.PLAYFIELD_LEFT, SizzleConstants.PLAYFIELD_BOTTOM, 520f, 672f)

        // Serving plate bay counter line
        shapes.color = SizzleTheme.GIRDER_DARK
        shapes.rect(SizzleConstants.PLAYFIELD_LEFT, SizzleConstants.PLATE_FLOOR_Y - 14f + sy, 520f, 10f)
        shapes.color = SizzleTheme.ACCENT_PRIMARY
        shapes.rect(SizzleConstants.PLAYFIELD_LEFT, SizzleConstants.PLATE_FLOOR_Y - 5f + sy, 520f, 2f)

        // Spawn doors along kitchen edges
        for (i in stage.spawnDoors.indices) {
            val d = stage.spawnDoors[i]
            val dx = (if (d.facesRight) d.x - 16f else d.x - 6f) + sx
            val dy = d.y + 2f + sy
            shapes.color = SizzleTheme.SURFACE_CARD
            shapes.rect(dx, dy, 22f, 38f)
            shapes.color = SizzleTheme.BORDER_SUBTLE
            shapes.rect(dx + 2f, dy + 2f, 18f, 34f)
            // Telegraph flash when enemy is about to emerge
            var telegraphing = false
            for (ei in engine.enemies.indices) {
                val e = engine.enemies[ei]
                if (e.state == EnemyState.TELEGRAPHING && e.spawnDoorIndex == i) {
                    telegraphing = true
                    break
                }
            }
            if (telegraphing) {
                val pulse = if (reducedMotion) 0.72f else 0.55f + 0.45f * sin(timeSec * 18f)
                tmpColor.set(0.96f, 0.62f, 0.04f, pulse)
                shapes.color = tmpColor
                shapes.rect(dx + 2f, dy + 2f, 18f, 34f)
            }
        }

        // Brass Ladders (drawn behind girders at rail tops for crisp layering)
        for (i in stage.ladders.indices) {
            val l = stage.ladders[i]
            val lx = l.x + sx
            val bot = l.bottomY + sy
            val top = l.topY + sy
            val h = top - bot
            val halfW = 10f
            // Rails
            shapes.color = SizzleTheme.LADDER_SHADOW
            shapes.rect(lx - halfW - 1f, bot, 5f, h)
            shapes.rect(lx + halfW - 4f, bot, 5f, h)
            shapes.color = SizzleTheme.LADDER_BRASS
            shapes.rect(lx - halfW, bot, 3f, h)
            shapes.rect(lx + halfW - 3f, bot, 3f, h)
            // Rungs every 16 u
            var ry = bot + 10f
            while (ry < top - 4f) {
                shapes.color = SizzleTheme.LADDER_SHADOW
                shapes.rect(lx - halfW + 1f, ry - 1f, halfW * 2f - 2f, 4f)
                shapes.color = SizzleTheme.LADDER_HIGHLIGHT
                shapes.rect(lx - halfW + 2f, ry, halfW * 2f - 4f, 2f)
                ry += 16f
            }
        }

        // Steel-Teal Prep Catwalk Girders (#38BDF8 top rim)
        for (i in stage.floors.indices) {
            val f = stage.floors[i]
            val fx = f.xStart + sx
            val fy = f.y + sy
            val fw = f.xEnd - f.xStart
            shapes.color = SizzleTheme.GIRDER_DARK
            shapes.rect(fx, fy - 11f, fw, 11f)
            shapes.color = SizzleTheme.GIRDER_MID
            shapes.rect(fx, fy - 8f, fw, 6f)
            shapes.color = SizzleTheme.GIRDER_RIM
            shapes.rect(fx, fy - 2f, fw, 2.5f)
            // Rivet highlights
            shapes.color = SizzleTheme.GIRDER_RIM
            var rx = fx + 12f
            while (rx < fx + fw - 8f) {
                shapes.circle(rx, fy - 6.5f, 1.4f, 6)
                rx += 24f
            }
        }

        shapes.end()

        // 3. Sprite Pass: Plates, Burger Ingredients (4-quarter UV dip!), Bonus Pickups, Enemies, Chef Benny
        batch.begin()

        // Serving Plates
        for (c in stage.columnXs.indices) {
            val px = stage.columnXs[c] + sx
            val plateW = if (stage.burgerCount == 5) 82f else 98f
            val plateH = plateW * (sprites.plate.height.toFloat() / sprites.plate.width.toFloat())
            batch.draw(sprites.plate, px - plateW * 0.5f, SizzleConstants.PLATE_FLOOR_Y - 12f + sy, plateW, plateH)
        }

        // Burger Ingredients
        for (i in engine.ingredients.indices) {
            val ing = engine.ingredients[i]
            val fullTex = sprites.ingredientTexture(ing.kind)
            val aspect = fullTex.height.toFloat() / fullTex.width.toFloat()
            val drawWidth = ing.width
            val drawHeight = (drawWidth * aspect).coerceIn(14f, 28f)
            val baseX = ing.x - drawWidth * 0.5f + sx

            // Landing squash-and-stretch bounce
            val squashY = if (ing.bounceTimer > 0f && !reducedMotion) {
                1f - sin(ing.bounceTimer * 28f) * 0.16f
            } else {
                1f
            }
            val finalH = drawHeight * squashY

            if (ing.state == IngredientState.RESTING) {
                val segW = drawWidth / 4f
                for (seg in 0 until 4) {
                    val region = sprites.ingredientSlice(ing.kind, seg)
                    val dip = if (ing.segmentsStepped[seg]) -SizzleConstants.SEGMENT_DIP_Y else 0f
                    batch.draw(region, baseX + seg * segW, ing.y + 1f + dip + sy, segW + 0.5f, finalH)
                }
            } else {
                val yOffset = if (ing.state == IngredientState.PLATED) -2f else 0f
                batch.draw(fullTex, baseX, ing.y + yOffset + sy, drawWidth, finalH)
            }
        }

        // Bonus Pickup
        if (engine.bonusPickup.active) {
            val bp = engine.bonusPickup
            val tex = sprites.bonusTexture(bp.kind)
            val blink = !reducedMotion && bp.timer < 3.0f && (timeSec * 12f).toInt() % 2 == 0
            if (!blink) {
                val bob = if (reducedMotion) 0f else sin(timeSec * 6f) * 3f
                val h = 34f
                val w = h * (tex.width.toFloat() / tex.height.toFloat())
                if (reducedMotion && bp.timer < 3.0f) {
                    batch.setColor(1f, 1f, 1f, 0.65f)
                }
                batch.draw(tex, bp.x - w * 0.5f + sx, bp.y + 4f + bob + sy, w, h)
                if (reducedMotion && bp.timer < 3.0f) {
                    batch.setColor(1f, 1f, 1f, 1f)
                }
            }
        }

        // Enemies
        for (i in engine.enemies.indices) {
            val e = engine.enemies[i]
            drawEnemy(batch, e, sx, sy, reducedMotion)
        }

        // Chef Benny
        val chef = engine.chef
        val invulnBlink = !reducedMotion && chef.invulnTimer > 0f && (timeSec * 16f).toInt() % 2 == 0
        if (!invulnBlink) {
            val chefTex = when {
                chef.puffAnimTimer > 0f -> sprites.chefPuff
                chef.onLadder != null -> if ((chef.walkAnimTime * 9f).toInt() % 2 == 0) sprites.chefClimb1 else sprites.chefClimb2
                chef.moving -> if ((chef.walkAnimTime * 10f).toInt() % 2 == 0) sprites.chefWalk1 else sprites.chefWalk2
                else -> sprites.chefIdle
            }
            val ch = 54f
            val cw = ch * (chefTex.width.toFloat() / chefTex.height.toFloat())
            tmpColor.set(SizzleTheme.apronTint(engine.settings.apronTheme))
            if (reducedMotion && chef.invulnTimer > 0f) {
                tmpColor.a = 0.55f
            }
            batch.color = tmpColor
            val drawX = chef.x - cw * 0.5f + sx
            val drawY = chef.y + sy
            if (chef.spinOutTimer > 0f && !reducedMotion) {
                batch.draw(
                    chefTex,
                    drawX, drawY,
                    cw * 0.5f, ch * 0.5f,
                    cw, ch,
                    1f, 1f,
                    chef.spinOutTimer * 540f,
                    0, 0, chefTex.width, chefTex.height,
                    !chef.facingRight, false,
                )
            } else {
                batch.draw(
                    chefTex,
                    drawX, drawY,
                    cw, ch,
                    0, 0, chefTex.width, chefTex.height,
                    !chef.facingRight && chef.onLadder == null, false,
                )
            }
            batch.setColor(1f, 1f, 1f, 1f)
        }

        batch.end()

        // 4. FX Shape Pass: Cayenne Spice Puff Cloud & Dizzy Stun Stars
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        if (engine.spiceCloud.active) {
            val sc = engine.spiceCloud
            val t = (sc.timer / SizzleConstants.SPICE_CLOUD_SECONDS).coerceIn(0f, 1f)
            val drift = (1f - t) * (if (sc.facingRight) 14f else -14f)
            tmpColor.set(1f, 0.55f, 0.08f, 0.65f * t)
            shapes.color = tmpColor
            shapes.circle(sc.x + drift + sx, sc.y + sy, 22f * (0.7f + 0.4f * (1f - t)), 14)
            tmpColor.set(1f, 0.85f, 0.25f, 0.8f * t)
            shapes.color = tmpColor
            shapes.circle(sc.x + drift * 0.6f + sx - 10f, sc.y + 8f + sy, 13f * t, 12)
            shapes.circle(sc.x + drift * 1.1f + sx + 12f, sc.y - 5f + sy, 11f * t, 12)
            // Pepper speckles
            for (k in 0 until 6) {
                val ang = k * 1.05f + if (reducedMotion) 0f else timeSec * 14f
                val px = sc.x + drift + cos(ang) * 24f * (1f - t * 0.3f) + sx
                val py = sc.y + sin(ang) * 14f + sy
                shapes.color = SizzleTheme.ACCENT_WARN
                shapes.circle(px, py, 2.5f, 6)
            }
        }

        // Dizzy stun stars orbiting stunned enemies (static indicator under reduced motion)
        for (i in engine.enemies.indices) {
            val e = engine.enemies[i]
            if (e.state != EnemyState.STUNNED) continue
            for (s in 0 until 3) {
                val ang = (if (reducedMotion) 0f else timeSec * 6.5f) + s * 2.094f
                val ox = e.x + cos(ang) * 16f + sx
                val oy = e.y + 42f + sin(ang) * 5f + sy
                shapes.color = if (s % 2 == 0) SizzleTheme.ACCENT_WARN else SizzleTheme.TEXT_PRIMARY
                shapes.circle(ox, oy, 3.2f, 6)
            }
        }

        shapes.end()

        // 5. Floating Score Popups
        batch.begin()
        for (i in popupPool.indices) {
            val p = popupPool[i]
            if (!p.active) continue
            val alpha = (1f - p.timer / p.duration).coerceIn(0f, 1f)
            tmpColor.set(if (p.isHighlight) SizzleTheme.ACCENT_WARN else SizzleTheme.TEXT_PRIMARY)
            tmpColor.a = alpha
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, p.text, p.x, p.y,
                scale = if (p.isHighlight) 0.72f else 0.56f,
                color = tmpColor,
            )
        }
        batch.end()
    }

    private fun drawEnemy(
        batch: SpriteBatch,
        e: EnemyEntity,
        sx: Float,
        sy: Float,
        reducedMotion: Boolean,
    ) {
        if (e.state == EnemyState.WAITING_SPAWN || e.state == EnemyState.RESPAWNING || e.state == EnemyState.TELEGRAPHING) {
            return
        }
        val frame2 = (e.walkAnimTime * 8f).toInt() % 2 == 1
        val tex = sprites.enemyTexture(e.kind, frame2)
        val eh = if (e.state == EnemyState.SQUASHED) 16f else 48f
        val ew = if (e.state == EnemyState.SQUASHED) 48f else 48f * (tex.width.toFloat() / tex.height.toFloat())
        val shake = if (e.state == EnemyState.STUNNED && !reducedMotion) sin(timeSec * 30f) * 1.5f else 0f

        if (e.state == EnemyState.STUNNED) {
            batch.setColor(1f, 0.92f, 0.6f, 1f)
        } else if (e.state == EnemyState.RIDING) {
            batch.setColor(1f, 0.78f, 0.78f, 1f)
        } else {
            batch.setColor(1f, 1f, 1f, 1f)
        }

        batch.draw(
            tex,
            e.x - ew * 0.5f + shake + sx,
            e.y + sy,
            ew,
            eh,
            0, 0, tex.width, tex.height,
            !e.facingRight, false,
        )
        batch.setColor(1f, 1f, 1f, 1f)
    }
}
