package cz.hity.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Vizualizace pod sklem. Kreslí se jen do vyhrazené plochy mimo palety karet, souřadnice jsou od jejího rohu.
 * Pohyb řídí pásma zvuku od basů po výšky.
 */
class Scene(private val dp: Float) {
    private val area = RectF()
    private var w = 0f; private var h = 0f; private var cx = 0f; private var cy = 0f; private var r = 0f
    private var t = 0f
    private var level = 0f
    private var bands = FloatArray(Spectrum.BANDS)
    private var soft = bands
    private var caps = bands
    private var wave = FloatArray(Spectrum.WAVE)
    private var step = 0f
    private var c = IntArray(4)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val flat = Paint().apply { style = Paint.Style.STROKE } // bez vyhlazení, aby mezi sloupci nebyly spáry
    private val path = Path()
    private val box = RectF()
    private val seed = FloatArray(211) { Random(it * 7919 + 3).nextFloat() }
    private val waves = FloatArray(6) { 1f }
    private var next = 0
    private var hits = 0
    private var spin = 0f // údery dobíhané plynule
    private var fade = 1f
    private var ground = 0 // barva podkladu
    private var solid = 0f
    private val lines = FloatArray(4 * 1600)
    private var used = 0

    /** [cx], [cy] je střed hry uvnitř plochy (skrytá kartička), [r] dosah kruhových tvarů kolem ní. */
    fun size(area: RectF, cx: Float, cy: Float, r: Float) {
        this.area.set(area)
        w = area.width(); h = area.height()
        this.cx = cx - area.left; this.cy = cy - area.top; this.r = r
    }

    fun step(mood: Mood, look: Look, sound: Spectrum, dt: Float) {
        c = look.colors
        ground = look.base
        solid = look.solid
        bands = sound.bands; soft = sound.soft; caps = sound.caps; wave = sound.wave
        level = sound.level
        step = dt
        t += dt * (0.35f + 0.9f * level) * mood.bpm / 100f
        if (sound.hits != hits) { hits = sound.hits; waves[next] = 0f; next = (next + 1) % waves.size }
        spin += (hits - spin) * (1 - exp(-dt / 0.3f))
        for (i in waves.indices) waves[i] = (waves[i] + dt * 0.8f).coerceAtMost(1f)
    }

    /** Měkká světla v pozadí. [orb]: číslo barvy, x, y, poloměr, krytí. */
    fun lights(motif: Motif, orb: (Int, Float, Float, Float, Float) -> Unit) {
        val x0 = area.left; val y0 = area.top
        when {
            motif == Motif.SUN -> orb(0, x0 + cx, y0 + cy, r * (1.1f + 0.2f * level), 0.8f)
            motif == Motif.MOON -> orb(3, x0 + cx, y0 + cy, r * (1.3f + 0.2f * level), 0.7f)
            motif == Motif.STRINGS -> orb(0, x0 + w / 2, y0 + h, min(h, r * 1.4f) * (0.9f + 0.3f * level), 0.9f)
            motif == Motif.CALM -> for (i in 0 until 14) orb(i % 4,
                x0 + w * (0.5f + 0.48f * sin(t * (0.12f + 0.1f * s(i)) + s(i + 20) * 6.3f)),
                y0 + h * (0.5f + 0.45f * cos(t * (0.1f + 0.12f * s(i + 40)) + s(i + 60) * 6.3f)), r * (0.12f + 0.22f * s(i + 80)) * (1 + 0.35f * level), 0.7f)
        }
    }

    fun draw(canvas: Canvas, motif: Motif, fade: Float) {
        this.fade = fade
        line.strokeCap = Paint.Cap.BUTT
        canvas.save()
        canvas.clipRect(area)
        canvas.translate(area.left, area.top)
        when (motif) {
            Motif.BAUHAUS -> bauhaus(canvas); Motif.MONDRIAN -> mondrian(canvas); Motif.MEMPHIS -> memphis(canvas); Motif.KALEIDOSCOPE -> kaleidoscope(canvas)
            Motif.FIELDS -> fields(canvas); Motif.MARBLE -> marble(canvas); Motif.BLOTS -> blots(canvas); Motif.OP_ART -> opArt(canvas); Motif.FACETS -> facets(canvas)
            Motif.RIDGES -> ridges(canvas); Motif.TRUCHET -> truchet(canvas); Motif.TUNNEL -> tunnel(canvas); Motif.SUPREMA -> suprema(canvas); Motif.EMBROIDERY -> embroidery(canvas)
            Motif.BRUSH -> brush(canvas); Motif.DECO -> deco(canvas); Motif.SPIROGRAPH -> spirograph(canvas); Motif.CUTOUTS -> cutouts(canvas); Motif.SUNBURST -> sunburst(canvas)
            Motif.LAVA -> lava(canvas); Motif.RAINBOW -> rainbow(canvas)
            Motif.SUN -> sun(canvas); Motif.GARLAND -> garland(canvas); Motif.CONFETTI -> confetti(canvas); Motif.FIREWORKS -> fireworks(canvas); Motif.FLOWERS -> flowers(canvas)
            Motif.RING -> ring(canvas); Motif.MIRROR_BALL -> mirrorBall(canvas); Motif.LASERS -> lasers(canvas); Motif.FLOOR -> floor(canvas); Motif.SPECTRUM -> spectrum(canvas)
            Motif.LIGHTNING -> lightning(canvas); Motif.METERS -> meters(canvas); Motif.SHARDS -> shards(canvas); Motif.FLAMES -> flames(canvas); Motif.STROBE -> strobe(canvas)
            Motif.BUBBLES -> bubbles(canvas); Motif.VINYL -> vinyl(canvas); Motif.HALFTONE -> halftone(canvas); Motif.HEARTS -> hearts(canvas); Motif.STRIPES -> stripes(canvas)
            Motif.RIPPLES -> ripples(canvas); Motif.AURORA -> aurora(canvas); Motif.MOON -> moon(canvas); Motif.PETALS -> petals(canvas)
            Motif.STRINGS -> strings(canvas); Motif.TREE_RINGS -> treeRings(canvas); Motif.MEADOW -> meadow(canvas); Motif.HILLS -> hills(canvas); Motif.LEAVES -> leaves(canvas)
            Motif.BLOCKS -> blocks(canvas); Motif.CITY -> city(canvas); Motif.SCRATCH -> scratch(canvas); Motif.SPEAKERS -> speakers(canvas); Motif.SQUARE_WAVE -> squareWave(canvas)
            Motif.COUNTDOWN -> countdown(canvas); Motif.FILM_STRIP -> filmStrip(canvas); Motif.PROJECTOR -> projector(canvas); Motif.WARP -> warp(canvas); Motif.CURTAIN -> curtain(canvas)
            Motif.MILK -> milk(canvas, true); Motif.SCOPE -> milk(canvas, false)
            Motif.RIBBONS, Motif.CALM -> ribbons(canvas)
        }
        canvas.restore()
    }

    // ---- Pomocné kreslení

    private fun s(i: Int) = seed[i.mod(seed.size)]
    private fun ink(p: Paint, color: Int, alpha: Float) { p.color = color; p.alpha = (alpha.coerceIn(0f, 1f).pow(1 - 0.65f * solid) * fade * 255).toInt() }
    private fun full(p: Paint, color: Int) { p.color = color; p.alpha = (fade * 255).toInt() }
    private fun mix(a: Int, b: Int, k: Float): Int {
        fun part(shift: Int) = ((a shr shift and 255) * (1 - k) + (b shr shift and 255) * k).toInt() shl shift
        return (0xFF shl 24) or part(16) or part(8) or part(0)
    }
    /** Dílky vzoru se s údery postupně mění: celá část je pořadí proměny, zbytek její plynulý průběh. */
    private fun turnOf(n: Int): Float {
        val v = (spin + (n * 7).mod(9)) / 9
        val whole = floor(v)
        val p = min(1f, (v - whole) * 9)
        return whole + p * p * (3 - 2 * p)
    }
    /** Výška zvukové vlny v místě [u] od 0 do 1. */
    private fun tone(u: Float): Float {
        val at = u.coerceIn(0f, 1f) * (wave.size - 1); val i = at.toInt().coerceAtMost(wave.size - 2)
        return wave[i] + (wave[i + 1] - wave[i]) * (at - i)
    }
    /** Plocha pod křivkou jako svislé sloupce. */
    private inline fun under(canvas: Canvas, y: (Float) -> Float) {
        val step = ceil(w / 420); flat.strokeWidth = step
        for (i in 0..(w / step).toInt()) { val x = (i + 0.5f) * step; add(x, y(x / w), x, h) }
        flush(canvas, flat)
    }

    /** Pásmo pro místo na šířce plochy: basy uprostřed, výšky na krajích. */
    private fun across(u: Float) = bands[(abs(u - 0.5f) * 2 * (bands.size - 1)).toInt().coerceIn(0, bands.size - 1)]

    // Úsečky a body v jednom volání kreslí grafický čip rychleji než obecné tvary.
    private fun add(x0: Float, y0: Float, x1: Float, y1: Float) { if (used + 4 > lines.size) return; lines[used] = x0; lines[used + 1] = y0; lines[used + 2] = x1; lines[used + 3] = y1; used += 4 }
    private fun dot(x: Float, y: Float) { if (used + 2 > lines.size) return; lines[used] = x; lines[used + 1] = y; used += 2 }
    private fun flush(canvas: Canvas, p: Paint = line) { canvas.drawLines(lines, 0, used, p); used = 0 }
    private fun dots(canvas: Canvas, size: Float, cap: Paint.Cap = Paint.Cap.ROUND) {
        line.strokeCap = cap; line.strokeWidth = size
        canvas.drawPoints(lines, 0, used, line); used = 0
        line.strokeCap = Paint.Cap.BUTT
    }
    private inline fun curve(canvas: Canvas, steps: Int, y: (Float) -> Float) {
        var before = y(0f)
        for (i in 1..steps) { val u = i.toFloat() / steps; val next = y(u); add((i - 1f) / steps * w, before, u * w, next); before = next }
        flush(canvas)
    }
    private fun triangle(canvas: Canvas, ax: Float, ay: Float, bx: Float, by: Float, dx: Float, dy: Float) {
        path.rewind(); path.moveTo(ax, ay); path.lineTo(bx, by); path.lineTo(dx, dy); path.close()
        canvas.drawPath(path, fill)
    }

