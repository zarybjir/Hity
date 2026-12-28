package cz.hity.app

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Rozbor zvuku pro vizualizaci. Každé pásmo se měří vůči tomu, co je v právě hrané skladbě obvyklé, takže údery vyniknou
 * i v hlasité hudbě. Vyhlazení je v času, ne po snímcích. Bez závislosti na Androidu, aby šlo testovat.
 */
class Spectrum {
    /** Pásma od basů po výšky, 0 až 1. Rychle vyskočí a padají. */
    val bands = FloatArray(BANDS)
    /** Pomalejší pásma pro velké plochy. */
    val soft = FloatArray(BANDS)
    /** Padající špičky nad sloupci. */
    val caps = FloatArray(BANDS)
    /** Tvar zvukové vlny, -1 až 1, roztažený na celý rozsah. */
    val wave = FloatArray(WAVE)

    /** Basy, středy a výšky: 0,5 je pro skladbu obvyklé, 1 a víc výrazné. */
    val parts = FloatArray(3)
    /** Údery kopáku, virblu a činelu: vyskočí na 1 a rychle dozní. */
    val blows = FloatArray(3)
    /** Síla hudby pro světla stolu, 0 až 1. */
    @Volatile var level = 0f
        private set
    /** Jak výrazná je tahle část skladby proti jejímu nejhlasitějšímu místu, 0 až 1. */
    var energy = 0f
        private set
    /** Počet úderů kopáku od začátku. */
    var hits = 0
        private set

    private val target = FloatArray(BANDS)
    private val shape = FloatArray(WAVE)
    private val usual = FloatArray(BANDS) { QUIET }
    private val spread = FloatArray(BANDS) { 6f }
    private val hold = FloatArray(BANDS)
    private val fall = FloatArray(BANDS)
    private val force = FloatArray(3)
    private val mean = FloatArray(3) { 1e-4f }
    private val rise = FloatArray(3)
    private val strike = FloatArray(3)
    private val since = FloatArray(3) { 1f }
    private var before = Array(3) { FloatArray(0) }
    private var last = ByteArray(0)
    private var re = FloatArray(0)
    private var im = FloatArray(0)
    private var top = QUIET
    private var short = QUIET
    private var gain = 1f
    private var most = 0f // největší síla zvuku v poslední době
    private var age = 0f // jak dlouho se skladba poslouchá, na začátku se měřítko učí rychleji
    private var sinceHeard = 10f
    private var pending = 0f
    private var time = 0f

    /** Zvuk se opravdu čte. */
    @Volatile var heard = false
        private set

    private var low = LOW
    private var span = SPAN
    private var narrow = ByteArray(0)

    /** Jiný zdroj zvuku, měřítko se učí znovu. Reproduktor telefonu nehraje hluboké tóny, sloupce z mikrofonu proto začínají výš. */
    @Synchronized fun tune(room: Boolean) {
        low = if (room) 130f else LOW
        span = LOW * SPAN / low
        usual.fill(QUIET); mean.fill(1e-4f); rise.fill(0f)
        before = Array(3) { FloatArray(0) }
        top = QUIET; short = QUIET; most = 0f; age = 0f
    }

    /** Totéž co [hear] pro 16bitový zvuk z mikrofonu. Šum tiché místnosti se nepočítá. */
    fun listen(sound: ShortArray, rate: Int, span: Float) {
        var shift = 0f
        for (v in sound) shift += v
        shift /= sound.size
        var sum = 0f; var peak = 1f
        for (v in sound) { val d = v - shift; sum += d * d; peak = max(peak, abs(d)) }
        val rms = sqrt(sum / sound.size)
        if (rms < SILENT) return
        if (narrow.size != sound.size) narrow = ByteArray(sound.size)
        for (i in sound.indices) narrow[i] = (128 + ((sound[i] - shift) / peak * 127).roundToInt()).toByte()
        hear(narrow, rate, span, rms / 32768)
    }

