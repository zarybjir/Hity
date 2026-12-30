package cz.hity.app

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.sin

/** Všechny souřadnice obalu jsou v procentech velikosti pole. */
class Sleeves(val look: Look) {
    val font = look.font()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = RectF(-45f, -45f, 45f, 45f)

    fun table(c: Canvas, width: Int, height: Int, space: RectF, phase: Float, level: Float) {
        p.color = look.paper
        p.alpha = when (look) {
            Look.MINIMAL -> 145
            Look.VINYL -> 95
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
            if (look == Look.NEON) {
                for (i in 0..12) {
                    val x = r * (.22f + i * .085f)
                    val h = r * (.08f + (.14f + level * .32f) * (1f + sin(phase * .06f + i)))
                    p.color = if (i < 6) look.second else look.accent
                    p.alpha = 155
                    c.drawRect(x, -h, x + r * .05f, h, p)
                }
            } else {
                p.style = Paint.Style.STROKE
                val retro = look == Look.VINYL
                p.strokeWidth = r * (if (retro) .086f else .009f)
                c.rotate(phase * .18f)
                for (i in 0 until (if (retro) 3 else 14)) {
                    val radius = r * (.42f + i * (if (retro) .104f else .036f))
                    p.color = if (!retro) look.ink else when (i) { 0 -> look.second; 1 -> YELLOW; else -> look.accent }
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
        val edge = if (year == null || year % 2 == 0) look.accent else look.second
        val radius = if (look == Look.MINIMAL) 9f else 5f
        p.color = look.paper
        c.drawRoundRect(bounds, radius, radius, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        p.color = edge
        c.drawRoundRect(bounds, radius, radius, p)
        when (look) {
            Look.VINYL -> {
                if (year == null) {
                    p.style = Paint.Style.FILL
                    p.color = look.ink
                    c.drawCircle(0f, 0f, 39f, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 1f
                    for (i in 0..5) {
                        p.color = if (i < 3) look.accent else look.second
                        val r = 24f + 2.5f * i
                        c.drawArc(-r, -r, r, r, phase + 21f * i, 280f, false, p)
                    }
                } else {
                    p.strokeWidth = 3f
                    for (i in -1..1) {
                        p.color = when (i) { -1 -> look.accent; 0 -> YELLOW; else -> look.second }
                        val y = i * 4f
                        c.drawLine(-43f, y + 4f, -34f, y - 4f, p)
                        c.drawLine(34f, y + 4f, 43f, y - 4f, p)
                    }
                }
            }
            Look.NEON -> {
                for (i in 0..2) {
                    p.color = look.second
                    val d = 10f + i * 5f
                    c.drawLine(-44f, -44f + d, -44f + d, -44f, p)
                    p.color = look.accent
                    c.drawLine(44f, 44f - d, 44f - d, 44f, p)
                }
            }
            Look.MINIMAL -> {
                p.style = Paint.Style.FILL
                p.color = look.accent
                c.drawCircle(0f, if (year == null) 0f else 3f, if (year == null) 28f else 14f, p)
            }
            Look.ORIGINAL -> Unit
        }
        p.style = Paint.Style.FILL
        if (year == null) {
            p.textAlign = Paint.Align.CENTER
            p.typeface = font
            p.textSize = 49f
            p.color = if (look == Look.VINYL) look.paper else look.ink
            c.drawText("?", 0f, 17f, p)
        }
        c.restore()
    }

    fun coin(c: Canvas, x: Float, y: Float, r: Float, spin: Float, faint: Boolean) {
        c.save()
        c.translate(x, y)
        c.scale(spin, 1f)
        p.color = look.panel
        p.alpha = if (faint) 90 else 255
        c.drawCircle(0f, 0f, r, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = r * .14f
        p.color = if (look == Look.VINYL) YELLOW else look.accent
        p.alpha = if (faint) 100 else 255
        c.drawCircle(0f, 0f, r * .91f, p)
        p.style = Paint.Style.FILL
        if (!faint) {
            c.drawCircle(0f, 0f, r * .52f, p)
            p.color = look.panel
            c.drawCircle(0f, 0f, r * .15f, p)
        }
        c.restore()
    }
}