    /** Drobné tvary plující plochou. [speed] kladná padá, záporná stoupá. */
    private inline fun drift(canvas: Canvas, count: Int, speed: Float, size: Float, shape: (Int, Float) -> Unit) {
        for (i in 0 until count) {
            val life = (s(i) + t * abs(speed) * (0.6f + 0.8f * s(i + 33))) % 1f
            val y = h * (-0.15f + 1.3f * (if (speed > 0) life else 1 - life))
            canvas.save()
            canvas.translate(w * s(i + 71) + sin(t * 1.3f + i) * 14 * dp, y)
            canvas.rotate(360 * s(i + 9) + t * 50 * (s(i + 17) - 0.5f) * 2)
            shape(i, size * dp * (0.6f + 0.8f * s(i + 51)) * (1 + 0.5f * bands[i % bands.size]))
            canvas.restore()
        }
    }

    private fun shock(canvas: Canvas, width: Float) {
        waves.forEachIndexed { i, age ->
            if (age < 1f) {
                ink(line, c[i % 4], 0.7f * (1 - age)); line.strokeWidth = width * (1.2f - age)
                canvas.drawCircle(cx, cy, r * (0.45f + 1.6f * age), line)
            }
        }
    }

    // ---- Abstraktní motivy

    /** Skládačka geometrických dílků. */
    private fun bauhaus(canvas: Canvas) {
        val rows = max(2, (h / (74 * dp)).toInt()); val q = h / rows
        for (y in 0 until rows) for (x in 0..(w / q).toInt()) {
            val n = x * 17 + y * 29; val k = n
            val back = (s(k) * 5).toInt(); val front = (back + 1 + (s(k + 1) * 3).toInt()) % 5
            val beat = 0.86f + 0.14f * bands[n % 12]
            canvas.save()
            canvas.translate((x + 0.5f) * q, (y + 0.5f) * q)
            canvas.clipRect(-q / 2, -q / 2, q / 2, q / 2)
            canvas.rotate(90f * ((s(k + 2) * 4).toInt() + turnOf(n)))
            full(fill, if (back == 4) ground else c[back]); canvas.drawRect(-q, -q, q, q, fill)
            full(fill, if (front == 4) ground else c[front])
            when ((s(k + 3) * 7).toInt()) {
                0 -> canvas.drawCircle(-q / 2, -q / 2, q * beat, fill)
                1 -> { canvas.drawCircle(-q / 2, 0f, q / 2 * beat, fill); canvas.drawCircle(q / 2, 0f, q / 2 * beat, fill) }
                2 -> canvas.drawCircle(0f, 0f, q * 0.36f * beat, fill)
                3 -> for (i in 0 until 3) canvas.drawRect(-q / 2, -q / 2 + q * i / 3, q / 2, -q / 2 + q * (i + 0.5f * beat) / 3, fill)
                4 -> triangle(canvas, -q / 2, q / 2, q / 2, q / 2, -q / 2, q / 2 - q * beat)
                5 -> { canvas.drawCircle(-q / 2, q / 2, q * beat, fill); full(fill, if (back == 4) ground else c[back]); canvas.drawCircle(-q / 2, q / 2, q * 0.66f, fill); full(fill, c[(front + 1) % 4]); canvas.drawCircle(-q / 2, q / 2, q * 0.33f * beat, fill) }
                else -> canvas.drawRect(-q / 2, -q / 2, 0f, q / 2, fill)
            }
            canvas.restore()
        }
    }

    /** Barevná pole v černé mřížce, sloupce se roztahují s hudbou. */
    private fun mondrian(canvas: Canvas) {
        val n = max(4, (w / (95 * dp)).toInt())
        var sum = 0f
        for (i in 0 until n) sum += 0.5f + s(i) + 0.5f * bands[i]
        var x = 0f
        line.strokeWidth = 6 * dp
        for (i in 0 until n) {
            val wide = w * (0.5f + s(i) + 0.5f * bands[i]) / sum
            val cuts = 2 + (s(i + 20) * 2).toInt()
            var y = 0f
            for (j in 0 until cuts) {
                val tall = if (j == cuts - 1) h - y else h / cuts * (0.55f + 0.8f * s(i * 5 + j)) + h * 0.06f * sin(t * 0.7f + i)
                val turn = turnOf(i * 3 + j); val whole = floor(turn).toInt()
                fun color(n: Int) = s(i * 13 + j * 7 + n * 31).let { if (it < 0.45f) c[(it * 20).toInt() % 3] else ground }
                full(fill, mix(color(whole), color(whole + 1), turn - whole))
                canvas.drawRect(x, y, x + wide, y + tall, fill)
                full(line, c[3]); if (j > 0) canvas.drawLine(x, y, x + wide, y, line)
                y += tall
            }
            canvas.drawLine(x, 0f, x, h, line)
            x += wide
        }
    }

    /** Klikyháky, trojúhelníky a kroužky ve stylu osmdesátých let. */
    private fun memphis(canvas: Canvas) {
        val n = 44
        for (i in 0 until n) {
            val size = (9 + 12 * s(i + 4)) * dp * (0.85f + 0.5f * bands[i % bands.size])
            canvas.save()
            canvas.translate(w * ((i * 0.381f + 0.03f * sin(t * 0.4f + i)) % 1f), h * (0.06f + 0.88f * s(i + 60)) + sin(t + i) * 4 * dp)
            canvas.rotate(360 * s(i + 30) + 25 * sin(t * 0.8f + i))
            full(fill, c[i % 4]); full(line, c[i % 4]); line.strokeWidth = 4 * dp; line.strokeCap = Paint.Cap.ROUND
            when (i % 6) {
                0 -> { for (k in 0 until 4) add((k - 2) * size * 0.8f, (if (k % 2 == 0) -1 else 1) * size * 0.4f, (k - 1) * size * 0.8f, (if (k % 2 == 0) 1 else -1) * size * 0.4f); flush(canvas) }
                1 -> canvas.drawCircle(0f, 0f, size * 0.7f, line)
                2 -> triangle(canvas, -size, size * 0.7f, size, size * 0.7f, 0f, -size)
                3 -> { for (a in 0 until 9) dot((a % 3 - 1) * size * 0.65f, (a / 3 - 1) * size * 0.65f); dots(canvas, 4.5f * dp) }
                4 -> { box.set(-size, -size, size, size); canvas.drawArc(box, 0f, 180f, true, fill) }
                else -> { add(-size * 0.8f, 0f, size * 0.8f, 0f); add(0f, -size * 0.8f, 0f, size * 0.8f); flush(canvas) }
            }
            canvas.restore()
        }
    }

    private fun kaleidoscope(canvas: Canvas) {
        val sides = 12
        val layers = 11
        for (k in layers downTo 0) {
            val far = r * 0.35f + w * 0.62f * k / layers
            val spike = w * 0.05f * (0.7f + 1.4f * bands[k * 2])
            canvas.save()
            canvas.translate(cx, cy); canvas.rotate(t * 6 * (if (k % 2 == 0) 1 else -1) + k * 15)
            full(fill, c[k % 4])
            val half = far * 0.29f
            for (i in 0 until sides) {
                triangle(canvas, 0f, 0f, far, -half, far, half)
                triangle(canvas, far * 0.995f, -half * 0.62f, far + spike, 0f, far * 0.995f, half * 0.62f)
                canvas.rotate(360f / sides)
            }
            full(fill, if (k % 3 == 0) ground else mix(c[k % 4], ground, 0.35f))
            for (i in 0 until sides) { canvas.drawCircle(far * 0.9f, 0f, half * 0.22f * (0.7f + bands[k]), fill); canvas.rotate(360f / sides) }
            canvas.restore()
        }
    }

    /** Velké barevné plochy s měkkým okrajem. */
    private fun fields(canvas: Canvas) {
        val n = if (w > h * 2) 4 else 2; val rows = if (w > h * 2) 1 else 2
        for (i in 0 until n * rows) {
            val wide = w / n; val tall = h / rows
            val x = (i % n + 0.5f) * wide; val y = (i / n + 0.5f) * tall
            val b = 0.5f + 0.5f * sin(t * 0.5f + i * 1.7f)
            for (k in 0 until 14) {
                val near = 1 - k * 0.017f
                fill.color = c[(i + (if (i / n == 1) 1 else 0)) % 4]; fill.alpha = (fade * (20 + 16 * b + 14 * level)).toInt()
                canvas.drawRect(x - wide * 0.49f * near, y - tall * 0.47f * near, x + wide * 0.49f * near, y + tall * 0.47f * near, fill)
            }
            fill.color = mix(c[(i + 2) % 4], c[i % 4], 0.4f)
            for (k in 0 until 8) { fill.alpha = (fade * (14 + 18 * soft[i * 3])).toInt(); canvas.drawRect(x - wide * (0.44f - k * 0.008f), y + tall * (0.08f + k * 0.012f), x + wide * (0.44f - k * 0.008f), y + tall * (0.42f - k * 0.012f), fill) }
        }
    }

