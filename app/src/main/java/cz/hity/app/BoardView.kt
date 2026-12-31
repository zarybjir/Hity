package cz.hity.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Herní stůl. Uprostřed leží skrytá kartička, u hráče jeho časová osa. Proti sobě ([facing]) mají hráči osy na protějších stranách.
 * Vše se počítá z pohledu hráče dole, druhé místo je jen otočené o 180 stupňů kolem středu.
 */
@SuppressLint("ViewConstructor")
class BoardView(context: Context, private val table: Table, private val facing: Boolean, /** Cena přeskočení v žetonech. */ private val price: () -> Int, private val onSkip: () -> Boolean, private val onPlaced: () -> Unit) : View(context) {
    /** Kartička na pružině: tlačí ji k cíli a při pohybu se mírně naklání. */
    private class Tile(val song: Song, var x: Float, var y: Float) {
        var toX = x; var toY = y; var vx = 0f; var vy = 0f
        var scale = 1f; var toScale = 1f; var tilt = 0f
        var artist: StaticLayout? = null; var title: StaticLayout? = null; var textFor = 0f; var textLook = GameSkin.ORIGINAL

        fun step(dt: Float, stiff: Float) {
            vx += ((toX - x) * stiff - vx * 1.35f * kotlin.math.sqrt(stiff)) * dt
            vy += ((toY - y) * stiff - vy * 1.35f * kotlin.math.sqrt(stiff)) * dt
            x += vx * dt; y += vy * dt
            scale += (toScale - scale) * min(1f, dt * 12)
            tilt += ((vx * 0.012f).coerceIn(-9f, 9f) - tilt) * min(1f, dt * 14)
        }
    }

    /** Místo u stolu. Řady se během tahu nepřeskládají, kartičky jen uhýbají do stran. */
    private class Seat(val index: Int) {
        var owner = -1
        var rows = listOf<MutableList<Tile>>()
        var size = 0f
        var tall = 0f // polovina výšky palety, mění se plynule
    }

