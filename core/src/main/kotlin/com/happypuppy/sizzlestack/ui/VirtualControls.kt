package com.happypuppy.sizzlestack.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.sizzlestack.render.SizzleSprites
import com.happypuppy.sizzlestack.sim.ControlLayout
import com.happypuppy.sizzlestack.sim.Handedness
import com.happypuppy.sizzlestack.sim.MoveDir
import com.happypuppy.sizzlestack.sim.SizzleConstants
import com.happypuppy.sizzlestack.sim.SizzleSettings
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Pointer-isolated bottom arcade control deck (y = 0..208).
 * Supports 4-way tactile D-pad OR Thumbstick (12% deadzone, 15% diagonal hysteresis),
 * 88 u circular Spice Shaker button, and 1-tap Left/Right Handedness swap.
 */
class VirtualControls {
    private var dpadPointer: Int = -1
    private var puffPointer: Int = -1
    private var currentDir: MoveDir = MoveDir.NONE
    private var puffPressed: Boolean = false
    private var stickKnobX: Float = 0f
    private var stickKnobY: Float = 0f

    var padCenterX: Float = 116f
        private set
    var padCenterY: Float = 104f
        private set
    var padRadius: Float = DEFAULT_PAD_RADIUS
        private set

    var puffCenterX: Float = 434f
        private set
    var puffCenterY: Float = 104f
        private set
    var puffRadius: Float = DEFAULT_PUFF_RADIUS
        private set

    fun updateLayout(
        settings: SizzleSettings,
        bottomSafeInset: Float,
        leftX: Float = 0f,
        bottomY: Float = 0f,
        worldW: Float = SizzleConstants.WORLD_WIDTH,
    ) {
        val safeBottom = bottomY + bottomSafeInset.coerceAtLeast(0f)
        val deckTop = SizzleConstants.DECK_TOP_Y
        val availH = (deckTop - safeBottom).coerceAtLeast(96f)

        // Keep outer visual D-pad ring (padRadius + 4 u) cleanly inside [safeBottom, deckTop].
        padRadius = ((availH * 0.5f) - 6f).coerceIn(MIN_PAD_RADIUS, DEFAULT_PAD_RADIUS)
        puffRadius = ((availH * 0.5f) - 6f).coerceIn(MIN_PUFF_RADIUS, DEFAULT_PUFF_RADIUS)

        val outerPad = padRadius + 4f
        val minCy = safeBottom + outerPad
        val maxCy = deckTop - outerPad
        val cy = if (minCy <= maxCy) {
            ((safeBottom + deckTop) * 0.5f).coerceIn(minCy, maxCy)
        } else {
            (safeBottom + deckTop) * 0.5f
        }
        padCenterY = cy
        puffCenterY = cy

        val rightX = leftX + worldW
        if (settings.handedness == Handedness.LEFT_DPAD) {
            padCenterX = leftX + 116f
            puffCenterX = rightX - 106f
        } else {
            padCenterX = rightX - 116f
            puffCenterX = leftX + 106f
        }
    }

    fun resetPointers() {
        dpadPointer = -1
        puffPointer = -1
        currentDir = MoveDir.NONE
        puffPressed = false
        stickKnobX = 0f
        stickKnobY = 0f
    }

    fun getDirection(): MoveDir = currentDir

    fun onTouchDown(
        pointer: Int,
        wx: Float,
        wy: Float,
        onSpicePuff: () -> Unit,
    ): Boolean {
        val touchTopY = maxOf(SizzleConstants.DECK_TOP_Y + 8f, padCenterY + padRadius + 20f)
        if (wy > touchTopY) return false

        val distPuff = hypot(wx - puffCenterX, wy - puffCenterY)
        if (distPuff <= puffRadius + 18f && puffPointer == -1) {
            puffPointer = pointer
            puffPressed = true
            onSpicePuff()
            return true
        }

        val distPad = hypot(wx - padCenterX, wy - padCenterY)
        if (distPad <= padRadius + 28f && dpadPointer == -1) {
            dpadPointer = pointer
            updateStickDir(wx, wy)
            return true
        }
        return false
    }

    fun onTouchDragged(pointer: Int, wx: Float, wy: Float): Boolean {
        if (pointer == dpadPointer) {
            updateStickDir(wx, wy)
            return true
        }
        return pointer == puffPointer
    }

