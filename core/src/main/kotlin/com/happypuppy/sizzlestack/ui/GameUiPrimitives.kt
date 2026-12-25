package com.happypuppy.sizzlestack.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer

data class HitRect(
    var x: Float = 0f,
    var y: Float = 0f,
    var w: Float = 0f,
    var h: Float = 0f,
) {
    fun set(nx: Float, ny: Float, nw: Float, nh: Float): HitRect {
        x = nx; y = ny; w = nw; h = nh
        return this
    }

    fun contains(px: Float, py: Float): Boolean =
        px >= x && px <= x + w && py >= y && py <= y + h
}

object GameUiPrimitives {
    fun enableAlphaBlend() {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun drawRoundedRectFilled(
        shapes: ShapeRenderer,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        radius: Float,
        color: Color,
    ) {
        val r = radius.coerceAtMost(minOf(w, h) * 0.5f)
        shapes.color = color
        shapes.rect(x + r, y, w - 2f * r, h)
        shapes.rect(x, y + r, r, h - 2f * r)
        shapes.rect(x + w - r, y + r, r, h - 2f * r)
        if (r > 0.5f) {
            shapes.circle(x + r, y + r, r, 14)
            shapes.circle(x + w - r, y + r, r, 14)
            shapes.circle(x + r, y + h - r, r, 14)
            shapes.circle(x + w - r, y + h - r, r, 14)
        }
    }

    fun drawButtonFilled(
        shapes: ShapeRenderer,
        rect: HitRect,
        bg: Color,
        border: Color? = null,
        radius: Float = 12f,
    ) {
        if (border != null) {
            drawRoundedRectFilled(shapes, rect.x - 1.5f, rect.y - 1.5f, rect.w + 3f, rect.h + 3f, radius + 1.5f, border)
        }
        drawRoundedRectFilled(shapes, rect.x, rect.y, rect.w, rect.h, radius, bg)
    }

    fun drawModalBackdropAndCard(
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        card: HitRect,
        accentBorder: Color = SizzleTheme.ACCENT_PRIMARY,
    ) {
        enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = SizzleTheme.SCRIM_MODAL
        shapes.rect(leftX, bottomY, worldW, worldH)
        drawRoundedRectFilled(shapes, card.x - 2f, card.y - 2f, card.w + 4f, card.h + 4f, 18f, accentBorder)
        drawRoundedRectFilled(shapes, card.x, card.y, card.w, card.h, 16f, SizzleTheme.SURFACE_CARD)
        shapes.end()
    }

    fun drawCenteredText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        cx: Float,
        cy: Float,
        scale: Float = 1f,
        color: Color = SizzleTheme.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, cx - layout.width * 0.5f, cy + font.capHeight * 0.5f)
    }

    fun drawLeftText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        leftX: Float,
        cy: Float,
        scale: Float = 1f,
        color: Color = SizzleTheme.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, leftX, cy + font.capHeight * 0.5f)
    }

    fun drawRightText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        rightX: Float,
        cy: Float,
        scale: Float = 1f,
        color: Color = SizzleTheme.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, rightX - layout.width, cy + font.capHeight * 0.5f)
    }

    /** Geometric icons (Icons Over Text standard, crisp at any DPI, zero extra textures). */
    fun drawPauseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        val barW = size * 0.24f
        val barH = size * 0.72f
        val gap = size * 0.16f
        shapes.color = color
        shapes.rect(cx - gap - barW, cy - barH * 0.5f, barW, barH)
        shapes.rect(cx + gap, cy - barH * 0.5f, barW, barH)
    }

    fun drawPlayIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        val half = size * 0.4f
        shapes.color = color
        shapes.triangle(cx - half * 0.75f, cy - half, cx - half * 0.75f, cy + half, cx + half, cy)
    }

    fun drawSpeakerIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, muted: Boolean, color: Color) {
        shapes.color = color
        val s = size * 0.45f
        shapes.rect(cx - s * 0.85f, cy - s * 0.35f, s * 0.5f, s * 0.7f)
        shapes.triangle(cx - s * 0.4f, cy - s * 0.35f, cx - s * 0.4f, cy + s * 0.35f, cx + s * 0.25f, cy + s * 0.8f)
        shapes.triangle(cx - s * 0.4f, cy - s * 0.35f, cx + s * 0.25f, cy + s * 0.8f, cx + s * 0.25f, cy - s * 0.8f)
        if (muted) {
            shapes.color = SizzleTheme.ACCENT_DANGER
            shapes.rectLine(cx + s * 0.4f, cy - s * 0.45f, cx + s * 1.0f, cy + s * 0.45f, 3f)
            shapes.rectLine(cx + s * 0.4f, cy + s * 0.45f, cx + s * 1.0f, cy - s * 0.45f, 3f)
        } else {
            shapes.rectLine(cx + s * 0.55f, cy - s * 0.42f, cx + s * 0.85f, cy, 2.5f)
            shapes.rectLine(cx + s * 0.85f, cy, cx + s * 0.55f, cy + s * 0.42f, 2.5f)
        }
    }

    fun drawMusicNoteIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, muted: Boolean, color: Color) {
        val s = size * 0.45f
        shapes.color = color
        // Beamed eighth-note pair
        shapes.circle(cx - s * 0.44f, cy - s * 0.48f, s * 0.28f, 12)
        shapes.circle(cx + s * 0.34f, cy - s * 0.34f, s * 0.28f, 12)
        shapes.rect(cx - s * 0.28f, cy - s * 0.45f, s * 0.16f, s * 1.02f)
        shapes.rect(cx + s * 0.50f, cy - s * 0.31f, s * 0.16f, s * 1.02f)
        shapes.rectLine(cx - s * 0.28f, cy + s * 0.55f, cx + s * 0.66f, cy + s * 0.69f, s * 0.24f)
        if (muted) {
            shapes.color = SizzleTheme.ACCENT_DANGER
            shapes.rectLine(cx - s * 0.78f, cy + s * 0.76f, cx + s * 0.78f, cy - s * 0.72f, 3f)
        }
    }

    fun drawHapticsIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, muted: Boolean, color: Color) {
        val s = size * 0.45f
        val phoneW = s * 0.82f
        val phoneH = s * 1.44f
        shapes.color = color
        drawRoundedRectFilled(shapes, cx - phoneW * 0.5f, cy - phoneH * 0.5f, phoneW, phoneH, s * 0.16f, color)
        drawRoundedRectFilled(
            shapes,
            cx - phoneW * 0.32f,
            cy - phoneH * 0.36f,
            phoneW * 0.64f,
            phoneH * 0.72f,
            s * 0.08f,
            SizzleTheme.SURFACE_ELEVATED,
        )
        shapes.color = color
        if (!muted) {
            shapes.rectLine(cx - s * 0.68f, cy - s * 0.46f, cx - s * 0.68f, cy + s * 0.46f, 2.5f)
            shapes.rectLine(cx + s * 0.68f, cy - s * 0.46f, cx + s * 0.68f, cy + s * 0.46f, 2.5f)
            shapes.rectLine(cx - s * 1.02f, cy - s * 0.24f, cx - s * 1.02f, cy + s * 0.24f, 2.5f)
            shapes.rectLine(cx + s * 1.02f, cy - s * 0.24f, cx + s * 1.02f, cy + s * 0.24f, 2.5f)
        } else {
            shapes.color = SizzleTheme.ACCENT_DANGER
            shapes.rectLine(cx - s * 0.78f, cy + s * 0.74f, cx + s * 0.78f, cy - s * 0.74f, 3f)
        }
    }

    fun drawMotionIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, reduced: Boolean, color: Color) {
        val s = size * 0.45f
        shapes.color = color
        if (reduced) {
            shapes.circle(cx, cy, s * 0.44f, 12)
            shapes.color = SizzleTheme.SURFACE_ELEVATED
            shapes.circle(cx, cy, s * 0.20f, 10)
            shapes.color = color
            shapes.rectLine(cx - s * 0.85f, cy, cx - s * 0.56f, cy, 2.5f)
            shapes.rectLine(cx + s * 0.56f, cy, cx + s * 0.85f, cy, 2.5f)
        } else {
            shapes.circle(cx + s * 0.30f, cy, s * 0.44f, 12)
            shapes.rectLine(cx - s * 0.82f, cy + s * 0.32f, cx - s * 0.26f, cy + s * 0.32f, 2.5f)
            shapes.rectLine(cx - s * 0.96f, cy, cx - s * 0.28f, cy, 2.5f)
            shapes.rectLine(cx - s * 0.70f, cy - s * 0.32f, cx - s * 0.26f, cy - s * 0.32f, 2.5f)
        }
    }

    fun drawChefHatIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        val r = size * 0.28f
        shapes.color = color
        shapes.rect(cx - r * 1.15f, cy - r * 1.1f, r * 2.3f, r * 0.85f)
        shapes.circle(cx - r * 0.6f, cy + r * 0.1f, r * 0.75f, 10)
        shapes.circle(cx, cy + r * 0.4f, r * 0.85f, 10)
        shapes.circle(cx + r * 0.6f, cy + r * 0.1f, r * 0.75f, 10)
    }

    fun drawArrowIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, dir: Int, color: Color) {
        // 0=UP, 1=DOWN, 2=LEFT, 3=RIGHT
        val h = size * 0.42f
        shapes.color = color
        when (dir) {
            0 -> shapes.triangle(cx - h, cy - h * 0.5f, cx + h, cy - h * 0.5f, cx, cy + h * 0.85f)
            1 -> shapes.triangle(cx - h, cy + h * 0.5f, cx + h, cy + h * 0.5f, cx, cy - h * 0.85f)
            2 -> shapes.triangle(cx + h * 0.5f, cy - h, cx + h * 0.5f, cy + h, cx - h * 0.85f, cy)
            else -> shapes.triangle(cx - h * 0.5f, cy - h, cx - h * 0.5f, cy + h, cx + h * 0.85f, cy)
        }
    }

    fun drawGearIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        val outer = size * 0.46f
        val inner = size * 0.26f
        shapes.color = color
        for (i in 0 until 6) {
            val angle = i * 60f * (Math.PI.toFloat() / 180f)
            val tx = cx + kotlin.math.cos(angle) * outer * 0.72f
            val ty = cy + kotlin.math.sin(angle) * outer * 0.72f
            shapes.circle(tx, ty, size * 0.14f, 8)
        }
        shapes.circle(cx, cy, inner * 1.15f, 12)
        shapes.color = SizzleTheme.SURFACE_ELEVATED
        shapes.circle(cx, cy, inner * 0.58f, 10)
    }

    fun drawRestartIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        size: Float,
        color: Color,
        bgCutout: Color = SizzleTheme.SURFACE_ELEVATED,
    ) {
        val r = size * 0.36f
        shapes.color = color
        shapes.circle(cx, cy, r, 14)
        shapes.color = bgCutout
        shapes.circle(cx, cy, r * 0.62f, 12)
        shapes.rect(cx - r * 0.15f, cy, r * 1.1f, r * 1.1f)
        shapes.color = color
        shapes.triangle(cx + r * 0.15f, cy + r * 0.9f, cx + r * 0.95f, cy + r * 0.35f, cx + r * 0.15f, cy + r * 0.2f)
    }

    fun drawInfoIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        size: Float,
        color: Color,
        bgCutout: Color = SizzleTheme.SURFACE_ELEVATED,
    ) {
        val r = size * 0.48f
        shapes.color = color
        shapes.circle(cx, cy, r, 20)
        shapes.color = bgCutout
        shapes.circle(cx, cy, r * 0.78f, 18)
        shapes.color = color
        shapes.circle(cx, cy + r * 0.40f, r * 0.15f, 10)
        drawRoundedRectFilled(
            shapes,
            cx - r * 0.13f,
            cy - r * 0.52f,
            r * 0.26f,
            r * 0.70f,
            r * 0.11f,
            color,
        )
    }

    fun drawBackArrowIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        val s = size * 0.44f
        val thick = (size * 0.13f).coerceAtLeast(2.2f)
        shapes.color = color
        drawThickLine(shapes, cx - s * 0.68f, cy, cx + s * 0.88f, cy, thick)
        drawThickLine(shapes, cx - s * 0.82f, cy, cx - s * 0.08f, cy + s * 0.68f, thick)
        drawThickLine(shapes, cx - s * 0.82f, cy, cx - s * 0.08f, cy - s * 0.68f, thick)
        shapes.circle(cx - s * 0.82f, cy, thick * 0.5f, 8)
        shapes.circle(cx + s * 0.88f, cy, thick * 0.5f, 8)
    }

    fun drawHomeIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        size: Float,
        color: Color,
        bgCutout: Color = SizzleTheme.SURFACE_ELEVATED,
    ) {
        val s = size * 0.46f
        shapes.color = color
        // Gabled roof
        shapes.triangle(
            cx - s * 1.12f, cy + s * 0.04f,
            cx + s * 1.12f, cy + s * 0.04f,
            cx, cy + s * 0.98f,
        )
        // House body
        drawRoundedRectFilled(
            shapes,
            cx - s * 0.78f,
            cy - s * 0.88f,
            s * 1.56f,
            s * 1.02f,
            s * 0.16f,
            color,
        )
        // Recessed doorway cutout
        drawRoundedRectFilled(
            shapes,
            cx - s * 0.26f,
            cy - s * 0.90f,
            s * 0.52f,
            s * 0.62f,
            s * 0.11f,
            bgCutout,
        )
    }

    fun drawCloseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        val d = size * 0.32f
        val thick = (size * 0.13f).coerceAtLeast(2.2f)
        shapes.color = color
        drawThickLine(shapes, cx - d, cy - d, cx + d, cy + d, thick)
        drawThickLine(shapes, cx - d, cy + d, cx + d, cy - d, thick)
        shapes.circle(cx - d, cy - d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx - d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy - d, thick * 0.5f, 8)
    }

    private fun drawThickLine(shapes: ShapeRenderer, x1: Float, y1: Float, x2: Float, y2: Float, thickness: Float) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = kotlin.math.sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val nx = -dy / len * (thickness * 0.5f)
        val ny = dx / len * (thickness * 0.5f)
        shapes.triangle(x1 - nx, y1 - ny, x1 + nx, y1 + ny, x2 + nx, y2 + ny)
        shapes.triangle(x1 - nx, y1 - ny, x2 + nx, y2 + ny, x2 - nx, y2 - ny)
    }
}
