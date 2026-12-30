package cz.hity.app

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.sin

/** Všechny souřadnice obalu jsou v procentech velikosti pole. */
class SkinArt(val skin: GameSkin) {
    val font = skin.font()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = RectF(-45f, -45f, 45f, 45f)

    fun table(c: Canvas, width: Int, height: Int, space: RectF, phase: Float, level: Float) {
        p.color = skin.paper
        p.alpha = when (skin) {
            GameSkin.MINIMAL -> 145
            GameSkin.VINYL -> 95
            else -> 64
        }
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p)
        val r = minOf(space.height(), width * .42f) * .44f
        if (r < 1f) return
        c.save()
        c.clipRect(space)
        for (side in 0..1) {
            c.save()
            c.translate(if (side == 0) 0f else width.toFloat(), space.centerY())
            if (side == 1) c.scale(-1f, 1f)
            if (skin == GameSkin.NEON) {
                for (i in 0..12) {
                    val x = r * (.22f + i * .085f)
                    val h = r * (.08f + (.14f + level * .32f) * (1f + sin(phase * .06f + i)))
                    p.color = if (i < 6) skin.second else skin.accent
                    p.alpha = 155
                    c.drawRect(x, -h, x + r * .05f, h, p)
                }
            } else {
                p.style = Paint.Style.STROKE
                val retro = skin == GameSkin.VINYL
                p.strokeWidth = r * (if (retro) .086f else .009f)
                c.rotate(phase * .18f)
                for (i in 0 until (if (retro) 3 else 14)) {
                    val radius = r * (.42f + i * (if (retro) .104f else .036f))
                    p.color = if (!retro) skin.ink else when (i) { 0 -> skin.second; 1 -> YELLOW; else -> skin.accent }
                    p.alpha = if (retro) 175 else 58
                    c.drawArc(-radius, -radius, radius, radius, -70f, 295f, false, p)
                }
                p.style = Paint.Style.FILL
            }
            c.restore()
        }
        c.restore()
    }

    fun sleeve(c: Canvas, size: Float, year: Int?, phase: Float) {
        c.save()
        c.scale(size / 100, size / 100)
        val edge = if (year == null || year % 2 == 0) skin.accent else skin.second
        val radius = if (skin == GameSkin.MINIMAL) 9f else 5f
        p.color = skin.paper
        c.drawRoundRect(bounds, radius, radius, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        p.color = edge
        c.drawRoundRect(bounds, radius, radius, p)
        when (skin) {
            GameSkin.VINYL -> {
                if (year == null) {
                    p.style = Paint.Style.FILL
                    p.color = skin.ink
                    c.drawCircle(0f, 0f, 39f, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 1f
                    for (i in 0..5) {
                        p.color = if (i < 3) skin.accent else skin.second
                        val r = 24f + 2.5f * i
                        c.drawArc(-r, -r, r, r, phase + 21f * i, 280f, false, p)
                    }
                } else {
                    p.strokeWidth = 3f
                    for (i in -1..1) {
                        p.color = when (i) { -1 -> skin.accent; 0 -> YELLOW; else -> skin.second }
                        val y = i * 4f
                        c.drawLine(-43f, y + 4f, -34f, y - 4f, p)
                        c.drawLine(34f, y + 4f, 43f, y - 4f, p)
                    }
                }
            }
            GameSkin.NEON -> {
                for (i in 0..2) {
                    p.color = skin.second
                    val d = 10f + i * 5f
                    c.drawLine(-44f, -44f + d, -44f + d, -44f, p)
                    p.color = skin.accent
                    c.drawLine(44f, 44f - d, 44f - d, 44f, p)
                }
            }
            GameSkin.MINIMAL -> {
                p.style = Paint.Style.FILL
                p.color = skin.accent
                c.drawCircle(0f, if (year == null) 0f else 3f, if (year == null) 28f else 14f, p)
            }
            GameSkin.ORIGINAL -> Unit
        }
        p.style = Paint.Style.FILL
        if (year == null) {
            p.textAlign = Paint.Align.CENTER
            p.typeface = font
            p.textSize = 49f
            p.color = if (skin == GameSkin.VINYL) skin.paper else skin.ink
            c.drawText("?", 0f, 17f, p)
        }
        c.restore()
    }

    fun coin(c: Canvas, x: Float, y: Float, r: Float, spin: Float, faint: Boolean) {
        c.save()
        c.translate(x, y)
        c.scale(spin, 1f)
        p.color = skin.panel
        p.alpha = if (faint) 90 else 255
        c.drawCircle(0f, 0f, r, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = r * .14f
        p.color = if (skin == GameSkin.VINYL) YELLOW else skin.accent
        p.alpha = if (faint) 100 else 255
        c.drawCircle(0f, 0f, r * .91f, p)
        p.style = Paint.Style.FILL
        if (!faint) {
            c.drawCircle(0f, 0f, r * .52f, p)
            p.color = skin.panel
            c.drawCircle(0f, 0f, r * .15f, p)
        }
        c.restore()
    }
}