    /** Nová skladba: měřítko se naučí znovu. */
    @Synchronized fun reset() { age = 0f; top = QUIET; most = 0f }

    /**
     * [pcm] je posledních pár desítek milisekund zvuku, 8 bitů kolem hodnoty 128. [span] je doba od minulého čtení.
     * [strength] je skutečná síla zvuku z [Loudness], když je [pcm] zesílené naplno, jinak 0.
     */
    @Synchronized fun hear(pcm: ByteArray, rate: Int, span: Float, strength: Float = 0f) {
        pending += span
        if (pcm.contentEquals(last)) return // telefon ještě nemá nový zvuk
        val dt = min(pending, 0.2f)
        pending = 0f
        if (last.size != pcm.size) last = ByteArray(pcm.size)
        pcm.copyInto(last)
        val n = pcm.size.takeHighestOneBit()
        if (re.size != n) { re = FloatArray(n); im = FloatArray(n) }
        var shift = 0f
        for (i in 0 until n) shift += (pcm[i].toInt() and 255) - 128
        shift /= n
        var scale = 1f
        if (strength > 0) {
            var sum = 0f
            for (i in 0 until n) { val v = ((pcm[i].toInt() and 255) - 128 - shift) / 128f; sum += v * v }
            most = max(strength, most * exp(-dt / 12))
            scale = 0.25f * strength / most / max(sqrt(sum / n), 0.02f)
        }
        var peak = 0f
        for (i in 0 until n) {
            val v = ((pcm[i].toInt() and 255) - 128 - shift) / 128f * scale
            peak = max(peak, abs(v))
            re[i] = v * (0.5f - 0.5f * cos(2 * PI.toFloat() * i / n)); im[i] = 0f
        }
        if (peak < 0.012f) { target.fill(0f); shape.fill(0f); force.fill(0f); return }
        sinceHeard = 0f
        heard = true
        age += dt
        transform(n)
        val half = n / 2
        for (i in 0 until half) re[i] = 4f / n * hypot(re[i], im[i])
        fun at(bin: Float): Float { val i = bin.toInt().coerceIn(1, half - 2); val k = (bin - i).coerceIn(0f, 1f); return re[i] * (1 - k) + re[i + 1] * k }

        val slow = 1 - exp(-dt / min(4f, 0.4f + age * 0.5f))
        val width = rate / n.toFloat()
        var loudest = QUIET
        val db = FloatArray(BANDS)
        for (b in 0 until BANDS) {
            val from = low * this.span.pow(b / BANDS.toFloat()) / width
            val to = low * this.span.pow((b + 1) / BANDS.toFloat()) / width
            var v = max(at(from), at((from + to) / 2))
            for (i in from.toInt() + 1..min(half - 1, to.toInt())) v = max(v, re[i])
            db[b] = 20 * log10(v + 1e-6f) + b * 0.28f // výšky mají přirozeně méně energie
            loudest = max(loudest, db[b])
        }
        top = max(loudest, top - dt * 0.7f)
        for (b in 0 until BANDS) {
            if (usual[b] <= QUIET || age <= dt) usual[b] = db[b]
            val off = db[b] - usual[b]
            usual[b] += off * slow
            spread[b] += (abs(off) - spread[b]) * slow
            // Hlavní je odchylka od obvyklé síly pásma, menší díl má skutečná hlasitost.
            val own = 0.34f + off / (3f * max(spread[b] * 1.25f, 2.6f))
            val real = (db[b] - top + 38) / 38
            val gate = ((db[b] - top + 52) / 12).coerceIn(0f, 1f)
            target[b] = ((0.72f * own + 0.3f * real) * gate).coerceIn(0f, 1f)
        }
        short += (loudest - short) * (1 - exp(-dt / 0.9f))

        for (g in 0 until 3) {
            val a = max(1, (EDGE[g] / width).toInt()); val b = min(half - 1, (EDGE[g + 1] / width).toInt())
            if (before[g].size != b - a + 1) before[g] = FloatArray(b - a + 1)
            var sum = 0f; var jump = 0f
            for (i in a..b) {
                sum += re[i]
                val v = 20 * log10(re[i] + 0.0015f)
                jump += max(0f, v - before[g][i - a])
                before[g][i - a] = v
            }
            sum /= b - a + 1; jump /= b - a + 1
            mean[g] += (sum - mean[g]) * slow
            force[g] = min(1.6f, sum / (mean[g] * 2 + 1e-5f))
            val strong = jump > 1.6f + rise[g] * 2.1f && force[g] > 0.52f && since[g] > REST[g]
            rise[g] += (min(jump, 12f) - rise[g]) * (1 - exp(-dt / 1.2f))
            if (strong && age > 0.15f) { strike[g] = min(1f, 0.55f + 0.4f * force[g]); since[g] = 0f; if (g == 0) hits++ }
        }
        // Vlna začíná průchodem nulou nahoru, aby na místě neposkakovala.
        gain += (0.8f / max(peak, 0.03f) * scale - gain) * (1 - exp(-dt / 0.5f))
        var start = 0
        for (i in 1 until n / 2) if ((pcm[i - 1].toInt() and 255) - 128 - shift <= 0 && (pcm[i].toInt() and 255) - 128 - shift > 0) { start = i; break }
        for (i in 0 until WAVE) shape[i] = ((((pcm[start + i * (n / 2) / WAVE].toInt() and 255) - 128 - shift) / 128f) * gain).coerceIn(-1f, 1f)
    }

