package cz.hity.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Zkouška zvuku na stole. Ukazuje jen to, co telefon opravdu naměřil, bez klidného vlnění a bez efektů. Basy, virbl a
 * činel mají vlastní řádek, zachycené údery odtékají od skryté kartičky do stran. Pod nimi je šedě hlasitost.
 */
class Probe(ctx: Context, private val beat: Beat) {
    private val dp = ctx.resources.displayMetrics.density
    private val force = FloatArray(COUNT) // hlasitost po [STEP] s, na začátku nejnovější
    private val blows = Array(3) { FloatArray(COUNT) }
    private var part = 0f
    private val peak = FloatArray(4)
    private val seen = beat.spectrum.counts.clone()
    private val totals = IntArray(3)
    private var heardAt = -10_000L
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val box = RectF()

    private var tune: Tune? = null
    private val found = List(3) { mutableListOf<Float>() } // kdy byl v testovací skladbě zachycený úder

    fun tune() { found.forEach { it.clear() }; tune = Tune() }
    fun quiet() { tune?.stop(); tune = null }

    fun draw(canvas: Canvas, area: RectF, middle: Float, card: Float, dt: Float) {
        val raw = beat.raw
        val tune = tune
        val time = tune?.time() ?: 0f
        if (raw > 0) heardAt = SystemClock.uptimeMillis()
        for (g in 0 until 3) {
            val more = beat.spectrum.counts[g] - seen[g]
            seen[g] += more; totals[g] += more
            if (more > 0 && tune != null) found[g] += time
            peak[g] = max(peak[g], if (raw > 0) beat.spectrum.blows[g] else 0f)
        }
        peak[3] = max(peak[3], raw)
        part += dt
        while (part >= STEP) {
            part -= STEP
            for (g in 0 until 4) { val row = if (g < 3) blows[g] else force; row.copyInto(row, 1, 0, COUNT - 1); row[0] = peak[g]; peak[g] = 0f }
        }
        fill.color = 0xF2060A14.toInt()
        canvas.drawRect(area, fill)

        val x = area.centerX()
        val gap = min(38 * dp, (min(middle - area.top, area.bottom - 34 * dp - middle) - 4 * dp) / 1.5f)
        val lamp = gap * 0.42f
        val near = card / 2 + 12 * dp + lamp
        val from = near + lamp + 6 * dp
        val pitch = (area.width() / 2 - from) / COUNT
        val top = max(force.max(), 0.0005f)
        for (i in 0 until COUNT) for (s in SIDES) {
            val at = x + s * (from + (i + 0.5f) * pitch)
            val v = gap * 1.45f * force[i] / top
            fill.color = 0xFF242B3A.toInt()
            canvas.drawRect(at - pitch * 0.5f, middle - v, at + pitch * 0.5f, middle + v, fill)
            for (g in 0 until 3) {
                val h = max(0.7f * dp, gap * 0.42f * blows[g][i])
                fill.color = COLORS[g]
                canvas.drawRect(at - pitch * 0.4f, middle + (g - 1) * gap - h, at + pitch * 0.4f, middle + (g - 1) * gap + h, fill)
            }
        }
        for (g in 0 until 3) for (s in SIDES) {
            val at = x + s * near; val y = middle + (g - 1) * gap
            val blow = if (raw > 0) min(1f, beat.spectrum.blows[g] * 1.3f) else 0f
            fill.color = 0xFF2A3142.toInt(); canvas.drawCircle(at, y, lamp, fill)
            fill.color = COLORS[g]; fill.alpha = (255 * blow).toInt(); canvas.drawCircle(at, y, lamp, fill)
            words.textSize = lamp * 0.66f; words.color = if (blow > 0.5f) INK else CREAM
            canvas.drawText(NAMES[g], at, y + words.textSize * 0.35f, words)
        }

        val state = when {
            !beat.playing && beat.reads -> "hudba nehraje"
            SystemClock.uptimeMillis() - heardAt > 1000 -> "zvuk nepřichází, " + beat.trouble
            beat.byMic -> "zvuk přichází mikrofonem"
            else -> "zvuk přichází přímo z přehrávače"
        }
        val low = area.bottom
        if (tune == null) {
            line(canvas, x, low - 22 * dp, area.width(), "Zkouška: $state", 15 * dp, CREAM)
            line(canvas, x, low - 7 * dp, area.width(), "Zachyceno: " + NAMES.indices.joinToString { "${NAMES[it]} ${totals[it]}" }, 13 * dp, GREY)
        } else {
            val name = if (tune.over) "konec" else Score.part(time)?.let { "hraje " + it.name } ?: "začíná"
            line(canvas, x, low - 22 * dp, area.width(), "Testovací skladba: $name" + if (raw > 0 || tune.over || time < 1) "" else ", $state", 15 * dp, CREAM)
            line(canvas, x, low - 7 * dp, area.width(), "Zachyceno: " + result(time), 13 * dp, GREY)
        }
    }

    /** Kolik ze zahraných úderů aplikace zachytila a kolik jich ohlásila navíc. */
    private fun result(time: Float): String {
        // Zvuk se čte s malým zpožděním, které je celou skladbu stejné.
        val lag = Score.hits.flatMapIndexed { g, hits -> found[g].mapNotNull { f -> hits.minByOrNull { abs(f - it - 0.06f) }?.let { f - it }?.takeIf { it in -0.12f..0.24f } } }.sorted().let { if (it.isEmpty()) 0f else it[it.size / 2] }
        return NAMES.indices.joinToString { g ->
            val played = Score.hits[g].filter { it + lag < time - 0.1f }
            val left = found[g].toMutableList()
            val ok = played.count { p -> left.firstOrNull { abs(it - lag - p) < 0.07f }?.let { left.remove(it) } == true }
            val extra = left.count { it < time - 0.2f && !(g == 0 && Score.bass(it - lag)) }
            "${NAMES[g]} $ok z ${played.size}" + if (extra > 0) " (navíc $extra)" else ""
        } + if (found.any { it.size > 3 }) ", zpoždění ${(lag * 1000).toInt()} ms" else ""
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
        val NAMES = listOf("basy", "virbl", "činel")
        val COLORS = intArrayOf(YELLOW, 0xFFFF5C93.toInt(), 0xFF39D0C8.toInt())
        const val GREY = 0xFFB9C2D0.toInt()
    }
}
