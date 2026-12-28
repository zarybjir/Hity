package cz.hity.app

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hledá v hudbě údery kopáku, virblu a činelu. Každý kmitočet se poměřuje se svou obvyklou silou, takže na hlasitosti
 * nezáleží a trvalé tóny nevadí. Kopák se navíc opírá o rytmus skladby. Bez závislosti na Androidu, aby šlo testovat.
 */
class Drums {
    /** Síla úderu, který právě začal, jinak 0. Platí po [add], než se přečte. */
    val fresh = FloatArray(3)

    /** Jak moc je poslední úder basů opravdu úder, 0 až 1. Zpěv a kytara začínají ve stejném pásmu, ale bez hloubky a nárazu. */
    var punch = 0f
        private set
    /** Reproduktor telefonu nehraje hluboké tóny, na hloubku se pak nedá spolehnout. */
    var shallow = false

    private var rate = 0
    private var hop = 0
    private val ring = FloatArray(N)
    private var at = 0
    private var part = 0
    private val re = FloatArray(N)
    private val im = FloatArray(N)
    private val window = FloatArray(N) { 0.5f - 0.5f * cos(2 * PI.toFloat() * it / N) }
    private val usual = FloatArray(N / 2)
    private val past = Array(3) { FloatArray(N / 2) }
    private var loud = 0f
    private var count = 0
    private val rise = Array(3) { FloatArray(LONG) } // vzestup v pásmu kopáku, virblu a činelu po [hop]
    private val middle = FloatArray(LONG) // vzestup ve středech, činel tam nezní
    private val deep = FloatArray(6) // podíl nejhlubších tónů v posledních setinách
    private val sharp = FloatArray(6) // kolik vyšších kmitočtů naráz zesílilo
    private val mean = FloatArray(3)
    private val top = FloatArray(3)
    private val since = IntArray(3) { 100 }
    private val pulse = FloatArray(LONG) // vzestup pro rytmus
    private val sum = FloatArray(LONG) // nejlepší řada dob končící v daném okamžiku
    private var held = 0f // činel počká 30 ms, jestli to není virbl
    private var late = 0
    private var period = 0 // délka doby v setinách sekundy, 0 bez zřetelného rytmu

    fun reset() {
        (listOf(usual, mean, top, pulse, sum, fresh, middle, deep, sharp) + past + rise).forEach { it.fill(0f) }
        loud = 0f; count = 0; period = 0; late = 0
    }

    /** Další vzorek souvislého zvuku. Vrací true jednou za setinu sekundy, kdy se zvuk rozebral. */
    fun add(v: Float, rate: Int): Boolean {
        if (rate != this.rate) { this.rate = rate; hop = rate / 100; reset() }
        ring[at] = v
        at = (at + 1) % N
        if (++part < hop) return false
        part = 0
        look()
        return true
    }

    private fun look() {
        for (i in 0 until N) { re[i] = ring[(at + i) % N] * window[i]; im[i] = 0f }
        Fourier.run(re, im, N)
        val width = rate / N.toFloat()
        var most = 0f
        for (i in 1 until N / 2) { re[i] = hypot(re[i], im[i]); most = max(most, re[i]) }
        val silent = most < SILENT // v tichu se nic nezapomíná, jinak by první zvuk po pauze vypadal jako úder všeho
        val forget = if (silent) 1f else FORGET
        loud = max(most, loud * forget)
        val now = past[count % 3]; val old = past[(count + 1) % 3] // před 20 ms
        var body = 0f; var wide = 0
        var bottom = 0f; var whole = 1e-9f; var struck = 0; var high = 0
        val up = FloatArray(3); val size = FloatArray(3)
        for (i in 1 until N / 2) {
            usual[i] = max(max(re[i], loud * FLOOR), usual[i] * forget)
            now[i] = if (usual[i] > 0) re[i] / usual[i] else 0f
            val f = i * width
            if (f < 2500) { whole += re[i] * re[i]; if (f < 100) bottom += re[i] * re[i] }
            if (f > 1000 && f < 6000) { high++; if (now[i] - old[i] > 0.15f) struck++ }
            if (f > 300 && f < 3000) { body += min(max(0f, now[i] - old[i]), ENOUGH) / ENOUGH; wide++ }
            for (g in 0 until 3) if (f > FROM[g] && f < TO[g]) {
                // U kopáku rozhoduje energie, u virblu a činelu to, že zazní skoro všechny kmitočty najednou. Zpěv rozezní jen některé.
                up[g] += if (g == 0) max(0f, now[i] * now[i] - old[i] * old[i]) else min(max(0f, now[i] - old[i]), ENOUGH) / ENOUGH
                size[g] += 1f
            }
        }
        count++
        deep[count % 6] = bottom / whole; sharp[count % 6] = struck / max(1, high).toFloat()
        val t = count % LONG
        middle[t] = body / max(1, wide)
        for (g in 0 until 3) rise[g][t] = if (size[g] > 0) up[g] / size[g] else 0f
        pulse[t] = rise[0][t] + 0.6f * rise[1][t] + 0.2f * rise[2][t]
        rhythm(t)
        for (g in 0 until 3) {
            since[g]++
            val r = rise[g]
            val v = r[(t + LONG - 1) % LONG]
            var peak = v >= r[t]; for (k in 2..4) if (r[(t + LONG - k) % LONG] > v) peak = false
            top[g] = max(if (silent) top[g] else top[g] * 0.997f, v)
            if (!silent) mean[g] += (v - mean[g]) * 0.01f
            val need = max(LEAST[g], max(mean[g] * OVER, top[g] * SHARE[g])) * (if (g == 0) expect(t) else 1f)
            if (g == 2 && since[1] < 15) { late = 0; continue } // vysoké tóny patří k virblu
            if (g == 2 && late > 0 && --late == 0) fresh[2] = held
            if (g == 1 && (0..3).maxOf { middle[(t + LONG - it) % LONG] } < BODY) continue // jen vysoké tóny, to je činel
            if (peak && v > need && since[g] > REST[g] && count > 12) { val f = min(1f, 0.5f + 0.5f * v / max(top[g], 0.01f)); since[g] = 0; if (g == 2) { held = f; late = 3 } else fresh[g] = f; if (g == 0) punch = if (shallow) smooth(0.25f, 0.6f, sharp.max()) else smooth(0.15f, 0.45f, sqrt(sharp.max() * deep.max())) }
        }
    }