    @Synchronized fun step(dt: Float, playing: Boolean) {
        time += dt
        sinceHeard += dt
        if (sinceHeard > 1.2f) heard = false
        for (g in 0 until 3) {
            since[g] += dt; strike[g] *= exp(-dt / FADE[g])
            blows[g] = if (strike[g] > blows[g]) blows[g] + (strike[g] - blows[g]) * (1 - exp(-dt / 0.025f)) else strike[g] // náběh přes pár snímků, aby obraz neproblikl
        }
        if (!playing) { target.fill(0f); shape.fill(0f); force.fill(0f) }
        else if (!heard) {
            // Bez čtení zvuku se obraz jen klidně vlní a úder nepředstírá.
            for (b in 0 until BANDS) target[b] = 0.34f + 0.18f * sin(time * 0.8f + b * 0.17f) + 0.1f * sin(time * 1.3f - b * 0.35f)
            for (i in 0 until WAVE) (i.toFloat() / WAVE).let { u -> shape[i] = 0.3f * sin(u * 4 * PI.toFloat() + time * 1.6f) * sin(u * 2 * PI.toFloat() - time * 0.5f) }
            for (g in 0 until 3) force[g] = 0.4f + 0.12f * sin(time * 0.9f + g * 2)
        }
        val quick = 1 - exp(-dt / 0.02f)
        for (b in 0 until BANDS) {
            val v = target[b]
            if (v > bands[b]) { bands[b] += (v - bands[b]) * quick; fall[b] = 0f }
            else { fall[b] += dt * 11; bands[b] = max(v, bands[b] - fall[b] * dt - 0.4f * dt) }
            soft[b] += (v - soft[b]) * (1 - exp(-dt / (if (v > soft[b]) 0.18f else 0.35f)))
            if (bands[b] >= caps[b]) { caps[b] = bands[b]; hold[b] = 0f }
            else { hold[b] += dt; if (hold[b] > 0.3f) caps[b] = max(bands[b], caps[b] - (hold[b] - 0.3f) * 1.4f * dt) }
        }
        for (g in 0 until 3) parts[g] += (force[g] - parts[g]) * (1 - exp(-dt / (if (force[g] > parts[g]) 0.02f else 0.16f)))
        val loud = if (!playing) 0f else if (!heard) 0.35f else ((short - top + 20) / 18).coerceIn(0f, 1f)
        energy += (loud - energy) * (1 - exp(-dt / 0.6f))
        val now = min(1f, 0.55f * parts[0] + 0.2f * parts[1] + 0.35f * blows[0]) * (0.45f + 0.55f * energy)
        level += (now - level) * (1 - exp(-dt / (if (now > level) 0.03f else 0.22f)))
        val near = 1 - exp(-dt / 0.02f)
        for (i in 0 until WAVE) wave[i] += (shape[i] - wave[i]) * near
    }

