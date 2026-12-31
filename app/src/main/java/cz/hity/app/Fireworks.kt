package cz.hity.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.util.Log
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Oslava vítěze: stůl potemní a nad ním vybuchuje ohňostroj v rytmu fanfáry. V hlavním úderu se z jisker složí značka vítěze.
 * Poloha jisker se počítá přímo z času, nic se mezi snímky neukládá a zpomalení obraz nerozladí se zvukem.
 */
class Fireworks(ctx: Context, private val winners: List<Int>, accent: Int, second: Int) {
    private val audio = ctx.getSystemService(AudioManager::class.java)
    // Přehrávač na dobu fanfáry ztichne a po ní sám pokračuje.
    private val kind = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(kind)
        .setOnAudioFocusChangeListener { if (it < 0) hush() }.build()
    private var player: MediaPlayer? = null
    private var waited = 0f
    private var clock = -1f

    /** Čas fanfáry v sekundách, před prvním tónem záporný. */
    val time get() = clock
    val over get() = clock > Fanfare.LENGTH

    init {
        audio.requestAudioFocus(focus)
        val p = MediaPlayer()
        player = p
        try {
            p.setAudioAttributes(kind)
            ctx.resources.openRawResourceFd(R.raw.fanfara).use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            p.setOnPreparedListener { if (player === it) it.start() }
            p.setOnCompletionListener { hush() }
            p.setOnErrorListener { _, _, _ -> hush(); true }
            p.prepareAsync()
        } catch (e: Exception) { Log.w("Hity", "Fanfára nejde přehrát", e); hush() }
    }

    /** Fanfára skončí, obraz doběhne. */
    fun hush() {
        val p = player ?: return
        player = null
        p.release()
        audio.abandonAudioFocusRequest(focus)
    }

    /** Obraz se řídí zvukem. Když zvuk nehraje, běží podle hodin. */
    fun step(dt: Float) {
        pace += (dt - pace) * 0.05f
        val p = player
        val heard = if (p != null && p.isPlaying) p.currentPosition / 1000f else -1f
        if (clock < 0) {
            waited += dt
            if (heard > 0) clock = heard else if (p == null || waited > 1.5f) clock = 0f
        } else {
            clock += dt
            if (heard > 0) { val d = heard - clock; clock += if (abs(d) > 0.25f) d else d * 0.08f }
        }
        if (over) hush()
    }

    private class Stars(val n: Int) { val x = FloatArray(n); val y = FloatArray(n); val life = FloatArray(n); val luck = FloatArray(n) }

    private val colors = winners.map { Mark.color(it) }
    private val palette = listOf(GOLD, accent, second)
    private fun tint(s: Shell, k: Int) = if (s.tint == 0) colors[k % colors.size] else if (s.tint == 1) GOLD else palette[(s.tint - 1) % 3]

    /** Raketa s barvou a jiskrami. [player] je hráč, jehož značku kreslí, -1 koruna. */
    private inner class Item(val s: Shell, val color: Int, player: Int, seed: Int) { val stars = make(s, Random(seed * 71 + 5), player) }

    private val items = run {
        var next = 0
        Fanfare.shells.flatMapIndexed { i, s ->
            if (s.kind != Shell.Kind.MARK) return@flatMapIndexed listOf(Item(s, tint(s, if (s.tint == 0) next++ else 0), 0, i))
            // Jeden vítěz má značku po obou stranách, při remíze má každý svou.
            val all = if (winners.size == 1) winners + winners else winners; val n = all.size
            all.flatMapIndexed { k, p ->
                val x = if (n == 2) Fanfare.SIDE + k * (1 - 2 * Fanfare.SIDE) else (k + 1f) / (n + 1); val size = min(s.size, 0.50f / n)
                listOf(Item(Shell(s.at, x, s.y, size, s.kind, 0), Mark.color(p), p, i), Item(Shell(s.at + 0.22f, x, s.y - size * 1.75f, size * 0.62f, s.kind, 1), GOLD, -1, i))
            }
        }
    }
    private val lights = items.map { it.color }.distinct().associateWith { c -> val q = c and 0xFFFFFF; RadialGradient(0f, 0f, 1f, intArrayOf(q or (0xB0 shl 24), q or (0x48 shl 24), q or (0x12 shl 24), q), floatArrayOf(0f, 0.22f, 0.6f, 1f), Shader.TileMode.CLAMP) }

