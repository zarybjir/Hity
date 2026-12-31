package cz.hity.app

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** Jedna raketa. [at] je okamžik výbuchu v sekundách, [x] a [y] místo v podílu stolu, [size] poloměr v podílu výšky. */
class Shell(val at: Float, val x: Float, val y: Float, val size: Float, val kind: Kind, val tint: Int) {
    enum class Kind { SPHERE, WILLOW, RING, CRACKLE, MARK, MINE }
}

/**
 * Fanfára pro vítěze. Zvuk vzniká výpočtem, bez souboru: žestě, tympány, virbl, činely, zvonky a rány ohňostroje.
 * Rakety vybuchují na doby fanfáry, zvuk i obraz proto berou časy ze stejného seznamu [shells].
 */
object Fanfare {
    const val RATE = Score.RATE
    private const val BEAT = 0.44f
    /** Hlavní úder, ve kterém se objeví značka vítěze. */
    const val PEAK = 16 * BEAT
    const val LENGTH = 12.6f
    /** Značka vítěze je po obou stranách, uprostřed bývá tlačítko a kartička. */
    const val SIDE = 0.2f

    val shells: List<Shell> = buildList {
        fun add(beat: Float, x: Float, y: Float, size: Float, kind: Shell.Kind, tint: Int) = add(Shell(beat * BEAT, x, y, size, kind, tint))
        val s = Shell.Kind.SPHERE; val w = Shell.Kind.WILLOW; val r = Shell.Kind.RING; val c = Shell.Kind.CRACKLE; val m = Shell.Kind.MINE
        add(0.05f, 0.04f, 1f, 0.62f, m, 1); add(0.05f, 0.96f, 1f, 0.62f, m, 1)
        add(2f, 0.24f, 0.30f, 0.30f, s, 0); add(3f, 0.77f, 0.26f, 0.30f, s, 2)
        add(4f, 0.50f, 0.20f, 0.26f, r, 1); add(5f, 0.13f, 0.42f, 0.32f, c, 0); add(6f, 0.87f, 0.40f, 0.32f, c, 0); add(7f, 0.36f, 0.24f, 0.30f, s, 3)
        add(8f, 0.66f, 0.30f, 0.30f, r, 0); add(9f, 0.20f, 0.24f, 0.36f, w, 1); add(10f, 0.82f, 0.24f, 0.30f, s, 0); add(11f, 0.42f, 0.34f, 0.34f, c, 2)
        add(12f, 0.10f, 0.28f, 0.30f, s, 0); add(12.7f, 0.90f, 0.32f, 0.28f, r, 3); add(13f, 0.62f, 0.20f, 0.34f, s, 1)
        // Zrychlení před hlavním úderem.
        add(14f, 0.06f, 1f, 0.70f, m, 0); add(14.33f, 0.28f, 1f, 0.70f, m, 1); add(14.67f, 0.72f, 1f, 0.70f, m, 1); add(15f, 0.94f, 1f, 0.70f, m, 0)
        // Kolem značky po stranách zůstane tma, aby byla čitelná.
        add(16f, SIDE, 0.59f, 0.19f, Shell.Kind.MARK, 0)
        add(16f, 0.50f, 0.20f, 0.46f, w, 1); add(16.3f, 0.34f, 0.80f, 0.24f, s, 0); add(16.5f, 0.66f, 0.80f, 0.24f, s, 0)
        add(17.3f, 0.50f, 0.30f, 0.34f, c, 3); add(17.8f, 0.05f, 0.90f, 0.24f, s, 2); add(18.3f, 0.95f, 0.90f, 0.24f, s, 2); add(18.8f, 0.50f, 0.52f, 0.28f, r, 0); add(19.6f, 0.38f, 0.22f, 0.32f, s, 0); add(20.1f, 0.62f, 0.22f, 0.32f, s, 3)
        add(21f, 0.22f, 0.22f, 0.46f, w, 1); add(21f, 0.50f, 0.16f, 0.50f, w, 0); add(21f, 0.78f, 0.22f, 0.46f, w, 1); add(21.4f, 0.36f, 0.46f, 0.30f, c, 1); add(21.7f, 0.64f, 0.46f, 0.30f, c, 1)
    }

    /** Hotový zvuk, levý a pravý kanál střídavě. Výpočet trvá, připraví se před koncem hry. */
    val sound: ShortArray by lazy { render() }

    private val WAVE = FloatArray(4097) { sin(2 * PI * it / 4096).toFloat() }
    private fun wave(phase: Float) = WAVE[((phase - phase.toInt()) * 4096).toInt()]
    private fun pitch(note: Int) = 440f * 2f.pow((note - 69) / 12f)