    /** Mramorovaný papír. */
    private fun marble(canvas: Canvas) {
        val n = 15
        for (k in 0 until n) {
            fun y(u: Float) = h * (k - 1.2f) / (n - 2) + h * 0.16f * sin(u * 5 + t * 0.35f + k * 0.42f) + h * (0.05f + 0.07f * level) * sin(u * 13 - t * 0.5f + k * 0.9f)
            full(flat, when (k % 5) { 0 -> ground; 1 -> c[0]; 2 -> mix(c[1], ground, 0.45f); 3 -> c[2]; else -> mix(c[3], ground, 0.3f) })
            under(canvas, ::y)
            if (k % 5 == 3) { full(line, c[3]); line.strokeWidth = 1.5f * dp; curve(canvas, 80, ::y) }
        }
    }

    /** Skvrny tuše, které se rozpíjejí. */
    private fun blots(canvas: Canvas) {
        for (k in 0 until 9) {
            val run = t * 0.13f + s(k + 6)
            val at = run.toInt() * 17 + k * 11; val age = run % 1f
            val x = w * s(at); val y = h * (0.1f + 0.8f * s(at + 70)); val size = r * (0.25f + 0.55f * s(at + 5)) * sqrt(age)
            for (layer in 0 until 3) {
                path.rewind()
                for (i in 0 until 44) {
                    val a = 2 * PI.toFloat() * i / 44
                    val d = size * (1 - layer * 0.22f) * (1 + 0.16f * sin(3 * a + at) + 0.1f * sin(7 * a + at * 2 + t * 0.4f) + 0.06f * sin(13 * a - at))
                    if (i == 0) path.moveTo(x + d, y) else path.lineTo(x + d * cos(a), y + d * sin(a))
                }
                path.close()
                fill.color = c[if (k % 4 == 0) 0 else if (k % 4 == 1) 2 else 3]; fill.alpha = (fade * 255 * (1 - age) * (0.3f + 0.15f * layer)).toInt()
                canvas.drawPath(path, fill)
            }
        }
    }

    /** Vlnící se pruhy, které klamou oko. */
    private fun opArt(canvas: Canvas) {
        val n = max(12, (w / (27 * dp)).toInt()); val gap = w / (n - 2)
        for (i in 0 until n) {
            val u = i / n.toFloat()
            path.rewind()
            for (j in 0..48) {
                val v = (if (j <= 24) j else 48 - j) / 24f // dolů po levé hraně, nahoru po pravé
                val x = (i - 1) * gap + gap * (0.7f + 0.9f * level) * sin(v * 5.5f + t * 1.1f + u * 9) + (if (j <= 24) 0f else gap * (0.5f + 0.32f * sin(u * 14 + v * 3 - t * 0.8f)))
                if (j == 0) path.moveTo(x, 0f) else path.lineTo(x, v * h)
            }
            path.close()
            full(fill, c[if (i % 9 == 4) (if (c[0] == c[3]) 2 else 0) else 3]); canvas.drawPath(path, fill)
        }
    }

    /** Broušené plošky, které mění odstín s hudbou. */
    private fun facets(canvas: Canvas) {
        val cols = max(6, (w / (62 * dp)).toInt()); val q = w / cols; val rows = ceil(h / q).toInt() + 1
        fun px(x: Int, y: Int) = (x + (if (x in 1 until cols) 0.75f * (s(x * 13 + y * 7) - 0.5f) else 0f)) * q + 5 * dp * sin(t * 0.8f + x + y * 2)
        fun py(x: Int, y: Int) = (y - 0.4f + 0.75f * (s(x * 5 + y * 23) - 0.5f)) * q + 5 * dp * cos(t * 0.7f + x * 2 + y)
        for (y in 0 until rows) for (x in -1..cols) for (half in 0 until 2) {
            val n = x * 31 + y * 17 + half * 5 + 60
            val b = soft[n % soft.size]
            full(fill, mix(c[if (s(n) < 0.42f) 0 else if (s(n) < 0.75f) 1 else if (s(n) < 0.93f) 2 else 3], ground, (0.62f * s(n + 40) - 0.45f * b).coerceIn(0f, 1f)))
            if (half == 0) triangle(canvas, px(x, y), py(x, y), px(x + 1, y), py(x + 1, y), px(x, y + 1), py(x, y + 1))
            else triangle(canvas, px(x + 1, y), py(x + 1, y), px(x + 1, y + 1), py(x + 1, y + 1), px(x, y + 1), py(x, y + 1))
        }
    }

    /** Hřebeny zvukové vlny za sebou. */
    private fun ridges(canvas: Canvas) {
        val n = 13
        for (k in 0 until n) {
            fun y(u: Float): Float {
                val near = 1 - (abs(u - 0.5f) * 2.1f).coerceAtMost(1f)
                val wave = abs(sin(u * 31 + k * 2.3f + t * 0.6f) * 0.6f + sin(u * 57 - k * 1.7f + t) * 0.4f)
                return h * (0.2f + 0.8f * k / (n - 1f)) - h * 0.42f * near * near * wave * (0.35f + 0.9f * across(u)) - 2 * dp * sin(u * 90 + k)
            }
            full(flat, ground); under(canvas, ::y)
            full(line, if (k == 6) c[2] else c[if (c[0] == c[3]) 0 else 3]); line.strokeWidth = 2 * dp
            curve(canvas, 150, ::y)
        }
    }

    /** Propletené oblouky, dílky se s údery otáčejí. */
    private fun truchet(canvas: Canvas) {
        val rows = max(2, (h / (52 * dp)).toInt()); val q = h / rows
        for (pass in 0 until 2) for (y in 0 until rows) for (x in 0..(w / q).toInt()) {
            val n = x * 17 + y * 29
            canvas.save()
            canvas.translate((x + 0.5f) * q, (y + 0.5f) * q)
            canvas.rotate(90f * ((if (s(n) > 0.5f) 1 else 0) + turnOf(n)))
            line.strokeWidth = q * (if (pass == 0) 0.44f else 0.26f + 0.1f * bands[n % 16])
            for (side in SIDES) {
                box.set(side * q / 2 - q / 2, side * q / 2 - q / 2, side * q / 2 + q / 2, side * q / 2 + q / 2)
                full(line, if (pass == 0) c[1] else c[if (((x + y) / 3) % 2 == 0) 0 else 2])
                canvas.drawArc(box, if (side < 0) 0f else 180f, 90f, false, line)
            }
            canvas.restore()
        }
    }

    private fun tunnel(canvas: Canvas) {
        val n = 13; val run = t * 0.7f
        canvas.save(); canvas.translate(cx, cy)
        for (k in n downTo 0) {
            val f = (k + run % 1f) / n
            val near = f * f * 0.75f + f * 0.25f
            val color = (k - run.toInt()).mod(5)
            canvas.save(); canvas.rotate((f - 0.2f) * 14 * sin(t * 0.35f))
            full(fill, if (color == 4) ground else c[color])
            val x = r * 0.3f + w * 0.85f * near; val y = r * 0.3f + max(h, w * 0.4f) * 0.95f * near * (1 + 0.12f * level)
            canvas.drawRect(-x, -y, x, y, fill)
            canvas.restore()
        }
        canvas.restore()
    }

    /** Volně plující pruhy, čtverce a kruhy. */
    private fun suprema(canvas: Canvas) {
        for (i in 0 until 30) {
            canvas.save()
            canvas.translate(w * ((i * 0.618f) % 1f) + 16 * dp * sin(t * 0.35f + i), h * (0.05f + 0.9f * s(i + 21)) + 7 * dp * cos(t * 0.5f + i * 2))
            canvas.rotate(-24 + (if (i % 5 == 0) 90 else 0) + 7 * sin(t * 0.3f + i))
            full(fill, if (i % 7 == 6) c[2] else c[i % 4])
            val b = 1 + 0.45f * bands[(i * 3) % bands.size]
            val size = (8 + 26 * s(i + 2) * s(i + 2)) * dp
            when (i % 6) {
                0, 3 -> canvas.drawRect(-size * 2.4f * b, -size * 0.32f, size * 2.4f * b, size * 0.32f, fill)
                1 -> canvas.drawRect(-size * b, -size * b, size * b, size * b, fill)
                2 -> canvas.drawRect(-size * 3.4f * b, -1.5f * dp, size * 3.4f * b, 1.5f * dp, fill)
                4 -> canvas.drawCircle(0f, 0f, size * 0.8f * b, fill)
                else -> triangle(canvas, -size * b, size * 0.6f, size * b, size * 0.6f, 0f, -size * b)
            }
            canvas.restore()
        }
    }

    /** Lidová výšivka, řady se posouvají proti sobě. */
    private fun embroidery(canvas: Canvas) {
        val rows = max(5, (h / (30 * dp)).toInt()); val q = h / rows
        for (y in 0 until rows) {
            val shift = (t * 9 * dp * (if (y % 2 == 0) 1 else -1)).mod(q * 2)
            val kind = y % 5
            full(fill, c[if (kind == 2) 1 else if (kind % 2 == 0) 0 else 2])
            if (kind == 0) canvas.drawRect(0f, (y + 0.42f) * q, w, (y + 0.58f) * q, fill)
            for (i in -1..(w / q).toInt() + 2) {
                val x = i * q + shift - q; val my = (y + 0.5f) * q
                val z = q * 0.5f * (0.72f + 0.28f * bands[((i - (t * 9 * dp / (q * 2)).toInt()) * 3 + y * 5).mod(bands.size)])
                when (kind) {
                    0 -> { full(fill, c[3]); if (i % 2 == 0) canvas.drawCircle(x, my, z * 0.6f, fill) }
                    1, 4 -> { path.rewind(); path.moveTo(x - z, my); path.lineTo(x, my - z); path.lineTo(x + z, my); path.lineTo(x, my + z); path.close(); canvas.drawPath(path, fill)
                        val old = fill.color; full(fill, ground); canvas.drawRect(x - z * 0.2f, my - z * 0.2f, x + z * 0.2f, my + z * 0.2f, fill); fill.color = old }
                    2 -> { triangle(canvas, x - q / 2, my + z, x, my - z, x + q / 2, my + z) }
                    else -> { line.strokeWidth = 3.4f * dp; full(line, c[2]); add(x - z * 0.7f, my - z * 0.7f, x + z * 0.7f, my + z * 0.7f); add(x - z * 0.7f, my + z * 0.7f, x + z * 0.7f, my - z * 0.7f) }
                }
            }
            flush(canvas)
        }
    }

