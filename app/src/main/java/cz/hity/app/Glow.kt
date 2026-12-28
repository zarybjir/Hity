package cz.hity.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.Visualizer
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import kotlin.math.ceil
import kotlin.math.max

/**
 * Zvuk pro vizualizaci. Vyžaduje oprávnění a zapnutou volbu, jinak se obraz jen klidně vlní.
 * Nejdřív se čte přímo výstup telefonu. Některé telefony ho jiným aplikacím nedají, potom se hudba poslouchá mikrofonem.
 */
class Beat(private val ctx: Context) {
    val spectrum = Spectrum()
    private val audio = ctx.getSystemService(AudioManager::class.java)
    @Volatile private var reader: Reader? = null
    @Volatile private var playing = false
    @Volatile private var fault = "" // poslední chyba zdroje zvuku
    private var checkedAt = 0L
    private var triedAt = 0L
    private var silentSince = 0L

    private abstract inner class Reader : Thread("zvuk") {
        @Volatile var run = true
    }

    /**
     * Výstup telefonu. Android každý kousek zesílí naplno, takže v něm údery zanikají. Skutečnou sílu proto doplňuje jeho
     * měření hlasitosti, které je přesné i při ztlumeném telefonu. Čte se častěji, než telefon připravuje nové kousky.
     */
    private inner class Direct(private val v: Visualizer) : Reader() {
        override fun run() {
            val pcm = ByteArray(v.captureSize)
            val measured = Visualizer.MeasurementPeakRms()
            val exact = runCatching { v.setMeasurementMode(Visualizer.MEASUREMENT_MODE_PEAK_RMS) == Visualizer.SUCCESS }.getOrDefault(false)
            // Zvuk se míchá po celých násobcích výstupního bloku, nejméně po 20 ms.
            val block = (audio.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toFloatOrNull() ?: 960f) / (audio.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toFloatOrNull() ?: 48000f)
            val loudness = Loudness(if (block > 0) block * ceil(0.02f / block) else 0.02f)
            var last = SystemClock.elapsedRealtimeNanos()
            try {
                while (run) {
                    val now = SystemClock.elapsedRealtimeNanos()
                    val span = ((now - last) / 1e9f).coerceAtMost(0.2f)
                    last = now
                    if (playing) {
                        val known = exact && v.getMeasurementPeakRms(measured) == Visualizer.SUCCESS
                        if (known) loudness.measure(measured.mRms, measured.mPeak, span)
                        if (v.getWaveForm(pcm) == Visualizer.SUCCESS) spectrum.hear(pcm, v.samplingRate / 1000, span, if (known) loudness.now else 0f)
                    }
                    sleep(if (playing) 8 else 100)
                }
            } catch (e: Exception) {
                Log.w("Hity", "Čtení zvuku skončilo", e) // za chvíli se zkusí znovu
            }
            runCatching { v.enabled = false }
            v.release()
        }
    }

    /** Hudba z reproduktoru přes mikrofon. Zvuk se hned rozebere a zahodí. */
    private inner class Room(private val mic: AudioRecord) : Reader() {
        override fun run() {
            val piece = ShortArray(512)
            val sound = ShortArray(1024)
            try {
                mic.startRecording()
                while (run) {
                    val n = mic.read(piece, 0, piece.size)
                    if (n < 0) { fault = "M$n"; break }
                    if (n == 0) { sleep(20); continue }
                    if (!playing) continue
                    System.arraycopy(sound, n, sound, 0, sound.size - n)
                    System.arraycopy(piece, 0, sound, sound.size - n, n)
                    spectrum.listen(sound, mic.sampleRate, n / mic.sampleRate.toFloat())
                    if (!spectrum.heard) fault = if (Build.VERSION.SDK_INT >= 29 && mic.activeRecordingConfiguration?.isClientSilenced == true) "MT" else "M0"
                }
            } catch (e: Exception) {
                Log.w("Hity", "Poslech mikrofonem skončil", e)
                fault = "MX"
            }
            runCatching { mic.stop() }
            mic.release()
        }
    }

