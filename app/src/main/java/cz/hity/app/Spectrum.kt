package cz.hity.app

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Analyzátor zvuku: sloupce rychle vyskočí a plynule padají, špičky chvíli drží. Vyhlazení je v čase, ne po snímcích,
 * takže vypadá stejně při 30 i 120 snímcích za sekundu. Bez závislosti na Androidu, aby šlo testovat.
 */
class Spectrum {
    /** Pásma od basů po výšky, 0 až 1. */
    val bands = FloatArray(BANDS)
    /** Pomalejší verze pásem pro jas a barvy, aby neblikaly. */
    val soft = FloatArray(BANDS)
    /** Padající špičky nad sloupci. */
    val caps = FloatArray(BANDS)
    /** Tvar zvukové vlny, -1 až 1. */
    val wave = FloatArray(WAVE)
    /** Celková síla hudby. */
    var level = 0f
        private set
    /** Počet úderů od začátku. */
    var hits = 0
        private set

    private val target = FloatArray(BANDS)
    private val shape = FloatArray(WAVE)
    private val own = FloatArray(BANDS) { FLOOR }
    private val hold = FloatArray(BANDS)
    private val fall = FloatArray(BANDS)
    private var peak = FLOOR
    private var usual = 0.05f
    private var bass = 0f
    private var sinceHit = 1f
    private var sinceHeard = 10f
    private var time = 0f

    /** Zvuk se opravdu čte. */
    val heard get() = sinceHeard < 1.2f

    /** [fft] ve tvaru, jaký vrací Visualizer: dvojice reálné a imaginární složky. [span] je doba od minulého čtení. */
    fun hear(fft: ByteArray, waveform: ByteArray, span: Float) {
        var sum = 0f
        val slow = exp(-span / 9)
        peak = max(FLOOR, peak * slow)
        val size = FloatArray(BANDS)
        for (b in 0 until BANDS) {
            var top = 0f
            for (i in EDGES[b] until EDGES[b + 1]) if (2 * i + 1 < fft.size) top = max(top, hypot(fft[2 * i].toFloat(), fft[2 * i + 1].toFloat()))
            sum += top
            size[b] = top * (1 + b * 0.09f) // výšky mají přirozeně méně energie
            peak = max(peak, size[b])
        }
        if (sum > 8) sinceHeard = 0f
        // Úder je nárůst síly basů výrazně nad obvyklým. Měří se síla, ne sloupce, aby ho nerušil šum v tichých pásmech.
        val now = (size[0] + size[1] + size[2] + size[3]) / 4 / peak
        val rise = max(0f, now - bass)
        bass = now
        for (b in 0 until BANDS) {
            own[b] = max(max(FLOOR, own[b] * slow), size[b])
            val v = ln(1 + size[b]) / ln(1 + max(own[b], peak * 0.4f))
            target[b] = ((v - 0.3f) / 0.7f).coerceIn(0f, 1f).pow(1.4f)
        }
        if (rise > 0.1f + usual * 2.5f && sinceHit > 0.26f) { hits++; sinceHit = 0f }
        usual += (rise - usual) * (1 - exp(-span / 1.5f))
        for (i in 0 until WAVE) shape[i] = ((waveform[i * waveform.size / WAVE].toInt() and 255) - 128) / 128f
    }

    fun step(dt: Float, playing: Boolean) {
        time += dt
        sinceHeard += dt
        sinceHit += dt
        if (!playing) { target.fill(0f); shape.fill(0f) }
        else if (!heard) {
            // Bez čtení zvuku se efekty jen klidně vlní a úder nepředstírají.
            for (b in 0 until BANDS) target[b] = 0.36f + 0.2f * sin(time * 0.8f + b * 0.33f) + 0.12f * sin(time * 1.3f - b * 0.7f)
            for (i in 0 until WAVE) (i.toFloat() / WAVE).let { u -> shape[i] = 0.3f * sin(u * 4 * PI.toFloat() + time * 1.6f) * sin(u * 2 * PI.toFloat() - time * 0.5f) }
            if (sinceHit > 2.6f) { hits++; sinceHit = 0f }
        }
        val quick = 1 - exp(-dt / 0.025f)
        var low = 0f
        for (b in 0 until BANDS) {
            val v = target[b]
            if (v > bands[b]) { bands[b] += (v - bands[b]) * quick; fall[b] = 0f }
            else { fall[b] += dt * 7; bands[b] = max(v, bands[b] - fall[b] * dt - 0.25f * dt) }
            soft[b] += (v - soft[b]) * (1 - exp(-dt / (if (v > soft[b]) 0.22f else 0.7f)))
            if (bands[b] >= caps[b]) { caps[b] = bands[b]; hold[b] = 0f }
            else { hold[b] += dt; if (hold[b] > 0.35f) caps[b] = max(bands[b], caps[b] - (hold[b] - 0.35f) * 1.1f * dt) }
            if (b < 10) low += v / 10
        }
        level += (low - level) * (1 - exp(-dt / (if (low > level) 0.07f else 0.4f)))
        val near = 1 - exp(-dt / 0.035f)
        for (i in 0 until WAVE) wave[i] += (shape[i] - wave[i]) * near
    }

    companion object {
        const val BANDS = 32
        const val WAVE = 128
        private const val FLOOR = 14f
        // Hranice pásem v bodech spektra, výš jsou pásma širší. První bod je stejnosměrná složka.
        private val EDGES = IntArray(BANDS + 1).also { e -> e[0] = 1; for (i in 1..BANDS) e[i] = max(e[i - 1] + 1, 220.0.pow(i / BANDS.toDouble()).toInt()) }
    }
}
