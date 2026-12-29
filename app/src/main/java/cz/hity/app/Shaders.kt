package cz.hity.app

import android.content.Context
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES30.*
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/**
 * Programy vizualizací pro grafický čip. Překlad jedné scény trvá i sekundu a obraz by při něm stál, proto se všechny
 * přeloží na pozadí hned po otevření aplikace. Přeložené zůstanou v telefonu a příště se jen načtou.
 */
object Shaders {
    /** Scéna rozdělená na obraz, částice a kapalinu. */
    class Recipe(val light: Boolean, val image: String, val dots: Pair<String, String>?, val amount: Int, val ink: Boolean, val steps: List<String>, val dry: Float)

    private const val LIGHT = "// SVETLO"
    const val CORNERS = "#version 300 es\nvoid main() { vec2 v = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(v * 2. - 1., 0, 1); }"
    const val COPY = "#version 300 es\nprecision highp float; precision highp sampler2D;\nuniform sampler2D uScene; uniform vec2 uSize; out vec4 o; void main() { o = textureLod(uScene, gl_FragCoord.xy / uSize, 0.); }"

    private val known = ConcurrentHashMap<String, Pair<Int, ByteArray>>() // podle otisku zdroje: formát a přeložený program
    private var loading: Thread? = null
    /** Kolik scén už je připravených, 0 až 1. */
    @Volatile var progress = 0f
        private set
    @Volatile var ready = false
        private set

    private fun read(ctx: Context, name: String) = ctx.assets.open("sceny/$name.glsl").bufferedReader().use { it.readText() }

    /** Celý stůl a záře. */
    fun table(ctx: Context) = read(ctx, "_slozeni").replace("//PREVOD", read(ctx, "_prevod"))
    fun halo(ctx: Context) = read(ctx, "_zare")
    /** Vlny pod sklem. */
    fun water(ctx: Context) = read(ctx, "_voda")

    fun recipe(ctx: Context, name: String): Recipe {
        val text = read(ctx, name); val base = read(ctx, "_spolecne")
        val light = LIGHT in text
        fun kind(vararg names: String) = base.replaceFirst("\n", names.joinToString("", "\n") { "#define $it\n" })
        val parts = Regex("(?m)^// (TELO|TOK) (.*)$").findAll(text).toList()
        var dots: Pair<String, String>? = null; var amount = 0; var ink = false; var steps = emptyList<String>(); var dry = 0f
        parts.forEachIndexed { i, m ->
            val body = text.substring(m.range.last + 1, parts.getOrNull(i + 1)?.range?.first ?: text.length)
            val set = m.groupValues[2].trim().split(' ')
            if (m.groupValues[1] == "TELO") {
                amount = set[0].toInt(); ink = set.getOrNull(1) == "inkoust"
                dots = read(ctx, "_tecka") to kind("BODY") + read(ctx, "_telo") + body
            } else {
                dry = set[0].toFloat()
                steps = List(5) { k -> kind("BODY", "STEP $k", "WHIRL ${set[1]}") + "\nout vec4 outColor;\n" + body + read(ctx, "_tok") }
            }
        }
        return Recipe(light, (if (light) kind("LIGHT") else base) + text.substring(0, parts.firstOrNull()?.range?.first ?: text.length), dots, amount, ink, steps, dry)
    }

    /** Program pro aktuální grafický kontext: hotový, jinak ho přeloží. */
    fun program(fragment: String, vertex: String = CORNERS): Int = stored(mark(fragment, vertex)) ?: compile(fragment, vertex)

    private fun mark(fragment: String, vertex: String) = MessageDigest.getInstance("SHA-1").digest((vertex + "\u0000" + fragment).toByteArray()).joinToString("") { "%02x".format(it) }

    private fun stored(key: String): Int? {
        val (format, data) = known[key] ?: return null
        val p = glCreateProgram()
        glProgramBinary(p, format, ByteBuffer.allocateDirect(data.size).order(ByteOrder.nativeOrder()).put(data).apply { flip() }, data.size)
        if (linked(p)) return p
        glDeleteProgram(p); known.remove(key)
        while (glGetError() != GL_NO_ERROR) Unit // grafika starý překlad odmítla, přeloží se znovu
        return null
    }

    private fun linked(p: Int): Boolean { val ok = IntArray(1); glGetProgramiv(p, GL_LINK_STATUS, ok, 0); return ok[0] == GL_TRUE }