    /** Tahy širokým štětcem. */
    private fun brush(canvas: Canvas) {
        for (k in 0 until 8) {
            val run = t * 0.14f + k / 8f
            val at = run.toInt() * 19 + k * 7; val age = run % 1f
            val from = w * (0.7f * s(at) - 0.1f); val long = w * (0.3f + 0.35f * s(at + 3)); val y0 = h * (0.12f + 0.76f * s(at + 50)); val bend = h * (s(at + 8) - 0.5f)
            val done = min(1f, age * 2.6f)
            for (hair in 0 until 15) {
                val off = (hair - 7) * 2.6f * dp * (0.8f + 0.5f * s(at + 11))
                val end = done * (1 - 0.13f * s(at + hair * 5))
                val steps = 18
                for (i in 0 until steps) {
                    val a = end * i / steps; val b = end * (i + 1) / steps
                    if (s(at + hair * 3 + i * 7) < 0.13f * i / steps * 2) continue // suchý štětec na konci tahu
                    fun y(u: Float) = y0 + off + bend * sin(u * 2.6f) + 2 * dp * sin(u * 20 + hair)
                    add(from + long * a, y(a), from + long * b + dp, y(b))
                }
                line.strokeWidth = (1.6f + 2.6f * s(at + hair)) * dp
                line.color = c[if (k % 4 == 1) 0 else if (k % 4 == 3) 2 else 3]; line.alpha = (255 * fade * (0.45f + 0.45f * s(hair + at + 2)) * min(1f, (1 - age) * 3.5f)).toInt()
                flush(canvas)
            }
        }
    }

    /** Vějíře ve stylu art deco. */
    private fun deco(canvas: Canvas) {
        val q = h / max(2f, (h / (62 * dp)).toInt().toFloat())
        for (y in 0..(h / q * 2).toInt() + 1) for (x in -1..(w / q / 1.0f).toInt() + 1) {
            val px = (x + 0.5f * (y % 2)) * q + q / 2; val py = y * q / 2 + q / 2
            full(fill, ground); canvas.drawCircle(px, py, q * 0.5f, fill)
            val b = soft[(x * 3 + y * 5).mod(soft.size)]
            full(fill, mix(ground, c[0], 0.12f + 0.75f * b * b)); canvas.drawCircle(px, py, q * 0.16f, fill)
            full(line, c[0]); line.strokeWidth = 1.7f * dp
            for (k in 0 until 3) { if (k == 1) full(line, c[2]); canvas.drawCircle(px, py, q * (0.485f - 0.105f * k), line) }
        }
    }

    /** Křivky, jaké kreslí ozubená kolečka. */
    private fun spirograph(canvas: Canvas) {
        for (k in 0 until 3) {
            val n = 460; val inner = 0.36f + 0.09f * k + 0.02f * sin(t * 0.13f + k); val pen = 0.75f + 0.35f * sin(t * 0.21f + k * 2) + 0.25f * level
            var px = 0f; var py = 0f
            for (i in 0..n) {
                val a = i / n.toFloat() * 2 * PI.toFloat() * 11
                val x = (1 - inner) * cos(a) + pen * inner * cos((1 - inner) / inner * a + t * 0.3f)
                val y = (1 - inner) * sin(a) - pen * inner * sin((1 - inner) / inner * a + t * 0.3f)
                val sx = cx + x * w * (0.3f + 0.09f * k); val sy = cy + y * h * (0.42f + 0.1f * k)
                if (i > 0) add(px, py, sx, sy)
                px = sx; py = sy
            }
            full(line, c[if (k == 2) 3 else k]); line.strokeWidth = (1.1f + 0.5f * level) * dp
            flush(canvas)
        }
    }

    /** Vystřihovánky z barevného papíru. */
    private fun cutouts(canvas: Canvas) {
        val rows = if (w > h * 2) 1 else 3; val tall = h / rows; val cols = max(3, (w / (tall * 0.72f)).toInt()); val wide = w / cols
        for (y in 0 until rows) for (x in 0 until cols) {
            val n = x + y * (cols + 1)
            full(fill, if (n % 5 == 4) ground else c[n % 4]); canvas.drawRect(x * wide, y * tall, (x + 1) * wide + 1, (y + 1) * tall + 1, fill)
            full(fill, if (n % 5 == 0) ground else c[(n + 1 + n % 2) % 4])
            val lobes = 5 + n % 4; val size = min(wide, tall) * (0.4f + 0.08f * bands[n % 14])
            canvas.save(); canvas.translate((x + 0.5f) * wide, (y + 0.5f) * tall); canvas.rotate(12 * sin(t * 0.7f + n) + n * 25)
            path.rewind()
            for (i in 0 until 72) {
                val a = 2 * PI.toFloat() * i / 72
                val d = size * (0.42f + 0.62f * sqrt(abs(sin(a * lobes / 2 + 0.25f * sin(t + n)))))
                if (i == 0) path.moveTo(d, 0f) else path.lineTo(d * cos(a) * (if (n % 3 == 0) 0.62f else 1f), d * sin(a) * 1.12f)
            }
            path.close(); canvas.drawPath(path, fill)
            canvas.restore()
        }
    }

    /** Retro paprsky přes celý stůl. */
    private fun sunburst(canvas: Canvas) {
        val n = 28
        for (i in 0 until n) {
            val a = 2 * PI.toFloat() * i / n + t * 0.1f; val half = PI.toFloat() / n
            full(fill, when (i % 4) { 0 -> c[0]; 1 -> ground; 2 -> c[1]; else -> c[2] })
            triangle(canvas, cx, cy, cx + w * cos(a - half), cy + w * sin(a - half), cx + w * cos(a + half), cy + w * sin(a + half))
        }
        for (k in 3 downTo 0) { full(fill, if (k == 1) ground else c[k]); canvas.drawCircle(cx, cy, r * (0.5f + 0.13f * k) * (1 + 0.12f * bands[k * 2]), fill) }
    }

    /** Lávová lampa. */
    private fun lava(canvas: Canvas) {
        for (layer in 0 until 2) {
            full(fill, c[layer]); full(flat, c[layer])
            fun y(u: Float) = h * (0.87f + 0.05f * layer) + h * 0.05f * sin(u * 9 + t * 0.5f + layer * 2)
            under(canvas, ::y)
            for (i in 0 until 13) {
                val n = i + layer * 20
                val v = 0.5f + 0.5f * sin(t * (0.22f + 0.2f * s(n)) + s(n + 9) * 6.3f)
                val size = min(h * 0.2f, 46 * dp) * (0.45f + 0.75f * s(n + 40)) * (1 + 0.22f * bands[i])
                val x = w * (i + 0.5f + 0.5f * (s(n + 70) - 0.5f)) / 13; val yy = h * (1.05f - 1.15f * v)
                val pull = 1 + 0.5f * abs(cos(t * (0.22f + 0.2f * s(n)) + s(n + 9) * 6.3f))
                box.set(x - size, yy - size * pull, x + size, yy + size * pull); canvas.drawOval(box, fill)
            }
        }
    }

    /** Široké vlny v barvách sedmdesátých let. */
    private fun rainbow(canvas: Canvas) {
        val n = 6
        for (k in 0..n) {
            fun y(u: Float) = h * (0.02f + 0.145f * k) + h * (0.2f + 0.08f * level) * sin(u * 6.5f - t * 0.6f) + h * 0.03f * k * sin(u * 3 + t * 0.2f)
            full(flat, if (k == n) ground else if (k == 4) mix(c[1], ground, 0.5f) else if (k == 5) mix(c[0], c[3], 0.5f) else c[k % 4])
            under(canvas, ::y)
        }
    }

    // ---- Obraz se zpětnou vazbou jako ve starých přehrávačích

    private var trail: Bitmap? = null
    private var older: Bitmap? = null
    private val blend = Paint(Paint.FILTER_BITMAP_FLAG)
    private val matrix = Matrix()

