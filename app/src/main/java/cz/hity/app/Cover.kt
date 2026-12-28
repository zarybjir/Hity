package cz.hity.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Neprůhledné okno přes přehrávač, aby nebyl vidět název skladby. Drží kontext aplikace, ne aktivity. */
@SuppressLint("StaticFieldLeak")
object Cover {
    private const val QUESTION = "Ve kterém roce skladba vyšla?"
    private var view: View? = null
    private var note: TextView? = null
    private var hint = ""
    private var flip: SensorEventListener? = null
    private val main = Handler(Looper.getMainLooper())

    fun allowed(ctx: Context) = Settings.canDrawOverlays(ctx)

    /** Prázdný text vrátí nápovědu. */
    fun say(text: String) { note?.text = text.ifEmpty { hint } }

    val visible get() = view != null

    /** Skladba z načtené kartičky, rok je na jejím rubu. */
    fun card(context: Context, song: Song, replay: () -> Unit) {
        val ctx = context.applicationContext
        show(ctx, { song }, replay, close = {}) { _, _ -> ctx.button("Další kartička", CREAM, INK) { back(ctx, true) } }
    }

    /** Hra bez kartiček: čeká na tip, odpověď ukáže až po klepnutí. */
    fun game(context: Context, game: Game, mode: Reveal) {
        val ctx = context.applicationContext
        lateinit var reveal: () -> Unit
        fun wait() {
            main.removeCallbacksAndMessages(null)
            if (mode == Reveal.TIMER && !game.revealed) afterPlaying(ctx) { reveal() }
        }
        fun play() { game.song?.let { Player.play(ctx, it); wait() } }
        show(ctx, game::song, ::play, game::close) { sign, text ->
            lateinit var button: Button
            fun fill() {
                val song = game.song ?: return
                sign.text = if (game.revealed) song.year.toString() else "?"
                sign.textSize = if (game.revealed) 88f else 120f
                text.text = if (game.revealed) "${song.artist}\n${song.title}" else QUESTION
                button.text = if (game.revealed) "Další skladba" else "Zobrazit odpověď"
                hint = if (game.revealed) "" else mode.hint
                say("")
            }
            reveal = {
                if (game.song != null && !game.revealed) {
                    main.removeCallbacksAndMessages(null)
                    game.reveal()
                    fill()
                    button.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    // Dvojité klepnutí by odpověď hned přeskočilo.
                    button.isEnabled = false
                    button.postDelayed({ button.isEnabled = true }, 800)
                }
            }
            button = ctx.button("", CREAM, INK) {
                if (game.revealed) { game.next(); fill(); play() } else reveal()
            }
            fill()
            button
        }
        say("")
        wait()
        if (mode == Reveal.FLIP) watchFlip(ctx) { reveal() }
    }

    /** Počítá se až od začátku hraní, načtení skladby trvá různě dlouho. */
    private fun afterPlaying(ctx: Context, action: () -> Unit) {
        val audio = ctx.getSystemService(AudioManager::class.java)
        val check = object : Runnable {
            override fun run() { if (audio.isMusicActive) main.postDelayed(action, 3000) else main.postDelayed(this, 250) }
        }
        main.postDelayed(check, 1500) // předchozí skladba ještě může dohrávat
    }

