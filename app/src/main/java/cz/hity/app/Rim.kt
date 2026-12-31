package cz.hity.app

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Barva a značka hráče. Značka je tu i pro toho, kdo barvy hůř rozlišuje. */
object Mark {
    private val COLORS = longArrayOf(0xFF35A7FF, 0xFFFF9A3D, 0xFFA874FF, 0xFF43D67E, 0xFFFF6EC0, 0xFF2ED6CE, 0xFFFF6A62, 0xFFF4F1E8).map { it.toInt() }
    val NAMES = listOf("modrý kruh", "oranžový trojúhelník", "fialový čtverec", "zelená hvězda", "růžové srdce", "tyrkysový šestiúhelník", "červený kříž", "bílý měsíc")
    fun color(player: Int) = COLORS[player % COLORS.size]

    private val shapes = List(8) { Path().apply { shape(it) } }
    private val coin = RadialGradient(-0.35f, -0.4f, 1.5f, intArrayOf(0xFFFFF3B8.toInt(), 0xFFF6C445.toInt(), 0xFFB9791A.toInt()), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }

    private fun Path.shape(k: Int) {
        fun corners(n: Int, turn: Double, r: (Int) -> Float) { for (i in 0 until n) { val a = turn + 2 * PI * i / n; val x = (cos(a) * r(i)).toFloat(); val y = (sin(a) * r(i)).toFloat(); if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }
        when (k) {
            0 -> addCircle(0f, 0f, 0.82f, Path.Direction.CW)
            1 -> { corners(3, -PI / 2) { 1.05f }; offset(0f, 0.18f) }
            2 -> addRect(-0.74f, -0.74f, 0.74f, 0.74f, Path.Direction.CW)
            3 -> corners(10, -PI / 2) { if (it % 2 == 0) 1.08f else 0.46f }
            4 -> { moveTo(0f, 0.95f); cubicTo(-1.5f, -0.1f, -0.85f, -1.15f, 0f, -0.42f); cubicTo(0.85f, -1.15f, 1.5f, -0.1f, 0f, 0.95f); close() }
            5 -> corners(6, 0.0) { 0.95f }
            6 -> { addRect(-0.3f, -0.95f, 0.3f, 0.95f, Path.Direction.CW); op(Path().apply { addRect(-0.95f, -0.3f, 0.95f, 0.3f, Path.Direction.CW) }, Path.Op.UNION) }
            else -> { addCircle(0f, 0f, 0.92f, Path.Direction.CW); op(Path().apply { addCircle(0.46f, -0.26f, 0.76f, Path.Direction.CW) }, Path.Op.DIFFERENCE) }
        }
    }

    /** Body rozložené po obrysu značky, dvojice x a y. */
    fun outline(player: Int, count: Int) = around(shapes[player % 8], count)
    fun crown(count: Int) = around(Path().apply { moveTo(-1f, 0.7f); lineTo(-1.15f, -0.5f); lineTo(-0.5f, 0.1f); lineTo(0f, -0.8f); lineTo(0.5f, 0.1f); lineTo(1.15f, -0.5f); lineTo(1f, 0.7f); close() }, count)
    private fun around(path: Path, count: Int): FloatArray {
        val m = PathMeasure(path, true); val at = FloatArray(2)
        return FloatArray(2 * count) { i -> if (i % 2 == 0) { m.getPosTan(m.length * (i / 2) / count, at, null); at[0] } else at[1] }
    }

    /** Kamínek se značkou. [power] 1 je hráč na tahu, svítí celý. */
    fun draw(c: Canvas, player: Int, x: Float, y: Float, r: Float, power: Float) {
        val color = color(player)
        c.save()
        c.translate(x, y); c.scale(r, r)
        fill.color = 0xFF0B1020.toInt(); c.drawCircle(0f, 0f, 1f, fill)
        fill.color = color; fill.alpha = (255 * power).toInt(); c.drawCircle(0f, 0f, 1f, fill)
        line.color = color; line.strokeWidth = 0.14f; c.drawCircle(0f, 0f, 0.93f, line)
        fill.color = color; c.save(); c.scale(0.56f, 0.56f)
        c.drawPath(shapes[player % 8], fill)
        fill.color = 0xFF0B1020.toInt(); fill.alpha = (255 * power).toInt(); c.drawPath(shapes[player % 8], fill)
        c.restore()
        c.restore()
    }

    /** Zlatá mince s notou. [flip] ji natáčí kolem svislé osy. */
    fun coin(c: Canvas, x: Float, y: Float, r: Float, flip: Float = 1f, faint: Boolean = false) {
        c.save()
        c.translate(x, y); c.scale(r * max(0.12f, abs(flip)), r)
        if (faint) { line.color = 0x99F6C445.toInt(); line.strokeWidth = 0.16f; fill.color = 0x90101526.toInt(); c.drawCircle(0f, 0f, 0.92f, fill); c.drawCircle(0f, 0f, 0.92f, line) } else {
            fill.color = 0x50000000; c.drawCircle(0.08f, 0.16f, 1.04f, fill)
            fill.color = Color.BLACK; fill.shader = coin; c.drawCircle(0f, 0f, 1f, fill); fill.shader = null
            line.color = 0xB08A5A12.toInt(); line.strokeWidth = 0.09f; c.drawCircle(0f, 0f, 0.77f, line)
        }
        val ink = if (faint) 0x99F6C445.toInt() else 0xFF7A4B0A.toInt()
        fill.color = ink; line.color = ink; line.strokeWidth = 0.13f
        c.save(); c.rotate(-20f, -0.14f, 0.34f); c.drawOval(-0.36f, 0.18f, 0.08f, 0.5f, fill); c.restore()
        c.drawLine(0.05f, 0.3f, 0.05f, -0.48f, line); c.drawLine(0.05f, -0.48f, 0.34f, -0.26f, line)
        c.restore()
    }

    /** Tlačítko dalšího tahu bez textu: barva a značka toho, kdo je na řadě, a šipky vpřed. Bez [player] jen šipky. */
    class Next(private val player: Int?) : Drawable() {
        private val arrow = Path()
        override fun draw(c: Canvas) {
            val h = bounds.height() * 0.84f; val w = min(bounds.width() * 0.94f, h * 1.9f); val x = bounds.exactCenterX(); val y = bounds.exactCenterY(); val r = h / 2
            val color = player?.let { color(it) } ?: CREAM
            fun pill(grow: Float, paint: Int) { fill.color = paint; c.drawRoundRect(x - w / 2 - grow, y - r - grow, x + w / 2 + grow, y + r + grow, r + grow, r + grow, fill) }
            for (k in 4 downTo 1) pill(k * h * 0.02f, color and 0xFFFFFF or (0x2A shl 24))
            pill(0f, color)
            fill.color = Color.BLACK; fill.shader = LinearGradient(0f, y - r, 0f, y + r, intArrayOf(0x8CFFFFFF.toInt(), 0x1AFFFFFF, 0x00FFFFFF, 0x30000000), floatArrayOf(0f, 0.45f, 0.55f, 1f), Shader.TileMode.CLAMP)
            c.drawRoundRect(x - w / 2, y - r, x + w / 2, y + r, r, r, fill); fill.shader = null
            line.color = 0xD0FFFFFF.toInt(); line.strokeWidth = h * 0.025f; c.drawRoundRect(x - w / 2, y - r, x + w / 2, y + r, r, r, line)
            if (player != null) draw(c, player, x - w / 2 + r, y, r * 0.72f, 0f)
            val u = r * 0.36f; val mid = if (player != null) x + w * 0.2f else x
            line.color = INK; line.strokeWidth = h * 0.1f; line.strokeJoin = Paint.Join.ROUND
            for (i in 0..1) {
                val a = mid + (i - 0.5f) * u * 1.7f - u * 0.45f
                arrow.rewind(); arrow.moveTo(a, y - u); arrow.lineTo(a + u * 0.95f, y); arrow.lineTo(a, y + u)
                line.alpha = if (i == 0) 130 else 255
                c.drawPath(arrow, line)
            }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(filter: ColorFilter?) {}
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    /** Značky vedle sebe pro tlačítko na konci: vítězové s korunou. */
    class Badge(private val players: List<Int>, private val crown: Boolean, private val size: Int) : Drawable() {
        init { setBounds(0, 0, intrinsicWidth, intrinsicHeight) }
        override fun getIntrinsicWidth() = size * players.size + size / 5 * (players.size - 1)
        override fun getIntrinsicHeight() = size + if (crown) size / 2 else 0
        override fun draw(c: Canvas) = players.forEachIndexed { i, p ->
            val x = bounds.left + size * (0.5f + i * 1.2f); val y = bounds.bottom - size / 2f
            draw(c, p, x, y, size / 2f, 1f)
            if (crown) {
                val u = size * 0.34f; val b = y - size * 0.52f
                fill.color = 0xFFD99A1E.toInt()
                c.drawPath(Path().apply { moveTo(x - u, b); lineTo(x - u * 1.15f, b - u); lineTo(x - u * 0.5f, b - u * 0.5f); lineTo(x, b - u * 1.2f); lineTo(x + u * 0.5f, b - u * 0.5f); lineTo(x + u * 1.15f, b - u); lineTo(x + u, b); close() }, fill)
            }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(filter: ColorFilter?) {}
        @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}

/**
 * Světelný okraj stolu. Každý hráč má na něm deset dílků, za kartičku se jeden rozsvítí, plná řada vyhrává.
 * U jednoho telefonu se okraj otáčí, takže hráč na tahu má svůj díl vždy u sebe. Proti sobě má každý svou polovinu.
 */
class Rim(private val table: Table, private val facing: Boolean, private val density: Float) {
    private var dp = density // na tabletu je okraj silnější
    private val n = table.players
    private val whole = PathMeasure()
    private var length = 1f
    private var w = 0f
    private var h = 0f
    private var spin = table.turn.toFloat()
    private var goal = spin
    private val ring = RectF()
    private var corner = 0f
    private var turn = table.turn
    private val on = FloatArray(n) { if (it == table.turn) 1f else 0f }
    private val shown = FloatArray(n) { table.score(it).toFloat() }
    private val flash = FloatArray(n)
    private var miss = 0f
    private var end = 0f
    private var since = 0f
    private var time = 0f
    private val part = Path()
    private val spot = FloatArray(2)
    private val lead = FloatArray(2)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private var beams = emptyList<Shader>()

    /** Jak moc je hráč na tahu, mění se plynule. */
    fun power(player: Int) = on[player]

    fun size(w: Float, h: Float) {
        this.w = w; this.h = h
        dp = density * (min(w, h) / density / 420).coerceIn(1f, 1.5f)
        val m = 9 * dp; val r = 22 * dp
        // Začíná dole uprostřed a jde po směru hodin, tak jako se hráči střídají.
        whole.setPath(Path().apply {
            moveTo(w / 2, h - m); lineTo(m + r, h - m); arcTo(RectF(m, h - m - 2 * r, m + 2 * r, h - m), 90f, 90f)
            lineTo(m, m + r); arcTo(RectF(m, m, m + 2 * r, m + 2 * r), 180f, 90f)
            lineTo(w - m - r, m); arcTo(RectF(w - m - 2 * r, m, w - m, m + 2 * r), 270f, 90f)
            lineTo(w - m, h - m - r); arcTo(RectF(w - m - 2 * r, h - m - 2 * r, w - m, h - m), 0f, 90f); close()
        }, false)
        length = whole.length
        ring.set(m, m, w - m, h - m); corner = r
        // Světlo, které od okraje dopadá na stůl hráče na tahu.
        beams = List(n) { p -> val c = Mark.color(p) and 0xFFFFFF; LinearGradient(0f, h, 0f, h * 0.45f, intArrayOf(c or (0xB0 shl 24), c or (0x38 shl 24), c), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP) }
    }

    private fun center(p: Int) = if (facing) p * length / 2 else (p - spin) * length / n

    /** Místo dílku, kam letí světlo za novou kartičku. */
    fun cell(player: Int, index: Int): FloatArray { whole.getPosTan(wrap(spotOf(player, index.coerceIn(0, Table.GOAL - 1))), lead, null); return lead }

    private fun wrap(s: Float) = ((s % length) + length) % length
    private fun gem() = 20 * dp
    private fun step() = (length / n - 14 * dp - gem()) / Table.GOAL
    // Zleva doprava z pohledu hráče, uprostřed mezi pátým a šestým dílkem je značka.
    private fun spotOf(p: Int, i: Int) = center(p) + (Table.GOAL / 2 - i - 0.5f) * step() + (if (i < Table.GOAL / 2) 1 else -1) * gem() / 2

    private fun arc(c: Canvas, from: Float, to: Float) {
        val a = wrap(from); val b = a + (to - from)
        // Rovné dílky jsou obyčejné čáry, které grafický čip kreslí mnohem rychleji než obecné cesty.
        whole.getPosTan(a, spot, null); whole.getPosTan(min(wrap(to), length - 0.01f), lead, null)
        if (abs(hypot(lead[0] - spot[0], lead[1] - spot[1]) - (to - from)) < 0.5f) { c.drawLine(spot[0], spot[1], lead[0], lead[1], line); return }
        part.rewind()
        whole.getSegment(a, min(b, length), part, true)
        if (b > length) whole.getSegment(0f, b - length, part, true)
        c.drawPath(part, line)
    }

    /** [level] je síla hudby, dílky hráče na tahu s ní tepou. [plain]: stůl nesvítí z grafického čipu, světlo se nakreslí jednoduše. */
    fun draw(c: Canvas, dt: Float, level: Float, plain: Boolean) {
        time += dt
        if (turn != table.turn) { goal += (table.turn - turn + n) % n; turn = table.turn }
        spin += (goal - spin) * (1 - exp(-dt * 4.5f))
        val over = table.phase == Table.Phase.OVER
        end += ((if (over) 1f else 0f) - end) * (1 - exp(-dt * 2.5f))
        since = if (over) since + dt else 0f
        // Barva vítěze nejdřív zaplaví celý okraj, pak ustoupí a zůstanou vidět body všech.
        val flood = end * (1 - ((since - 4) / 1.5f).coerceIn(0f, 1f))
        val winners = if (over) table.winners else emptyList()
        for (p in 0 until n) {
            on[p] += ((if (if (over) p in winners else p == table.turn) 1f else 0f) - on[p]) * (1 - exp(-dt * 7))
            val to = table.score(p).toFloat()
            if (shown[p] < to) { shown[p] = min(to, shown[p] + dt * 1.6f); if (shown[p] == to) flash[p] = 1f } else shown[p] = to
            flash[p] *= exp(-dt * 2.2f)
        }
        miss += ((if (table.phase == Table.Phase.SHOWN && !table.correct) 1f else 0f) - miss) * (1 - exp(-dt * 6))

        if (plain) for (p in 0 until n) if (on[p] > 0.01f && beams.isNotEmpty()) {
            c.save()
            if (facing && p == 1) c.rotate(180f, w / 2, h / 2)
            fill.shader = beams[p]; fill.alpha = (255 * on[p] * (0.62f + 0.38f * level)).toInt()
            c.drawRect(0f, h * 0.45f, w, h, fill)
            c.restore()
        }
        fill.shader = null
        // Tmavá drážka, ve které dílky leží.
        line.color = 0x9A050812.toInt(); line.strokeWidth = 9 * dp
        c.drawRoundRect(ring, corner, corner, line)
        for (p in 0 until n) {
            val color = Mark.color(p); val k = on[p]; val step = step()
            for (i in 0 until Table.GOAL) {
                val lit = (shown[p] - i).coerceIn(0f, 1f)
                val s = spotOf(p, i); val half = step / 2 - 3.6f * dp
                val beat = if (k > 0.5f) level * (0.6f + 0.4f * sin(time * 5 - i * 0.7f)) else 0f
                line.color = color; line.strokeWidth = 4.6f * dp; line.alpha = 46 + (34 * k).toInt()
                arc(c, s - half, s + half)
                if (lit <= 0f) continue
                val last = if (i == shown[p].toInt() - 1) flash[p] else 0f
                val glow = (0.16f + 0.5f * k * (0.5f + 0.5f * beat) + 0.6f * last).coerceAtMost(1f)
                line.color = color
                line.alpha = (255 * glow * 0.36f * lit).toInt(); line.strokeWidth = (13 + 9 * last + 4 * beat) * dp
                arc(c, s - half * lit, s + half * lit)
                line.alpha = (255 * lit * (0.62f + 0.38f * k)).toInt(); line.strokeWidth = (4.6f + 1.6f * k + 2 * last) * dp
                arc(c, s - half * lit, s + half * lit)
                line.color = Color.WHITE; line.alpha = (255 * lit * (0.18f + 0.5f * k + 0.3f * last).coerceAtMost(1f)).toInt(); line.strokeWidth = 1.5f * dp
                arc(c, s - half * lit, s + half * lit)
            }
        }
        if (miss > 0.02f) { // špatné místo: díl hráče na tahu krátce zčervená
            line.color = BAD; line.alpha = (150 * miss * (0.6f + 0.4f * sin(time * 6))).toInt(); line.strokeWidth = 7 * dp
            val half = length / n / 2 - 8 * dp
            arc(c, center(table.turn) - half, center(table.turn) + half)
        }
        // Výhra zaplaví celý okraj barvou vítěze.
        if (end > 0.02f && winners.isNotEmpty()) winners.forEachIndexed { i, p ->
            val piece = length / winners.size; val mid = i * piece; val half = piece / 2 * end
            line.color = Mark.color(p); line.alpha = (90 * (0.5f * end + 0.5f * flood)).toInt(); line.strokeWidth = (20 + 8 * level) * dp; arc(c, mid - half, mid + half - 1)
            line.alpha = (255 * flood).toInt(); line.strokeWidth = 6.5f * dp; arc(c, mid - half, mid + half - 1)
        }
        if (flood < 0.5f) for (p in 0 until n) {
            whole.getPosTan(wrap(center(p)), spot, null)
            val k = on[p]; val r = (8 + 5f * k + 1.5f * k * level) * dp
            // Hráč na tahu má značku větší, posune se kousek do stolu.
            val x = spot[0].coerceIn(r + 2 * dp, w - r - 2 * dp); val y = spot[1].coerceIn(r + 2 * dp, h - r - 2 * dp)
            if (k > 0.05f) { fill.color = Mark.color(p); fill.alpha = (90 * k).toInt(); c.drawCircle(x, y, r * (1.5f + 0.3f * level), fill) }
            Mark.draw(c, p, x, y, r, k)
            if (!facing && table.bonus && k < 0.5f) beads(c, p, 1 - 2 * k)
        }
    }

    /** Žetony hráčů, kteří zrovna nemají na stole svou paletu: zlaté kuličky na vnitřní straně okraje. */
    private fun beads(c: Canvas, p: Int, k: Float) {
        val count = table.tokens(p)
        val gap = min(9 * dp, (length / n - 20 * dp) / max(1, count))
        for (i in 0 until count) {
            whole.getPosTan(wrap(center(p) + ((count - 1) / 2f - i) * gap), spot, lead)
            // Kolmo dovnitř stolu.
            val d = 13 * dp
            fill.color = 0xFF8A5A12.toInt(); fill.alpha = (255 * k).toInt()
            c.drawCircle(spot[0] - lead[1] * d, spot[1] + lead[0] * d, 3.8f * dp, fill)
            fill.color = YELLOW; fill.alpha = (255 * k).toInt()
            c.drawCircle(spot[0] - lead[1] * d, spot[1] + lead[0] * d, 3f * dp, fill)
        }
    }
}