    /** Rychlá Fourierova transformace na místě, [n] je mocnina dvou. */
    private fun transform(n: Int) {
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) { val a = re[i]; re[i] = re[j]; re[j] = a }
        }
        var len = 2
        while (len <= n) {
            val w = -2 * PI / len
            for (k in 0 until len / 2) {
                val c = cos(w * k).toFloat(); val s = sin(w * k).toFloat()
                var i = k
                while (i < n) {
                    val m = i + len / 2
                    val x = re[m] * c - im[m] * s; val y = re[m] * s + im[m] * c
                    re[m] = re[i] - x; im[m] = im[i] - y
                    re[i] += x; im[i] += y
                    i += len
                }
            }
            len = len shl 1
        }
    }

    companion object {
        const val BANDS = 64
        const val WAVE = 128
        private const val QUIET = -90f
        private const val LOW = 45f
        private const val SPAN = 250f // nejvyšší kmitočet je LOW * SPAN
        private val EDGE = floatArrayOf(40f, 150f, 2200f, 11000f)
        const val SILENT = 12f // z rozsahu 32768
        private val REST = floatArrayOf(0.2f, 0.18f, 0.09f)
        private val FADE = floatArrayOf(0.2f, 0.16f, 0.08f)
    }
}

/**
 * Skutečná síla zvuku po krátkých kouscích. Telefon ji přesně měří i při malé hlasitosti, ale jen jako průměr posledních
 * [WINDOW] kousků. Nový kousek se dopočítá z toho, o kolik se průměr změnil a který kousek z něj vypadl.
 */
class Loudness(private val piece: Float) {
    private val parts = FloatArray(WINDOW)
    private var at = 0
    private var last = -1f
    private var waited = 0f
    private var known = 0
    /** Síla posledního kousku, 0 až 1. */
    var now = 0f
        private set

    /** [rms] je změřený průměr a [peak] největší výchylka v setinách decibelu, [span] doba od minulého měření v sekundách. */
    fun measure(rms: Int, peak: Int, span: Float) {
        val mean = 10f.pow(rms / 1000f)
        waited += span
        if (mean == last && waited < 1.6f * piece) return // nový kousek ještě není, nebo je stejně silný jako ten, který vypadl
        if (last < 0 || rms <= -9000) { parts.fill(mean); last = mean; waited = 0f; known = 0; now = sqrt(mean); return }
        val count = (waited / piece).roundToInt().coerceIn(1, WINDOW)
        waited = (waited - count * piece).coerceIn(-piece, piece) // čtení a kousky zvuku nejdou stejně rychle
        at = (at + count - 1) % WINDOW // starší nové kousky průměrem nepohnuly, takže jsou stejné jako ty, které vypadly
        known += count
        // Po tichu ještě není z čeho počítat, první půlvteřinu platí průměr.
        val fresh = if (known <= WINDOW) mean else (WINDOW * (mean - last) + parts[at]).coerceIn(0f, max(mean, 0.6f * 10f.pow(peak / 1000f)))
        parts[at] = fresh
        at = (at + 1) % WINDOW
        // Chyby by se sčítaly, součet kousků proto vždy odpovídá změřenému průměru a pomalu se k němu vrací.
        val rest = mean - parts.sum() / WINDOW
        for (i in parts.indices) parts[i] = max(0f, parts[i] + rest + (mean - parts[i]) * (if (known < 3 * WINDOW) 0.04f else 0.003f))
        last = mean
        now = max(sqrt(fresh), FLOOR * sqrt(mean)) // slabší kousky už zaokrouhlené měření nerozliší
    }

    companion object {
        const val WINDOW = 25
        private const val FLOOR = 0.35f
    }
}
