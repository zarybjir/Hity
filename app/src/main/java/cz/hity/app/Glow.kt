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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Zvuk pro vizualizaci. Vyžaduje oprávnění a zapnutou volbu, jinak se obraz jen klidně vlní.
 * Přednost má přímé čtení výstupu telefonu. Dokud nic nevrací, hudba se poslouchá mikrofonem, obě cesty se střídají samy.
 */
class Beat(private val ctx: Context) {
    val spectrum = Spectrum()
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private var readers = emptyList<Reader>()
    @Volatile var playing = false
        private set
    @Volatile private var since = 0L // od kdy hudba hraje
    @Volatile private var directAt = -10_000L // kdy naposled přišel zvuk přímo z výstupu
    @Volatile private var directFrom = 0L // od kdy z výstupu přichází bez přerušení
    @Volatile var byMic = false
        private set
    @Volatile private var force = 0f // poslední naměřená síla zvuku bez jakýchkoli úprav
    @Volatile private var forceAt = -10_000L
    @Volatile private var output = "V0" // poslední potíž přímého čtení a mikrofonu
    @Volatile private var room = "M0"
    @Volatile private var patience = 1200 // po jak dlouhém tichu v ms se hledá jiná cesta
    private val prefs = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE)

    /** O kolik ms se obraz zdrží. Telefon předává zvuk dřív, než vyjde z reproduktoru. Hodnotu upřesní testovací skladba. */
    @Volatile var delay = prefs.getInt(DELAY, 20)
        set(v) { field = v.coerceIn(0, 250); prefs.edit().putInt(DELAY, field).apply() }

    /** Kolik snímků za sekundu telefon naposled zvládal s vizualizací, 0 neznámo. */
    @Volatile var frames = 0

    private var silentSince = 0L
    private var checkedAt = 0L
    private var music = false

    private abstract inner class Reader(private val before: Reader?) : Thread("zvuk") {
        @Volatile var run = true

        abstract fun listen()

        override fun run() {
            before?.join(1000) // dvě čtečky najednou by si překážely
            listen()
        }
    }

    @Synchronized private fun source(mic: Boolean) {
        if (byMic == mic) return
        byMic = mic
        spectrum.tune(mic)
    }

    /** Přečtený kousek zvuku, který čeká, až bude slyšet. */
    private class Slice(var pcm: ByteArray) { var at = 0L; var rate = 0; var span = 0f; var force = 0f }

    /**
     * Výstup telefonu. Čtečka zůstává na výstupu, který byl běžný při jejím otevření. Přehrávač ale může hrát na jiném a při
     * každé skladbě ho změnit, proto se po chvíli ticha otevře znovu. Zesílený zvuk má každý kousek stejně silný.
     */
    private inner class Direct(before: Reader?) : Reader(before) {
        override fun listen() {
            val measured = Visualizer.MeasurementPeakRms()
            var loudAt = 0L
            var mixed = 0L // do kdy se ještě vrací zvuk čtený předchozím způsobem
            var plain = false // zvuk tak, jak hraje, bez zesílení
            var v: Visualizer? = null
            var exact = false
            var pcm = ByteArray(0)
            var old = ByteArray(0)
            var tries = 0
            var proven = false // tahle skladba už byla slyšet
            val waiting = ArrayDeque<Slice>()
            val spare = ArrayDeque<Slice>()
            var skipped = 0f // čas čtení, která se nepoužila
            var quietAt = 0L
            var last = SystemClock.elapsedRealtimeNanos()
            var checkedAt = 0L
            while (run) {
                val now = SystemClock.uptimeMillis()
                if (now - checkedAt > 100) {
                    checkedAt = now
                    val active = audio.isMusicActive
                    if (active && !playing) { since = now; quietAt = now; tries = 0; proven = false; patience = 1200 }
                    playing = active
                }
                val nano = SystemClock.elapsedRealtimeNanos()
                val span = ((nano - last) / 1e9f).coerceAtMost(0.2f)
                last = nano
                if (!playing) { spare += waiting; waiting.clear(); rest(50); continue }
                try {
                    val open = v ?: Visualizer(0).also { new ->
                        v = new
                        new.enabled = false
                        new.captureSize = 1024.coerceIn(Visualizer.getCaptureSizeRange()[0], Visualizer.getCaptureSizeRange()[1])
                        exact = runCatching { new.setMeasurementMode(Visualizer.MEASUREMENT_MODE_PEAK_RMS) == Visualizer.SUCCESS }.getOrDefault(false)
                        check(new.setEnabled(true) == Visualizer.SUCCESS)
                        pcm = ByteArray(new.captureSize); old = ByteArray(new.captureSize)
                        if (plain) plain = new.setScalingMode(Visualizer.SCALING_MODE_AS_PLAYED) == Visualizer.SUCCESS
                        output = "V0"
                    }
                    val known = exact && open.getMeasurementPeakRms(measured) == Visualizer.SUCCESS
                    // Nahlas se čte přímo to, co hraje. Potichu by z osmi bitů nic nezbylo, tam zůstává zesílený zvuk a průměrná síla.
                    val usual = if (known) 10f.pow(measured.mRms / 2000f) else 0f
                    if (!plain || usual > 0.008f) loudAt = now // krátká pauza ve skladbě není důvod ke změně
                    if (known && if (plain) now - loudAt > 4000 else usual > 0.012f) {
                        val mode = if (plain) Visualizer.SCALING_MODE_NORMALIZED else Visualizer.SCALING_MODE_AS_PLAYED
                        if (open.setScalingMode(mode) == Visualizer.SUCCESS) { plain = !plain; mixed = now + 300 }
                    }
                    // Po přesunu hudby na jiný výstup se ještě chvíli vrací poslední kousek, ten se nepočítá.
                    val read = open.getWaveForm(pcm) == Visualizer.SUCCESS
                    val sound = read && pcm.any { abs((it.toInt() and 255) - 128) > (if (plain) 0 else 2) }
                    if (sound && !pcm.contentEquals(old)) {
                        pcm.copyInto(old)
                        if (now - directAt > 600) directFrom = now
                        directAt = now; quietAt = now; tries = 0; proven = true; patience = 2500
                        source(false)
                    }
                    if (mixed > 0 && now > mixed) { mixed = 0; spare += waiting; waiting.clear(); spectrum.tune(false) }
                    skipped += span
                    if (!byMic && mixed == 0L && (sound || read && pcm.all { it == ZERO })) {
                        val s = spare.removeFirstOrNull()?.takeIf { it.pcm.size == pcm.size } ?: Slice(ByteArray(pcm.size))
                        pcm.copyInto(s.pcm); s.at = now; s.rate = open.samplingRate / 1000; s.span = skipped
                        s.force = if (!sound) 0f else if (plain || !known) rms(pcm) else usual
                        waiting += s
                        skipped = 0f
                    }
                    while (waiting.isNotEmpty() && now - waiting.first().at >= delay) {
                        val s = waiting.removeFirst()
                        spectrum.hear(s.pcm, s.rate, s.span, s.force)
                        if (s.force > 0) { force = s.force; forceAt = now }
                        spare += s
                    }
                    if (now - quietAt > (if (proven) patience.toLong() else 400L + 300 * min(tries, 9))) { shut(v); v = null; tries++; quietAt = now }
                } catch (e: Exception) {
                    if (output != "V!") Log.w("Hity", "Výstup zvuku nejde číst", e)
                    output = "V!"
                    shut(v); v = null
                    rest(500)
                }
                rest(8)
            }
            shut(v)
        }

        private fun shut(v: Visualizer?) { v?.let { runCatching { it.enabled = false }; it.release() } }
    }

    /** Hudba z reproduktoru přes mikrofon. Zvuk se hned rozebere a zahodí. Mikrofon je otevřený, jen dokud výstup mlčí. */
    private inner class Room(before: Reader?) : Reader(before) {
        override fun listen() {
            val piece = ShortArray(512)
            val sound = ShortArray(1024)
            var mic: AudioRecord? = null
            while (run) {
                val now = SystemClock.uptimeMillis()
                val quiet = now - max(directAt, since) // jak dlouho hudba hraje a výstup mlčí
                val steady = now - directAt < 600 && now - directFrom > 2000
                if (!playing || !Listening.running || (if (mic == null) quiet < patience else steady)) {
                    mic?.let(::shut); mic = null
                    rest(50); continue
                }
                try {
                    val m = mic ?: open().also { mic = it; it.startRecording() }
                    val n = m.read(piece, 0, piece.size)
                    check(n >= 0) { "čtení $n" }
                    if (n == 0) { rest(20); continue }
                    System.arraycopy(sound, n, sound, 0, sound.size - n)
                    System.arraycopy(piece, 0, sound, sound.size - n, n)
                    if (SystemClock.uptimeMillis() - max(directAt, since) < 1000) continue // výstup zase předává zvuk, krátká mezera nevadí
                    source(true)
                    val power = rms(sound)
                    if (power * 32768 >= Spectrum.SILENT) { force = power; forceAt = SystemClock.uptimeMillis() }
                    spectrum.listen(sound, m.sampleRate, n / m.sampleRate.toFloat())
                    if (!spectrum.heard) room = if (Build.VERSION.SDK_INT >= 29 && m.activeRecordingConfiguration?.isClientSilenced == true) "MT" else "M0"
                } catch (e: Exception) {
                    if (room != "M!") Log.w("Hity", "Mikrofon nejde číst", e)
                    room = "M!"
                    mic?.let(::shut); mic = null
                    rest(1500)
                }
            }
            mic?.let(::shut)
        }

        private fun shut(m: AudioRecord) { runCatching { m.stop() }; m.release() }

        @SuppressLint("MissingPermission") // kontroluje start()
        private fun open(): AudioRecord {
            // Zdroj bez úprav pro řeč, které by hudbu tlumily.
            val source = if (audio.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true") MediaRecorder.AudioSource.UNPROCESSED else MediaRecorder.AudioSource.VOICE_RECOGNITION
            val least = AudioRecord.getMinBufferSize(44100, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val m = AudioRecord(source, 44100, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, max(least, 4096))
            if (m.state != AudioRecord.STATE_INITIALIZED) { m.release(); error("mikrofon nejde otevřít") }
            return m
        }
    }

    private fun rms(pcm: ByteArray): Float { var sum = 0f; for (b in pcm) { val v = ((b.toInt() and 255) - 128) / 128f; sum += v * v }; return sqrt(sum / pcm.size) }
    private fun rms(pcm: ShortArray): Float {
        var shift = 0f; for (v in pcm) shift += v
        shift /= pcm.size
        var sum = 0f; for (v in pcm) { val d = (v - shift) / 32768f; sum += d * d }
        return sqrt(sum / pcm.size)
    }

    /** Skutečně naměřená síla zvuku pro zkoušku, bez zvuku 0. */
    val raw get() = if (playing && SystemClock.uptimeMillis() - forceAt < 150) force else 0f
    /** Zvuk se zkouší číst. */
    val reads get() = readers.any { it.run }

    private fun rest(time: Long) = Thread.sleep(time)

    @Synchronized fun start() {
        if (!allowed(ctx) || readers.any { it.run }) return
        val (a, b) = readers.firstOrNull() to readers.lastOrNull()
        readers = listOf(Direct(a), Room(b)).onEach { it.start() }
    }

    @Synchronized fun stop() {
        readers.forEach { it.run = false }
        playing = false
    }

    /** [idle]: bez skladby se obraz klidně vlní. */
    fun step(dt: Float, idle: Boolean = false) {
        val now = SystemClock.uptimeMillis()
        if (now - checkedAt > 200) {
            checkedAt = now
            music = if (readers.any { it.run }) playing else audio.isMusicActive // i bez čtení zvuku se obraz s hudbou vlní
        }
        if (!music || spectrum.heard) silentSince = now
        deaf = now - silentSince > 9000
        spectrum.step(dt, music || idle)
    }

    /** Hudba hraje, ale vizualizace ji delší dobu neslyší. */
    @Volatile var deaf = false
        private set

    /** Důvod pro hráče a krátký kód, podle kterého jde chybu dohledat. */
    val trouble get() = if (!permitted(ctx)) "chybí povolení" else if (!allowed(ctx)) "volba Podle hudby je vypnutá"
        else "telefon nepředává zvuk ani mikrofonem (kód ${Build.VERSION.SDK_INT}-$output-$room${if (Listening.running) "" else "-S"})"

    /** Stav pro nabídku. */
    val state get() = if (!permitted(ctx)) "chybí povolení" else if (!allowed(ctx)) "vypnuto" else if (!spectrum.heard) "zvuk není slyšet" else if (byMic) "mikrofonem" else "zapnuto"

    companion object {
        const val ON = "svetla"
        private const val DELAY = "zpozdeni"
        private const val ZERO: Byte = -128 // ticho je uprostřed rozsahu
        /** Za jak dlouho se zachycený úder objeví na displeji, v sekundách. */
        const val SCREEN = 0.04f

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