    private fun make(s: Shell, r: Random, player: Int): Stars = when (s.kind) {
        Shell.Kind.MARK -> (if (player < 0) Mark.crown(84) else Mark.outline(player, 120)).let { p -> Stars(p.size / 2).also { for (i in 0 until it.n) { it.x[i] = p[2 * i]; it.y[i] = p[2 * i + 1]; it.life[i] = 3.0f + 0.5f * r.nextFloat(); it.luck[i] = r.nextFloat() } } }
        Shell.Kind.RING -> Stars(84).also { val tilt = 0.35f + 0.5f * r.nextFloat(); val turn = r.nextFloat() * 3; for (i in 0 until it.n) {
            val core = i % 4 == 0; val a = 2 * PI.toFloat() * i / it.n; val u = cos(a); val v = sin(a) * tilt; val q = if (core) 0.34f * sqrt(r.nextFloat()) else 1f
            it.x[i] = q * (u * cos(turn) - v * sin(turn)); it.y[i] = q * (u * sin(turn) + v * cos(turn)); it.life[i] = if (core) 1f else 1.5f; it.luck[i] = r.nextFloat() } }
        Shell.Kind.MINE -> Stars(46).also { for (i in 0 until it.n) { val a = (r.nextFloat() - 0.5f) * 0.62f + (0.5f - s.x) * 0.55f; val v = 0.35f + 0.65f * r.nextFloat(); it.x[i] = sin(a) * v; it.y[i] = -cos(a) * v; it.life[i] = 0.7f + 0.6f * r.nextFloat(); it.luck[i] = r.nextFloat() } }
        else -> Stars(if (s.kind == Shell.Kind.CRACKLE) 180 else if (s.kind == Shell.Kind.WILLOW) 132 else 204).also { for (i in 0 until it.n) { // rovnoměrně na kouli, promítnuté do plochy
            val z = 1 - 2 * (i + 0.5f) / it.n; val a = i * 2.39996f + r.nextFloat() * 0.3f; val q = sqrt(1 - z * z) * (0.90f + 0.14f * r.nextFloat()) * (if (s.kind == Shell.Kind.SPHERE && i % 3 == 0) 0.48f else 1f) // koule má jádro v jiné barvě
            it.x[i] = q * cos(a); it.y[i] = q * sin(a); it.life[i] = (if (s.kind == Shell.Kind.WILLOW) 2.5f else if (s.kind == Shell.Kind.CRACKLE) 1.9f else 1.5f) * (0.75f + 0.35f * r.nextFloat()); it.luck[i] = r.nextFloat() } }
    }