    private fun direct(): Reader {
        val v = Visualizer(0)
        try {
            v.enabled = false
            v.captureSize = 1024.coerceIn(Visualizer.getCaptureSizeRange()[0], Visualizer.getCaptureSizeRange()[1])
            check(v.setEnabled(true) == Visualizer.SUCCESS)
        } catch (e: Exception) { v.release(); throw e }
        fault = "V0"
        return Direct(v)
    }

    @SuppressLint("MissingPermission") // kontroluje start()
    private fun room(): Reader {
        // Zdroj bez úprav pro řeč, které by hudbu tlumily.
        val source = if (audio.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true") MediaRecorder.AudioSource.UNPROCESSED else MediaRecorder.AudioSource.VOICE_RECOGNITION
        val rate = 44100
        val least = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val mic = AudioRecord(source, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(least, 4096))
        if (mic.state != AudioRecord.STATE_INITIALIZED) { mic.release(); error("mikrofon") }
        return Room(mic)
    }

    @Synchronized fun start() {
        if (!allowed(ctx)) return
        triedAt = SystemClock.uptimeMillis()
        // Starší čtení se zahodí, až když se podaří nové.
        runCatching { if (byMic) room() else direct() }.onSuccess { r ->
            stop()
            spectrum.tune(byMic)
            reader = r
            r.start()
        }.onFailure {
            Log.w("Hity", "Zvuk se nepodařilo otevřít", it)
            fault = if (byMic) "M!" else "V!"
            triedAt -= 2000 // druhá cesta se zkusí dřív
        }
    }

    @Synchronized fun stop() {
        reader?.run = false
        reader = null
    }

    /** [idle]: bez skladby se obraz klidně vlní. */
    fun step(dt: Float, idle: Boolean = false) {
        val now = SystemClock.uptimeMillis()
        if (now - checkedAt > 300) {
            checkedAt = now
            playing = audio.isMusicActive
            if (spectrum.heard && !byMic) works = true
            // Když zvuk nepřichází, střídají se obě cesty. Osvědčená dostane víc času, skladba může mít tichý začátek.
            if (playing && !idle && !spectrum.heard && now - triedAt > (if (byMic || works) 8000 else 3000)) {
                if (byMic || Listening.running) byMic = !byMic
                start()
            }
        }
        if (!playing || spectrum.heard) silentSince = now
        deaf = now - silentSince > 9000
        spectrum.step(dt, playing || idle)
    }

    /** Hudba hraje, ale vizualizace ji delší dobu neslyší. */
    @Volatile var deaf = false
        private set

    /** Důvod pro hráče a krátký kód, podle kterého jde chybu dohledat. */
    val trouble get() = if (!permitted(ctx)) "chybí povolení" else if (!allowed(ctx)) "volba Podle hudby je vypnutá"
        else "telefon nepředává zvuk ani mikrofonem (kód ${Build.VERSION.SDK_INT}-$fault${if (Listening.running) "" else "-S"})"

    /** Stav pro nabídku. */
    val state get() = if (!permitted(ctx)) "chybí povolení" else if (!allowed(ctx)) "vypnuto" else if (!spectrum.heard) "zvuk není slyšet" else if (byMic) "mikrofonem" else "zapnuto"

    companion object {
        const val ON = "svetla"
        @Volatile private var byMic = false // platí i pro další skladby
        @Volatile private var works = false

        fun set(ctx: Context, on: Boolean) = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE).edit().putBoolean(ON, on).apply()
        fun permitted(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        fun allowed(ctx: Context) = permitted(ctx) && ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE).getBoolean(ON, false)
    }
}

