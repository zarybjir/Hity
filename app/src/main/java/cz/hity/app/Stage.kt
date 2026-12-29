package cz.hity.app

import android.content.Context
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30.*
import android.os.SystemClock
import android.util.Log
import android.view.TextureView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Vizualizace pod sklem. Počítá ji grafický čip ze souborů ve složce sceny ve vlastním vlákně, takže nebrzdí hru.
 * Ke scéně jde zvuk i s krátkou historií, údery a barvy skladby. Barvy vychází z ID skladby, aby neprozradily rok.
 */
class Stage(private val ctx: Context) : TextureView(ctx), TextureView.SurfaceTextureListener {
    /** Co se má kreslit. */
    private class Play(val motif: Motif, val look: Look, val idle: Boolean, val seed: Float, val pace: Int)
    /** Plocha pro vizualizaci v pixelech od levého horního rohu, střed skryté kartičky a polovina její strany. */
    private class Space(val box: RectF, val x: Float, val y: Float, val card: Float)

    val beat = Beat(ctx.applicationContext)
    private val prefs = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE)
    private val dp = resources.displayMetrics.density
    @Volatile private var play = Play(Motif.CALM, Look.CALM, true, 3.3f, 3)
    @Volatile private var space: Space? = null
    private var painter: Painter? = null

    val look get() = play.look

    private var hintAt = 0L

    /** Proč obraz nereaguje na hudbu. Ukáže se jednou na několik sekund. */
    val hint: String? get() {
        if (!beat.deaf || !drawing || !prefs.getBoolean(SCENES, true)) return null
        val now = SystemClock.uptimeMillis()
        if (hintAt == 0L) hintAt = now
        return if (now - hintAt > 8000) null else "Vizualizace nereaguje na hudbu: " + beat.trouble
    }

    /** Vizualizace už kreslí. */
    @Volatile var drawing = false
        private set

    init { surfaceTextureListener = this }

    /** Bez skladby svítí klidná úvodní obrazovka. */
    fun song(song: Song?) {
        val motif = Motif.of(song)
        val code = (song?.youtube?.hashCode() ?: 0) and 0xFFFF
        if (!play.idle && song != null && play.seed == 1 + code % 977 * 0.1f) return
        play = Play(motif, motif.looks[code % motif.looks.size], song == null, 1 + code % 977 * 0.1f, song?.pace ?: 3)
        if (isAttachedToWindow) { if (song == null) beat.stop() else beat.start() }
    }

    /** Světlo palet: dva obdélníky, barvy a síly po vlně a před ní, čelo vlny (střed, poloměr, síla). Pixely odspodu jako v grafickém čipu. */
    @Volatile var lamps = FloatArray(28).also { it[26] = 9f }
    /** Zaoblení palet v pixelech. */
    @Volatile var corner = 1f

    /** Prst na stole, místo je v pixelech plochy. */
    private class Finger { @Volatile var id = -1; @Volatile var toX = 0f; @Volatile var toY = 0f; @Volatile var fresh = false; var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var press = 0f; var age = 9f; var seed = 0f }
    private val fingers = List(6) { Finger() }

    /** Prst se dotkl obrazu nebo se po něm posunul. */
    fun touch(id: Int, x: Float, y: Float, down: Boolean) {
        val f = if (down) fingers.filter { it.id < 0 }.maxByOrNull { it.age } else fingers.firstOrNull { it.id == id }
        f?.apply { toX = x; toY = y; if (down) { this.id = id; fresh = true } }
    }
    fun lift(id: Int) { fingers.forEach { if (it.id == id) it.id = -1 } }

    /** Bez určení je vizualizace přes celou plochu. */
    fun space(box: RectF, x: Float, y: Float, card: Float) {
        val s = space
        if (s == null || s.box != box || s.x != x || s.y != y || s.card != card) space = Space(RectF(box), x, y, card)
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (!play.idle) beat.start() }
    override fun onDetachedFromWindow() { beat.stop(); super.onDetachedFromWindow() }

    /** Zakrytá obrazovka se nekreslí, jinak by pod stolem dál běžel obraz menu. */
    @Volatile private var awake = true
    override fun onVisibilityAggregated(isVisible: Boolean) { super.onVisibilityAggregated(isVisible); awake = isVisible }

    override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) { painter = Painter(s, w, h).also { it.start() } }
    override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) { painter?.let { it.width = w; it.height = h } }
    override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
    /** Plochu uvolní až vlákno, které do ní kreslí. */
    override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean {
        drawing = false
        val p = painter ?: return true
        painter = null
        p.run = false
        return false
    }

    private inner class Painter(private val surface: SurfaceTexture, @Volatile var width: Int, @Volatile var height: Int) : Thread("vizualizace") {
        @Volatile var run = true
        private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var context: EGLContext = EGL14.EGL_NO_CONTEXT
        private var window: EGLSurface = EGL14.EGL_NO_SURFACE

        private var scene = 0
        private var table = 0
        private var copy = 0
        private var water = 0
        private var pond: Array<Canvas>? = null // hladina pod sklem, bez světla s velkým rozsahem není
        private var debt = 0f
        private val spots = FloatArray(4 * 6) // prsty v souřadnicích celého stolu
        private val places = HashMap<String, Int>()
        private var audio = 0
        private val pictures = IntArray(2)
        private val frames = IntArray(2)
        private var w = 0
        private var h = 0
        private var now = 0 // do kterého obrazu se kreslilo naposledy
        private var shown: Play? = null
        private var halo = 0
        private var dots = 0 // program částic a jejich počet
        private var amount = 0
        private var ink = false // částice barvu ubírají jako na papíře
        private var steps = IntArray(0) // kroky kapaliny
        private var dry = 0f
        private var fluid: Fluid? = null
        private var shine: Canvas? = null
        private var light = false // scéna počítá se světlem bez horní meze
        private var wideLight = false
        private var old = Look.CALM.base
        private var fade = 0f

        private val row = ByteBuffer.allocateDirect(4 * ROWS).order(ByteOrder.nativeOrder())
        private val hits = FloatArray(4 * 8) { if (it % 4 == 0) 9f else 0f }
        private val waves = FloatArray(3 * 6) { if (it % 3 == 0) 9f else 0f } // stáří, síla a barva vln pod sklem
        private val touches = FloatArray(4 * 6) { if (it % 4 == 3) 9f else 0f } // místo, síla a stáří dotyku ve scéně
        private val starts = FloatArray(4 * 6) // kde dotyk začal
        private val slides = FloatArray(4 * 6) // rychlost a náhodné číslo dotyku
        private var heardAccents = 0
        private var next = 0
        private var count = 0
        private var turns = 0f // kolik úderů obraz pootočilo, slabé se počítají jen zčásti
        private var seen = 0
        private var line = 0
        private var part = 0f
        private var time = 0f
        private var move = 3.7f
        private var spin = 0f
        private val budgets = HashMap<Motif, Float>() // kolik bodů která vizualizace počítá, podle výkonu telefonu
        private var pace = 0.016f
        private var checked = 0f
        private var settle = 0

        override fun run() {
            try {
                open()
                var last = SystemClock.elapsedRealtimeNanos()
                while (run) {
                    if (!awake && drawing) { sleep(60); last = SystemClock.elapsedRealtimeNanos(); continue }
                    val begin = SystemClock.elapsedRealtimeNanos()
                    val passed = (begin - last) / 1e9f
                    last = begin
                    frame(min(passed, 0.05f), passed)
                    if (!run || !EGL14.eglSwapBuffers(display, window)) break
                    drawing = run
                    // Víc než 60 snímků za sekundu nemá smysl, klidnému úvodu stačí 30.
                    val rest = (if (play.idle) 32 else 15) - (SystemClock.elapsedRealtimeNanos() - begin) / 1_000_000
                    if (rest > 0) sleep(rest)
                }
            } catch (e: Exception) {
                Log.w("Hity", "Vizualizace nejde spustit", e) // stůl zůstane jednobarevný
            }
            drawing = false
            close()
            surface.release()
        }

        private fun open() {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            check(EGL14.eglInitialize(display, version, 0, version, 1)) { "EGL" }
            val configs = arrayOfNulls<EGLConfig>(1)
            val found = IntArray(1)
            val wish = intArrayOf(EGL14.EGL_RENDERABLE_TYPE, 0x40, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT, EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE)
            check(EGL14.eglChooseConfig(display, wish, 0, configs, 0, 1, found, 0) && found[0] > 0) { "EGL config" }
            context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
            window = EGL14.eglCreateWindowSurface(display, configs[0], surface, intArrayOf(EGL14.EGL_NONE), 0)
            check(EGL14.eglMakeCurrent(display, window, window, context)) { "EGL context" }
            // Světlo s velkým rozsahem jasu umí skoro každý telefon, ostatní dostanou osmibitový obraz.
            wideLight = glGetString(GL_EXTENSIONS).orEmpty().let { "EXT_color_buffer_half_float" in it || "EXT_color_buffer_float" in it }
            table = Shaders.program(Shaders.table(ctx))
            halo = Shaders.program(Shaders.halo(ctx))
            copy = Shaders.program(Shaders.COPY)
            if (wideLight) water = Shaders.program(Shaders.water(ctx))
            glPixelStorei(GL_UNPACK_ALIGNMENT, 1)
            audio = texture(ROWS, ROWS, GL_REPEAT, GL_LINEAR)
            // Prázdná historie: žádná pásma, vlna uprostřed.
            val empty = ByteBuffer.allocateDirect(4 * ROWS * ROWS)
            for (i in 0 until ROWS * ROWS) empty.put(4 * i + 1, 127)
            glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, ROWS, ROWS, GL_RGBA, GL_UNSIGNED_BYTE, empty)
        }

        private fun close() {
            if (display == EGL14.EGL_NO_DISPLAY) return
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (window != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, window)
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
            EGL14.eglReleaseThread()
        }

        private fun texture(w: Int, h: Int, wrap: Int, small: Int, deep: Boolean = false): Int {
            val id = IntArray(1)
            glGenTextures(1, id, 0)
            glBindTexture(GL_TEXTURE_2D, id[0])
            if (deep) glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, w, h, 0, GL_RGBA, GL_HALF_FLOAT, null)
            else glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, null)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, small)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap)
            return id[0]
        }

        /** Nová velikost obrazu. Rozehraný obraz se jen přetáhne. */
        private fun resize(w: Int, h: Int) {
            val before = pictures.clone(); val gone = frames.clone(); val had = this.w > 0
            glGenFramebuffers(2, frames, 0)
            for (i in 0..1) {
                pictures[i] = texture(w, h, GL_CLAMP_TO_EDGE, GL_LINEAR_MIPMAP_LINEAR, light && wideLight)
                glGenerateMipmap(GL_TEXTURE_2D) // bez zmenšenin by se obraz četl jako černý
                glBindFramebuffer(GL_FRAMEBUFFER, frames[i])
                glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, pictures[i], 0)
            }
            if (had) {
                glBindFramebuffer(GL_FRAMEBUFFER, frames[now])
                glViewport(0, 0, w, h)
                glUseProgram(copy)
                bind(0, before[now])
                glUniform1i(place(copy, "uScene"), 0)
                glUniform2f(place(copy, "uSize"), w.toFloat(), h.toFloat())
                glDrawArrays(GL_TRIANGLES, 0, 3)
                glDeleteTextures(2, before, 0)
                glDeleteFramebuffers(2, gone, 0)
            } else clear()
            this.w = w; this.h = h
            shine?.free(); shine = if (light) Canvas(max(8, w / 4), max(8, h / 4), wideLight) else null
        }

        private fun clear() {
            val c = play.look.base
            fun part(shift: Int) = ((c shr shift and 255) / 255f).let { if (light) it * it else it }
            glClearColor(part(16), part(8), part(0), 1f)
            for (f in frames) { glBindFramebuffer(GL_FRAMEBUFFER, f); glClear(GL_COLOR_BUFFER_BIT) }
        }

        /** Obrázek, do kterého se dá kreslit. */
        private inner class Canvas(val w: Int, val h: Int, deep: Boolean) {
            val picture = texture(w, h, GL_CLAMP_TO_EDGE, GL_LINEAR, deep)
            private val frame = IntArray(1)
            init {
                glGenFramebuffers(1, frame, 0)
                glBindFramebuffer(GL_FRAMEBUFFER, frame[0])
                glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, picture, 0)
                glClearColor(0f, 0f, 0f, 0f); glClear(GL_COLOR_BUFFER_BIT)
            }
            fun open() { glBindFramebuffer(GL_FRAMEBUFFER, frame[0]); glViewport(0, 0, w, h) }
            fun free() { glDeleteTextures(1, intArrayOf(picture), 0); glDeleteFramebuffers(1, frame, 0) }
        }

        /** Proud, tlak a barva kapaliny. Čte se vždy první z dvojice a kreslí do druhé. */
        private inner class Fluid(w: Int, h: Int) {
            private val gw = 256; private val gh = (256f * h / w).toInt().coerceIn(48, 256); private val dw = min(w, 1024); private val dh = max(48, dw * h / w)
            val flow = Array(2) { Canvas(gw, gh, true) }; val press = Array(2) { Canvas(gw, gh, true) }; val dye = Array(2) { Canvas(dw, dh, true) }
            fun free() = (flow + press + dye).forEach { it.free() }
        }

        /** Připraví programy scény. */
        private fun build(name: String) {
            for (p in listOf(scene, dots) + steps.toList()) if (p != 0) glDeleteProgram(p)
            scene = 0; dots = 0; steps = IntArray(0); amount = 0
            places.clear()
            val was = light; val r = Shaders.recipe(ctx, name)
            light = r.light
            scene = Shaders.program(r.image)
            r.dots?.let { dots = Shaders.program(it.first, it.second); amount = r.amount; ink = r.ink }
            check(wideLight || r.steps.isEmpty()) { "kapalina potřebuje světlo s velkým rozsahem" }
            steps = IntArray(r.steps.size) { Shaders.program(r.steps[it]) }; dry = r.dry
            fluid?.free(); fluid = null
            if (was != light) { // obraz jiného druhu se založí znovu
                if (w > 0) { glDeleteTextures(2, pictures, 0); glDeleteFramebuffers(2, frames, 0); shine?.free(); shine = null }
                w = 0; h = 0
            }
        }

        private fun bind(unit: Int, id: Int) { glActiveTexture(GL_TEXTURE0 + unit); glBindTexture(GL_TEXTURE_2D, id) }
        private fun place(p: Int, name: String) = places.getOrPut("$p$name") { glGetUniformLocation(p, name) }
        private fun color(p: Int, name: String, c: Int) = glUniform3f(place(p, name), (c shr 16 and 255) / 255f, (c shr 8 and 255) / 255f, (c and 255) / 255f)

        private fun frame(dt: Float, passed: Float) {
            val sound = beat.spectrum
            val play = play
            val scenes = prefs.getBoolean(SCENES, true) // vypnuté vizualizace nechají jen barvu stolu
            if (play !== shown) {
                shown?.let { old = it.look.base }
                try { build(play.motif.file) } catch (e: IllegalStateException) {
                    Log.w("Hity", "Scéna ${play.motif} nejde přeložit", e) // grafika telefonu si s ní neporadí, náhradou je analyzátor
                    build(Motif.HALO.file)
                }
                shown = play
                settle = 12
                fade = 0f
                if (w > 0) clear()
                sound.reset()
                sound.temper(play.pace)
                for (i in 0 until 8) hits[4 * i] = 9f
            }
            fade = min(1f, fade + dt / 0.8f)
            beat.step(dt, play.idle)
            listen(sound, dt)

            val full = RectF(0f, 0f, width.toFloat(), height.toFloat())
            val s = space ?: Space(full, full.centerX(), full.centerY(), min(full.width(), full.height()) * 0.16f)
            val bw = max(16f, s.box.width()); val bh = max(16f, s.box.height())
            feel(s, min(bw, bh), dt)
            wave(dt)
            if (scenes) {
                // Telefon, který nestíhá, počítá menší obraz.
                if (settle > 0) settle-- else pace += (passed - pace) * 0.03f // zdržení při výměně scény není slabost telefonu
                checked += dt
                if (!play.idle) beat.frames = (1 / max(pace, 0.001f)).toInt()
                var budget = budgets[play.motif] ?: if (play.idle) 160_000f else min(480_000f, (budgets.values.minOrNull() ?: 480_000f) * 1.4f) // slabší telefon nezačíná pokaždé znovu od nejostřejšího
                if (checked > 1.5f && pace > 0.024f && !play.idle && budget > 130_000) { budget *= 0.7f; budgets[play.motif] = budget; checked = 0f }
                val scale = min(1f, sqrt(budget / (bw * bh)))
                val tw = (bw * scale / 8).toInt() * 8 + 8; val th = (bh * scale / 8).toInt() * 8 + 8
                if (tw != w || th != h) resize(tw, th)
                paint(play, sound, s, bw, bh, dt)
            }

            if (scenes) {
                bind(0, pictures[now]); glGenerateMipmap(GL_TEXTURE_2D)
                shine?.let { // záře se počítá ve čtvrtinové velikosti
                    it.open(); glUseProgram(halo)
                    glUniform1i(place(halo, "uScene"), 0); glUniform2f(place(halo, "uSize"), it.w.toFloat(), it.h.toFloat())
                    glDrawArrays(GL_TRIANGLES, 0, 3)
                    bind(1, it.picture); glActiveTexture(GL_TEXTURE0)
                }
            }
            pond?.let { bind(2, it[0].picture); glActiveTexture(GL_TEXTURE0) }
            glBindFramebuffer(GL_FRAMEBUFFER, 0)
            glViewport(0, 0, width, height)
            glUseProgram(table)
            glUniform1i(place(table, "uPond"), 2); glUniform1f(place(table, "uWet"), if (pond != null) 1f else 0f)
            val lamps = lamps
            glUniform4fv(place(table, "uSeat"), 2, lamps.copyOfRange(0, 8), 0); glUniform4fv(place(table, "uNow"), 2, lamps.copyOfRange(8, 16), 0); glUniform4fv(place(table, "uWas"), 2, lamps.copyOfRange(16, 24), 0)
            glUniform4f(place(table, "uWave"), lamps[24], lamps[25], lamps[26], lamps[27]); glUniform1f(place(table, "uCorner"), corner); glUniform1f(place(table, "uClock"), time)
            glUniform1f(place(table, "uLight"), if (light && scenes) 1f else 0f)
            glUniform1i(place(table, "uGlow"), 1)
            glUniform1i(place(table, "uScene"), 0)
            glUniform2f(place(table, "uSize"), full.width(), full.height())
            glUniform4f(place(table, "uBox"), s.box.left, full.height() - s.box.bottom, s.box.left + bw, full.height() - s.box.bottom + bh)
            color(table, "uBase", play.look.base); color(table, "uA", play.look.colors[0]); color(table, "uOld", old)
            glUniform1f(place(table, "uFade"), fade * fade * (3 - 2 * fade))
            glUniform1f(place(table, "uDark"), if (play.look.bright) 0f else 1f)
            glUniform1f(place(table, "uEdge"), 14 * dp)
            glUniform1f(place(table, "uOn"), if (scenes) 1f else 0f)
            glUniform1f(place(table, "uLevel"), sound.level)
            val stir = STIR[play.pace - 1]
            glUniform1f(place(table, "uPulse"), if (play.idle) 0f else sound.pulse * stir); glUniform1f(place(table, "uSwell"), if (play.idle) 0.5f else sound.swell)
            glUniform2f(place(table, "uMid"), (s.x - s.box.left) / bw, 1 - (s.y - s.box.top) / bh); glUniform2f(place(table, "uShape"), bw / min(bw, bh), bh / min(bw, bh))
            glUniform3fv(place(table, "uWaves"), 6, waves, 0)
            glUniform4fv(place(table, "uTouch"), 6, touches, 0); glUniform4fv(place(table, "uSlide"), 6, slides, 0)
            glDrawArrays(GL_TRIANGLES, 0, 3)
        }

        /** Vlny se počítají v malé mřížce stálým krokem, aby na každém telefonu běžely stejně rychle. */
        private fun wave(dt: Float) {
            if (water == 0) return
            val unit = min(width, height).toFloat()
            val gw = if (width > height) 288 else 180; val gh = max(16, gw * height / width)
            val p = pond?.takeIf { it[0].w == gw && it[0].h == gh } ?: run { pond?.forEach { it.free() }; Array(2) { Canvas(gw, gh, true) }.also { pond = it } }
            fingers.forEachIndexed { i, f -> spots[4 * i] = f.x / unit; spots[4 * i + 1] = (height - f.y) / unit; spots[4 * i + 2] = touches[4 * i + 2]; spots[4 * i + 3] = touches[4 * i + 3] }
            debt = min(8f, debt + dt * 270)
            var first = true
            glUseProgram(water)
            glUniform1i(place(water, "uPond"), 0); glUniform1f(place(water, "uKeep"), 0.9935f)
            glUniform2f(place(water, "uGrid"), gw.toFloat(), gh.toFloat()); glUniform2f(place(water, "uSpan"), width / unit, height / unit)
            glUniform4fv(place(water, "uTouch"), 6, spots, 0); glUniform4fv(place(water, "uSlide"), 6, slides, 0)
            val l = lamps
            glUniform4f(place(water, "uFront"), l[24] / unit, l[25] / unit, l[26], l[27])
            while (debt >= 1) {
                debt -= 1
                glUniform1f(place(water, "uFirst"), if (first) 1f else 0f); first = false
                bind(0, p[0].picture); p[1].open(); glDrawArrays(GL_TRIANGLES, 0, 3); p.reverse()
            }
        }

        /** Pohyb prstů převede do souřadnic scény. Po zvednutí stisk krátce doznívá. */
        private fun feel(s: Space, unit: Float, dt: Float) = fingers.forEachIndexed { i, f ->
            if (f.fresh) { f.fresh = false; f.x = f.toX; f.y = f.toY; f.vx = 0f; f.vy = 0f; f.age = 0f; f.press = 0f; f.seed = Random.nextFloat(); starts[4 * i] = (f.x - s.x) / unit; starts[4 * i + 1] = (s.y - f.y) / unit } else f.age += dt
            val k = 1 - exp(-dt / 0.045f)
            val dx = (f.toX - f.x) * k; val dy = (f.toY - f.y) * k
            f.x += dx; f.y += dy
            if (dt > 0) { val q = 1 - exp(-dt / 0.06f); f.vx += ((dx / dt / unit).coerceIn(-3f, 3f) - f.vx) * q; f.vy += ((-dy / dt / unit).coerceIn(-3f, 3f) - f.vy) * q }
            // Rychlé klepnutí má dost času, aby bylo vidět.
            val held = f.id >= 0 || f.age < 0.12f
            f.press += ((if (held) 1f else 0f) - f.press) * (1 - exp(-dt / if (held) 0.05f else 0.3f))
            touches[4 * i] = (f.x - s.x) / unit; touches[4 * i + 1] = (s.y - f.y) / unit; touches[4 * i + 2] = f.press; touches[4 * i + 3] = f.age
            slides[4 * i] = f.vx; slides[4 * i + 1] = f.vy; slides[4 * i + 2] = f.seed
        }

        /** Zapíše zvuk do obrázku: řádek je okamžik, stejně velký kousek historie přibude za stejný čas. */
        private fun listen(sound: Spectrum, dt: Float) {
            time += dt
            for (i in 0 until 8) hits[4 * i] += dt
            for (i in 0 until 6) waves[3 * i] += dt
            val stir = STIR[play.pace - 1]
            val hit = sound.hits != seen; val rise = sound.accents != heardAccents
            if (rise) {
                heardAccents = sound.accents
                val i = (0 until 6).maxByOrNull { waves[3 * it] } ?: 0
                waves[3 * i] = 0f; waves[3 * i + 1] = sound.accent * stir; waves[3 * i + 2] = sound.parts[2]
            }
            // Kopák a nástup přichází často spolu, počítají se jako jeden úder.
            if (hit) seen = sound.hits
            if ((hit || rise) && (0 until 8).all { hits[4 * it] > 0.12f }) {
                val power = max(if (hit) sound.power[0] else 0f, if (rise) sound.accent * stir else 0f)
                count++
                turns += power
                hits[4 * next] = 0f
                hits[4 * next + 1] = max(0.55f, min(1f, 0.35f + 0.5f * sound.parts[0])) * min(1f, power)
                hits[4 * next + 2] = 1 + Random.nextFloat() * 50
                hits[4 * next + 3] = (count % 4).toFloat()
                next = (next + 1) % 8
            }
            spin += (floor(turns) - spin) * (1 - exp(-dt / 0.12f))
            // Mezi údery se obraz skoro zastaví a s hudbou vyrazí, jinak by jeho vlastní pohyb rytmus zakryl.
            move += dt * PACE[play.pace - 1] * (0.12f + 1.1f * sound.swell * sound.swell + 4f * stir * sound.pulse)
            part += dt * 45
            while (part >= 1) { part -= 1; line = (line + 1) % ROWS; store(sound) }
            store(sound)
        }

        private fun store(sound: Spectrum) {
            for (k in 0 until ROWS) {
                val q = k * (Spectrum.BANDS - 1f) / (ROWS - 1); val a = q.toInt(); val b = min(Spectrum.BANDS - 1, a + 1); val u = q - a
                fun put(i: Int, v: Float) = row.put(4 * k + i, (255 * v.coerceIn(0f, 1f)).toInt().toByte())
                put(0, (sound.bands[a] * (1 - u) + sound.bands[b] * u) * (0.6f + 0.3f * sound.swell + 0.4f * sound.pulse))
                put(1, 0.5f + 0.5f * sound.wave[k])
                put(2, sound.caps[a] * (1 - u) + sound.caps[b] * u)
                put(3, sound.soft[a] * (1 - u) + sound.soft[b] * u)
            }
            bind(0, audio)
            glTexSubImage2D(GL_TEXTURE_2D, 0, 0, line, ROWS, 1, GL_RGBA, GL_UNSIGNED_BYTE, row)
        }

        private fun paint(play: Play, sound: Spectrum, s: Space, bw: Float, bh: Float, dt: Float) {
            val water = if (steps.isEmpty()) null else fluid ?: Fluid(w, h).also { fluid = it }
            if (water != null) {
                fun step(k: Int, pair: Array<Canvas>, a: Canvas, b: Canvas) {
                    inform(steps[k], play, sound, s, bw, bh, dt)
                    bind(1, water.dye[0].picture); bind(2, a.picture); bind(3, b.picture)
                    glUniform2f(place(steps[k], "uGrid"), pair[1].w.toFloat(), pair[1].h.toFloat()); glUniform1f(place(steps[k], "uFade"), dry)
                    pair[1].open(); glDrawArrays(GL_TRIANGLES, 0, 3); pair.reverse()
                }
                water.run { step(0, flow, press[0], flow[0]); step(1, press, press[0], flow[0]); repeat(16) { step(2, press, dye[0], press[0]) }; step(3, flow, press[0], flow[0]); step(4, dye, dye[0], flow[0]) }
            }
            for (p in intArrayOf(scene, dots)) if (p != 0) {
                inform(p, play, sound, s, bw, bh, dt)
                bind(1, pictures[now]); if (water != null) { bind(2, water.dye[0].picture); bind(3, water.flow[0].picture) }
                glBindFramebuffer(GL_FRAMEBUFFER, frames[1 - now])
                glViewport(0, 0, w, h)
                if (p == scene) glDrawArrays(GL_TRIANGLES, 0, 3) else {
                    glUniform1f(place(p, "uCount"), amount.toFloat())
                    glEnable(GL_BLEND); if (ink) glBlendFunc(GL_ZERO, GL_SRC_COLOR) else glBlendFunc(GL_ONE, GL_ONE)
                    glDrawArrays(GL_POINTS, 0, amount); glDisable(GL_BLEND)
                }
            }
            now = 1 - now
        }

        /** Předá programu zvuk, barvy a rozměry. */
        private fun inform(p: Int, play: Play, sound: Spectrum, s: Space, bw: Float, bh: Float, dt: Float) {
            glUseProgram(p)
            bind(0, audio)
            fun set(name: String, v: Float) = glUniform1f(place(p, name), v)
            SAMPLERS.forEachIndexed { i, name -> glUniform1i(place(p, name), i) }
            glUniform2f(place(p, "uRes"), w.toFloat(), h.toFloat())
            glUniform2f(place(p, "uCenter"), (s.x - s.box.left) / bw * w, (1 - (s.y - s.box.top) / bh) * h)
            set("uCard", s.card / min(bw, bh))
            set("uTime", time); set("uMove", move); set("uDt", dt); set("uSeed", play.seed); set("uEnergy", sound.energy); set("uSpin", spin); set("uDrive", sound.drive)
            set("uNow", (line + 0.5f) / ROWS); set("uRow", (line - 0.5f + part) / ROWS)
            set("uDark", if (play.look.bright) 0f else 1f)
            glUniform3f(place(p, "uPart"), sound.parts[0], sound.parts[1], sound.parts[2])
            glUniform3f(place(p, "uBlow"), sound.blows[0] * sound.power[0], sound.blows[1] * sound.power[1], sound.blows[2] * sound.power[2])
            glUniform4fv(place(p, "uHits"), 8, hits, 0)
            glUniform4fv(place(p, "uTouch"), 6, touches, 0); glUniform4fv(place(p, "uSlide"), 6, slides, 0); glUniform4fv(place(p, "uFrom"), 6, starts, 0)
            color(p, "uBase", play.look.base)
            play.look.colors.forEachIndexed { i, c -> color(p, COLORS[i], c) }
        }
    }

    companion object {
        /** Volba vizualizací v nastavení. */
        const val SCENES = "vizualizace"
        private const val ROWS = 128
        private val PACE = floatArrayOf(0.6f, 0.75f, 0.95f, 1.1f, 1.25f) // rychlost pohybu podle švihu skladby
        private val STIR = floatArrayOf(0.4f, 0.6f, 0.85f, 1f, 1.15f) // jak rázně obrazem hne nástup
        private val SAMPLERS = arrayOf("uAudio", "uPrev", "uDye", "uFlow")
        private val COLORS = arrayOf("uA", "uB", "uC", "uD")
    }
}