    /** Zvuková vlna zanechává stopu, která se s hudbou zvětšuje, otáčí a pomalu mizí. */
    private fun milk(canvas: Canvas, round: Boolean) {
        val from = trail ?: Bitmap.createBitmap(MILK_W, MILK_H, Bitmap.Config.ARGB_8888)
        val to = older ?: Bitmap.createBitmap(MILK_W, MILK_H, Bitmap.Config.ARGB_8888)
        val mx = MILK_W / 2f; val my = MILK_H / 2f
        to.eraseColor(0)
        val paint = Canvas(to)
        val grow = 1 + step * (if (round) 0.45f + 1.1f * level else 0.12f + 0.3f * level)
        matrix.setScale(grow, if (round) grow else 1 + step * (0.7f + 1.4f * level), mx, my)
        matrix.postRotate(step * (if (round) 26 else 7) * sin(t * 0.23f), mx, my)
        blend.alpha = (255 * exp(-step * 1.1f)).toInt().coerceIn(0, 254)
        paint.drawBitmap(from, matrix, blend)
        val run = t * 0.35f; val whole = run.toInt()
        val color = mix(c[whole % 4], c[(whole + 1) % 4], run - whole)
        line.strokeCap = Paint.Cap.ROUND
        for (k in 0 until 2) {
            var px = 0f; var py = 0f
            val n = if (round) 120 else 127
            for (i in 0..n) {
                val u = i / n.toFloat()
                val x: Float; val y: Float
                if (round) {
                    // Konec kruhu navazuje na začátek.
                    val v = tone(u) * min(1f, (1 - abs(2 * u - 1)) * 6)
                    val d = (34 + 26 * k) * (1 + 0.25f * level) + v * 60
                    val a = u * 2 * PI.toFloat() + t * (if (k == 0) 0.3f else -0.2f)
                    x = mx + d * cos(a); y = my + d * sin(a)
                } else {
                    x = u * MILK_W; y = my + (k * 2 - 1) * 14 + tone(if (k == 0) u else 1 - u) * 95 * sin(PI.toFloat() * u)
                }
                if (i > 0) add(px, py, x, y)
                px = x; py = y
            }
            full(line, if (k == 0) color else mix(color, -1, 0.45f)); line.strokeWidth = 2.2f - 0.7f * k
            flush(paint)
        }
        trail = to; older = from
        val size = max(2 * max(cx, w - cx) / MILK_W, 2 * max(cy, h - cy) / MILK_H)
        matrix.setScale(size, size); matrix.postTranslate(cx - mx * size, cy - my * size)
        blend.alpha = (255 * fade).toInt()
        canvas.drawBitmap(to, matrix, blend)
    }

    // ---- Letní party

    /** Slunce s paprsky nad mořem. */
    private fun sun(canvas: Canvas) {
        val sun = r * (0.52f + 0.05f * level)
        for (i in 0 until 20) {
            val a = 2 * PI.toFloat() * i / 20 + t * 0.12f
            val far = sun * 1.12f + r * (0.12f + 0.45f * bands[i % 10 * 2])
            ink(fill, c[if (i % 2 == 0) 0 else 1], 0.6f)
            triangle(canvas, cx + sun * 1.1f * cos(a - 0.09f), cy + sun * 1.1f * sin(a - 0.09f), cx + far * cos(a), cy + far * sin(a), cx + sun * 1.1f * cos(a + 0.09f), cy + sun * 1.1f * sin(a + 0.09f))
        }
        ink(fill, c[0], 0.5f)
        canvas.drawCircle(cx, cy, sun, fill)
        for (k in 0 until 3) {
            fun y(u: Float) = h * (0.66f + 0.12f * k) + (3 + 9 * level) * dp * sin(u * 17.6f + t * (1.6f - 0.3f * k) + k * 2)
            ink(flat, c[if (k == 1) 3 else 2], 0.22f)
            under(canvas, ::y)
            ink(line, c[if (k == 1) 3 else 2], 0.7f); line.strokeWidth = 2.5f * dp
            curve(canvas, 60, ::y)
        }
    }

    /** Řetězy zahradních světel, žárovky svítí podle pásem. */
    private fun garland(canvas: Canvas) {
        for (row in 0 until 3) {
            val swags = 3 + row
            fun y(u: Float) = h * (0.08f + 0.3f * row) + abs(sin(PI.toFloat() * u * swags)) * h * 0.17f + sin(t + u * 4 + row) * 3 * dp
            ink(line, -1, 0.35f); line.strokeWidth = 1.2f * dp
            curve(canvas, 72, ::y)
            for (i in 0 until 20) {
                val u = (i + 0.5f) / 20
                val b = soft[(i * 5 + row * 7) % soft.size]
                val color = c[(i + row) % 4]
                ink(fill, color, 0.12f + 0.25f * b); canvas.drawCircle(u * w, y(u) + 7 * dp, (8 + 9 * b) * dp, fill)
                ink(fill, color, 0.55f + 0.45f * b); canvas.drawCircle(u * w, y(u) + 7 * dp, 4.2f * dp, fill)
            }
        }
    }

    private fun confetti(canvas: Canvas) = drift(canvas, 70, 0.16f, 7f) { i, size ->
        ink(fill, c[i % 4], 0.75f)
        val flat = abs(cos(t * 3 + i)) // papírek se otáčí
        canvas.drawRect(-size, -size * 0.5f * flat, size, size * 0.5f * flat, fill)
    }

    private fun fireworks(canvas: Canvas) {
        for (k in 0 until 7) {
            val run = t * 0.42f + s(k)
            val age = run % 1f
            val at = run.toInt() * 13 + k * 5
            val x = w * (0.05f + 0.9f * s(at)); val y = h * (0.1f + 0.7f * s(at + 40))
            val far = min(h * 0.6f, r) * (1 - (1 - age) * (1 - age)) * (0.7f + 0.5f * s(at + 9))
            for (i in 0 until 26) {
                val a = 2 * PI.toFloat() * i / 26 + s(at)
                add(x + far * 0.82f * cos(a), y + far * 0.82f * sin(a) + age * age * 14 * dp, x + far * cos(a), y + far * sin(a) + age * age * 18 * dp)
            }
            ink(line, c[k % 4], (1 - age) * 1.1f); line.strokeWidth = 2.6f * dp
            line.strokeCap = Paint.Cap.ROUND
            flush(canvas)
            ink(fill, -1, 0.6f - 3 * age); canvas.drawCircle(x, y, 6 * dp, fill)
        }
    }

    private fun flowers(canvas: Canvas) {
        for (i in 0 until 11) {
            val size = min(h, w) * (0.12f + 0.12f * s(i + 5)) * (1 + 0.35f * bands[i * 2])
            canvas.save()
            canvas.translate(w * (i + 0.5f) / 11, h * (0.15f + 0.7f * s(i + 31)))
            canvas.rotate(t * 14 * (if (i % 2 == 0) 1 else -1) + i * 20)
            ink(fill, c[i % 4], 0.5f)
            box.set(size * 0.15f, -size * 0.24f, size, size * 0.24f)
            for (k in 0 until 6) { canvas.drawOval(box, fill); canvas.rotate(60f) }
            ink(fill, c[(i + 1) % 4], 0.85f); canvas.drawCircle(0f, 0f, size * 0.22f, fill)
            canvas.restore()
        }
    }

    // ---- Disco a taneční

    /** Kruhový ekvalizér a taneční reflektory. */
    private fun ring(canvas: Canvas) {
        for (i in 0 until 6) {
            val a = 0.5f * sin(t * 0.9f + i * 1.3f) + (i - 2.5f) * 0.16f
            val x = w * (0.08f + 0.168f * i)
            ink(fill, c[i % 4], 0.1f + 0.16f * level)
            triangle(canvas, x, -h * 0.05f, x + h * 1.3f * sin(a - 0.1f), h * 1.1f, x + h * 1.3f * sin(a + 0.1f), h * 1.1f)
        }
        val n = 88
        line.strokeWidth = r * 0.026f; line.strokeCap = Paint.Cap.ROUND
        for (i in 0 until n) {
            val b = bands[(if (i < n / 2) i else n - 1 - i) * bands.size / (n / 2)]
            val a = 2 * PI.toFloat() * i / n + t * 0.25f
            val from = r * (0.6f + 0.03f * level)
            val to = from + r * (0.03f + 0.6f * b)
            add(cx + from * cos(a), cy + from * sin(a), cx + to * cos(a), cy + to * sin(a))
            if ((i + 1) % (n / 4) == 0) { ink(line, c[i * 4 / n], 0.75f); flush(canvas) }
        }
    }

    /** Odlesky zrcadlové koule běžící po stole. */
    private fun mirrorBall(canvas: Canvas) {
        for (row in 0 until 8) for (i in 0 until 18) {
            val u = ((i + 0.5f * (row % 2)) / 18 + t * 0.045f * (if (row % 2 == 0) 1 else -1) + 10) % 1f
            val bend = 1 - 1.2f * (u - 0.5f) * (u - 0.5f)
            val x = u * w
            val y = h * (0.5f + ((row + 0.5f) / 8 - 0.5f) * 1.25f * bend)
            val b = soft[(i * 3 + row * 5) % soft.size]
            ink(fill, if ((i + row) % 3 == 0) -1 else c[(i + row) % 4], 0.12f + 0.6f * b)
            val a = (4 + 6 * bend) * dp
            box.set(x - a, y - a * 0.55f, x + a, y + a * 0.55f)
            canvas.drawOval(box, fill)
        }
    }

    private fun lasers(canvas: Canvas) {
        for (k in 0 until 4) {
            val x = w * floatArrayOf(0f, 1f, 0.3f, 0.7f)[k]; val y = if (k < 2) h else 0f
            for (i in 0 until 9) {
                val a = (if (k < 2) -PI.toFloat() / 2 else PI.toFloat() / 2) + (i - 4) * (0.1f + 0.08f * sin(t * 0.8f + k)) + 0.7f * sin(t * 0.5f + k * 1.9f)
                add(x, y, x + w * cos(a), y + w * sin(a))
            }
            ink(line, c[k], 0.1f + 0.15f * level); line.strokeWidth = 7 * dp
            canvas.drawLines(lines, 0, used, line)
            ink(line, c[k], 0.45f + 0.5f * level); line.strokeWidth = 1.5f * dp
            flush(canvas)
        }
    }