    private fun compile(fragment: String, vertex: String): Int {
        val p = glCreateProgram()
        for ((kind, text) in listOf(GL_VERTEX_SHADER to vertex, GL_FRAGMENT_SHADER to fragment)) {
            val s = glCreateShader(kind)
            glShaderSource(s, text)
            glCompileShader(s)
            val ok = IntArray(1)
            glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0)
            check(ok[0] == GL_TRUE) { glGetShaderInfoLog(s) }
            glAttachShader(p, s)
            glDeleteShader(s)
        }
        glProgramParameteri(p, GL_PROGRAM_BINARY_RETRIEVABLE_HINT, GL_TRUE)
        glLinkProgram(p)
        check(linked(p)) { glGetProgramInfoLog(p) }
        return p
    }

    /** Spustí přípravu na pozadí, jen jednou za běh aplikace. */
    @Synchronized fun prepare(context: Context) {
        if (loading != null) return
        val ctx = context.applicationContext
        loading = thread(name = "scény", priority = Thread.NORM_PRIORITY - 1) {
            val from = SystemClock.elapsedRealtime()
            try { load(ctx) } catch (e: Exception) { Log.w("Hity", "Vizualizace nejdou připravit předem", e) } // přeloží se až při hře
            Log.i("Hity", "Vizualizace připravené za ${SystemClock.elapsedRealtime() - from} ms")
            progress = 1f; ready = true
        }
    }

    private fun load(ctx: Context) {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1)) { "EGL" }
        val configs = arrayOfNulls<EGLConfig>(1); val found = IntArray(1)
        check(EGL14.eglChooseConfig(display, intArrayOf(EGL14.EGL_RENDERABLE_TYPE, 0x40, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE), 0, configs, 0, 1, found, 0) && found[0] > 0) { "EGL config" }
        val context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        val surface = EGL14.eglCreatePbufferSurface(display, configs[0], intArrayOf(EGL14.EGL_WIDTH, SIZE, EGL14.EGL_HEIGHT, SIZE, EGL14.EGL_NONE), 0)
        try {
            check(EGL14.eglMakeCurrent(display, surface, surface, context)) { "EGL context" }
            work(ctx)
        } finally {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface); EGL14.eglDestroyContext(display, context)
            EGL14.eglReleaseThread()
        }
    }

    private fun work(ctx: Context) {
        // Překlad platí jen pro stejnou grafiku telefonu, po aktualizaci systému se udělá znovu.
        val all = File(ctx.cacheDir, "sceny")
        val dir = File(all, mark(glGetString(GL_RENDERER).orEmpty(), glGetString(GL_VERSION).orEmpty()).take(12))
        all.listFiles()?.filter { it != dir }?.forEach { it.deleteRecursively() }
        dir.mkdirs()
        val wide = glGetString(GL_EXTENSIONS).orEmpty().let { "EXT_color_buffer_half_float" in it || "EXT_color_buffer_float" in it }
        val target = IntArray(2)
        glGenTextures(1, target, 0); glBindTexture(GL_TEXTURE_2D, target[0])
        if (wide) glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, SIZE, SIZE, 0, GL_RGBA, GL_HALF_FLOAT, null) else glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, SIZE, SIZE, 0, GL_RGBA, GL_UNSIGNED_BYTE, null)
        glGenFramebuffers(1, target, 1); glBindFramebuffer(GL_FRAMEBUFFER, target[1])
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, target[0], 0)
        glBindTexture(GL_TEXTURE_2D, 0)
        glViewport(0, 0, SIZE, SIZE)
        val used = HashSet<String>()
        fun one(fragment: String, vertex: String = CORNERS) {
            val key = mark(fragment, vertex); val file = File(dir, key)
            used += key
            if (file.exists()) ByteBuffer.wrap(file.readBytes()).let { b -> if (b.remaining() > 4) known[key] = b.int to ByteArray(b.remaining()).also { b.get(it) } }
            val p = program(fragment, vertex)
            // Některé čipy dokončí překlad až při prvním kreslení.
            glUseProgram(p); glDrawArrays(if (vertex === CORNERS) GL_TRIANGLES else GL_POINTS, 0, 3); glFinish()
            if (!known.containsKey(key)) {
                val size = IntArray(1); val format = IntArray(1); glGetProgramiv(p, GL_PROGRAM_BINARY_LENGTH, size, 0)
                if (size[0] > 0) {
                    val b = ByteBuffer.allocateDirect(size[0]).order(ByteOrder.nativeOrder()); val length = IntArray(1)
                    glGetProgramBinary(p, size[0], length, 0, format, 0, b)
                    if (length[0] > 0) {
                        val data = ByteArray(length[0]); b.position(0); b.get(data); known[key] = format[0] to data
                        val part = File(dir, "$key.cast") // nedopsaný soubor se nesmí načíst
                        part.writeBytes(ByteBuffer.allocate(4 + data.size).putInt(format[0]).put(data).array()); part.renameTo(file)
                    }
                }
            }
            glDeleteProgram(p)
        }
        one(table(ctx)); one(halo(ctx)); one(COPY); if (wide) one(water(ctx))
        val files = Motif.entries.map { it.file }.distinct()
        files.forEachIndexed { i, name ->
            try {
                val r = recipe(ctx, name)
                if (wide || r.steps.isEmpty()) { one(r.image); r.dots?.let { one(it.first, it.second) }; r.steps.forEach { one(it) } }
            } catch (e: IllegalStateException) { Log.w("Hity", "Scéna $name nejde přeložit", e) } // při hře ji nahradí jiná
            progress = (i + 1f) / files.size
        }
        dir.listFiles()?.filter { it.name !in used }?.forEach { it.delete() } // překlady scén z minulé verze
    }

    private const val SIZE = 16
}