    private class Desk(val n: Int) {
        val left = FloatArray(n); val right = FloatArray(n)
        inline fun add(at: Float, long: Float, pan: Float, voice: (Float) -> Float) {
            val from = (at * RATE).toInt(); val a = min(1f, 2 - 2 * pan); val b = min(1f, 2 * pan)
            for (i in max(0, from) until min(n, from + (long * RATE).toInt())) { val v = voice((i - from) / RATE.toFloat()); left[i] += v * a; right[i] += v * b }
        }
    }

    private fun render(): ShortArray {
        val desk = Desk((LENGTH * RATE).toInt()); val random = Random(4)

        // Tři hráči na hlas s nepatrným rozladěním. Tón se nasazením rozjasní a u dlouhých not se jemně chvěje.
        fun brass(beat: Float, beats: Float, note: Int, loud: Float, pan: Float, bright: Float) = repeat(3) { k ->
            val f = pitch(note) * (1 + 0.0010f * (k - 1)); val long = beats * BEAT; val top = min(16, (12000 / f).toInt())
            var phase = random.nextFloat()
            desk.add(beat * BEAT + k * 0.007f, long + 0.16f, pan + (k - 1) * 0.12f) { t ->
                val on = 1 - exp(-t / 0.024f); val off = if (t < long) 1f else exp(-(t - long) / 0.045f); val push = 0.72f + 0.28f * exp(-t / 0.12f) + 0.16f * min(1f, t / 1.6f)
                val shake = if (t > 0.3f) 0.0022f * min(1f, (t - 0.3f) * 2) * wave((4.9f + 0.35f * k) * t + 0.3f * k) else 0f
                phase += f * (1 + shake - 0.008f * exp(-t / 0.012f)) / RATE; if (phase >= 1) phase -= 1
                val reach = bright * on * push * off; var v = 0f; var part = 1f; val fall = exp(-1 / max(0.3f, reach))
                for (h in 1..top) { part *= fall; v += wave(phase * h) * part / (1 + 0.25f * h) }
                v * 0.8f * loud * on * off * push
            }
        }
        fun chord(beat: Float, beats: Float, loud: Float, low: Int, vararg notes: Int) {
            notes.forEachIndexed { i, n -> brass(beat, beats, n, loud * (if (i == 0) 0.20f else 0.14f), 0.36f + 0.14f * i, 4.2f) }
            for ((n, p) in listOf(low to 0.62f, low + 12 to 0.44f)) brass(beat, beats, n, loud * 0.18f, p, 4.6f)
        }
        fun triple(beat: Float, loud: Float, low: Int, vararg notes: Int) = repeat(3) { chord(beat + it / 3f, 0.24f, loud * (0.85f + 0.07f * it), low, *notes) }
        fun drum(at: Float, note: Int, loud: Float) { val f = pitch(note); var p = 0f; desk.add(at, 1.4f, 0.55f) { t -> p += f * (1 + 0.25f * exp(-t * 40)) / RATE; p %= 1f; loud * (wave(p) * exp(-t * 3.2f) + 0.2f * wave(p * 2 % 1f) * exp(-t * 6) + 0.25f * (random.nextFloat() - 0.5f) * exp(-t * 90)) } }
        fun snare(at: Float, loud: Float) { var last = 0f; var c = 0f; desk.add(at, 0.2f, 0.42f) { t -> val x = random.nextFloat() * 2 - 1; val y = x - last; last = x; c += (y - c) * 0.5f; loud * (0.6f * c * exp(-t * 24) + 0.5f * wave(190 * t) * exp(-t * 38)) } }
        fun crash(at: Float, loud: Float) = listOf(0.25f, 0.75f).forEach { pan -> var a = 0f; var b = 0f; var c = 0f; desk.add(at, 3f, pan) { t -> val x = random.nextFloat() * 2 - 1; val y = x - a; a = x; c += (y - b * 0.4f - c) * 0.42f; b = y; loud * 1.3f * c * (0.7f * exp(-t * 1.9f) + 0.5f * exp(-t * 12)) * min(1f, t * 400) } }
        fun bell(at: Float, note: Int, loud: Float, pan: Float) { val f = pitch(note); desk.add(at, 1.6f, pan) { t -> loud * min(1f, t * 900) * (wave(f * t) * exp(-t * 3) + 0.4f * wave(f * 2.76f * t) * exp(-t * 7) + 0.2f * wave(f * 5.4f * t) * exp(-t * 14)) } }

        triple(0f, 0.9f, 46, 70, 65, 62); chord(1f, 1.4f, 1f, 46, 77, 74, 70); chord(2.5f, 0.42f, 0.9f, 51, 75, 70, 67); chord(3f, 0.9f, 0.95f, 46, 74, 70, 65)
        triple(4f, 0.9f, 41, 72, 69, 65); chord(5f, 1.4f, 1f, 39, 79, 75, 70); chord(6.5f, 0.42f, 0.9f, 46, 77, 74, 70); chord(7f, 0.9f, 0.95f, 41, 72, 69, 65)
        triple(8f, 0.95f, 46, 74, 70, 65); chord(9f, 0.92f, 1f, 46, 77, 74, 70); triple(10f, 0.95f, 42, 78, 73, 70); chord(11f, 0.92f, 1.05f, 42, 82, 78, 73)
        triple(12f, 1f, 44, 80, 75, 72); chord(13f, 0.92f, 1.1f, 44, 84, 80, 75); repeat(6) { chord(14 + it / 3f, 0.25f, 0.8f + 0.07f * it, 41, 81, 77, 72) }
        chord(16f, 3.8f, 1.2f, 34, 86, 82, 77, 74); triple(20f, 1.05f, 46, 82, 77, 74); chord(21f, 1.9f, 1.25f, 34, 86, 82, 77, 74)

        for ((beat, note) in listOf(1f to 46, 3f to 46, 5f to 39, 7f to 41, 9f to 46, 11f to 42, 13f to 44, 16f to 34, 16f to 46, 18f to 46, 21f to 34, 21f to 46)) drum(beat * BEAT, note, 0.26f)
        for (k in 0 until 24) drum((14 + k / 12f) * BEAT, 41, 0.04f + 0.006f * k) // víření do hlavního úderu
        for (k in 0 until 32) snare((14 + k / 16f) * BEAT, 0.05f + 0.008f * k)
        for (bar in 0 until 14) if (bar % 2 == 0) repeat(3) { snare((bar + it / 3f) * BEAT, 0.12f) } else snare(bar * BEAT, 0.18f)
        crash(BEAT, 0.06f); crash(9 * BEAT, 0.06f); crash(PEAK, 0.13f); crash(21 * BEAT, 0.13f)
        val scale = intArrayOf(82, 86, 89, 94, 98, 101, 98, 94)
        for (k in 0 until 24) bell((16 + k / 6f) * BEAT, scale[k % 8], 0.075f, 0.3f + 0.4f * (k % 2))
        intArrayOf(82, 86, 89, 94, 98, 101, 106).forEachIndexed { k, n -> bell((21 + k / 7f) * BEAT, n, 0.09f, 0.2f + 0.1f * k) }

        // Ohňostroj: hluboká rána, tlumený šum a u jiskřivých raket praskání.
        for (s in shells) {
            val loud = if (s.kind == Shell.Kind.MINE) 0.06f else 0.20f * s.size + 0.04f; var p = 0f; var low = 0f; val pan = 0.2f + 0.6f * s.x
            desk.add(s.at, 0.9f, pan) { t -> p += (44 + 40 * exp(-t * 26)) / RATE; p %= 1f; low += (random.nextFloat() * 2 - 1 - low) * (0.02f + 0.25f * exp(-t * 22)); loud * (wave(p) * exp(-t * 6.5f) + 1.6f * low * exp(-t * 5)) * min(1f, t * 700) }
            if (s.kind == Shell.Kind.CRACKLE || s.kind == Shell.Kind.WILLOW) repeat(46) { val at = s.at + 0.35f + 1.3f * random.nextFloat(); val v = 0.018f + 0.028f * random.nextFloat(); desk.add(at, 0.012f, (pan + random.nextFloat() * 0.3f - 0.15f)) { t -> v * (random.nextFloat() * 2 - 1) * exp(-t * 420) } }
        }

        hall(desk.left, 0); hall(desk.right, 23)
        var peak = 0.01f; for (i in 0 until desk.n) peak = max(peak, max(abs(desk.left[i]), abs(desk.right[i])))
        val gain = 1.05f / peak; val end = desk.n - RATE / 2
        return ShortArray(desk.n * 2) { i -> val k = i / 2; val fade = if (k < end) 1f else (desk.n - k) / (RATE / 2f); (tanh((if (i % 2 == 0) desk.left else desk.right)[k] * gain) * fade * 31000).toInt().toShort() }
    }

    /** Dozvuk velkého sálu: tlumené ozvěny vedle sebe a dvě rozptýlení za nimi. */
    private fun hall(x: FloatArray, shift: Int) {
        val wet = FloatArray(x.size)
        for (d in intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)) { val b = FloatArray(d + shift); var k = 0; var low = 0f; for (i in x.indices) { val y = b[k]; low = y * 0.7f + low * 0.3f; b[k] = x[i] * 0.05f + low * 0.76f; if (++k == b.size) k = 0; wet[i] += y } }
        for (d in intArrayOf(556, 341)) { val b = FloatArray(d + shift); var k = 0; for (i in wet.indices) { val y = b[k]; b[k] = wet[i] + y * 0.5f; wet[i] = y - wet[i]; if (++k == b.size) k = 0 } }
        for (i in x.indices) x[i] += wet[i] * 0.6f
    }
}