    fun onTouchUp(pointer: Int): Boolean {
        if (pointer == dpadPointer) {
            dpadPointer = -1
            currentDir = MoveDir.NONE
            stickKnobX = 0f
            stickKnobY = 0f
            return true
        }
        if (pointer == puffPointer) {
            puffPointer = -1
            puffPressed = false
            return true
        }
        return false
    }

    private fun updateStickDir(wx: Float, wy: Float) {
        val dx = wx - padCenterX
        val dy = wy - padCenterY
        val dist = hypot(dx, dy)
        val clamped = dist.coerceAtMost(padRadius * 0.65f)
        if (dist > 0.01f) {
            stickKnobX = (dx / dist) * clamped
            stickKnobY = (dy / dist) * clamped
        }

        // 12% deadzone
        if (dist < padRadius * 0.12f) {
            currentDir = MoveDir.NONE
            return
        }

        // 15% diagonal hysteresis to prevent twitchy corner switching
        val ax = abs(dx)
        val ay = abs(dy)
        val isCurrentlyHoriz = currentDir == MoveDir.LEFT || currentDir == MoveDir.RIGHT
        val isCurrentlyVert = currentDir == MoveDir.UP || currentDir == MoveDir.DOWN
        val bias = 1.15f

        currentDir = when {
            isCurrentlyHoriz && ax * bias >= ay -> if (dx >= 0f) MoveDir.RIGHT else MoveDir.LEFT
            isCurrentlyVert && ay * bias >= ax -> if (dy >= 0f) MoveDir.UP else MoveDir.DOWN
            ax >= ay -> if (dx >= 0f) MoveDir.RIGHT else MoveDir.LEFT
            else -> if (dy >= 0f) MoveDir.UP else MoveDir.DOWN
        }
    }