    private val add = PorterDuffXfermode(PorterDuff.Mode.ADD)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.BUTT; xfermode = add }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; xfermode = add }
    private val light = Paint().apply { xfermode = add }
    private val lines = FloatArray(4 * 320)
    private val trails = FloatArray(4 * 320)
    private val points = FloatArray(2 * 320)
    private var pace = 0.016f // průměrná doba snímku, při pomalém kreslení je jisker méně

    private fun mix(a: Int, b: Int, k: Float) = Color.rgb((Color.red(a) + (Color.red(b) - Color.red(a)) * k).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * k).toInt(), (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).toInt())

    fun draw(c: Canvas, w: Float, h: Float) {
        val t = clock
        val night = min(1f, max(0f, if (t < 0) waited * 1.5f else 0.6f + t * 2)) * min(1f, max(0f, (Fanfare.LENGTH - t) / 1.4f))
        c.drawColor(Color.argb((222 * night).toInt(), 3, 5, 14))
        if (t < 0) return
        val unit = min(h, w * 0.8f)
        for (q in items) {
            val age = t - q.s.at
            if (age < 0) { if (age > -RISE && q.s.kind != Shell.Kind.MINE) rise(c, q.s, 1 + age / RISE, w, h, unit) } else if (age < 3.6f) burst(c, q.s, q.stars, q.color, age, w, h, unit)
        }
    }

    /** Stoupající raketa se zlatou stopou. */
    private fun rise(c: Canvas, s: Shell, k: Float, w: Float, h: Float, unit: Float) {
        fun x(q: Float) = (s.x + (0.5f - s.x) * 0.10f * (1 - q)) * w + sin(q * 9 + s.x * 20) * unit * 0.004f
        fun y(q: Float) = h * (1.02f + (s.y - 1.02f) * (1 - (1 - q) * (1 - q)))
        for (n in 0 until 7) {
            val a = max(0f, k - n * 0.035f); val b = max(0f, k - (n + 1) * 0.035f); val v = 1 - n / 7f
            line.color = GOLD; line.alpha = (60 * v).toInt(); line.strokeWidth = unit * 0.011f; c.drawLine(x(a), y(a), x(b), y(b), line)
            line.color = 0xFFFFF0CC.toInt(); line.alpha = (230 * v * v).toInt(); line.strokeWidth = unit * 0.0035f; c.drawLine(x(a), y(a), x(b), y(b), line)
        }
    }

    private fun burst(c: Canvas, s: Shell, p: Stars, color: Int, age: Float, w: Float, h: Float, unit: Float) {
        val cx = s.x * w; val cy = s.y * h; val r = s.size * unit
        val mine = s.kind == Shell.Kind.MINE; val willow = s.kind == Shell.Kind.WILLOW; val mark = s.kind == Shell.Kind.MARK
        // Záblesk osvítí stůl v barvě rakety a dohasíná s kouřem.
        val glow = 0.95f * exp(-age * 6) + 0.30f * exp(-age * 1.5f)
        if (glow > 0.02f) { val z = r * (if (mine) 1.1f else 2.5f); light.shader = lights.getValue(color); light.alpha = (255 * min(1f, glow)).toInt(); c.save(); c.translate(cx, cy); c.scale(z, z); c.drawRect(-1f, -1f, 1f, 1f, light); c.restore() }
        val drag = if (mine) 2.2f else if (mark) 4.5f else if (willow) 2.4f else 3.4f
        val fall = unit * (if (mine) 0.34f else if (mark) 0.004f else if (willow) 0.075f else 0.05f)
        val tail = if (willow) 0.30f else if (mark) 0.07f else if (mine) 0.10f else 0.13f
        fun far(a: Float) = 1 - exp(-drag * a)
        val a1 = far(age); val back = max(0f, age - tail); val a0 = far(back); val g1 = fall * age * age; val g0 = fall * back * back
        val old = max(0f, age - tail * 2.6f); val a2 = far(old); val g2 = fall * old * old
        // Tři skupiny, každá má svou barvu a pohasíná jinak rychle.
        for (group in 0..2) {
            var n = 0; var life = 0f; var all = 0
            for (i in group until p.n step if (pace > 0.030f && !mark) 6 else 3) {
                val x = p.x[i] * r; val y = p.y[i] * r; val luck = p.luck[i]
                life += p.life[i]; all++
                if (age > p.life[i]) continue
                val late = age / p.life[i]
                if (s.kind == Shell.Kind.CRACKLE && late > 0.35f && sin(age * (30 + 34 * luck) + luck * 40) < 0.25f) continue
                if ((willow || mark) && late > 0.6f && sin(age * (22 + 20 * luck) + luck * 40) < -0.35f) continue
                val hx = cx + x * a1; val hy = cy + y * a1 + g1; val j = 4 * n
                lines[j] = cx + x * a0; lines[j + 1] = cy + y * a0 + g0; lines[j + 2] = hx; lines[j + 3] = hy
                trails[j] = cx + x * a2; trails[j + 1] = cy + y * a2 + g2; trails[j + 2] = hx; trails[j + 3] = hy
                points[2 * n] = hx; points[2 * n + 1] = hy; n++
            }
            if (n == 0) continue
            val k = max(0f, 1 - age / (life / all * 1.12f)); val power = min(1f, k * 1.7f); val hot = exp(-age * 5)
            val hue = if (willow) mix(color, 0xFFFF6A14.toInt(), min(1f, age * 0.5f)) else if (s.kind == Shell.Kind.SPHERE && group == 0) (if (s.tint == 1) colors[0] else GOLD) else color
            fun lines(all: FloatArray, tone: Int, alpha: Float, wide: Float) { line.color = tone; line.alpha = (255 * alpha * power).toInt(); line.strokeWidth = unit * wide; c.drawLines(all, 0, 4 * n, line) }
            fun dots(tone: Int, alpha: Float, wide: Float) { dot.color = tone; dot.alpha = (255 * alpha * power).toInt(); dot.strokeWidth = unit * wide; c.drawPoints(points, 0, 2 * n, dot) }
            if (!mark) { lines(trails, hue, 0.30f, 0.0028f); lines(this.lines, hue, 0.16f, 0.012f) }
            lines(this.lines, mix(hue, Color.WHITE, 0.10f + 0.7f * hot), 0.85f, if (mark) 0.004f else 0.0036f)
            dots(hue, if (mark) 0.42f else 0.26f, if (mark) 0.026f else 0.017f)
            dots(mix(hue, Color.WHITE, if (mark) 0.35f else 0.6f), 1f, if (mark) 0.0105f else 0.0058f)
        }
    }

    companion object {
        private const val RISE = 0.8f
        private const val GOLD = 0xFFFFC24A.toInt()
    }
}