    /** Svítící taneční parket, s každým úderem jiný vzor. */
    private fun floor(canvas: Canvas) {
        val size = sqrt(w * h / 130)
        val cols = ceil(w / size).toInt(); val rows = ceil(h / size).toInt()
        for (y in 0 until rows) for (x in 0 until cols) {
            val n = x * 17 + y * 29; val turn = turnOf(n); val whole = floor(turn).toInt()
            val a = s(n + whole * 53); val b = s(n + whole * 53 + 53)
            fun power(v: Float) = if (v > 0.5f) 0.16f + 0.7f * soft[(x * 5 + y * 3) % soft.size] else 0.07f
            ink(fill, mix(c[(a * 40).toInt() % 4], c[(b * 40).toInt() % 4], turn - whole), power(a) + (power(b) - power(a)) * (turn - whole))
            canvas.drawRect(x * size + 1.5f * dp, y * size + 1.5f * dp, (x + 1) * size - 1.5f * dp, (y + 1) * size - 1.5f * dp, fill)
        }
    }

    private fun spectrum(canvas: Canvas) {
        val n = 72
        line.strokeWidth = w / n * 0.62f
        for (part in 0 until 4) {
            for (i in part * n / 4 until (part + 1) * n / 4) {
                val tall = h * (0.04f + 0.8f * across((i + 0.5f) / n)); val x = (i + 0.5f) * w / n
                add(x, h, x, h - tall)
            }
            ink(line, c[part], 0.75f); canvas.drawLines(lines, 0, used, line)
            for (i in 0 until used step 4) { lines[i + 1] = 0f; lines[i + 3] = (h - lines[i + 3]) * 0.45f }
            ink(line, c[part], 0.22f); flush(canvas)
        }
        // Padající špičky.
        for (i in 0 until n) {
            val u = (i + 0.5f) / n; val y = h - h * (0.04f + 0.8f * caps[(abs(u - 0.5f) * 2 * (caps.size - 1)).toInt()]) - 5 * dp
            add(i * w / n + w / n * 0.19f, y, i * w / n + w / n * 0.81f, y)
        }
        full(line, c[3]); line.strokeWidth = 3 * dp; flush(canvas)
    }

    // ---- Rock a metal

    /** Osciloskop přes celý stůl a tlaková vlna s každým úderem. */
    private fun lightning(canvas: Canvas) {
        line.strokeCap = Paint.Cap.ROUND
        for (k in 0 until 3) {
            fun y(u: Float) = cy + tone(if (k == 1) 1 - u else u) * min(1f, sin(PI.toFloat() * u) * 3) * h * (0.75f - 0.2f * k)
            ink(line, c[k], 0.14f); line.strokeWidth = 9 * dp
            curve(canvas, 127, ::y)
            ink(line, if (k == 0) c[3] else c[k], 0.8f); line.strokeWidth = (2.6f - k * 0.7f) * dp
            curve(canvas, 127, ::y)
        }
        shock(canvas, 5 * dp)
    }

    /** Budíky zesilovače po obou stranách. */
    private fun meters(canvas: Canvas) {
        val size = min(h * 0.62f, r * 0.8f)
        for (k in 0 until 4) {
            val side = if (k % 2 == 0) -1 else 1
            val x = cx + side * r * (0.6f + 0.75f * (k / 2 * 2 + 1) * size / r * 0.95f)
            val y = cy + size * 0.42f
            box.set(x - size * 0.65f, y - size * 0.65f, x + size * 0.65f, y + size * 0.65f)
            line.strokeWidth = size * 0.05f
            ink(line, c[3], 0.5f); canvas.drawArc(box, 205f, 95f, false, line)
            ink(line, c[0], 0.9f); canvas.drawArc(box, 303f, 32f, false, line)
            for (i in 0..12) { val a = Math.toRadians(205.0 + i * 130 / 12.0).toFloat(); add(x + size * 0.54f * cos(a), y + size * 0.54f * sin(a), x + size * 0.61f * cos(a), y + size * 0.61f * sin(a)) }
            ink(line, c[3], 0.5f); line.strokeWidth = 1.4f * dp; flush(canvas)
            val a = Math.toRadians(208.0 + 124 * bands[k * 5 + 1]).toFloat()
            ink(line, c[1], 1f); line.strokeWidth = 2.6f * dp
            canvas.drawLine(x, y, x + size * 0.6f * cos(a), y + size * 0.6f * sin(a), line)
            ink(fill, c[1], 0.9f); canvas.drawCircle(x, y, size * 0.05f, fill)
        }
    }

    private fun shards(canvas: Canvas) {
        for (i in 0 until 34) {
            val a = 2 * PI.toFloat() * (i + 0.6f * s(i)) / 34 + t * 0.05f
            val from = r * (0.62f + 0.15f * s(i + 12) + 0.12f * level)
            val to = from + w * (0.05f + 0.4f * s(i + 60)) * (0.25f + bands[i % bands.size])
            ink(fill, c[i % 4], 0.35f + 0.25f * s(i + 90))
            triangle(canvas, cx + from * cos(a - 0.05f), cy + from * sin(a - 0.05f), cx + to * cos(a), cy + to * sin(a), cx + from * cos(a + 0.05f), cy + from * sin(a + 0.05f))
        }
        shock(canvas, 4 * dp)
    }

    private fun flames(canvas: Canvas) {
        val n = 38
        for (layer in 0 until 2) for (i in 0 until n) {
            val x = w * (i + 0.5f * layer) / (n - 1); val half = w / n * (1.15f - 0.4f * layer)
            val tall = h * (0.14f + (0.75f - 0.3f * layer) * bands[(i * 7) % bands.size]) * (0.85f + 0.15f * sin(t * 9 + i * 1.7f))
            val tip = x + sin(t * 4 + i) * half * 0.6f
            path.rewind(); path.moveTo(x - half, h)
            path.quadTo(x - half * 0.7f, h - tall * 0.5f, tip, h - tall); path.quadTo(x + half * 0.7f, h - tall * 0.5f, x + half, h); path.close()
            ink(fill, c[if (layer == 0) 0 else 1], 0.42f)
            canvas.drawPath(path, fill)
        }
    }

    /** Šikmé reflektory, které se rozsvěcejí s údery. */
    private fun strobe(canvas: Canvas) {
        val n = 12
        for (i in 0 until n) {
            val near = max(0f, cos((i - spin) * PI.toFloat() / 2))
            val on = 0.45f * soft[i * 2] + 0.75f * near * near * level
            val x = w * (i - 1f) / (n - 2); val wide = w / n * 0.7f
            ink(fill, c[i % 4], 0.08f + 0.7f * on)
            path.rewind(); path.moveTo(x, h); path.lineTo(x + wide, h); path.lineTo(x + wide + h * 0.5f, 0f); path.lineTo(x + h * 0.5f, 0f); path.close()
            canvas.drawPath(path, fill)
        }
    }

    // ---- Pop

    /** Bubliny poskakující s hudbou a kruhy s každou dobou. */
    private fun bubbles(canvas: Canvas) {
        shock(canvas, 7 * dp)
        for (i in 0 until 34) {
            val rise = (t * (0.05f + 0.07f * s(i)) + s(i + 40)) % 1f
            val x = w * s(i + 80) + sin(t + i) * 10 * dp
            val y = h * (1.15f - 1.3f * rise)
            val size = (5 + 13 * s(i + 20)) * dp * (0.8f + 0.9f * bands[i % bands.size])
            ink(fill, c[i % 4], 0.4f)
            canvas.drawCircle(x, y, size, fill)
            ink(fill, -1, 0.35f)
            canvas.drawCircle(x - size * 0.35f, y - size * 0.35f, size * 0.18f, fill)
        }
    }

    /** Gramofonová deska pod kartičkou. */
    private fun vinyl(canvas: Canvas) {
        val big = r * 1.7f
        ink(fill, 0xFF05060C.toInt(), 0.75f); canvas.drawCircle(cx, cy, big, fill)
        for (i in 0 until 17) {
            ink(line, c[i / 4 % 4], 0.14f + 0.6f * soft[i]); line.strokeWidth = (0.8f + 2.2f * bands[i]) * dp
            canvas.drawCircle(cx, cy, r * 0.64f + (big - r * 0.68f) * i / 17, line)
        }
        box.set(cx - big, cy - big, cx + big, cy + big)
        for (k in 0 until 4) { ink(fill, if (k % 2 == 0) -1 else c[k], 0.1f + 0.06f * level); canvas.drawArc(box, t * 45 + k * 90, 16f, true, fill) }
    }

    /** Rastr z teček jako v komiksu. */
    private fun halftone(canvas: Canvas) {
        val step = sqrt(w * h / 260)
        for (y in 0..(h / step).toInt()) for (x in 0..(w / step).toInt()) {
            val px = (x + 0.5f * (y % 2)) * step
            val b = across((px / w).coerceIn(0f, 1f))
            val size = 0.5f + 0.5f * sin(px / w * 9 + y * 0.6f - t * 2)
            ink(fill, c[((px / w * 4).toInt() + y / 3) % 4], 0.5f)
            canvas.drawCircle(px, (y + 0.5f) * step, step * (0.08f + 0.2f * size + 0.22f * b), fill)
        }
    }

    private fun hearts(canvas: Canvas) = drift(canvas, 32, -0.09f, 13f) { i, size ->
        canvas.rotate(-(360 * s(i + 9) + t * 50 * (s(i + 17) - 0.5f) * 2) + 14 * sin(t + i)) // srdce zůstávají svisle
        path.rewind(); path.moveTo(0f, size)
        path.cubicTo(-size * 1.7f, -size * 0.1f, -size * 0.8f, -size * 1.2f, 0f, -size * 0.35f)
        path.cubicTo(size * 0.8f, -size * 1.2f, size * 1.7f, -size * 0.1f, 0f, size)
        ink(fill, c[i % 4], 0.5f); canvas.drawPath(path, fill)
    }