    fun render(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        sprites: SizzleSprites,
        settings: SizzleSettings,
        spicePuffs: Int,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
    ) {
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Deck surface chrome panel
        shapes.color = SizzleTheme.SURFACE_HUD
        shapes.rect(leftX, bottomY, worldW, SizzleConstants.DECK_TOP_Y - bottomY)
        shapes.color = SizzleTheme.BORDER_CONTROL
        shapes.rect(leftX, SizzleConstants.DECK_TOP_Y - 2f, worldW, 2.5f)

        if (settings.controlLayout == ControlLayout.DPAD) {
            drawDpad(shapes)
        } else {
            drawThumbstick(shapes)
        }

        // 88 u circular Spice Puff button
        val canPuff = spicePuffs > 0
        val ringCol = when {
            !canPuff -> SizzleTheme.BORDER_CONTROL
            puffPressed -> SizzleTheme.TEXT_PRIMARY
            else -> SizzleTheme.ACCENT_WARN
        }
        val fillCol = when {
            !canPuff -> SizzleTheme.SURFACE_ELEVATED
            puffPressed -> SizzleTheme.SPICE_GOLD
            else -> Color(0.24f, 0.14f, 0.06f, 1f)
        }
        shapes.color = ringCol
        shapes.circle(puffCenterX, puffCenterY, puffRadius + 3f, 24)
        shapes.color = fillCol
        shapes.circle(puffCenterX, puffCenterY, puffRadius, 24)

        // Small badge pill for puff count
        val bx = puffCenterX + puffRadius * 0.62f
        val by = puffCenterY + puffRadius * 0.62f
        shapes.color = SizzleTheme.SURFACE_CARD
        shapes.circle(bx, by, 15f, 16)
        shapes.color = if (canPuff) SizzleTheme.ACCENT_WARN else SizzleTheme.BORDER_SUBTLE
        shapes.circle(bx, by, 13f, 16)

        shapes.end()

        batch.begin()
        // Spice Shaker icon inside button
        val shaker = sprites.spiceShaker
        val shH = 50f * (puffRadius / DEFAULT_PUFF_RADIUS)
        val shW = shH * (shaker.width.toFloat() / shaker.height.toFloat())
        batch.setColor(1f, 1f, 1f, if (canPuff) 1f else 0.4f)
        batch.draw(shaker, puffCenterX - shW * 0.5f, puffCenterY - shH * 0.5f, shW, shH)
        batch.setColor(1f, 1f, 1f, 1f)

        val badgeTextColor = if (canPuff) SizzleTheme.BG_CANVAS else SizzleTheme.TEXT_PRIMARY
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "$spicePuffs", bx, by, 0.56f, badgeTextColor,
        )
        batch.end()
    }

    private fun drawDpad(shapes: ShapeRenderer) {
        val scale = padRadius / DEFAULT_PAD_RADIUS
        val arm = 50f * scale
        val thick = 50f * scale
        val half = thick * 0.5f
        val cx = padCenterX
        val cy = padCenterY

        // Soft circular base ring
        shapes.color = Color(0.09f, 0.14f, 0.25f, 0.9f)
        shapes.circle(cx, cy, padRadius + 4f, 28)
        shapes.color = SizzleTheme.BORDER_CONTROL
        shapes.circle(cx, cy, padRadius, 28)
        shapes.color = SizzleTheme.SURFACE_CARD
        shapes.circle(cx, cy, padRadius - 2f, 28)

        // D-pad cross arms
        val upCol = if (currentDir == MoveDir.UP) SizzleTheme.ACCENT_PRIMARY else SizzleTheme.SURFACE_ELEVATED
        val dnCol = if (currentDir == MoveDir.DOWN) SizzleTheme.ACCENT_PRIMARY else SizzleTheme.SURFACE_ELEVATED
        val lfCol = if (currentDir == MoveDir.LEFT) SizzleTheme.ACCENT_PRIMARY else SizzleTheme.SURFACE_ELEVATED
        val rtCol = if (currentDir == MoveDir.RIGHT) SizzleTheme.ACCENT_PRIMARY else SizzleTheme.SURFACE_ELEVATED

        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - half, cy + half * 0.35f, thick, arm, 10f * scale, upCol)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - half, cy - half * 0.35f - arm, thick, arm, 10f * scale, dnCol)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - half * 0.35f - arm, cy - half, arm, thick, 10f * scale, lfCol)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx + half * 0.35f, cy - half, arm, thick, 10f * scale, rtCol)
        shapes.color = SizzleTheme.SURFACE_ELEVATED
        shapes.rect(cx - half, cy - half, thick, thick)

        // Crisp arrow icons
        val arrowOffset = 44f * scale
        val arrowSize = 20f * scale
        GameUiPrimitives.drawArrowIcon(shapes, cx, cy + arrowOffset, arrowSize, 0, if (currentDir == MoveDir.UP) SizzleTheme.BG_CANVAS else SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawArrowIcon(shapes, cx, cy - arrowOffset, arrowSize, 1, if (currentDir == MoveDir.DOWN) SizzleTheme.BG_CANVAS else SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawArrowIcon(shapes, cx - arrowOffset, cy, arrowSize, 2, if (currentDir == MoveDir.LEFT) SizzleTheme.BG_CANVAS else SizzleTheme.TEXT_PRIMARY)
        GameUiPrimitives.drawArrowIcon(shapes, cx + arrowOffset, cy, arrowSize, 3, if (currentDir == MoveDir.RIGHT) SizzleTheme.BG_CANVAS else SizzleTheme.TEXT_PRIMARY)
    }

    private fun drawThumbstick(shapes: ShapeRenderer) {
        val scale = padRadius / DEFAULT_PAD_RADIUS
        val cx = padCenterX
        val cy = padCenterY
        shapes.color = SizzleTheme.BORDER_CONTROL
        shapes.circle(cx, cy, padRadius, 28)
        shapes.color = SizzleTheme.SURFACE_CARD
        shapes.circle(cx, cy, padRadius - 3f, 28)
        shapes.color = if (dpadPointer != -1) SizzleTheme.ACCENT_PRIMARY else SizzleTheme.SURFACE_ELEVATED
        shapes.circle(cx + stickKnobX, cy + stickKnobY, 32f * scale, 20)
        shapes.color = SizzleTheme.TEXT_PRIMARY
        shapes.circle(cx + stickKnobX, cy + stickKnobY, 10f * scale, 14)
    }

    companion object {
        const val DEFAULT_PAD_RADIUS = 78f
        const val MIN_PAD_RADIUS = 46f
        const val DEFAULT_PUFF_RADIUS = 44f
        const val MIN_PUFF_RADIUS = 36f
    }
}
