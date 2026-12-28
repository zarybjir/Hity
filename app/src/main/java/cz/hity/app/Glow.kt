package cz.hity.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.media.audiofx.Visualizer
import android.os.SystemClock
import android.view.View
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** Síla hudby a jejích pásem, 0 až 1. S oprávněním podle zvuku telefonu, jinak v odhadnutém tempu žánru. */
class Beat(private val ctx: Context) {
    private var visualizer: Visualizer? = null
    private var peak = 1f
    @Volatile private var bass = 0f
    @Volatile private var heardAt = 0L
    private var level = 0f
    private var playing = false
    private var checkedAt = 0L
    private val heard = FloatArray(BANDS)
    private val peaks = FloatArray(BANDS) { 12f }

    /** Pásma od basů po výšky. */
    val bands = FloatArray(BANDS)

    fun start() {
        if (!allowed(ctx)) return
        // Některé telefony čtení společného výstupu nedovolí, potom zůstane odhadnuté tempo.
        visualizer = runCatching {
            Visualizer(0).apply {
                enabled = false
                captureSize = Visualizer.getCaptureSizeRange()[1]
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer, data: ByteArray, rate: Int) {}
                    override fun onFftDataCapture(v: Visualizer, data: ByteArray, rate: Int) = read(data)
                }, Visualizer.getMaxCaptureRate(), false, true)
                enabled = true
            }
        }.getOrNull()
    }

    fun stop() {
        visualizer?.let { runCatching { it.enabled = false; it.release() } }
        visualizer = null
    }

    private fun read(fft: ByteArray) {
        var sum = 0f
        for (i in 1..5) sum += hypot(fft[2 * i].toFloat(), fft[2 * i + 1].toFloat())
        if (sum > 5) heardAt = System.currentTimeMillis()
        peak = max(peak * 0.997f, max(sum, 20f))
        bass = sum / peak
        for (b in 0 until BANDS) {
            var top = 0f
            for (i in EDGES[b] until EDGES[b + 1]) top = max(top, hypot(fft[2 * i].toFloat(), fft[2 * i + 1].toFloat()))
            peaks[b] = max(peaks[b] * 0.997f, max(top, 6f))
            heard[b] = top / peaks[b]
        }
    }

    fun level(bpm: Int): Float {
        val now = System.currentTimeMillis()
        if (now - checkedAt > 400) {
            checkedAt = now
            playing = ctx.getSystemService(AudioManager::class.java).isMusicActive
        }
        val real = now - heardAt < 1500
        for (b in 0 until BANDS) {
            // Bez čtení zvuku: basy v tempu, výšky rychleji a slaběji.
            val beat = (now % (60000 / bpm)) / (60000f / bpm)
            val target = when {
                !playing -> 0f
                real -> heard[b]
                b < 10 -> exp(-3f * beat) * (0.95f - b * 0.03f)
                else -> (0.3f + 0.3f * sin(now * 0.004f * (1 + b % 5 * 0.4f) + b)) * (0.5f + 0.5f * exp(-3f * ((beat * 2) % 1f)))
            }
            bands[b] = max(target, bands[b] * 0.88f)
        }
        val target = when {
            !playing -> 0f
            real -> bass * bass
            else -> exp(-3.5f * (now % (60000 / bpm)) / (60000f / bpm)) * 0.8f
        }
        level = max(target, level * 0.9f)
        return level
    }

    companion object {
        const val ON = "svetla"
        const val BANDS = 32
        // Hranice pásem v bodech spektra, výš jsou pásma širší. První bod je stejnosměrná složka.
        private val EDGES = IntArray(BANDS + 1).also { e -> e[0] = 1; for (i in 1..BANDS) e[i] = max(e[i - 1] + 1, Math.pow(220.0, i / BANDS.toDouble()).toInt()) }

        fun set(ctx: Context, on: Boolean) = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE).edit().putBoolean(ON, on).apply()
        fun permitted(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        fun allowed(ctx: Context) = permitted(ctx) && ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE).getBoolean(ON, false)
    }
}