    private fun stripes(canvas: Canvas) {
        val n = 22; val gap = (w + h) / (n - 2)
        for (i in 0 until n) {
            val x = (i - 1) * gap + (t * 26 * dp) % (gap * 4) - gap * 3
            val b = bands[i % 16]
            ink(line, c[i % 4], 0.16f + 0.5f * b); line.strokeWidth = gap * (0.2f + 0.4f * b)
            canvas.drawLine(x, h * 1.1f, x + h * 1.2f, -h * 0.1f, line)
        }
    }

    // ---- Ploužáky a úvodní obrazovka

    /** Stuhy, které dýchají s hudbou. */
    private fun ribbons(canvas: Canvas) {
        line.strokeWidth = 1.6f * dp
        val tall = min(h * 0.5f, r)
        for (k in 0 until 9) {
            ink(line, c[if (k < 5) 1 else 0], 0.2f + 0.06f * k)
            curve(canvas, 40) { u -> cy + tall * sin(PI.toFloat() * u) * (0.5f + 0.35f * level) * sin(u * 5 + t * 0.6f + k * 0.16f) * cos(t * 0.23f + k * 0.11f) + (k - 4) * 3 * dp }
        }
    }

    /** Kapky na hladině. */
    private fun ripples(canvas: Canvas) {
        for (k in 0 until 9) {
            val run = t * 0.2f + s(k + 3)
            val at = run.toInt() * 11 + k * 7; val age = run % 1f
            val x = w * s(at + 2); val y = h * (0.1f + 0.8f * s(at + 50))
            for (j in 0 until 3) {
                val a = age - j * 0.12f
                if (a <= 0) continue
                val rx = r * (0.1f + 0.9f * a)
                box.set(x - rx, y - rx * 0.42f, x + rx, y + rx * 0.42f)
                ink(line, c[k % 4], (1 - a) * (0.5f + 0.3f * level)); line.strokeWidth = (2.4f - 1.4f * a) * dp
                canvas.drawOval(box, line)
            }
        }
    }

    /** Polární záře. */
    private fun aurora(canvas: Canvas) {
        val step = ceil(w / 420)
        flat.strokeWidth = step
        for (k in 0 until 3) for (part in 1..4) {
            for (i in 0..(w / step).toInt()) {
                val x = (i + 0.5f) * step; val u = x / w
                val y = h * (0.62f + 0.12f * k + 0.13f * sin(u * (5 + k) + t * 0.5f + k * 2) + 0.05f * sin(u * 17 - t))
                val tall = h * (0.5f + 0.35f * sin(u * 11 + t * 0.7f + k) * sin(u * 3 - t * 0.3f) + 0.2f * level)
                add(x, y, x, y - tall * part / 4)
            }
            ink(flat, c[k], 0.075f + 0.03f * level); flush(canvas, flat)
        }
    }

    private fun moon(canvas: Canvas) {
        for (i in 0 until 70) {
            ink(fill, -1, 0.7f * (0.5f + 0.5f * sin(t * (0.6f + 1.4f * s(i)) + i)))
            canvas.drawCircle(w * s(i + 50), h * s(i + 100), (0.7f + 1.3f * s(i)) * dp, fill)
        }
        val size = r * (0.66f + 0.03f * level)
        ink(fill, c[3], 0.55f); canvas.drawCircle(cx, cy, size, fill)
        ink(fill, c[1], 0.28f)
        for (i in 0 until 6) { val a = i * 1.05f + 0.4f; canvas.drawCircle(cx + size * 0.8f * cos(a), cy + size * 0.8f * sin(a), size * (0.06f + 0.09f * s(i)), fill) }
        for (k in 0 until 4) {
            ink(line, c[k], 0.16f + 0.08f * level); line.strokeWidth = (7 + 4 * k) * dp
            curve(canvas, 40) { u -> h * (0.62f + 0.11f * k) + 6 * dp * sin(u * 7 + t * (0.3f + 0.1f * k) + k) }
        }
    }

    private fun petals(canvas: Canvas) = drift(canvas, 44, 0.06f, 11f) { i, size ->
        ink(fill, c[if (i % 3 == 0) 3 else 1], 0.55f)
        path.rewind(); path.moveTo(0f, -size); path.quadTo(size * 0.9f * abs(cos(t + i)) + 1, 0f, 0f, size); path.quadTo(-size * 0.5f, 0f, 0f, -size)
        canvas.drawPath(path, fill)
    }

    // ---- Folk a táborák

    /** Struny kytary a jiskry z ohně. */
    private fun strings(canvas: Canvas) {
        for (k in 0 until 6) {
            val b = bands[k * 4]
            ink(line, c[3], 0.35f + 0.4f * b); line.strokeWidth = (2.6f - 0.3f * k) * dp
            curve(canvas, 48) { u -> h * (0.14f + 0.145f * k) + sin(PI.toFloat() * u) * tone((u + k * 0.13f) % 1f) * h * (0.05f + 0.16f * b) }
        }
        for (i in 0 until 50) {
            val life = (t * (0.1f + 0.12f * s(i)) + s(i + 50)) % 1f
            val x = w * s(i + 100) + sin(t * 2 + i) * 9 * dp
            ink(fill, c[if (i % 3 == 0) 0 else 3], sin(PI.toFloat() * life) * (0.6f + 0.3f * sin(t * 3 + i * 2)))
            canvas.drawCircle(x, h * (1 - life), (1.4f + 2.4f * s(i)) * dp * (1 + 0.6f * level), fill)
        }
    }

    /** Letokruhy. */
    private fun treeRings(canvas: Canvas) {
        for (k in 0 until 18) {
            val size = r * 0.6f + (w * 0.55f - r * 0.6f) * k / 17
            var px = 0f; var py = 0f
            for (i in 0..56) {
                val a = 2 * PI.toFloat() * i / 56
                val d = size * (1 + 0.035f * sin(3 * a + k * 0.35f + t * 0.2f) + 0.02f * sin(7 * a - k * 0.6f)) + 5 * dp * bands[k] * sin(9 * a + t * 5)
                val x = cx + d * cos(a); val y = cy + d * sin(a) * 0.8f
                if (i > 0) add(px, py, x, y)
                px = x; py = y
            }
            ink(line, c[if (k % 4 == 3) 0 else 3], 0.18f + 0.45f * soft[k]); line.strokeWidth = (1.2f + 1.6f * s(k)) * dp
            flush(canvas)
        }
    }

    /** Louka ve větru. */
    private fun meadow(canvas: Canvas) {
        for (layer in 0 until 3) {
            val n = 80
            for (i in 0 until n) {
                val x = w * (i + s(i + layer * 30)) / n
                val tall = h * (0.3f + 0.4f * s(i * 3 + layer)) * (1 + 0.15f * bands[i % bands.size])
                val sway = tall * (0.16f + 0.18f * level) * sin(t * 1.4f + x / w * 5 + layer)
                add(x, h, x + sway * 0.3f, h - tall * 0.55f); add(x + sway * 0.3f, h - tall * 0.55f, x + sway, h - tall)
            }
            ink(line, c[if (layer == 0) 1 else if (layer == 1) 3 else 0], 0.5f); line.strokeWidth = 1.6f * dp
            canvas.drawLines(lines, 0, used, line)
            // Klasy na koncích stébel.
            val ends = used; used = 0
            for (i in 4 until ends step 8) { val x = lines[i + 2]; val y = lines[i + 3]; dot(x, y) }
            ink(line, c[if (layer == 1) 0 else 3], 0.75f); dots(canvas, (4 + 2 * layer) * dp)
        }
    }

    /** Vrstvy kopců a svítání za nimi. */
    private fun hills(canvas: Canvas) {
        ink(fill, c[0], 0.35f + 0.15f * level); canvas.drawCircle(cx, cy, r * (0.68f + 0.06f * level), fill)
        for (k in 0 until 4) {
            val shift = t * (0.03f + 0.05f * k)
            fun y(u: Float) = h * (0.3f + 0.17f * k) + h * 0.13f * (sin((u + shift) * (6 + k * 2) + k * 2) + 0.5f * sin((u + shift) * (15 + k * 3) + k)) - h * 0.05f * across(u)
            ink(flat, if (k == 3) 0xFF10140F.toInt() else c[(k + 1) % 3], 0.32f + 0.1f * k); under(canvas, ::y)
            ink(line, c[3], 0.35f); line.strokeWidth = 1.4f * dp; curve(canvas, 90, ::y)
        }
    }

    private fun leaves(canvas: Canvas) = drift(canvas, 40, 0.08f, 13f) { i, size ->
        ink(fill, c[i % 4], 0.6f)
        path.rewind(); path.moveTo(0f, -size); path.quadTo(size * 0.75f, -size * 0.1f, 0f, size); path.quadTo(-size * 0.75f, -size * 0.1f, 0f, -size)
        canvas.drawPath(path, fill)
        ink(line, 0xFF10140F.toInt(), 0.5f); line.strokeWidth = 1.2f * dp
        canvas.drawLine(0f, -size * 0.8f, 0f, size * 1.35f, line)
    }

    // ---- Rap a hip hop

    /** Sloupce z hranatých bloků, od středu do stran. */
    private fun blocks(canvas: Canvas) {
        val n = 16
        val step = w * 0.49f / n
        val tall = h / 17
        for (i in 0 until n) {
            val count = 1 + (max(bands[i * 2], bands[i * 2 + 1]) * 8).toInt()
            for (j in 0 until count) {
                ink(fill, c[if (j < 3) 0 else if (j < 6) 3 else 1], 0.62f - 0.03f * j)
                for (side in SIDES) for (up in SIDES) {
                    val x = cx + side * (i + 0.5f) * step; val y = h / 2 + up * (j + 0.5f) * tall
                    canvas.drawRect(x - step * 0.4f, y - tall * 0.38f, x + step * 0.4f, y + tall * 0.38f, fill)
                }
            }
            full(fill, c[1])
            for (side in SIDES) for (up in SIDES) {
                val x = cx + side * (i + 0.5f) * step; val y = h / 2 + up * (1.25f + max(caps[i * 2], caps[i * 2 + 1]) * 7) * tall
                canvas.drawRect(x - step * 0.4f, y - 1.5f * dp, x + step * 0.4f, y + 1.5f * dp, fill)
            }
        }
    }

