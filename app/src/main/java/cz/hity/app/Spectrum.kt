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
    /** Počet úderů kopáku, virblu a činelu od začátku. */
    val counts = IntArray(3)
    val hits get() = counts[0]
    /** Jak silně má na poslední úder kopáku, virblu a činelu reagovat obraz, 0 až 1. Kytara a zpěv s ním hnou jen jemně. */
    val power = FloatArray(3) { SOFT }
    /** Jestli skladba stojí na bicích: 0 klidný zpěv, 1 taneční hudba. */
    var drive = 0f
        private set
    /**
     * Nástup čehokoli výrazného: úderu, akordu i slabiky. Měří se proti nejsilnějším nástupům v téže skladbě,
     * takže vyskočí k 1 i v písni bez bicích nebo stlačené na jednu hlasitost.
     */
    var pulse = 0f
        private set
    /** Hlasitost právě hraného místa roztažená mezi nejtišší a nejhlasitější místa posledních vteřin, 0 až 1. */
    var swell = 0f
        private set
    /** Počet nástupů od začátku a síla posledního. */
    var accents = 0
        private set
    var accent = 0f
        private set
    private val trace = FloatArray(BANDS) { QUIET }
    private var rising = 0f
    private var risen = RISE // nejsilnější nástup v poslední době
    private var sinceAccent = 1f
    private var fill = 0f
    private var least = 0f
    private var fullest = 0f
    private var leastDrive = 0f
    private var peakDrive = 1f
    private var clicks = 0f // virblů a činelů za sekundu
    private var punch = 0f // průměrná ráznost úderů basů
    private val drums = Drums()

    private val target = FloatArray(BANDS)
    private val shape = FloatArray(WAVE)
    private val usual = FloatArray(BANDS) { QUIET }
    private val spread = FloatArray(BANDS) { 6f }
    private val hold = FloatArray(BANDS)
    private val fall = FloatArray(BANDS)
    private val force = FloatArray(3)
    private val mean = FloatArray(3) { 1e-4f }
    private val strike = FloatArray(3)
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
    private var still = 0f // kolik z toho bylo úplné ticho, které už údery dostaly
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
        usual.fill(QUIET); mean.fill(1e-4f); drums.reset()
        top = QUIET; short = QUIET; most = 0f; age = 0f; forget()
        drums.shallow = room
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
        val new = (rate * span).roundToInt().coerceIn(0, sound.size)
        for (i in sound.size - new until sound.size) strike((sound[i] - shift) / 32768, rate)
        for (i in sound.indices) narrow[i] = (128 + ((sound[i] - shift) / peak * 127).roundToInt()).toByte()
        read(narrow, rate, span, rms / 32768)
    }

    /** Síla hlubokých tónů a melodie pro zkoušku, 0 až 1. */
    fun tone(low: Boolean): Float { val r = if (low) 2..12 else 27..46; var s = 0f; for (b in r) s += bands[b]; return (s / (r.last - r.first + 1)).coerceIn(0f, 1f) }

    /**
     * Švih skladby 1 až 5 omezí, jak rázně obraz reaguje. Praskání staré nahrávky tak nerozbouří tichou skladbu
     * a svižná dechovka hýbe obrazem i bez bicích.
     */
    @Synchronized fun temper(pace: Int) { leastDrive = LEAST[pace - 1]; peakDrive = MOST[pace - 1]; drive = leastDrive }

    /** Nová skladba: měřítko se naučí znovu. */
    @Synchronized fun reset() { drive = 0f; clicks = 0f; punch = 0f; age = 0f; top = QUIET; most = 0f; drums.reset(); forget() }

    private fun forget() { trace.fill(QUIET); risen = RISE; rising = 0f; least = 0f; fullest = 0f }

    /**
     * [pcm] je posledních pár desítek milisekund zvuku, 8 bitů kolem hodnoty 128. [span] je doba od minulého čtení.
     * [strength] je skutečná síla zvuku, když ji telefon zná, jinak 0.
     */
    @Synchronized fun hear(pcm: ByteArray, rate: Int, span: Float, strength: Float = 0f) {
        if (!pcm.contentEquals(last)) join(pcm, rate, pending + span - still)
        else if (pcm.all { it.toInt() == -128 }) { repeat((span * rate).toInt()) { strike(0f, rate) }; still += span }
        read(pcm, rate, span, strength)
    }

    private fun strike(v: Float, rate: Int) {
        if (!drums.add(v, rate)) return
        for (g in 0 until 3) if (drums.fresh[g] > 0) {
            strike[g] = drums.fresh[g]; drums.fresh[g] = 0f; counts[g]++
            if (g == 0) { punch += (drums.punch - punch) * 0.2f; power[0] = SOFT + (1 - SOFT) * max(min(drums.punch, peakDrive), drive) }
            else { clicks += 1 / MEMORY; power[g] = SOFT + (1 - SOFT) * drive }
        }
    }

    /** Výřezy se překrývají a čtou se nepravidelně. Údery se hledají v souvislém zvuku, nový díl se pozná podle shody se starým. */
    private fun join(pcm: ByteArray, rate: Int, span: Float) {
        if (last.size != pcm.size) return
        val guess = (span * rate).toInt().coerceIn(0, pcm.size)
        var shift = -1
        for (k in 0..pcm.size) {
            if (follows(pcm, guess + k)) shift = guess + k else if (follows(pcm, guess - k)) shift = guess - k
            if (shift >= 0) break
        }
        for (i in pcm.size - (if (shift < 0) guess else shift) until pcm.size) strike(((pcm[i].toInt() and 255) - 128) / 128f, rate)
    }

    private fun follows(pcm: ByteArray, shift: Int): Boolean {
        if (shift < 0 || shift > pcm.size - 64) return false
        for (i in 0 until pcm.size - shift) if (last[shift + i] != pcm[i]) return false
        return true
    }

    @Synchronized private fun read(pcm: ByteArray, rate: Int, span: Float, strength: Float) {
        pending += span
        if (pcm.contentEquals(last)) return // telefon ještě nemá nový zvuk
        val dt = min(pending, 0.2f)
        pending = 0f
        still = 0f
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
        Fourier.run(re, im, n)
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
        stir(db, dt)

        for (g in 0 until 3) {
            val a = max(1, (EDGE[g] / width).toInt()); val b = min(half - 1, (EDGE[g + 1] / width).toInt())
            var sum = 0f
            for (i in a..b) sum += re[i]
            sum /= b - a + 1
            mean[g] += (sum - mean[g]) * slow
            force[g] = min(1.6f, sum / (mean[g] * 2 + 1e-5f))
        }
        // Vlna začíná průchodem nulou nahoru, aby na místě neposkakovala.
        gain += (0.8f / max(peak, 0.03f) * scale - gain) * (1 - exp(-dt / 0.5f))
        var start = 0
        for (i in 1 until n / 2) if ((pcm[i - 1].toInt() and 255) - 128 - shift <= 0 && (pcm[i].toInt() and 255) - 128 - shift > 0) { start = i; break }
        for (i in 0 until WAVE) shape[i] = ((((pcm[start + i * (n / 2) / WAVE].toInt() and 255) - 128 - shift) / 128f) * gain).coerceIn(-1f, 1f)
    }

    /** Najde nástupy podle toho, o kolik pásma naráz zesílila, a sleduje hlasitost. */
    private fun stir(db: FloatArray, dt: Float) {
        val fresh = trace[0] <= QUIET
        var rise = 0f; var loud = 0f
        for (b in 0 until BANDS) {
            val above = (db[b] - top + 52).coerceAtLeast(0f)
            loud += above
            if (fresh) trace[b] = db[b]
            val d = db[b] - trace[b]
            rise += max(0f, d - 2) * min(1f, above / 14) * (if (b < 14) 2f else 1f)
            trace[b] += d * (1 - exp(-dt / 0.05f))
        }
        rise /= BANDS; loud /= BANDS
        risen = max(max(rise, RISE), risen * exp(-dt / 7))
        sinceAccent += dt
        val hit = ((rise / risen - 0.22f) / 0.5f).coerceIn(0f, 1f)
        if (hit > rising) rising = hit
        if (hit > 0.35f && sinceAccent > 0.15f) { accents++; accent = hit; sinceAccent = 0f } else if (sinceAccent < 0.06f) accent = max(accent, hit)
        if (fresh) { fill = loud; least = loud - 3; fullest = loud + 3 }
        fill += (loud - fill) * (1 - exp(-dt / (if (loud > fill) 0.04f else 0.12f)))
        val away = dt / 6 * (fullest - least)
        fullest = max(fill, fullest - away); least = min(fill, least + away)
    }

    @Synchronized fun step(dt: Float, playing: Boolean) {
        time += dt
        rising *= exp(-dt / 0.15f)
        val strong = if (playing && heard) rising else 0f
        pulse = if (strong > pulse) pulse + (strong - pulse) * (1 - exp(-dt / 0.02f)) else strong
        val high = if (!playing) 0f else if (!heard) 0.4f + 0.15f * sin(time * 0.9f) else ((fill - least) / max(fullest - least, 4f)).coerceIn(0f, 1f)
        swell += (high - swell) * (1 - exp(-dt / (if (high > swell) 0.05f + 0.13f * (1 - drive) else 0.18f + 0.15f * (1 - drive))))
        sinceHeard += dt
        if (sinceHeard > 1.2f) heard = false
        clicks *= exp(-dt / MEMORY)
        val drums = max(punch, ((clicks - 0.3f) / 0.6f).coerceIn(0f, 1f)).coerceIn(leastDrive, peakDrive)
        drive += (drums - drive) * (1 - exp(-dt / 1.2f))
        val calm = 1 - drive
        for (g in 0 until 3) {
            strike[g] *= exp(-dt / FADE[g])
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
        // V klidné skladbě se obraz se zpěvem zvolna vzdouvá, v rázné skáče.
        for (g in 0 until 3) {
            val v = 0.5f + (force[g] - 0.5f) * (1 - 0.2f * calm)
            parts[g] += ((if (playing) v else force[g]) - parts[g]) * (1 - exp(-dt / (if (v > parts[g]) 0.02f + 0.08f * calm else 0.16f + 0.2f * calm)))
        }
        val loud = if (!playing) 0f else if (!heard) 0.35f else ((short - top + 20) / 18).coerceIn(0f, 1f)
        energy += (loud - energy) * (1 - exp(-dt / 0.6f))
        val now = min(1f, 0.55f * parts[0] + 0.2f * parts[1] + 0.35f * blows[0] * power[0]) * (0.45f + 0.55f * energy)
        level += (now - level) * (1 - exp(-dt / (if (now > level) 0.03f + 0.07f * calm else 0.22f)))
        val near = 1 - exp(-dt / (0.02f + 0.02f * calm))
        for (i in 0 until WAVE) wave[i] += (shape[i] - wave[i]) * near
    }

    companion object {
        const val BANDS = 64
        const val WAVE = 128
        private const val SOFT = 0.12f
        private const val RISE = 0.9f // slabší nástup v dB je jen chvění tónu
        private val LEAST = floatArrayOf(0f, 0f, 0.1f, 0.6f, 0.8f)
        private val MOST = floatArrayOf(0.15f, 0.4f, 0.85f, 1f, 1f)
        private const val MEMORY = 6f // za kolik sekund se pozná změna povahy skladby
        private const val QUIET = -90f
        private const val LOW = 45f
        private const val SPAN = 250f // nejvyšší kmitočet je LOW * SPAN
        private val EDGE = floatArrayOf(40f, 150f, 2200f, 11000f)
        const val SILENT = 12f // z rozsahu 32768
        private val FADE = floatArrayOf(0.2f, 0.16f, 0.08f)
    }
}
