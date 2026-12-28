package cz.hity.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Zkouška zvuku na stole. Ukazuje jen to, co telefon opravdu naměřil, bez klidného vlnění a bez efektů:
 * od skryté kartičky odtéká do stran naměřená hlasitost, kruhy se rozsvítí při úderu. V tichu zůstane rovná čára.
 */
class Probe(ctx: Context, private val beat: Beat) {
    private val dp = ctx.resources.displayMetrics.density
    private val past = FloatArray(COUNT) // hlasitost po [STEP] s, na začátku nejnovější
    private val hits = BooleanArray(COUNT)
    private var part = 0f
    private var peak = 0f
    private var seen = beat.spectrum.hits
    private var struck = false
    private var total = 0
    private var heardAt = -10_000L
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val box = RectF()

    fun draw(canvas: Canvas, area: RectF, middle: Float, card: Float, dt: Float) {
        val raw = beat.raw
        if (raw > 0) heardAt = SystemClock.uptimeMillis()
        peak = max(peak, raw)
        val now = beat.spectrum.hits
        if (now != seen) { total += now - seen; seen = now; struck = true }
        part += dt
        while (part >= STEP) {
            part -= STEP
            past.copyInto(past, 1, 0, COUNT - 1); hits.copyInto(hits, 1, 0, COUNT - 1)
            past[0] = peak; hits[0] = struck
            peak = raw; struck = false
        }
        fill.color = 0xF2060A14.toInt()
        canvas.drawRect(area, fill)

        // Měřítkem je nejhlasitější místo posledních sekund, jinak by při malé hlasitosti telefonu nebylo nic vidět.
        val top = max(past.max(), 0.0005f)
        val x = area.centerX(); val from = card / 2 + 12 * dp
        val pitch = (area.width() / 2 - from) / COUNT
        val tall = min(middle - area.top, area.bottom - middle) - 8 * dp
        for (i in 0 until COUNT) {
            val v = max(1.5f * dp, tall * (past[i] / top).pow(1.6f))
            fill.color = if (hits[i]) YELLOW else 0xFF39D0C8.toInt()
            for (s in SIDES) { val at = x + s * (from + (i + 0.5f) * pitch); canvas.drawRect(at - pitch * 0.36f, middle - v, at + pitch * 0.36f, middle + v, fill) }
        }
        val blow = if (raw > 0) beat.spectrum.blows[0] else 0f
        // Na výšku jsou vedle kartičky tlačítka, kruhy patří nad ni.
        val narrow = area.width() / 2 - from < 160 * dp
        val lamp = if (narrow) middle - card / 2 - 50 * dp else middle
        for (s in SIDES) {
            val at = x + s * (if (narrow) 40 * dp else from + 34 * dp)
            fill.color = 0xFF060A14.toInt(); canvas.drawCircle(at, lamp, 30 * dp, fill)
            fill.color = 0xFF3A4152.toInt(); canvas.drawCircle(at, lamp, 26 * dp, fill)
            fill.color = YELLOW; fill.alpha = (255 * min(1f, blow * 1.3f)).toInt(); canvas.drawCircle(at, lamp, 26 * dp, fill)
        }

        val state = when {
            !beat.playing && beat.reads -> "hudba nehraje"
            SystemClock.uptimeMillis() - heardAt > 1000 -> "zvuk nepřichází, " + beat.trouble
            beat.byMic -> "zvuk přichází mikrofonem"
            else -> "zvuk přichází přímo z přehrávače"
        }
        line(canvas, x, area.bottom - 22 * dp, area.width(), "Zkouška: $state, úderů $total", 15 * dp, CREAM)
        line(canvas, x, area.bottom - 7 * dp, area.width(), "Vlna ukazuje hlasitost, kruhy údery basů. Při pauze se vlna srovná.", 12 * dp, 0xFFB9C2D0.toInt())
    }

    private fun line(canvas: Canvas, x: Float, y: Float, width: Float, text: String, size: Float, color: Int) {
        words.textSize = size
        words.textSize *= min(1f, (width - 32 * dp) / words.measureText(text))
        val half = words.measureText(text) / 2 + 8 * dp
        fill.color = 0xE6060A14.toInt()
        box.set(x - half, y - size, x + half, y + size * 0.35f)
        canvas.drawRect(box, fill)
        words.color = color
        canvas.drawText(text, x, y, words)
    }

    private companion object {
        const val COUNT = 80
        const val STEP = 0.04f
        val SIDES = intArrayOf(-1, 1)
    }
}