    /** Noční město, okna svítí podle hudby. */
    private fun city(canvas: Canvas) {
        val n = 26; val wide = w / n; val pane = wide * 0.16f
        for (i in 0 until n) {
            val top = h * (0.75f - 0.55f * s(i + 4)) - h * 0.1f * bands[i]
            ink(fill, c[if (i % 3 == 0) 1 else 2], 0.5f); canvas.drawRect(i * wide, top, (i + 1) * wide - dp, h, fill)
        }
        for (color in intArrayOf(0, 3)) {
            for (i in 0 until n) {
                val top = h * (0.75f - 0.55f * s(i + 4)) - h * 0.1f * bands[i]
                var row = 0
                while (top + (row + 1.5f) * pane * 2 < h) {
                    for (k in 0 until 3) {
                        val pick = s(i * 31 + row * 7 + k * 13)
                        if ((pick > 0.5f) == (color == 0) && pick * 1.6f % 1f < 0.3f + 0.55f * soft[i]) dot((i + 0.22f + 0.28f * k) * wide, top + (row + 1) * pane * 2)
                    }
                    row++
                }
            }
            ink(line, c[color], 0.85f); dots(canvas, pane, Paint.Cap.SQUARE)
        }
    }

    /** Oblouky, které jezdí tam a zpět jako deska pod rukou. */
    private fun scratch(canvas: Canvas) {
        val back = 70 * sin(t * 2.2f) * (0.4f + level)
        for (i in 0 until 14) {
            val d = r * 0.68f + (w * 0.52f - r * 0.68f) * i / 13
            box.set(cx - d, cy - d, cx + d, cy + d)
            ink(line, c[i % 4], 0.3f + 0.6f * soft[i * 2]); line.strokeWidth = (3 + 7 * bands[i * 2]) * dp
            val at = back * (if (i % 2 == 0) 1 else -1) + i * 47
            canvas.drawArc(box, at, 60f + 50 * s(i), false, line)
            canvas.drawArc(box, at + 180, 40f + 60 * s(i + 9), false, line)
        }
    }

    private fun speakers(canvas: Canvas) {
        val size = min(h * 0.44f, w * 0.12f)
        for (k in 0 until 6) {
            val x = cx + (if (k % 2 == 0) -1 else 1) * (r * 0.62f + size * (1.1f + 2.15f * (k / 2)))
            val b = bands[k]
            ink(fill, 0xFF05060C.toInt(), 0.7f); canvas.drawCircle(x, h / 2, size, fill)
            ink(line, c[3], 0.6f); line.strokeWidth = 3 * dp; canvas.drawCircle(x, h / 2, size, line)
            for (j in 0 until 4) {
                ink(line, c[j], 0.3f + 0.55f * b); line.strokeWidth = (2 + 3 * b) * dp
                canvas.drawCircle(x, h / 2, size * (0.34f + 0.15f * j) * (1 + 0.12f * b), line)
            }
            ink(fill, c[0], 0.8f); canvas.drawCircle(x, h / 2, size * (0.2f + 0.09f * b), fill)
        }
    }

    private fun squareWave(canvas: Canvas) {
        val n = 40
        line.strokeCap = Paint.Cap.SQUARE
        for (k in 0 until 4) {
            var before = h * (0.17f + 0.22f * k)
            val base = before
            val run = t * 2.2f * (if (k % 2 == 0) 1 else -1); val whole = floor(run).toInt()
            for (i in -1..n + 1) {
                val at = i + whole; val x = (i - (run - whole)) * w / n
                val y = base + (if (at.mod(2) == 0) -1 else 1) * h * 0.115f * bands[(at * 3 + k * 9).mod(bands.size)]
                add(x, before, x, y); add(x, y, x + w / n, y); before = y
            }
            ink(line, c[k], 0.7f); line.strokeWidth = 4 * dp; flush(canvas)
        }
    }

    // ---- Film a pohádky

    /** Odpočet z promítačky a mihotavé hvězdy. */
    private fun countdown(canvas: Canvas) {
        twinkle(canvas, 60)
        val d = r * (0.8f + 0.05f * level)
        box.set(cx - d, cy - d, cx + d, cy + d)
        ink(fill, c[0], 0.26f)
        canvas.drawArc(box, -90f, (t * 80) % 360, true, fill)
        ink(line, c[3], 0.45f); line.strokeWidth = 1.5f * dp
        canvas.drawLine(0f, cy, w, cy, line)
        canvas.drawLine(cx, 0f, cx, h, line)
        ink(line, c[0], 0.6f); line.strokeWidth = 3 * dp
        canvas.drawCircle(cx, cy, d, line)
        canvas.drawCircle(cx, cy, d * 0.88f, line)
    }

    private fun twinkle(canvas: Canvas, count: Int) {
        for (i in 0 until count) {
            ink(fill, c[if (i % 4 == 0) 0 else 3], 0.4f + 0.4f * sin(t * (1 + 2 * s(i)) + i))
            canvas.drawCircle(w * s(i + 50), h * s(i + 100), (0.8f + 1.8f * s(i)) * dp * (1 + level), fill)
        }
    }

    /** Filmový pás s okénky. */
    private fun filmStrip(canvas: Canvas) {
        val tall = min(h * 0.86f, r * 1.7f); val top = (h - tall) / 2; val step = tall * 0.98f
        ink(fill, 0xFF05060C.toInt(), 0.7f); canvas.drawRect(0f, top, w, top + tall, fill)
        val shift = t * 34 * dp
        for (i in -1..(w / step).toInt() + 1) {
            val x = i * step - shift % step; val n = i + (shift / step).toInt()
            ink(fill, c[(n % 4 + 4) % 4], 0.3f + 0.4f * soft[(n * 5 % 32 + 32) % 32])
            canvas.drawRect(x + step * 0.04f, top + tall * 0.17f, x + step * 0.96f, top + tall * 0.83f, fill)
        }
        val hole = tall / 9
        ink(fill, c[3], 0.6f)
        var x = -shift % (hole * 1.6f)
        while (x < w) {
            canvas.drawRect(x, top + hole * 0.35f, x + hole * 0.8f, top + hole, fill); canvas.drawRect(x, top + tall - hole, x + hole * 0.8f, top + tall - hole * 0.35f, fill)
            x += hole * 1.6f
        }
    }

    /** Kužele promítaček z obou stran a prach ve světle. */
    private fun projector(canvas: Canvas) {
        for (k in 0 until 2) for (j in 0 until 3) {
            val x = if (k == 0) 0f else w; val far = w - x
            val open = h * (0.28f + 0.16f * j + 0.12f * level) * (0.95f + 0.05f * sin(t * 3))
            ink(fill, c[if (k == 0) 0 else 3], 0.13f)
            triangle(canvas, x, h / 2, far, h / 2 - open, far, h / 2 + open)
        }
        for (i in 0 until 90) {
            ink(fill, c[if (i % 2 == 0) 0 else 3], 0.35f + 0.35f * sin(t * 1.7f + i))
            canvas.drawCircle((w * s(i + 7) + t * 9 * dp * (s(i + 30) - 0.3f) + w * 4) % w, h * (0.5f + 0.9f * (s(i + 60) - 0.5f)) + sin(t + i) * 5 * dp, (0.7f + 1.6f * s(i)) * dp, fill)
        }
    }

    /** Let mezi hvězdami. */
    private fun warp(canvas: Canvas) {
        for (group in 0 until 4) {
            for (i in 0 until 34) {
                val a = 2 * PI.toFloat() * s(i * 3 + group * 41)
                val far = (s(i + group * 50) + t * 0.22f) % 1f
                val d = r * 0.3f + far * far * w * 0.6f
                val long = 1.04f + 0.14f * far * (1 + 2 * level)
                add(cx + d * cos(a), cy + d * sin(a), cx + d * long * cos(a), cy + d * long * sin(a))
            }
            ink(line, if (group == 0) -1 else c[group], 0.8f); line.strokeWidth = (1 + 0.8f * group) * dp; line.strokeCap = Paint.Cap.ROUND
            flush(canvas)
        }
    }

    /** Divadelní opona, která se s hudbou pohupuje. */
    private fun curtain(canvas: Canvas) {
        twinkle(canvas, 40)
        val n = 15; val wide = w * (0.3f - 0.03f * level) / n
        for (side in SIDES) for (i in 0 until n) {
            val x = (if (side < 0) 0f else w) - side * i * wide
            val sway = -side * (i * i) * 0.12f * dp * (1 + sin(t * 1.2f + i * 0.2f))
            ink(fill, c[1], 0.42f + 0.33f * sin(i * 1.9f + t * 0.8f) * (0.6f + 0.4f * level))
            path.rewind(); path.moveTo(x, 0f); path.lineTo(x - side * wide, 0f); path.lineTo(x - side * wide + sway, h); path.lineTo(x + sway * 0.8f, h); path.close()
            canvas.drawPath(path, fill)
        }
        ink(line, c[0], 0.8f); line.strokeWidth = 4 * dp; canvas.drawLine(0f, 3 * dp, w, 3 * dp, line)
        for (i in 0..36) dot(w * i / 36f, 9 * dp)
        ink(line, c[0], 0.6f + 0.3f * level); dots(canvas, 5 * dp)
    }

    private companion object {
        const val MILK_W = 480
        const val MILK_H = 270
        val SIDES = floatArrayOf(-1f, 1f)
    }
}
