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
class Stage(ctx: Context) : TextureView(ctx), TextureView.SurfaceTextureListener {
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

    /** Bez určení je vizualizace přes celou plochu. */
    fun space(box: RectF, x: Float, y: Float, card: Float) {
        val s = space
        if (s == null || s.box != box || s.x != x || s.y != y || s.card != card) space = Space(RectF(box), x, y, card)
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (!play.idle) beat.start() }
    override fun onDetachedFromWindow() { beat.stop(); super.onDetachedFromWindow() }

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
        private val places = HashMap<String, Int>()
        private var audio = 0
        private val pictures = IntArray(2)
        private val frames = IntArray(2)
        private var w = 0
        private var h = 0
        private var now = 0 // do kterého obrazu se kreslilo naposledy
        private var shown: Play? = null
        private var old = Look.CALM.base
        private var fade = 0f

        private val row = ByteBuffer.allocateDirect(4 * ROWS).order(ByteOrder.nativeOrder())
        private val hits = FloatArray(4 * 8) { if (it % 4 == 0) 9f else 0f }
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

        override fun run() {
            try {
                open()
                var last = SystemClock.elapsedRealtimeNanos()
                while (run) {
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
            table = program(read("_slozeni"))
            copy = program(COPY)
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

        private fun read(name: String) = resources.assets.open("sceny/$name.glsl").bufferedReader().readText()

        private fun program(fragment: String): Int {
            val p = glCreateProgram()
            for ((kind, text) in listOf(GL_VERTEX_SHADER to CORNERS, GL_FRAGMENT_SHADER to fragment)) {
                val s = glCreateShader(kind)
                glShaderSource(s, text)
                glCompileShader(s)
                val ok = IntArray(1)
                glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0)
                check(ok[0] == GL_TRUE) { glGetShaderInfoLog(s) }
                glAttachShader(p, s)
                glDeleteShader(s)
            }
            glLinkProgram(p)
            val ok = IntArray(1)
            glGetProgramiv(p, GL_LINK_STATUS, ok, 0)
            check(ok[0] == GL_TRUE) { glGetProgramInfoLog(p) }
            return p
        }

        private fun texture(w: Int, h: Int, wrap: Int, small: Int): Int {
            val id = IntArray(1)
            glGenTextures(1, id, 0)
            glBindTexture(GL_TEXTURE_2D, id[0])
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, null)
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
                pictures[i] = texture(w, h, GL_CLAMP_TO_EDGE, GL_LINEAR_MIPMAP_LINEAR)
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
        }

        private fun clear() {
            val c = play.look.base
            glClearColor((c shr 16 and 255) / 255f, (c shr 8 and 255) / 255f, (c and 255) / 255f, 1f)
            for (f in frames) { glBindFramebuffer(GL_FRAMEBUFFER, f); glClear(GL_COLOR_BUFFER_BIT) }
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
                if (scene != 0) glDeleteProgram(scene)
                places.clear()
                scene = try { program(read("_spolecne") + read(play.motif.file)) } catch (e: IllegalStateException) {
                    Log.w("Hity", "Scéna ${play.motif} nejde přeložit", e) // grafika telefonu si s ní neporadí, náhradou je analyzátor
                    program(read("_spolecne") + read(Motif.RING.file))
                }
                shown = play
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
            if (scenes) {
                // Telefon, který nestíhá, počítá menší obraz.
                pace += (passed - pace) * 0.03f
                checked += dt
                var budget = budgets[play.motif] ?: if (play.idle) 160_000f else 480_000f
                if (checked > 1.5f && pace > 0.024f && !play.idle && budget > 130_000) { budget *= 0.7f; budgets[play.motif] = budget; checked = 0f }
                val scale = min(1f, sqrt(budget / (bw * bh)))
                val tw = (bw * scale / 8).toInt() * 8 + 8; val th = (bh * scale / 8).toInt() * 8 + 8
                if (tw != w || th != h) resize(tw, th)
                paint(play, sound, s, bw, bh, dt)
            }

            glBindFramebuffer(GL_FRAMEBUFFER, 0)
            glViewport(0, 0, width, height)
            glUseProgram(table)
            if (scenes) { bind(0, pictures[now]); glGenerateMipmap(GL_TEXTURE_2D) }
            glUniform1i(place(table, "uScene"), 0)
            glUniform2f(place(table, "uSize"), full.width(), full.height())
            glUniform4f(place(table, "uBox"), s.box.left, full.height() - s.box.bottom, s.box.left + bw, full.height() - s.box.bottom + bh)
            color(table, "uBase", play.look.base); color(table, "uA", play.look.colors[0]); color(table, "uOld", old)
            glUniform1f(place(table, "uFade"), fade * fade * (3 - 2 * fade))
            glUniform1f(place(table, "uDark"), if (play.look.bright) 0f else 1f)
            glUniform1f(place(table, "uEdge"), 14 * dp)
            glUniform1f(place(table, "uOn"), if (scenes) 1f else 0f)
            glUniform1f(place(table, "uLevel"), sound.level)
            glDrawArrays(GL_TRIANGLES, 0, 3)
        }

        /** Zapíše zvuk do obrázku: řádek je okamžik, stejně velký kousek historie přibude za stejný čas. */
        private fun listen(sound: Spectrum, dt: Float) {
            time += dt
            for (i in 0 until 8) hits[4 * i] += dt
            if (sound.hits != seen) {
                seen = sound.hits
                count++
                turns += sound.power[0]
                hits[4 * next] = 0f
                hits[4 * next + 1] = max(0.55f, min(1f, 0.35f + 0.5f * sound.parts[0])) * sound.power[0]
                hits[4 * next + 2] = 1 + Random.nextFloat() * 50
                hits[4 * next + 3] = (count % 4).toFloat()
                next = (next + 1) % 8
            }
            spin += (floor(turns) - spin) * (1 - exp(-dt / 0.12f))
            move += dt * PACE[play.pace - 1] * (0.25f + 1.5f * sound.parts[0] * (0.4f + 0.6f * sound.energy) + 0.5f * sound.parts[1])
            part += dt * 45
            while (part >= 1) { part -= 1; line = (line + 1) % ROWS; store(sound) }
            store(sound)
        }

        private fun store(sound: Spectrum) {
            for (k in 0 until ROWS) {
                val q = k * (Spectrum.BANDS - 1f) / (ROWS - 1); val a = q.toInt(); val b = min(Spectrum.BANDS - 1, a + 1); val u = q - a
                fun put(i: Int, v: Float) = row.put(4 * k + i, (255 * v.coerceIn(0f, 1f)).toInt().toByte())
                put(0, sound.bands[a] * (1 - u) + sound.bands[b] * u)
                put(1, 0.5f + 0.5f * sound.wave[k])
                put(2, sound.caps[a] * (1 - u) + sound.caps[b] * u)
                put(3, sound.soft[a] * (1 - u) + sound.soft[b] * u)
            }
            bind(0, audio)
            glTexSubImage2D(GL_TEXTURE_2D, 0, 0, line, ROWS, 1, GL_RGBA, GL_UNSIGNED_BYTE, row)
        }

        private fun paint(play: Play, sound: Spectrum, s: Space, bw: Float, bh: Float, dt: Float) {
            glBindFramebuffer(GL_FRAMEBUFFER, frames[1 - now])
            glViewport(0, 0, w, h)
            glUseProgram(scene)
            bind(1, pictures[now]); bind(0, audio)
            fun set(name: String, v: Float) = glUniform1f(place(scene, name), v)
            glUniform1i(place(scene, "uAudio"), 0); glUniform1i(place(scene, "uPrev"), 1)
            glUniform2f(place(scene, "uRes"), w.toFloat(), h.toFloat())
            glUniform2f(place(scene, "uCenter"), (s.x - s.box.left) / bw * w, (1 - (s.y - s.box.top) / bh) * h)
            set("uCard", s.card / min(bw, bh))
            set("uTime", time); set("uMove", move); set("uDt", dt); set("uSeed", play.seed); set("uEnergy", sound.energy); set("uSpin", spin); set("uDrive", sound.drive)
            set("uNow", (line + 0.5f) / ROWS); set("uRow", (line - 0.5f + part) / ROWS)
            set("uDark", if (play.look.bright) 0f else 1f)
            glUniform3f(place(scene, "uPart"), sound.parts[0], sound.parts[1], sound.parts[2])
            glUniform3f(place(scene, "uBlow"), sound.blows[0] * sound.power[0], sound.blows[1] * sound.power[1], sound.blows[2] * sound.power[2])
            glUniform4fv(place(scene, "uHits"), 8, hits, 0)
            color(scene, "uBase", play.look.base)
            play.look.colors.forEachIndexed { i, c -> color(scene, COLORS[i], c) }
            glDrawArrays(GL_TRIANGLES, 0, 3)
            now = 1 - now
        }
    }

    companion object {
        /** Volba vizualizací v nastavení. */
        const val SCENES = "vizualizace"
        private const val ROWS = 128
        private val PACE = floatArrayOf(0.6f, 0.75f, 0.95f, 1.1f, 1.25f) // rychlost pohybu podle švihu skladby
        private val COLORS = arrayOf("uA", "uB", "uC", "uD")
        private const val CORNERS = "#version 300 es\nvoid main() { vec2 v = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(v * 2. - 1., 0, 1); }"
        private const val COPY = "#version 300 es\nprecision highp float;\nuniform sampler2D uScene; uniform vec2 uSize; out vec4 o; void main() { o = textureLod(uScene, gl_FragCoord.xy / uSize, 0.); }"
    }
}