    private fun watchFlip(ctx: Context, action: () -> Unit) {
        val sensors = ctx.getSystemService(SensorManager::class.java)
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        val detector = Flip()
        flip = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { if (detector.update(e.values[2], e.timestamp / 1_000_000)) action() }
            override fun onAccuracyChanged(s: Sensor, accuracy: Int) {}
        }
        sensors.registerListener(flip, sensor, SensorManager.SENSOR_DELAY_UI, main)
    }

    private fun show(ctx: Context, song: () -> Song?, replay: () -> Unit, close: () -> Unit, mainButton: (TextView, TextView) -> Button) {
        hide(ctx)
        val sign = ctx.label("?", 120f, YELLOW, true).apply { gravity = Gravity.CENTER }
        val text = ctx.label(QUESTION, 24f, CREAM, true).apply { gravity = Gravity.CENTER; minLines = 2 }
        val state = ctx.label("", 16f, CREAM).apply { gravity = Gravity.CENTER; minLines = 3 }
        note = state
        val info = column(ctx).apply { addView(sign, wide(0)); addView(text, wide(0)); addView(state, wide(ctx.dp(8)))
            background = ctx.glass(0xD0070812.toInt()); setPadding(ctx.dp(12), ctx.dp(8), ctx.dp(12), ctx.dp(8)) }
        val controls = column(ctx)
        controls.addView(ctx.button("Pauza / pokračovat", YELLOW, INK) { Player.toggle(ctx) }, wide(0))
        controls.addView(ctx.button("Pustit znovu", 0, CREAM, replay), wide(ctx.dp(12)))
        controls.addView(mainButton(sign, text), wide(ctx.dp(24)))
        val row = LinearLayout(ctx)
        row.addView(ctx.button("Zobrazit přehrávač", 0, CREAM) { hide(ctx) }.apply { textSize = 15f }, share(0))
        row.addView(ctx.button("Zavřít", 0, CREAM) { close(); back(ctx, false) }.apply { textSize = 15f }, share(ctx.dp(12)))
        controls.addView(row, wide(ctx.dp(12)))

        val box = LinearLayout(ctx).apply { gravity = Gravity.CENTER }
        // Na šířku je odpověď vlevo a ovládání vpravo.
        fun place(w: Int, h: Int) {
            val side = w > h
            box.removeAllViews()
            box.orientation = if (side) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            box.setPadding(ctx.dp(if (side) 48 else 28), ctx.dp(24), ctx.dp(if (side) 48 else 28), ctx.dp(24))
            box.addView(info, if (side) share(0) else wide(0))
            box.addView(controls, if (side) share(ctx.dp(32)) else wide(ctx.dp(12)))
        }
        val root = FrameLayout(ctx).apply { isClickable = true } // dotyk mimo tlačítka nesmí propadnout do přehrávače
        root.addView(Glass(ctx, song), FULL, FULL)
        root.addView(box, FULL, FULL)
        onResize(root, ::place)
        attach(ctx, root, ActivityInfo.SCREEN_ORIENTATION_FULL_USER)
    }

    private const val FULL = ViewGroup.LayoutParams.MATCH_PARENT

    /** Rozmístění podle velikosti okna, i po otočení. */
    private fun onResize(root: View, place: (Int, Int) -> Unit) = root.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, or, ob ->
        if (r - l != or - ol || b - t != ob - ot) root.post { if (root.isAttachedToWindow) place(r - l, b - t) }
    }

    /** Hra na obrazovce. [facing]: dva hráči sedí proti sobě a sdílejí stůl. onTurn dostane každou skladbu, která začne hrát. */
    fun table(context: Context, table: Table, facing: Boolean, onTurn: (Song) -> Unit, onEnd: () -> Unit) {
        val ctx = context.applicationContext
        hide(ctx)
        val root = FrameLayout(ctx).apply { isClickable = true }
        val signs = List(if (facing) 2 else 1) { Sign(ctx, if (facing) it else null) }
        val scores = if (facing) emptyList() else List(table.players) {
            ctx.label("", 13f, CREAM, true).apply { gravity = Gravity.CENTER; maxLines = 1; setPadding(0, ctx.dp(5), 0, ctx.dp(5)) }
        }
        lateinit var button: Button
        val center = LinearLayout(ctx).apply { gravity = Gravity.CENTER; clipChildren = false } // tlačítko dalšího tahu a uznání žetonů
        val guesses = mutableListOf<Pair<Table.Guess, CheckBox>>()
        var short = false // víc hráčů se vejde jen s číslem
        fun play() = Player.play(ctx, table.song)
        fun end() { onEnd(); back(ctx, false) }
        fun fill() {
            scores.forEachIndexed { i, s ->
                val on = i == table.turn
                s.text = (if (short) "" else "Hráč ") + "${i + 1}: ${table.score(i)}" + if (table.bonus) " ●${table.tokens(i)}" else ""
                s.contentDescription = "Hráč ${i + 1}, kartičky: ${table.score(i)}" + if (table.bonus) ", žetony: ${table.tokens(i)}" else ""
                s.setTextColor(if (on) INK else CREAM)
                s.background = ctx.glass(if (on) YELLOW else 0xDC191C33.toInt())
            }
            signs.forEach { it.fill(table) }
            signs.first { it.active(table) }.let { note = it.note; hint = it.note.text.toString() }
            button.visibility = if (table.phase == Table.Phase.PLACING) View.INVISIBLE else View.VISIBLE
            guesses.forEach { (g, chip) -> chip.isChecked = table.guessed(g); chip.visibility = if (table.phase == Table.Phase.SHOWN) View.VISIBLE else View.GONE }
            button.text = if (table.phase == Table.Phase.OVER) "Ukončit hru" else if (facing) "Začít tah" else if (table.players == 1) "Další skladba" else "Na tahu bude\nhráč ${table.following + 1}"
            // Tlačítko je natočené k tomu, kdo je na řadě. Ten také uznává žetony soupeři.
            center.rotation = if (facing && (if (table.phase == Table.Phase.OVER) table.turn else table.following) == 1) 180f else 0f
        }
        // Skladba, která nehrála, se mění zdarma.
        fun price() = if (table.bonus && Player.heard) Table.PRICE else 0
        fun skip(price: Int): Boolean {
            val ok = table.skip(price)
            if (ok) { fill(); onTurn(table.song); play() }
            else say(if (!table.more) "V balíčku už není žádná další skladba." else "Přeskočení stojí ${Table.PRICE} žetony. Vadnou skladbu jde vyměnit v nabídce pod Pauzou.")
            return ok
        }
        val board = BoardView(ctx, table, facing, ::price, { skip(price()) }) {
            fill()
            // Klepnutí hned po puštění kartičky by přeskočilo odpověď.
            button.isEnabled = false
            button.postDelayed({ button.isEnabled = true }, 800)
        }
        button = ctx.button("", CREAM, INK) {
            if (table.phase == Table.Phase.OVER) end() else {
                table.next()
                board.refresh()
                fill()
                onTurn(table.song)
                play()
            }
        }
        if (table.bonus) Table.Guess.entries.forEach { g ->
            guesses += g to ctx.chip(g.label, false, 0xE8141A2E.toInt()) { on -> if (on != table.guessed(g)) { table.guess(g); fill() } }
        }
        lateinit var menu: FrameLayout
        val names = mutableListOf<() -> Unit>()
        fun resume() { menu.visibility = View.GONE; Player.resume(ctx) }
        val start = ctx.round(false, "Pustit znovu") { play() }
        val pause = ctx.round(true, "Pauza a nabídka") {
            names.forEach { it() } // stav zvuku je potřeba zjistit ještě před pauzou
            Player.stop(ctx)
            menu.getChildAt(0).rotation = if (facing && table.turn == 1) 180f else 0f
            menu.visibility = View.VISIBLE
        }
        menu = FrameLayout(ctx).apply {
            setBackgroundColor(0xB0070812.toInt())
            visibility = View.GONE
            setOnClickListener { resume() }
            val list = column(ctx).apply { setPadding(ctx.dp(20), ctx.dp(20), ctx.dp(20), ctx.dp(20)); background = ctx.glass(0xF01B1F3B.toInt()); isClickable = true }
            val top = LinearLayout(ctx).apply { isBaselineAligned = false }
            top.addView(ctx.button("Pokračovat", YELLOW, INK) { resume() }, share(0).apply { height = ctx.dp(60) })
            if (table.bonus) {
                val swap = ctx.button("Vyměnit vadnou skladbu", 0, CREAM) { menu.visibility = View.GONE; if (skip(0)) board.refresh() else Player.resume(ctx) }.apply { textSize = 15f }
                top.addView(swap, share(ctx.dp(12)).apply { height = ctx.dp(60) })
                names += { swap.visibility = if (table.phase == Table.Phase.PLACING) View.VISIBLE else View.GONE }
            }
            list.addView(top, wide(0))
            fun switch(name: () -> String, action: () -> Unit): Button {
                lateinit var b: Button
                b = ctx.button(name(), 0, CREAM) { action(); b.text = name() }
                names += { b.text = name() }
                return b
            }
            val lights = switch({ "Podle hudby: " + board.hearing }) { Beat.set(ctx, !Beat.allowed(ctx)); board.relight() }
            val prefs = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE)
            val scenes = switch({ "Vizualizace: " + if (prefs.getBoolean(Glow.SCENES, true)) "zapnuto" else "vypnuto" }) { prefs.edit().putBoolean(Glow.SCENES, !prefs.getBoolean(Glow.SCENES, true)).apply() }
            val part = switch({ if (Player.part(ctx)) "Hraje se úsek" else "Hraje se celá skladba" }) { Player.part(ctx, !Player.part(ctx)) }
            val turn = switch({ "Poloha: " + if (upright(ctx)) "na výšku" else "na šířku" }) {
                prefs.edit().putBoolean("navysku", !upright(ctx)).apply()
                val p = root.layoutParams as WindowManager.LayoutParams
                p.screenOrientation = position(ctx, facing)
                ctx.getSystemService(WindowManager::class.java).updateViewLayout(root, p)
            }
            listOfNotNull(scenes, lights.takeIf { Beat.permitted(ctx) }, turn, part, ctx.button("Zobrazit přehrávač", 0, CREAM) { hide(ctx) }, ctx.button("Ukončit hru", 0, CREAM) { end() }).chunked(2).forEach { part ->
                val row = LinearLayout(ctx).apply { isBaselineAligned = false }
                part.forEachIndexed { i, b -> b.textSize = 15f; row.addView(b, share(if (i == 0) 0 else ctx.dp(12)).apply { height = ctx.dp(64) }) }
                list.addView(row, wide(ctx.dp(12)))
            }
            addView(list, FrameLayout.LayoutParams(ctx.dp(350), FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }

        fun place(w: Int, h: Int) {
            root.removeAllViews()
            (signs.map { it.box } + scores).forEach { (it.parent as? ViewGroup)?.removeView(it) }
            root.addView(board, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            val wide = w > h && !facing
            val edge = ctx.dp(if (wide) 40 else 18)
            fun frame(width: Int, gravity: Int, top: Int = 0, bottom: Int = 0) = FrameLayout.LayoutParams(width, FrameLayout.LayoutParams.WRAP_CONTENT, gravity)
                .apply { leftMargin = edge; rightMargin = edge; topMargin = top; bottomMargin = bottom }
            if (facing) {
                root.addView(signs[0].box, frame(minOf(w - 2 * edge, ctx.dp(520)), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, bottom = ctx.dp(16)))
                root.addView(signs[1].box.apply { rotation = 180f }, frame(minOf(w - 2 * edge, ctx.dp(520)), Gravity.TOP or Gravity.CENTER_HORIZONTAL, top = ctx.dp(16)))
            } else {
                val head = column(ctx)
                short = scores.size > if (wide) 4 else if (table.bonus) 3 else 8
                fill()
                scores.chunked(if (wide && !short) 2 else 4).forEach { part ->
                    val row = LinearLayout(ctx)
                    part.forEachIndexed { i, s -> row.addView(s, share(if (i == 0) 0 else ctx.dp(6))) }
                    if (wide && scores.size > 1) repeat((if (short) 4 else 2) - part.size) { row.addView(View(ctx), share(ctx.dp(6))) }
                    head.addView(row, wide(ctx.dp(6)))
                }
                // Na šířku je odpověď vpravo pod tlačítky, aby nezasahovala do osy.
                if (wide) root.addView(signs[0].box, frame(w * 3 / 10, Gravity.TOP or Gravity.END, top = ctx.dp(84)))
                else head.addView(signs[0].box, wide(ctx.dp(8)))
                root.addView(head, if (wide) frame(w * 3 / 10, Gravity.TOP or Gravity.START, top = ctx.dp(14)) else frame(FrameLayout.LayoutParams.MATCH_PARENT, Gravity.TOP, top = ctx.dp(34)))
            }
            // Ovládání je po stranách, střed patří kartičce.
            val round = ctx.dp(64)
            // Na výšku je pod tlačítkem Pustit místo pro koš.
            val level = if (wide) ctx.dp(16) else board.middle.toInt() - if (facing) round / 2 else ctx.dp(56)
            root.addView(start, frame(round, Gravity.TOP or if (wide) Gravity.END else Gravity.START).apply { height = round; topMargin = level; if (wide) rightMargin = edge + round + ctx.dp(16) })
            root.addView(pause, frame(round, Gravity.TOP or Gravity.END).apply { height = round; topMargin = level })
            // Uznání žetonů je vedle tlačítka, když je místo, jinak nad ním.
            val flat = facing && w > h
            center.removeAllViews()
            guesses.forEach { (_, chip) -> (chip.parent as? ViewGroup)?.removeView(chip) }
            center.orientation = if (flat) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            val next = maxOf(board.card.toInt(), ctx.dp(132))
            fun chipSize(gap: Int) = LinearLayout.LayoutParams(if (flat) ctx.dp(116) else 0, ctx.dp(48), if (flat) 0f else 1f).apply { marginStart = gap }
            if (flat) guesses.firstOrNull()?.let { center.addView(it.second, chipSize(0)) }
            else if (guesses.isNotEmpty()) center.addView(LinearLayout(ctx).apply {
                guesses.forEachIndexed { i, (_, chip) -> addView(chip, chipSize(if (i == 0) 0 else ctx.dp(8))) }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ctx.dp(8) })
            center.addView(button, LinearLayout.LayoutParams(next, ctx.dp(if (flat || guesses.isEmpty()) 84 else 72)).apply { if (flat) { marginStart = ctx.dp(12); marginEnd = ctx.dp(12) } })
            if (flat) guesses.lastOrNull()?.let { center.addView(it.second, chipSize(0)) }
            val width = if (flat) FrameLayout.LayoutParams.WRAP_CONTENT else maxOf(next, minOf(ctx.dp(236), w - 2 * (edge + round + ctx.dp(8))))
            val tall = ctx.dp(132)
            root.addView(center, FrameLayout.LayoutParams(width, tall, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = board.middle.toInt() - tall / 2 })
            root.addView(menu, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        fill()
        root.addView(board)
        onResize(root, ::place)
        attach(ctx, root, position(ctx, facing))
    }

    private fun Context.round(pause: Boolean, name: String, action: () -> Unit) = button("", 0, CREAM, action).apply {
        contentDescription = name
        minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setPadding(0, 0, 0, 0)
        val circle = glass(0xB8141A2E.toInt()).apply { shape = GradientDrawable.OVAL }
        background = LayerDrawable(arrayOf(circle, getDrawable(if (pause) R.drawable.pause else R.drawable.play)))
    }

    /** Stav a odpověď pro jednoho hráče, bez [player] vždy pro hráče na tahu. */
    private class Sign(ctx: Context, private val player: Int?) {
        val title = ctx.label("", 21f, YELLOW, true).apply { gravity = Gravity.CENTER; maxLines = 1 }
        val note = ctx.label("", 14f, CREAM).apply { gravity = Gravity.CENTER; minLines = 2; maxLines = 3 }
        val box = column(ctx).apply {
            addView(title, wide(0)); addView(note, wide(0))
            // Tmavší sklo, aby byl text čitelný i přes vizualizaci.
            setPadding(ctx.dp(8), ctx.dp(2), ctx.dp(8), ctx.dp(4))
            background = ctx.glass(0xC0080C18.toInt())
        }

        fun active(t: Table) = player == null || player == t.turn

        fun fill(t: Table) {
            val name = player?.let { "Hráč ${it + 1} (${t.score(it)}${if (t.bonus) " ●${t.tokens(it)}" else ""}): " } ?: ""
            val song = t.song
            val answer = "${song.year}, ${song.artist}: ${song.title}"
            title.setTextColor(if (active(t) && t.phase == Table.Phase.SHOWN && !t.correct) 0xFFFF9A9A.toInt() else YELLOW)
            title.text = name + when {
                t.phase == Table.Phase.OVER && player != null -> if (t.winners.size > 1) "remíza" else if (player in t.winners) "výhra" else "prohra"
                t.phase == Table.Phase.OVER -> t.winners.let { w -> if (w.size == 1) "Vyhrává hráč ${w[0] + 1}" else "Remíza hráčů " + w.joinToString(", ") { "${it + 1}" } }
                t.phase == Table.Phase.PLACING -> if (player == null) "Na tahu je hráč ${t.turn + 1}" else if (active(t)) "na tahu" else "čeká"
                !active(t) -> "další tah"
                t.correct -> if (player == null) "Správně" else "správně"
                else -> if (player == null) "Špatné místo" else "špatné místo"
            }
            note.text = when {
                t.phase == Table.Phase.PLACING -> if (active(t) && t.first && t.bonus) "Interpret a název se říkají nahlas, než se kartička přetáhne na místo. Nejstarší rok je vlevo nahoře." else if (active(t) && t.first) "Kartička se umístí přetažením. Nejstarší rok je vlevo nahoře, nejnovější vpravo dole." else ""
                t.correct || !active(t) -> answer
                else -> "$answer. Kartička se odkládá."
            }
        }
    }

    private fun upright(ctx: Context) = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE).getBoolean("navysku", false)

    /** Stůl je na šířku i se zamčeným otáčením. Mezi dvěma hráči se nepřeklápí. */
    private fun position(ctx: Context, facing: Boolean) = when {
        upright(ctx) -> if (facing) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        facing -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    private fun attach(ctx: Context, box: View, position: Int) {
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE)
        p.screenOrientation = position
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        ctx.getSystemService(WindowManager::class.java).addView(box, p)
        view = box
    }

    /** Okno zmizí až v MainActivity, aby mezitím nebyl vidět přehrávač. */
    private fun back(ctx: Context, scan: Boolean) {
        Player.stop(ctx)
        ctx.startActivity(Intent(ctx, MainActivity::class.java).putExtra(MainActivity.SCAN, scan)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }

    fun hide(ctx: Context) {
        view?.let { ctx.applicationContext.getSystemService(WindowManager::class.java).removeView(it) }
        view = null
        note = null
        hint = ""
        main.removeCallbacksAndMessages(null)
        flip?.let { ctx.applicationContext.getSystemService(SensorManager::class.java).unregisterListener(it) }
        flip = null
    }
}