/** Skleněná deska nad vizualizací: hrana, odlesky a okraj, který na neonovém stole svítí s hudbou. */
class Glow(ctx: Context, private val stage: Stage) {
    private val dp = ctx.resources.displayMetrics.density
    private var w = 0f
    private var h = 0f
    private var rim = Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8)
    private val area = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM; textAlign = Paint.Align.CENTER }
    private val matrix = Matrix()
    private val pane = RectF()
    private var slab = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private var glint: Shader? = null
    private var turn = 0f

    /** Barva skladby pro mezeru a obrysy. */
    val color get() = stage.look.colors[0]
    val bright get() = stage.look.bright

    /** Kolem skryté kartičky je na neonovém stole záře, jinde stín. */
    val halo get() = if (stage.look.glow > 0) color else Color.BLACK

    fun size(w: Float, h: Float) {
        this.w = w
        this.h = h
        val m = 5 * dp
        pane.set(m, m, w - m, h - m)
        area.set(0f, 0f, w, h)
        rim = Bitmap.createBitmap((w / 3).toInt() + 1, (h / 3).toInt() + 1, Bitmap.Config.ALPHA_8)
        Canvas(rim).apply {
            scale(rim.width / w, rim.height / h)
            line.shader = null
            line.color = Color.BLACK
            line.alpha = 30
            for (k in 1..12) { line.strokeWidth = k * 2.2f * dp; drawRoundRect(pane, 26 * dp, 26 * dp, line) }
        }
        slab = Bitmap.createBitmap(max(1, w.toInt()), max(1, h.toInt()), Bitmap.Config.ARGB_8888)
        plate(Canvas(slab))
        glint = LinearGradient(0f, 0f, h * 0.55f, h * 0.2f, intArrayOf(0xFFFFFF, 0x30FFFFFF, 0x0CFFFFFF, 0x24FFFFFF, 0xFFFFFF), floatArrayOf(0f, 0.3f, 0.5f, 0.62f, 1f), Shader.TileMode.CLAMP)
    }

    /** Tlustá skleněná deska: nazelenalá broušená hrana, stín pod ní a ostré odlesky okna. Kreslí se jednou při změně velikosti. */
    private fun plate(canvas: Canvas) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val l = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val corner = 26 * dp
        val bevel = 7 * dp
        fun ring(inset: Float, width: Float) {
            l.strokeWidth = width
            val r = RectF(pane).apply { inset(inset, inset) }
            canvas.drawRoundRect(r, corner - inset, corner - inset, l)
        }
        fun diagonal(vararg colors: Long) = LinearGradient(0f, 0f, w, h, IntArray(colors.size) { colors[it].toInt() }, null, Shader.TileMode.CLAMP)
        // Rám stolu kolem desky.
        val around = Path().apply { fillType = Path.FillType.EVEN_ODD; addRect(0f, 0f, w, h, Path.Direction.CW); addRoundRect(pane, corner, corner, Path.Direction.CW) }
        p.color = 0x8C04060C.toInt()
        canvas.drawPath(around, p)
        // Lehké zabarvení skla a stín, který hrana vrhá dovnitř.
        p.color = 0x16289C94
        canvas.drawRoundRect(pane, corner, corner, p)
        l.color = 0x0B000000
        for (k in 1..9) ring(bevel + k * dp, 2f * k * dp)
        // Odlesky okna, oříznuté broušenou hranou.
        p.color = Color.BLACK
        canvas.save()
        val inside = RectF(pane).apply { inset(bevel, bevel) }
        canvas.clipPath(Path().apply { addRoundRect(inside, corner - bevel, corner - bevel, Path.Direction.CW) })
        fun streak(from: Float, to: Float, strong: Int, weak: Int) {
            val lean = h * 0.42f
            p.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(strong shl 24 or 0xFFFFFF, weak shl 24 or 0xFFFFFF, (strong * 0.45f).toInt() shl 24 or 0xFFFFFF), floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
            canvas.drawPath(Path().apply { moveTo(w * from + lean, 0f); lineTo(w * to + lean, 0f); lineTo(w * to - lean, h); lineTo(w * from - lean, h); close() }, p)
        }
        streak(0.03f, 0.19f, 0x42, 0x0E)
        streak(0.205f, 0.23f, 0x34, 0x0A)
        streak(0.70f, 0.83f, 0x2E, 0x0A)
        streak(0.845f, 0.856f, 0x2A, 0x08)
        p.shader = LinearGradient(0f, 0f, 0f, h * 0.2f, 0x38FFFFFF, 0xFFFFFF, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h * 0.2f, p)
        p.shader = null
        canvas.restore()
        // Broušená hrana: světlo přichází zleva shora a zespodu prosvítá zeleň skla.
        l.color = Color.BLACK
        l.shader = diagonal(0xB8E9FFFB, 0x5C8FD8CC, 0x46225F58, 0x6A2F8A7E, 0x9CC8FFF2)
        ring(bevel / 2, bevel)
        l.shader = diagonal(0xF0FFFFFF, 0x60FFFFFF, 0x30FFFFFF, 0x50FFFFFF, 0xC0FFFFFF)
        ring(0f, 1.4f * dp)
        l.shader = diagonal(0x70000000, 0x38103A36, 0x60FFFFFF, 0xB0FFFFFF, 0xE0FFFFFF)
        ring(bevel, 1.2f * dp)
        // Jiskry v rozích.
        for ((x, y) in listOf(pane.left + corner * 0.45f to pane.top + corner * 0.45f, pane.right - corner * 0.45f to pane.bottom - corner * 0.45f)) {
            val r = 26 * dp
            p.shader = RadialGradient(x, y, r, intArrayOf(0xC8FFFFFF.toInt(), 0x30FFFFFF, 0xFFFFFF), floatArrayOf(0f, 0.3f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(x, y, r, p)
        }
    }

    /** Krátké sdělení na spodní hraně [bottom], když obraz nereaguje na hudbu. */
    fun hint(canvas: Canvas, bottom: Float) {
        val text = stage.hint ?: return
        words.textSize = 13 * dp
        words.textSize *= minOf(1f, (w - 48 * dp) / words.measureText(text))
        val half = words.measureText(text) / 2 + 12 * dp
        area.set(w / 2 - half, bottom - 26 * dp, w / 2 + half, bottom)
        paint.color = 0xB4060A14.toInt()
        canvas.drawRoundRect(area, 13 * dp, 13 * dp, paint)
        area.set(0f, 0f, w, h)
        canvas.drawText(text, w / 2, bottom - 8.5f * dp, words)
    }

    /** Vrací sílu hudby pro ostatní části stolu. */
    fun draw(canvas: Canvas, dt: Float): Float {
        val level = stage.beat.spectrum.level
        turn += dt * (0.25f + level * 0.9f)
        if (!stage.drawing) canvas.drawColor(stage.look.base) // než se vizualizace rozběhne
        val glow = stage.look.glow
        paint.color = halo
        paint.alpha = if (glow > 0) (255 * glow * (0.45f + 0.55f * level)).toInt() else 70
        canvas.drawBitmap(rim, null, area, paint)
        canvas.drawBitmap(slab, 0f, 0f, null)
        // Odlesk, který se po skle pomalu přesouvá.
        val x = ((turn * 0.09f) % 1f) * (w + h * 2.4f) - h * 1.4f
        matrix.setTranslate(x, 0f)
        glint?.setLocalMatrix(matrix)
        paint.color = Color.BLACK
        paint.shader = glint
        canvas.drawRoundRect(pane, 26 * dp, 26 * dp, paint)
        paint.shader = null
        return level
    }
}

/** Skleněné pozadí ostatních obrazovek, stejné jako herní stůl. */
class Glass(ctx: Context, private val song: () -> Song?) : FrameLayout(ctx) {
    private val stage = Stage(ctx)
    private var shown: Song? = null

    init {
        addView(stage, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        addView(Sheet(ctx), LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
    }

    private inner class Sheet(ctx: Context) : View(ctx) {
        private val glow = Glow(ctx, stage)
        private var frame = 0L

        override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) = glow.size(w.toFloat(), h.toFloat())

        override fun onDraw(canvas: Canvas) {
            val now = SystemClock.uptimeMillis()
            val next = song()
            if (next !== shown) { shown = next; stage.song(next) }
            glow.draw(canvas, ((now - frame) / 1000f).coerceIn(0f, 0.05f))
            frame = now
            glow.hint(canvas, height - 12 * resources.displayMetrics.density)
            // Klidnému úvodu stačí méně snímků.
            if (next == null) postInvalidateDelayed(33) else postInvalidateOnAnimation()
        }
    }
}