/** Skleněný stůl: světla a vizualizace pod sklem. Motiv vychází z žánru, jeho barvy z ID skladby, aby neprozradily rok. */
class Glow(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE)
    private val dp = ctx.resources.displayMetrics.density
    private val scene = Scene(dp)
    private var mood = Mood.CALM
    private var motif = Motif.CALM
    private var look = Look.CALM
    private var before = Look.CALM.base
    private var lights = emptyList<Shader>()
    private var since = 0L
    private var w = 0f
    private var h = 0f
    // Světla jsou rozmazaná, stačí je počítat v malém rozlišení a roztáhnout.
    private var small = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private var smallCanvas = Canvas(small)
    private var rim = Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8)
    private val stretch = Paint(Paint.FILTER_BITMAP_FLAG)
    private val area = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val matrix = Matrix()
    private val pane = RectF()
    private val sheen = Path()
    private var sheenFill: Shader? = null
    private var edge: Shader? = null
    private var turn = 0f

    /** Barva skladby pro mezeru a obrysy. */
    val color get() = look.colors[0]
    val bright get() = look.bright

    /** Kolem skryté kartičky je na neonovém stole záře, jinde stín. */
    val halo get() = if (look.glow > 0) color else Color.BLACK

    /** Bez skladby svítí klidná úvodní obrazovka. */
    fun song(song: Song?) {
        before = look.base
        mood = Mood.of(song)
        motif = Mood.motif(song)
        look = motif.looks[((song?.youtube?.hashCode() ?: 0) and 0xFFFF) % motif.looks.size]
        lights = look.colors.map { RadialGradient(0f, 0f, 1f, intArrayOf(it, it and 0xFFFFFF or (0x55 shl 24), it and 0xFFFFFF), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP) }
        since = SystemClock.uptimeMillis()
    }

    /** Plocha pro vizualizaci, její střed a dosah. */
    fun space(space: RectF, cx: Float, cy: Float, r: Float) = scene.size(space, cx, cy, r)

    /** Vizualizace je přes celou plochu, dokud ji nezmenší [space]. */
    fun size(w: Float, h: Float) {
        this.w = w
        this.h = h
        scene.size(RectF(0f, 0f, w, h), w / 2, h / 2, minOf(w, h) * 0.55f)
        val m = 8 * dp
        pane.set(m, m, w - m, h - m)
        sheen.rewind()
        sheen.moveTo(w * 0.05f, 0f); sheen.lineTo(w * 0.45f, 0f); sheen.lineTo(w * 0.05f - h * 0.25f, h); sheen.lineTo(-w * 0.35f - h * 0.25f, h); sheen.close()
        sheenFill = LinearGradient(0f, 0f, 0f, h, 0x1CFFFFFF, 0x02FFFFFF, Shader.TileMode.CLAMP)
        area.set(0f, 0f, w, h)
        small = Bitmap.createBitmap((w / SMALL).toInt() + 1, (h / SMALL).toInt() + 1, Bitmap.Config.ARGB_8888)
        smallCanvas = Canvas(small).apply { scale(small.width / w, small.height / h) }
        rim = Bitmap.createBitmap((w / 3).toInt() + 1, (h / 3).toInt() + 1, Bitmap.Config.ALPHA_8)
        Canvas(rim).apply {
            scale(rim.width / w, rim.height / h)
            line.shader = null
            line.color = Color.BLACK
            line.alpha = 30
            for (k in 1..12) { line.strokeWidth = k * 2.2f * dp; drawRoundRect(pane, 26 * dp, 26 * dp, line) }
        }
        edge = LinearGradient(0f, 0f, w, h, intArrayOf(0xB0FFFFFF.toInt(), 0x20FFFFFF, 0x10FFFFFF, 0x80FFFFFF.toInt()), null, Shader.TileMode.CLAMP)
    }

    private fun orb(i: Int, x: Float, y: Float, r: Float, alpha: Float) {
        val s = lights[i]
        matrix.setScale(r, r); matrix.postTranslate(x, y)
        s.setLocalMatrix(matrix)
        paint.shader = s
        paint.alpha = (255 * alpha.coerceIn(0f, 1f)).toInt()
        smallCanvas.drawRect(maxOf(0f, x - r), maxOf(0f, y - r), minOf(w, x + r), minOf(h, y + r), paint)
        paint.shader = null
    }

    /** Vrací sílu hudby pro ostatní části stolu. */
    fun draw(canvas: Canvas, dt: Float, beat: Beat): Float {
        val level = beat.level(mood.bpm)
        turn += dt * (mood.bpm / 100f) * (0.25f + level * 0.9f)
        val fade = ((SystemClock.uptimeMillis() - since) / 900f).coerceIn(0f, 1f)
        small.eraseColor(mix(before, look.base, fade))
        if (look.light > 0) for (i in 0 until 4) {
            val a = turn * (0.55f + i * 0.13f) + i * 1.7f
            orb(i, w * (0.5f + 0.42f * cos(a)), h * (0.5f + 0.42f * sin(a * 0.83f + i)),
                max(w, h) * (0.32f + 0.16f * level * (if (i % 2 == 0) 1f else 0.5f)), look.light * fade * (0.5f + 0.5f * level))
        }
        val scenes = prefs.getBoolean(SCENES, true) // vypnuté vizualizace nechají jen barvu stolu a světla
        if (scenes) {
            scene.step(mood, look, beat, level, dt)
            scene.lights(motif) { i, x, y, r, a -> orb(i, x, y, r, a * fade) }
        }
        canvas.drawBitmap(small, null, area, stretch)
        // Sklo: matný povlak, pod ním vizualizace, odlesk a hrana, na neonovém stole svítící s hudbou.
        val corner = 26 * dp
        if (look.glow > 0) {
            paint.color = 0x7A080A18
            canvas.drawRoundRect(pane, corner, corner, paint)
        }
        paint.color = Color.BLACK
        if (scenes) scene.draw(canvas, motif, fade)
        if (look.glow == 0f) canvas.drawRect(area, grain) // zrno papíru místo záře
        paint.color = 0x12FFFFFF
        canvas.drawRoundRect(pane, corner, corner, paint)
        paint.color = Color.BLACK
        paint.shader = sheenFill
        canvas.drawPath(sheen, paint)
        paint.shader = null
        // Bez neonu je okraj jen jemně zatmavený.
        paint.color = halo
        paint.alpha = if (look.glow > 0) (255 * fade * look.glow * (0.3f + 0.7f * level)).toInt() else 70
        canvas.drawBitmap(rim, null, area, paint)
        line.color = Color.BLACK
        line.shader = edge
        line.strokeWidth = 1.5f * dp
        canvas.drawRoundRect(pane, corner, corner, line)
        return level
    }

    private fun mix(a: Int, b: Int, k: Float): Int {
        fun part(shift: Int) = ((a shr shift and 255) * (1 - k) + (b shr shift and 255) * k).toInt() shl shift
        return (0xFF shl 24) or part(16) or part(8) or part(0)
    }

    companion object {
        const val SCENES = "vizualizace"
        private val grain = Paint().apply {
            val random = kotlin.random.Random(7)
            val dots = IntArray(128 * 128) { val v = random.nextInt(26); if (random.nextBoolean()) v shl 24 else (v shl 24) or 0xFFFFFF }
            shader = BitmapShader(Bitmap.createBitmap(dots, 128, 128, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        }
        private const val SMALL = 10
    }
}

/** Skleněné pozadí ostatních obrazovek, stejné jako herní stůl. */
class Glass(ctx: Context, private val song: () -> Song?) : View(ctx) {
    private val beat = Beat(ctx.applicationContext)
    private val glow = Glow(ctx)
    private var shown: Song? = null
    private var frame = 0L

    init { glow.song(null) }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (song() != null) beat.start() }
    override fun onDetachedFromWindow() { beat.stop(); super.onDetachedFromWindow() }
    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) = glow.size(w.toFloat(), h.toFloat())

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val next = song()
        if (next !== shown) { shown = next; glow.song(next) }
        glow.draw(canvas, ((now - frame) / 1000f).coerceIn(0f, 0.05f), beat)
        frame = now
        // Klidnému úvodu stačí méně snímků.
        if (next == null) postInvalidateDelayed(33) else postInvalidateOnAnimation()
    }
}