    private class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Int)

    private val seats = List(if (facing) 2 else 1) { Seat(it) }
    private val seat get() = seats[if (facing) table.turn else 0]
    private var blind: Tile? = null
    private var leaving: Pair<Seat, Tile>? = null
    private var leftAt = 0L
    private var dragging = false
    private var gapRow = -1
    private var gapAt = 0
    private var open = 0f // rozevření mezery 0 až 1 podle vzdálenosti
    private var victoryPending = false
    private var party: Fireworks? = null
    private val feedback = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private var flipAt = 0L
    private var frame = 0L
    private var sleeves: SkinArt = SkinArt(context.skin())
    private val skin: GameSkin get() = sleeves.skin

    fun changeLook(value: GameSkin) {
        sleeves = SkinArt(value)
        invalidate()
    }

    private var rings = 0f
    private val sparks = mutableListOf<Spark>()

    /** Vizualizace, leží pod touto plochou. */
    val stage = Stage(context)
    private val glow = Glow(context, stage)
    /** Zkouška zvuku místo vizualizace, zapíná se v nabídce. */
    var probe: Probe? = null
        private set
    fun probe(on: Boolean) { probe?.quiet(); probe = if (on) Probe(context, stage.beat) else null }
    /** Zkouška s testovací skladbou, ve které hrají nástroje zvlášť. */
    fun tune() { probe(true); probe?.tune() }
    private val rim = Rim(table, facing, resources.displayMetrics.density)

    /** Letící mince nebo světlo. Souřadnice jsou v obrazovce, [done] nastane po přistání. */
    private class Flight(val x: Float, val y: Float, val toX: Float, val toY: Float, val color: Int, val delay: Float, val done: () -> Unit) { var t = -delay }
    private val flights = mutableListOf<Flight>()
    private val coins = IntArray(table.players) { table.tokens(it) } // mince ležící na paletě, bez těch na cestě
    private val known = IntArray(table.players) { table.tokens(it) }
    private var bigTill = 0L
    private var pop = 0f // zvětšení otočené kartičky, aby šla dobře přečíst

    /** Stav čtení zvuku pro nabídku. */
    val hearing get() = stage.beat.state

    /** Střed stolu a velikost skryté kartičky, podle nich se rozmístí ovládání. */
    var middle = 0f
        private set
    var card = 0f
        private set
    private var zoneTop = 0f
    private var zoneBottom = 0f
    private var side = 0f
    private var binX = 0f
    private var binY = 0f
    private var binSize = 0f
    private var over = false // kartička je nad košem
    private var lift = 0f // zvětšení koše při tažení
    private var thrown: Tile? = null
    private val space = RectF()

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shine = Matrix()
    private val text = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private val box0 = RectF() // deska právě kresleného hráče
    /** Světlo v desce hráče na tahu, nejsilnější u hran. */
    private val lamps = List(8) { val c = Mark.color(it) and 0xFFFFFF; LinearGradient(0f, 0f, 0f, 1f, intArrayOf(c or (0xD8 shl 24), c or (0x78 shl 24), c or (0x70 shl 24), c or (0xC0 shl 24)), floatArrayOf(0f, 0.3f, 0.65f, 1f), Shader.TileMode.CLAMP) }
    /** Komu právě svítí paleta na jednotlivých místech, -1 nikomu. Změnu přinese vlna světla. */
    private var lit = IntArray(2) { -1 }
    private var was = IntArray(2) { -1 }
    private var from = -1 // místo, od kterého vlna vyšla, -1 střed stolu
    private var reach = 9f
    private var since = 9f
    private var hand = -1 // prst, který drží hádanou kartičku
    private val gloss = LinearGradient(0f, -0.5f, 0f, 0.5f, 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)

    /** Po změně volby světel v nabídce. */
    fun relight() { stage.beat.stop(); stage.beat.start() }

    /** Při otočení se stůl jen na okamžik vyjme a vrátí, testovací skladba hraje dál. */
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        Handler(Looper.getMainLooper()).postDelayed({ if (!isAttachedToWindow) { probe?.quiet(); hush() } }, 500)
    }

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        val dp = resources.displayMetrics.density
        val wide = w > h && !facing
        card = min(170 * dp, if (facing) min(h * 0.2f, w * 0.34f) else if (wide) h * 0.3f else min(w * 0.36f, h * 0.2f))
        middle = if (facing) h / 2f else if (wide) 30 * dp + card / 2 else h * 0.4f
        zoneTop = middle + card / 2 + 18 * dp
        zoneBottom = h - (if (facing) 34 else if (wide) 30 else 40) * dp
        side = (if (wide) 40 else 18) * dp
        // Koš je vždy po levé ruce hráče na tahu.
        binSize = 27 * dp
        binX = if (facing) side + 64 * dp + 20 * dp + binSize else side + binSize + 5 * dp
        binY = if (wide) zoneTop - 18 * dp - binSize else if (facing) middle else middle + 40 * dp
        glow.size(w.toFloat(), h.toFloat())
        rim.size(w.toFloat(), h.toFloat())
        seats.forEach { it.tall = 0f }
        dragging = false
        blind = null
        refresh(true)
    }

    /** Začátek tahu. */
    fun refresh(jump: Boolean = false) {
        if (width == 0) return
        if (!jump) probe?.quiet()
        gapRow = -1
        open = 0f
        seats.forEach { deal(it, jump) }
        if (table.phase == Table.Phase.PLACING) {
            blind = Tile(table.song, width / 2f, middle).apply { scale = 0f }
            stage.song(table.song)
        } else if (jump) stage.song(table.song)
        flipAt = 0
        victoryPending = false
        // Fanfára se počítá dopředu, když už někomu chybí nejvýš dvě kartičky nebo dochází balíček.
        if (table.closing) Thread({ Fanfare.sound }, "fanfara").apply { priority = Thread.MIN_PRIORITY }.start()
        if (jump) seats.forEach { s -> s.rows.flatten().forEach { it.x = it.toX; it.y = it.toY; it.vx = 0f; it.vy = 0f } }
        invalidate()
    }

    /** Rozloží osu do řad. V každé řadě zbývá místo na rozevření jedné mezery. */
    private fun deal(s: Seat, jump: Boolean) {
        val owner = if (facing) s.index else table.turn
        val old = s.rows.flatten()
        val hand = table.hand(owner)
        if (s.owner == owner && !jump) old.firstOrNull { t -> hand.none { it === t.song } }?.let { leaving = s to it; leftAt = SystemClock.uptimeMillis() }
        val tiles = hand.mapIndexed { i, song ->
            old.firstOrNull { s.owner == owner && it.song === song } ?: Tile(song, width / 2f, height + card * (1 + i * 0.6f))
        }
        s.owner = owner
        val w = width - 2 * side
        var best = 1
        s.size = 0f
        for (r in 1..tiles.size) {
            val cols = (tiles.size + r - 1) / r
            val z = min(w / (cols + 1), (zoneBottom - zoneTop) / r)
            if (min(z, card) > s.size * 1.25f) { s.size = min(z, card); best = r } // další řada jen kvůli výrazně větším kartičkám
        }
        s.rows = tiles.chunked((tiles.size + best - 1) / best).map { it.toMutableList() }
        aim(s)
    }

    private fun rowY(s: Seat, r: Int) = (zoneTop + zoneBottom - s.rows.size * s.size) / 2 + (r + 0.5f) * s.size

    /** Cíle kartiček. Kolem otevřené mezery se rozestoupí, nejbližší nejvíc. */
    private fun aim(s: Seat) {
        s.rows.forEachIndexed { r, row ->
            row.forEachIndexed { i, t ->
                var x = width / 2f + (i - (row.size - 1) / 2f) * s.size
                if (s === seat && r == gapRow) x += (if (i < gapAt) -0.5f else 0.5f) * s.size * open
                t.toX = x
                t.toY = rowY(s, r)
            }
        }
    }

    /** Najde nejbližší mezeru a podle vzdálenosti ji rozevře. */
    private fun approach(t: Tile) {
        val s = seat
        var best = Float.MAX_VALUE
        var row = -1
        var at = 0
        s.rows.forEachIndexed { r, tiles ->
            for (j in 0..tiles.size) {
                val x = width / 2f + (j - tiles.size / 2f) * s.size
                // Vedle kraje řady se počítá jen svislá vzdálenost.
                val dx = if ((j == 0 && t.toX < x) || (j == tiles.size && t.toX > x)) 0f else abs(t.toX - x)
                val d = hypot(dx, t.toY - rowY(s, r)) - if (r == gapRow && j == gapAt) s.size * 0.08f else 0f
                if (d < best) { best = d; row = r; at = j }
            }
        }
        val next = ((1.35f * s.size - best) / (0.75f * s.size)).coerceIn(0f, 1f)
        if (next > 0.5f && (open <= 0.5f || row != gapRow || at != gapAt)) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        gapRow = if (next > 0) row else -1
        gapAt = at
        open = next
        if (row >= 0 && open > .5f) {
            val center = width / 2f + (at - s.rows[row].size / 2f) * s.size
            t.toX = snapToGap(t.toX, center, open)
            t.toY = snapToGap(t.toY, rowY(s, row), open)
        }
        t.toScale = 1 + (s.size / card - 1) * next
        aim(s)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val i = e.actionIndex
        val id = e.getPointerId(i)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (i == 0 && e.pointerCount == 1) release() // předchozí dotyk mohl skončit bez oznámení
                begin(id, e.getX(i), e.getY(i))
            }
            MotionEvent.ACTION_MOVE -> for (k in 0 until e.pointerCount) {
                val p = e.getPointerId(k); val x = e.getX(k); val y = e.getY(k)
                if (dragging && p == hand) blind?.let { move(it, own(x, width), own(y, height)) } else {
                    stage.touch(p, x, y, false)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> if (dragging && id == hand) {
                dragging = false
                blind?.let { t -> move(t, own(e.getX(i), width), own(e.getY(i), height)); if (over) toss(t) else if (open > 0.5f) drop(t) else home(t) }
            } else release(id)
            MotionEvent.ACTION_CANCEL -> { if (dragging) { dragging = false; blind?.let { home(it) } }; release() }
        }
        return true
    }

    /** Souřadnice z pohledu hráče na tahu. */
    private fun own(v: Float, size: Int) = if (seat.index == 1) size - v else v

    private fun release(id: Int? = null) { if (id == null) (0..31).forEach { stage.lift(it) } else stage.lift(id) }

    /** Prst vezme hádanou kartičku, zvětší odkrytou, nebo se dotkne stolu. */
    private fun begin(id: Int, x: Float, y: Float) {
        val t = blind
        val mx = own(x, width); val my = own(y, height)
        if (t != null && abs(mx - t.x) < card * 0.65f && abs(my - t.y) < card * 0.65f) {
            if (!dragging) { hand = id; dragging = true; move(t, mx, my) }
            return
        }
        for (s in seats) {
            val sx = if (s.index == 1) width - x else x; val sy = if (s.index == 1) height - y else y
            val shown = if (t == null && flipAt > 0 && table.phase != Table.Phase.PLACING) seat.rows.flatten().getOrNull(table.place) else null
            // Odkrytou kartičku klepnutí znovu zvětší nebo zmenší, stejně tak její obraz u soupeře.
            val hit = shown != null && if (s === seat) (s.size * 0.5f * (1 + max(0f, min(2.1f, card * 1.3f / s.size) - 1) * pop)).let { r -> abs(sx - shown.x.coerceIn(r, max(r, width - r))) < r && abs(sy - shown.y.coerceIn(r, max(r, height - r))) < r }
                else pop > 0.5f && abs(sx - width / 2f) < card * 0.65f && abs(sy - (zoneTop + zoneBottom) / 2) < card * 0.65f
            if (hit) { SystemClock.uptimeMillis().let { bigTill = if (it < bigTill) it else it + 5000 }; return }
            if (s.rows.any { r -> r.any { abs(sx - it.x) < s.size * 0.46f && abs(sy - it.y) < s.size * 0.46f } }) return
        }
        stage.touch(id, x, y, true)
    }

    /** Kartička je kousek nad prstem, aby na ni bylo vidět. */
    private fun move(t: Tile, x: Float, y: Float) {
        t.toX = x
        t.toY = y - card * 0.25f
        val was = over
        over = min(hypot(x - binX, y - binY), hypot(t.toX - binX, t.toY - binY)) < binSize * 1.5f
        if (over) {
            if (!was) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            gapRow = -1; open = 0f; t.toX = binX; t.toY = binY - binSize * 1.5f; t.toScale = 0.34f
            aim(seat)
        } else approach(t)
    }

    /** Přeskočí skladbu. */
    private fun toss(t: Tile) {
        over = false
        if (!onSkip()) return home(t)
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        thrown = t.apply { toScale = 0f; toX = binX; toY = binY }
        refresh()
    }

    private fun home(t: Tile) {
        over = false
        t.toX = width / 2f; t.toY = middle; t.toScale = 1f
        gapRow = -1
        open = 0f
        aim(seat)
    }

    private fun drop(t: Tile) {
        val s = seat
        table.put(s.rows.take(gapRow).sumOf { it.size } + gapAt)
        s.rows[gapRow].add(gapAt, t)
        t.scale = t.scale * card / s.size
        t.toScale = 1f
        blind = null
        gapRow = -1
        open = 0f
        aim(s)
        flipAt = SystemClock.uptimeMillis()
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        pop = 0f
        bigTill = flipAt + 5000
        if (table.correct) {
            val to = rim.cell(table.turn, table.score(table.turn) - 1)
            val o = seat.index == 1
            for (k in 0 until 5) flights += Flight(if (o) width - t.toX else t.toX, if (o) height - t.toY else t.toY, to[0], to[1], Mark.color(table.turn), 0.35f + k * 0.05f) {}
        }
        if (table.correct) burst(t, 36)
        victoryPending = table.phase == Table.Phase.OVER
        onPlaced()
    }

    private fun burst(t: Tile, count: Int) {
        val colors = if (skin == GameSkin.ORIGINAL) Decade.entries.map { COLORS.getValue(it) }
            else listOf(skin.accent, skin.second, skin.paper, skin.ink)
        val turned = seat.index == 1
        repeat(count) {
            sparks += Spark(if (turned) width - t.toX else t.toX, if (turned) height - t.toY else t.toY,
                (Random.nextFloat() - 0.5f) * width * 1.4f, (Random.nextFloat() - 0.5f) * height * 0.9f, colors.random())
        }
    }

    /** Ztiší fanfáru. */
    fun hush() { party?.hush() }

    /** Konfety v hlavním úderu fanfáry patří vítězům, i při dohrání balíčku. */
    private fun celebrate() {
        val colors = table.winners.map { Mark.color(it) } + listOf(skin.accent, skin.second, CREAM)
        repeat(144) { i ->
            val left = i % 2 == 0
            sparks += Spark(if (left) 0f else width.toFloat(), height * .74f,
                (if (left) 1f else -1f) * width * (.08f + .46f * Random.nextFloat()),
                -height * (.48f + .68f * Random.nextFloat()), colors.random())
        }
    }

    /** Potvrzení mimo text na líci. Kroužek se rozběhne při odhalení roku. */
    private fun confirm(c: Canvas, size: Float, elapsed: Long) {
        if (elapsed !in 0L..1050L) return
        val k = elapsed / 1050f
        val p = feedback
        p.style = Paint.Style.STROKE
        p.strokeWidth = size * .028f
        p.color = GOOD
        p.alpha = ((1f - k) * 210).toInt()
        c.drawCircle(0f, 0f, size * (.48f + .35f * k), p)
        c.save()
        c.translate(size * .41f, -size * .41f)
        val grow = min(1f, elapsed / 160f)
        c.scale(grow, grow)
        p.style = Paint.Style.FILL
        p.color = GOOD
        p.alpha = (255f * min(1f, (1f - k) * 5)).toInt()
        c.drawCircle(0f, 0f, size * .13f, p)
        p.color = Color.argb(p.alpha, 255, 255, 255)
        p.strokeWidth = size * .026f
        c.drawLine(-size * .06f, 0f, -size * .015f, size * .045f, p)
        c.drawLine(-size * .015f, size * .045f, size * .065f, -size * .045f, p)
        c.restore()
    }

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        if (victoryPending && now - flipAt >= 500L) {
            victoryPending = false
            party = Fireworks(context, table.winners, skin.accent, skin.second)
        }
        val dt = ((now - frame) / 1000f).coerceIn(0f, 0.05f)
        party?.let { p ->
            val before = p.time
            p.step(min(0.25f, (now - frame) / 1000f))
            if (before < Fanfare.PEAK && p.time >= Fanfare.PEAK) celebrate()
            if (p.over) party = null
        }
        frame = now
        // Krátké kroky, aby pružina zůstala stabilní i při pomalém vykreslování.
        repeat(4) { seats.forEach { s -> s.rows.forEach { r -> r.forEach { it.step(dt / 4, 190f) } } }; blind?.step(dt / 4, if (dragging) 900f else 160f); thrown?.step(dt / 4, 260f) }
        // Vizualizace končí u hrany palety: ve dvou proti sobě je v pásu mezi paletami, jinak nad paletou.
        for (s in seats) { val to = s.rows.size * s.size / 2 + card * 0.06f; s.tall = if (s.tall == 0f) to else s.tall + (to - s.tall) * min(1f, dt * 8) }
        val center = (zoneTop + zoneBottom) / 2
        space.set(0f, if (facing) height - center + seats[1].tall else 0f, width.toFloat(), center - seats[0].tall)
        stage.space(space, width / 2f, middle, card / 2)
        val level = glow.draw(canvas, dt)
        if (skin != GameSkin.ORIGINAL) sleeves.table(canvas, width, height, space, rings, level)
        probe?.draw(canvas, space, middle, card, dt)
        rings += dt * (12 + 70 * level)
        rim.draw(canvas, dt, level, !stage.drawing)
        shift(dt)
        purses()
        if (probe == null) glow.hint(canvas, space.bottom - 6 * resources.displayMetrics.density)

        for (s in seats) turned(canvas, s) {
            zone(canvas, s, level, now)
            coins(canvas, s, now)
            if (s === seat && gapRow >= 0) gap(canvas, s)
            leaving?.takeIf { it.first === s }?.let { (_, t) ->
                val k = 1 - (now - leftAt) / 450f
                if (k <= 0) leaving = null else {
                    canvas.save()
                    canvas.translate(t.x, t.y + (1 - k) * s.size); canvas.rotate((1 - k) * 25); canvas.scale(k, k)
                    face(canvas, t, s.size)
                    canvas.restore()
                }
            }
            val placed = if (s === seat && table.phase != Table.Phase.PLACING) s.rows.flatten().getOrNull(table.place) else null
            for (t in s.rows.flatten()) if (t !== placed) at(canvas, t) { val k = lift(s, t); if (k > 0.01f) canvas.scale(1 + 0.09f * k, 1 + 0.09f * k); face(canvas, t, s.size, k) }
            if (placed != null && party == null) placed(canvas, s, now, level, dt)
            // Deska čekajícího hráče naproti pohasne i s kartičkami.
            if (facing) shade(canvas, 1 - light(s))
        }
        // Ohňostroj je nad stolem, odkrytá kartička nad ním zůstává čitelná. Naproti sobě stoupá od vítěze.
        party?.let { p ->
            canvas.save()
            if (facing && table.winners == listOf(1)) canvas.rotate(180f, width / 2f, height / 2f)
            p.draw(canvas, width.toFloat(), height.toFloat())
            canvas.restore()
            if (table.phase != Table.Phase.PLACING) turned(canvas, seat) { placed(canvas, seat, now, level, dt) }
        }
        if (blind != null || thrown != null) turned(canvas, seat) {
            bin(canvas, dt)
            thrown?.let { t -> if (t.scale < 0.04f) thrown = null else at(canvas, t) { back(canvas, card) } }
        }
        blind?.let { t -> turned(canvas, seat) { at(canvas, t) { halo(canvas, card, Mark.color(table.turn), 0.45f + 0.55f * level); back(canvas, card) } } }

        // Soupeř naproti vidí odkrytou kartičku otočenou k sobě.
        if (facing && pop > 0.02f && table.phase != Table.Phase.PLACING) seat.rows.flatten().getOrNull(table.place)?.let { t ->
            val z = card * 1.3f
            canvas.save()
            if (seat.index == 0) canvas.rotate(180f, width / 2f, height / 2f)
            canvas.translate(width / 2f, (zoneTop + zoneBottom) / 2); canvas.scale(pop * z / seat.size, pop * z / seat.size)
            halo(canvas, seat.size, if (table.correct) GOOD else BAD, 0.8f)
            face(canvas, t, seat.size)
            if (table.correct) confirm(canvas, seat.size, now - flipAt - 240L)
            canvas.restore()
        }
        fly(canvas, dt)
        val it = sparks.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.vy += height * 0.7f * dt
            p.x += p.vx * dt; p.y += p.vy * dt
            if (p.y > height + 40) { it.remove(); continue }
            fill.color = p.color
            val r = card * 0.035f
            canvas.save(); canvas.rotate(p.x * 2, p.x, p.y); canvas.drawRect(p.x - r, p.y - r * 0.6f, p.x + r, p.y + r * 0.6f, fill); canvas.restore()
        }
        postInvalidateOnAnimation()
    }

    /** Právě umístěná kartička se otočí a na chvíli zvětší. */
    private fun placed(canvas: Canvas, s: Seat, now: Long, level: Float, dt: Float) {
        val t = s.rows.flatten().getOrNull(table.place) ?: return
        // Otočení: zúží se rubem, rozšíří se s rokem.
        val flip = ((now - flipAt) / 480f).coerceIn(0f, 1f)
        // Po otočení se kartička na chvíli zvětší, jméno a název si tak přečtou všichni.
        pop += ((if (flip > 0.5f && now < bigTill) 1f else 0f) - pop) * min(1f, dt * 9)
        val big = 1 + max(0f, min(2.1f, card * 1.3f / s.size) - 1) * pop
        val room = s.size * 0.5f * big + 14 * resources.displayMetrics.density
        canvas.save()
        canvas.translate(t.x.coerceIn(room, max(room, width - room)) - t.x, t.y.coerceIn(room, max(room, height - room)) - t.y)
        canvas.scale(big, big, t.x, t.y)
        at(canvas, t) {
            canvas.scale(abs(1 - 2 * flip).coerceAtLeast(0.02f), 1f)
            if (flip < 0.5f) back(canvas, s.size) else {
                val c = if (table.correct) GOOD else BAD
                halo(canvas, s.size, c, 0.6f + 0.4f * level)
                face(canvas, t, s.size)
                square(s.size * 0.46f)
                stroke.color = c; stroke.strokeWidth = s.size * 0.05f
                canvas.drawRect(box, stroke)
                if (table.correct) confirm(canvas, s.size, now - flipAt - 240L)
            }
        }
        canvas.restore()
    }

    private inline fun turned(canvas: Canvas, s: Seat, draw: () -> Unit) {
        canvas.save()
        if (s.index == 1) canvas.rotate(180f, width / 2f, height / 2f)
        draw()
        canvas.restore()
    }

    private inline fun at(canvas: Canvas, t: Tile, draw: () -> Unit) {
        canvas.save()
        canvas.translate(t.x, t.y)
        canvas.rotate(t.tilt)
        canvas.scale(t.scale, t.scale)
        draw()
        canvas.restore()
    }

    private fun square(r: Float) = box.set(-r, -r, r, r)

    /** Skleněná plocha pod osou hráče. */
    private fun zone(canvas: Canvas, s: Seat, level: Float, now: Long) {
        val active = s === seat
        val p = card * 0.06f
        val h = s.tall
        val y = (zoneTop + zoneBottom) / 2
        box.set(side * 0.7f, y - h, width - side * 0.7f, y + h)
        box0.set(box)
        val c = p * 2.4f
        // Kouřové sklo položené na stole: stín, tmavá výplň, lesk shora a zkosená hrana.
        fill.color = 0x0E000000
        for (k in 5 downTo 1) canvas.drawRoundRect(box.left - k * p * 0.4f, box.top + p * 0.5f, box.right + k * p * 0.4f, box.bottom + k * p * 0.5f, c, c, fill)
        val plain = !stage.drawing // bez grafického čipu se světlo nakreslí jednoduše
        fill.color = if (!plain) 0 else if (glow.bright) 0xB40F1C2A.toInt() else 0x86060A14.toInt()
        canvas.drawRoundRect(box, c, c, fill)
        shine.setScale(1f, h * 2); shine.postTranslate(0f, box.top)
        GLOSS.setLocalMatrix(shine); EDGE.setLocalMatrix(shine)
        fill.color = Color.BLACK; fill.shader = GLOSS; fill.alpha = if (active) 255 else 150
        canvas.drawRoundRect(box, c, c, fill)
        fill.shader = null; fill.alpha = 255
        // Deska hráče na tahu se rozsvítí v jeho barvě: záře kolem, světlo ve skle a jasná hrana. Při střídání se barvy plynule prolnou.
        if (plain) for (q in if (facing) s.index..s.index else 0 until table.players) {
            val k = rim.power(q)
            if (k < 0.02f) continue
            val color = Mark.color(q); val breath = 0.5f + 0.5f * sin(now / 620f); val power = k * (0.8f + 0.12f * breath + 0.08f * level)
            stroke.color = color; stroke.alpha = (26 * power).toInt()
            for (i in 1..6) { stroke.strokeWidth = p * i * (0.8f + 0.1f * breath + 0.25f * level); canvas.drawRoundRect(box, c, c, stroke) }
            shine.setScale(1f, h * 2); shine.postTranslate(0f, box.top)
            val light = lamps[q % lamps.size]
            light.setLocalMatrix(shine)
            fill.color = Color.BLACK; fill.shader = light; fill.alpha = (255 * power).toInt()
            canvas.drawRoundRect(box, c, c, fill)
            fill.shader = null; fill.alpha = 255
            stroke.color = color; stroke.alpha = (255 * k).toInt(); stroke.strokeWidth = card * 0.05f
            canvas.drawRoundRect(box, c, c, stroke)
            stroke.color = Color.WHITE; stroke.alpha = (200 * power).toInt(); stroke.strokeWidth = card * 0.014f
            canvas.drawRoundRect(box, c, c, stroke)
        }
        stroke.color = Color.BLACK; stroke.shader = EDGE; stroke.alpha = if (active) 255 else 170; stroke.strokeWidth = card * 0.016f
        canvas.drawRoundRect(box, c, c, stroke)
        stroke.shader = null; stroke.alpha = 255
    }

    /** Změnu hráče na tahu rozešle jako vlnu světla od předchozího hráče k dalšímu a předá stav vizualizaci. */
    private fun shift(dt: Float) {
        val over = table.phase == Table.Phase.OVER
        val next = IntArray(2) { i -> if (i >= seats.size) -1 else if (!facing) table.turn else if (if (over) i in table.winners else i == table.turn) i else -1 }
        if (!next.contentEquals(lit)) {
            // Proti sobě vychází vlna od soupeře, u jedné palety od hráče, který je teď na řadě.
            from = if (lit.all { it < 0 } || over) -1 else if (facing) 1 - table.turn else 0
            was = lit; lit = next; since = 0f
        } else since += dt
        val unit = min(width, height).toFloat()
        val k = (since / WAVE).coerceIn(0f, 1f)
        reach = if (k >= 1) 9f else (0.02f + (if (facing) max(1.3f, height / unit + 0.2f) else max(1.3f, height / unit * 0.75f)) * (1 - (1 - k) * kotlin.math.sqrt(1 - k)))
        val (x, y) = origin()
        val all = FloatArray(28)
        for (s in seats) {
            val i = 4 * s.index; val h = s.tall; val mid = (zoneTop + zoneBottom) / 2
            val low = if (s.index == 1) mid - h else height - mid - h
            all[i] = side * 0.7f; all[i + 1] = low; all[i + 2] = width - side * 0.7f; all[i + 3] = low + 2 * h
            for ((at, who) in listOf(8 to lit, 16 to was)) who[s.index].let { p -> if (p >= 0) { val c = Mark.color(p); all[at + i] = Color.red(c) / 255f; all[at + i + 1] = Color.green(c) / 255f; all[at + i + 2] = Color.blue(c) / 255f; all[at + i + 3] = 1f } }
        }
        all[24] = x; all[25] = height - y; all[26] = reach; all[27] = if (k >= 1) 0f else min(1f, k * 8) * min(1f, (1 - k) * 3)
        stage.corner = card * 0.144f
        stage.lamps = all
    }

    private fun origin(): Pair<Float, Float> = width / 2f to if (from < 0) middle else if (from == 1) 0f else height.toFloat()
    /** Vzdálenost od místa, kde vlna vznikla, ve stejné míře jako v `_slozeni.glsl`. */
    private fun far(x: Float, y: Float): Float { val (a, b) = origin(); val u = min(width, height); return hypot((x - a) / u * 0.62f, (y - b) / u) }

    /** Jak moc svítí paleta podle toho, zda k ní vlna už došla. */
    private fun light(s: Seat): Float {
        val y = (zoneTop + zoneBottom) / 2
        val k = ((reach - far(width / 2f, if (s.index == 1) height - y else y)) / 0.3f).coerceIn(0f, 1f)
        return (if (was[s.index] >= 0) 1 - k else 0f) + if (lit[s.index] >= 0) k else 0f
    }

    /** Čelo vlny kartičky postupně nadzvedne. */
    private fun lift(s: Seat, t: Tile): Float {
        if (reach >= 9) return 0f
        val d = (reach - 0.05f - if (s.index == 1) far(width - t.x, height - t.y) else far(t.x, t.y)) / 0.1f
        return kotlin.math.exp(-d * d)
    }

    private fun shade(canvas: Canvas, k: Float) {
        if (k < 0.02f || box0.isEmpty) return
        fill.color = 0x05070F; fill.alpha = (118 * k).toInt()
        canvas.drawRoundRect(box0, card * 0.144f, card * 0.144f, fill)
        fill.alpha = 255
    }

    /** Koš na přeskočenou skladbu. Při tažení kartičky se zvětší, bez dost žetonů je tlumený. */
    private fun bin(canvas: Canvas, dt: Float) {
        val cost = price()
        val ready = table.tokens(table.turn) >= cost
        lift += ((if (over) 1f else if (dragging) 0.45f else 0f) - lift) * min(1f, dt * 12)
        val r = binSize * (1 + 0.32f * lift)
        canvas.save()
        canvas.translate(binX, binY)
        fill.color = 0x30000000
        canvas.drawCircle(0f, r * 0.1f, r * 1.05f, fill)
        fill.color = if (over && ready) 0xE0B3323A.toInt() else 0xB8141A2E.toInt()
        canvas.drawCircle(0f, 0f, r, fill)
        stroke.color = 0x80E4FFFA.toInt(); stroke.strokeWidth = r * 0.04f
        canvas.drawCircle(0f, 0f, r, stroke)
        val u = r / 27
        stroke.color = if (ready) CREAM else 0x70FFF8EA; stroke.strokeWidth = 2.4f * u; stroke.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(-7 * u, -4 * u, -5.5f * u, 12 * u, stroke); canvas.drawLine(7 * u, -4 * u, 5.5f * u, 12 * u, stroke)
        canvas.drawLine(-5.5f * u, 12 * u, 5.5f * u, 12 * u, stroke)
        canvas.drawLine(-2.2f * u, 0f, -1.8f * u, 7.5f * u, stroke); canvas.drawLine(2.2f * u, 0f, 1.8f * u, 7.5f * u, stroke)
        // Víko se nad kartičkou otevře.
        canvas.translate(-9 * u, -8 * u); canvas.rotate(if (over && ready) -28 * lift else 0f)
        canvas.drawLine(0f, 0f, 18 * u, 0f, stroke); canvas.drawLine(6.5f * u, -3.4f * u, 11.5f * u, -3.4f * u, stroke)
        stroke.strokeCap = Paint.Cap.BUTT
        canvas.restore()
        // Cena je vidět jako místa na mince, která se zaplní podle toho, kolik jich hráč má.
        for (i in 0 until cost) {
            val z = binSize * 0.34f
            drawCoin(canvas, binX + (i - (cost - 1) / 2f) * z * 2.15f, binY + r + z * 0.35f, z, faint = coins[table.turn] <= i)
        }
    }

    /** Kde na paletě leží mince: na horní hraně vpravo, při větším počtu těsněji. */
    private fun coinX(i: Int, count: Int): Float { val r = coinSize(); return width - side * 0.7f - r * 1.9f - i * min(r * 1.55f, (width * 0.42f) / max(1, count)) }
    private fun coinY(s: Seat) = (zoneTop + zoneBottom) / 2 - s.tall - coinSize() * 0.25f
    private fun coinSize() = 11 * resources.displayMetrics.density

    private fun coins(canvas: Canvas, s: Seat, now: Long) {
        if (!table.bonus) return
        val p = if (facing) s.index else table.turn
        for (i in coins[p] - 1 downTo 0) {
            // Občas se jedna mince leskne a pootočí.
            val spin = ((now / 1000f + i * 0.7f) % 6f).let { if (it < 0.7f) kotlin.math.cos(it / 0.7f * 2 * Math.PI.toFloat()) else 1f }
            drawCoin(canvas, coinX(i, coins[p]), coinY(s), coinSize(), spin)
        }
    }

    /** Změnu žetonů ukáže cesta mincí: uznaná přiletí od středu, zaplacená odletí do koše. */
    private fun purses() {
        for (p in known.indices) {
            val to = table.tokens(p)
            val s = seats[if (facing) p else 0]
            fun flip(x: Float, y: Float) = if (s.index == 1) width - x to height - y else x to y
            while (known[p] < to) {
                val (x, y) = flip(width / 2f, middle); val (a, b) = flip(coinX(known[p], known[p] + 1), coinY(s))
                known[p]++
                flights += Flight(x, y, a, b, 0, 0f) { coins[p] = min(coins[p] + 1, table.tokens(p)) }
            }
            var k = 0
            while (known[p] > to) {
                known[p]--
                val (x, y) = flip(coinX(known[p], known[p] + 1), coinY(s))
                val (a, b) = if (table.phase == Table.Phase.PLACING) flip(binX, binY) else flip(width / 2f, middle)
                flights += Flight(x, y, a, b, 0, 0.12f * k++) {}
                coins[p] = min(coins[p], known[p])
            }
        }
    }

    private fun fly(canvas: Canvas, dt: Float) {
        val i = flights.iterator()
        while (i.hasNext()) {
            val f = i.next()
            f.t += dt * 1.7f
            if (f.t < 0) continue
            if (f.t >= 1) { f.done(); i.remove(); continue }
            val k = f.t * f.t * (3 - 2 * f.t)
            // Obloukem, mince se přitom převrací.
            val bow = sin(k * Math.PI.toFloat()) * card * 0.5f
            val x = f.x + (f.toX - f.x) * k; val y = f.y + (f.toY - f.y) * k - bow
            if (f.color == 0) drawCoin(canvas, x, y, coinSize() * (1 + 0.7f * sin(k * Math.PI.toFloat())), kotlin.math.cos(f.t * 12)) else {
                fill.color = f.color; fill.alpha = 90; canvas.drawCircle(x, y, card * 0.1f, fill)
                fill.color = Color.WHITE; canvas.drawCircle(x, y, card * 0.035f, fill)
            }
        }
    }

    private fun drawCoin(c: Canvas, x: Float, y: Float, r: Float, spin: Float = 1f, faint: Boolean = false) {
        if (skin == GameSkin.ORIGINAL) Mark.coin(c, x, y, r, spin, faint = faint)
        else sleeves.coin(c, x, y, r, spin, faint)
    }

    private fun gap(canvas: Canvas, s: Seat) {
        val x = width / 2f + (gapAt - s.rows[gapRow].size / 2f) * s.size
        val y = rowY(s, gapRow)
        val r = s.size * 0.46f
        box.set(x - r * open, y - r, x + r * open, y + r)
        val original = skin == GameSkin.ORIGINAL
        fill.color = if (original) glow.color else skin.panel
        fill.alpha = ((if (original) 105 else 190) * open).toInt()
        canvas.drawRoundRect(box, r * .12f, r * .12f, fill)
        stroke.color = if (skin == GameSkin.VINYL) YELLOW else skin.accent
        stroke.alpha = (255 * open).toInt()
        stroke.strokeWidth = r * .055f
        canvas.drawRoundRect(box, r * .12f, r * .12f, stroke)
        val d = r * .27f * open
        canvas.drawLine(x - d, y, x + d, y, stroke)
        canvas.drawLine(x, y - d, x, y + d, stroke)
    }

    /** Záře kolem kartičky. */
    private fun halo(canvas: Canvas, size: Float, color: Int, power: Float) {
        fill.color = color; fill.alpha = (255 * power).toInt()
        val r = size * 0.63f
        box.set(-r, -r, r, r)
        canvas.drawBitmap(HALO, null, box, fill)
    }

    /** Rub jako na tištěné kartičce, místo kódu otazník. Oblouky se otáčejí s hudbou. */
    private fun back(canvas: Canvas, size: Float) {
        if (skin != GameSkin.ORIGINAL) return sleeves.sleeve(canvas, size, null, rings)
        square(size * 0.46f)
        fill.color = Color.BLACK
        canvas.drawRect(box, fill)
        val unit = size * 0.92f / 65 // milimetry tištěné kartičky
        stroke.strokeWidth = 0.75f * unit
        ARCS.forEachIndexed { i, (color, parts) ->
            val r = (30.6f - i * 1.95f) * unit
            square(r)
            stroke.color = color
            val turn = rings * (if (i % 2 == 0) 1f else -0.7f) * (1 + i * 0.12f)
            for ((begin, extent) in parts) canvas.drawArc(box, -begin - extent + turn, extent, false, stroke)
        }
        text.apply { color = Color.WHITE; textSize = size * 0.36f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        canvas.drawText("?", 0f, size * 0.13f, text)
    }

    private fun face(canvas: Canvas, t: Tile, size: Float, light: Float = 0f) {
        val r = size * 0.46f
        fill.color = 0x66000000
        canvas.drawRect(-r + size * 0.02f, -r + size * 0.03f, r + size * 0.02f, r + size * 0.03f, fill)
        if (skin == GameSkin.ORIGINAL) {
            square(r)
            fill.color = COLORS.getValue(Decade.of(t.song.year))
            canvas.drawRect(box, fill)
            canvas.save()
            canvas.scale(size, size)
            fill.color = Color.BLACK
            fill.shader = gloss
            canvas.drawRect(-0.46f, -0.46f, 0.46f, 0.46f, fill)
            fill.shader = null
            canvas.restore()
        } else sleeves.sleeve(canvas, size, t.song.year, rings)
        if (t.textFor != size || t.textLook != skin) {
            t.textLook = skin
            t.artist = lines(t.song.artist, size, Typeface.DEFAULT_BOLD)
            t.title = lines(t.song.title, size, Typeface.DEFAULT)
            t.textFor = size
        }
        text.apply { color = if (skin == GameSkin.ORIGINAL) INK else skin.ink; textSize = size * (if (skin == GameSkin.VINYL) .23f else .27f); typeface = sleeves.font; textAlign = Paint.Align.CENTER }
        canvas.drawText(t.song.year.toString(), 0f, size * 0.095f, text)
        put(canvas, t.artist!!, -size * 0.28f)
        put(canvas, t.title!!, size * 0.28f)
        if (light > 0.01f) { square(r); fill.color = Color.WHITE; fill.alpha = (60 * light).toInt(); canvas.drawRect(box, fill); fill.alpha = 255 }
    }

    /** Nejvýš dva řádky, dlouhý text se zkrátí. */
    private fun lines(value: String, size: Float, face: Typeface): StaticLayout {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (skin == GameSkin.ORIGINAL) INK else skin.ink; textSize = size * 0.11f; typeface = face }
        return StaticLayout.Builder.obtain(value, 0, value.length, p, (size * (if (skin == GameSkin.NEON) .68f else .84f)).toInt()).setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build()
    }

    private fun put(canvas: Canvas, l: StaticLayout, y: Float) {
        canvas.save()
        canvas.translate(-l.width / 2f, y - l.height / 2f)
        l.draw(canvas)
        canvas.restore()
    }

    private companion object {
        const val WAVE = 1.0f // jak dlouho jde světlo stolem
        // Lesk a hrana skleněné palety, výška se nastavuje maticí.
        val GLOSS = LinearGradient(0f, 0f, 0f, 1f, intArrayOf(0x4CFFFFFF, 0x1EFFFFFF, 0x08FFFFFF, 0x02FFFFFF, 0x1CFFFFFF), floatArrayOf(0f, 0.16f, 0.17f, 0.8f, 1f), Shader.TileMode.CLAMP)
        val EDGE = LinearGradient(0f, 0f, 0f, 1f, intArrayOf(0xE0FFFFFF.toInt(), 0x50C8FFF2, 0x30C8FFF2, 0xA0C8FFF2.toInt()), floatArrayOf(0f, 0.2f, 0.75f, 1f), Shader.TileMode.CLAMP)

        // Připravená záře, při kreslení se jen obarví a roztáhne. Kartička zabírá prostředních 0,92 / 1,26 šířky.
        val HALO: Bitmap = Bitmap.createBitmap(160, 160, Bitmap.Config.ALPHA_8).also { b ->
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 16 }
            for (k in 1..12) (58.4f + 1.65f * k).let { r -> Canvas(b).drawRoundRect(80 - r, 80 - r, 80 + r, 80 + r, 1.65f * k, 1.65f * k, p) }
        }

        // Stejné barvy a oblouky jako v karticky/vytvor.py.
        val COLORS = Decade.entries.zip(listOf(0xFFD9C2A0, 0xFFF6C445, 0xFFF7A072, 0xFFF799A8, 0xFFC3A8EA, 0xFF8CC4EC, 0xFF7FD1B9, 0xFFB5D777).map { it.toInt() }).toMap()
        const val PINK = 0xFFF0407E.toInt()
        const val BLUE = 0xFF1E9BE9.toInt()
        const val GOLD = 0xFFF2D33C.toInt()
        const val VIOLET = 0xFF8250B4.toInt()
        const val ORANGE = 0xFFF47145.toInt()
        val ARCS = listOf(PINK to listOf(100f to 205f, 320f to 125f), BLUE to listOf(20f to 150f, 190f to 160f), GOLD to listOf(-60f to 215f, 175f to 95f),
            PINK to listOf(40f to 285f), VIOLET to listOf(-95f to 140f, 65f to 175f), ORANGE to listOf(150f to 250f, 60f to 65f),
            BLUE to listOf(-20f to 200f, 200f to 120f), GOLD to listOf(80f to 170f, 275f to 130f))
    }
}