    private fun smooth(from: Float, to: Float, v: Float) = ((v - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

    /** Odhad tempa a nejlepší řada dob. */
    private fun rhythm(t: Int) {
        if (count % 25 == 0 && count > 250) {
            val n = min(count, LONG) - 1
            var avg = 0f; for (k in 0 until n) avg += pulse[(t + LONG - k) % LONG]
            avg /= n
            fun match(lag: Int): Float { var s = 0f; for (k in 0 until n - lag) s += (pulse[(t + LONG - k) % LONG] - avg) * (pulse[(t + LONG - k - lag) % LONG] - avg); return s / (n - lag) }
            val zero = match(0); var best = 0f; var found = 0
            for (lag in 30..100) { val v = (match(lag) + 0.5f * (if (2 * lag < n / 2) match(2 * lag) else 0f)) * exp(-0.5f * (ln(lag / 50f) / 0.45f).let { it * it }); if (v > best) { best = v; found = lag } }
            period = if (zero > 0 && best > 0.12f * zero) found else 0
        }
        var best = 0f
        if (period > 0) for (k in period / 2..min(period * 3 / 2, LONG - 1)) { val w = ln(k / period.toFloat()) * 6; best = max(best, sum[(t + LONG - k) % LONG] * exp(-w * w)) }
        sum[t] = 0.25f * pulse[t] + 0.8f * best
    }

    /** Kolikrát výraznější musí úder být: v době stačí méně, mimo ni víc. */
    private fun expect(t: Int): Float {
        if (period == 0) return 1f
        var at = 0; var most = 0f
        for (k in 5..period + 4) { val v = sum[(t + LONG - k) % LONG]; if (v > most) { most = v; at = k } }
        val off = abs(((at - 1) % period + period) % period).let { min(it, period - it) }
        return if (off <= 5) ON else OFF
    }

    companion object {
        const val N = 1024
        private const val LONG = 600
        private const val FORGET = 0.9975f
        // Hodnoty jsou naladěné na náhodně složených skladbách se známými časy bubnů a ověřené na jiných.
        private val FROM = floatArrayOf(30f, 4350f, 7000f)
        private val TO = floatArrayOf(195f, 6000f, 14000f)
        private const val FLOOR = 0.036f
        private const val ENOUGH = 0.33f
        private val LEAST = floatArrayOf(0.053f, 0.65f, 0.38f)
        private const val OVER = 1.38f
        private val SHARE = floatArrayOf(0.61f, 0.92f, 0.32f)
        private const val BODY = 0.12f
        private const val SILENT = 0.2f
        private const val ON = 1.1f
        private const val OFF = 1.46f
        private val REST = intArrayOf(16, 14, 7)
    }
}

object Fourier {
    fun run(re: FloatArray, im: FloatArray, n: Int) {
        var j = 0
        for (i in 1 until n) { var bit = n shr 1; while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }; j = j xor bit; if (i < j) { val a = re[i]; re[i] = re[j]; re[j] = a; val b = im[i]; im[i] = im[j]; im[j] = b } }
        var len = 2
        while (len <= n) { val w = -2 * PI / len; for (k in 0 until len / 2) { val c = cos(w * k).toFloat(); val s = sin(w * k).toFloat(); var i = k; while (i < n) { val m = i + len / 2; val x = re[m] * c - im[m] * s; val y = re[m] * s + im[m] * c; re[m] = re[i] - x; im[m] = im[i] - y; re[i] += x; im[i] += y; i += len } }; len = len shl 1 }
    }
}
