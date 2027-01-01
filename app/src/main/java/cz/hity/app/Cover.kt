package cz.hity.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView

/** Neprůhledné okno přes přehrávač, aby nebyl vidět název skladby. Drží kontext aplikace, ne aktivity. */
@SuppressLint("StaticFieldLeak")
object Cover {
    private const val QUESTION = "Ve kterém roce skladba vyšla?"
    private var view: View? = null
    private var note: TextView? = null
    private val opening = Handler(Looper.getMainLooper())
    private var settled = false

    fun allowed(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun say(text: String) { note?.text = text }

    val visible get() = view != null

    /** Skladba z načtené kartičky, rok je na jejím rubu. */
    fun card(context: Context, song: Song, replay: () -> Unit) {
        val ctx = context.applicationContext
        show(ctx, song, replay)
    }

    private fun show(ctx: Context, song: Song, replay: () -> Unit) {
        hide(ctx)
        val skin = ctx.skin()
        val sign = ctx.label("?", 120f, if (skin == GameSkin.VINYL) skin.paper else skin.accent, true).apply { gravity = Gravity.CENTER }
        val text = ctx.label(QUESTION, 24f, CREAM, true).apply { gravity = Gravity.CENTER; minLines = 2 }
        val state = ctx.label("", 16f, CREAM).apply { gravity = Gravity.CENTER; minLines = 3 }
        note = state
        val info = column(ctx).apply { addView(sign, wide(0)); addView(text, wide(0)); addView(state, wide(ctx.dp(8)))
            background = ctx.glass(if (skin == GameSkin.ORIGINAL) 0xD0070812.toInt() else skin.panel); setPadding(ctx.dp(12), ctx.dp(8), ctx.dp(12), ctx.dp(8)) }
        val controls = column(ctx)
        controls.addView(ctx.button("Pauza / pokračovat", YELLOW, INK) { Player.toggle(ctx) }, wide(0))
        controls.addView(ctx.button("Pustit znovu", 0, CREAM, replay), wide(ctx.dp(12)))
        controls.addView(ctx.button("Další kartička", CREAM, INK) { back(ctx, true) }, wide(ctx.dp(24)))
        val row = LinearLayout(ctx)
        row.addView(ctx.button("Zobrazit přehrávač", 0, CREAM) { Player.front(ctx); hide(ctx) }.apply { textSize = 15f }, share(0))
        row.addView(ctx.button("Zavřít", 0, CREAM) { back(ctx, false) }.apply { textSize = 15f }, share(ctx.dp(12)))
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
        root.addView(Glass(ctx) { song }, FULL, FULL)
        if (skin != GameSkin.ORIGINAL) {
            sign.typeface = skin.font()
            root.addView(View(ctx).apply { setBackgroundColor(skin.paper); alpha = .42f }, FULL, FULL)
        }
        root.addView(box, FULL, FULL)
        onResize(root, ::place)
        attach(ctx, root, ActivityInfo.SCREEN_ORIENTATION_FULL_USER)
    }

    private const val FULL = ViewGroup.LayoutParams.MATCH_PARENT

    /** Rozmístění podle velikosti okna, i po otočení. */
    private fun onResize(root: View, place: (Int, Int) -> Unit) = root.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, or, ob ->
        if (r - l != or - ol || b - t != ob - ot) root.post { if (root.isAttachedToWindow) place(r - l, b - t) }
    }

    /** Hra na zařízení. [facing]: dva hráči sedí proti sobě a sdílejí stůl. onTurn dostane každou skladbu, která začne hrát. */
    fun table(context: Context, table: Table, facing: Boolean, onTurn: (Song) -> Unit, onEnd: () -> Unit, onBad: (Song) -> Unit = {}) {
        val ctx = context.applicationContext
        hide(ctx)
        val root = FrameLayout(ctx).apply { isClickable = true }
        // Kdo je na tahu, body a žetony ukazuje stůl sám. Text se objeví, jen když je co vysvětlit, a zase zmizí.
        val pill = ctx.label("", 14f, CREAM).apply {
            gravity = Gravity.CENTER
            setPadding(ctx.dp(12), ctx.dp(5), ctx.dp(12), ctx.dp(5))
            background = ctx.glass(0xD8080C18.toInt())
            visibility = View.GONE
            val fade = Runnable { visibility = View.GONE }
            doOnText { visibility = if (it.isEmpty()) View.GONE else View.VISIBLE; removeCallbacks(fade); postDelayed(fade, 8000) }
        }
        note = pill
        lateinit var button: Button
        lateinit var again: Button // odveta se stejnými hráči
        lateinit var plain: Drawable // pozadí tlačítka s textem
        val center = LinearLayout(ctx).apply { gravity = Gravity.CENTER; clipChildren = false } // tlačítko dalšího tahu a uznání žetonů
        val guesses = mutableListOf<Pair<Table.Guess, CheckBox>>()
        fun play() = Player.play(ctx, table.song)
        lateinit var board: BoardView
        // Přehrávač se zastaví dřív než fanfára, jinak by po ní sám pokračoval.
        fun hush() { Player.stop(ctx); board.hush() }
        fun end(again: Boolean = false) { hush(); onEnd(); back(ctx, false, if (again) table.players else 0) }
        var theme = ctx.skin()
        fun fill() {
            button.visibility = if (table.phase == Table.Phase.PLACING) View.INVISIBLE else View.VISIBLE
            guesses.forEach { (g, chip) -> chip.isChecked = table.guessed(g); chip.visibility = if (table.phase == Table.Phase.SHOWN) View.VISIBLE else View.GONE }
            // Další tah je jen barva a značka toho, kdo je na řadě, se šipkami. Text zůstává na konci hry.
            val over = table.phase == Table.Phase.OVER
            button.text = if (over) "Ukončit hru" else ""
            again.visibility = if (over) View.VISIBLE else View.GONE
            button.background = when {
                !over -> Mark.Next(if (table.players == 1) null else table.following)
                theme == GameSkin.ORIGINAL -> plain
                else -> GradientDrawable().apply {
                    setColor(theme.paper)
                    cornerRadius = ctx.dp(16).toFloat()
                    setStroke(ctx.dp(3), theme.accent)
                }
            }
            button.setTextColor(if (theme == GameSkin.ORIGINAL) INK else theme.ink)
            button.typeface = theme.font()
            button.contentDescription = if (over) "Ukončit hru, " + (if (table.winners.size > 1) "remíza: " else "vyhrává ") + table.winners.joinToString { Mark.NAMES[it] } else if (table.players == 1) "Další skladba" else "Začít tah, na řadě je ${Mark.NAMES[table.following]}"
            if (over && table.players > 1) button.setCompoundDrawables(null, Mark.Badge(table.winners, true, ctx.dp(if (table.winners.size > 3) 16 else 22)), null, null)
            // Tlačítko je natočené k tomu, kdo je na řadě. Ten také uznává žetony soupeři.
            center.rotation = if (facing && (if (over) table.turn else table.following) == 1) 180f else 0f
            pill.rotation = if (facing && table.turn == 1) 180f else 0f
            root.contentDescription = table.describe()
        }
        // Skladba, která nehrála, se mění zdarma.
        fun price() = if (table.bonus && Player.heard) Table.PRICE else 0
        fun skip(price: Int): Boolean {
            val ok = table.skip(price)
            if (ok) { fill(); onTurn(table.song); play() }
            else say(if (!table.more) "V balíčku už není žádná další skladba." else "Přeskočení stojí ${Table.PRICE} žetony. Vadnou skladbu jde vyměnit v nabídce pod Pauzou.")
            return ok
        }
        board = BoardView(ctx, table, facing, ::price, { skip(price()) }) {
            fill()
            // Klepnutí hned po puštění kartičky by přeskočilo odpověď.
            button.isEnabled = false; again.isEnabled = false
            button.postDelayed({ button.isEnabled = true; again.isEnabled = true }, 800)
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
        plain = button.background
        again = ctx.button("Hrát znovu", 0, CREAM) { end(true) }.apply { background = ctx.glass(0xF01B2440.toInt()); textSize = 15f; minHeight = 0; minimumHeight = 0; setPadding(ctx.dp(6), 0, ctx.dp(6), 0) }
        button.setPadding(ctx.dp(6), ctx.dp(5), ctx.dp(6), ctx.dp(5))
        button.compoundDrawablePadding = ctx.dp(1)
        if (table.bonus) Table.Guess.entries.forEach { g ->
            guesses += g to ctx.chip(g.label, false, 0xE8141A2E.toInt()) { on -> if (on != table.guessed(g)) { table.guess(g); fill() } }
        }
        lateinit var menu: FrameLayout
        val names = mutableListOf<() -> Unit>()
        lateinit var resetMenu: () -> Unit
        fun resume() { resetMenu(); menu.visibility = View.GONE; Player.resume(ctx) }
        val start = ctx.round(false, "Pustit znovu") { board.probe?.quiet(); hush(); play() }
        val pause = ctx.round(true, "Pauza a nabídka") {
            names.forEach { it() } // stav zvuku je potřeba zjistit ještě před pauzou
            board.probe?.quiet()
            hush()
            menu.getChildAt(0).rotation = if (facing && table.turn == 1) 180f else 0f
            menu.visibility = View.VISIBLE
        }
        menu = FrameLayout(ctx).apply {
            setBackgroundColor(0xB0070812.toInt())
            visibility = View.GONE
            setOnClickListener { resume() }
            val list = column(ctx).apply { setPadding(ctx.dp(16), ctx.dp(12), ctx.dp(16), ctx.dp(12)); background = ctx.glass(if (theme == GameSkin.ORIGINAL) 0xF01B1F3B.toInt() else theme.panel); isClickable = true }
            val scroll = ScrollView(ctx)
            fun showPanel(panel: View) {
                scroll.removeAllViews()
                scroll.addView(panel)
                scroll.scrollTo(0, 0)
            }
            resetMenu = { if (list.parent != scroll) showPanel(list) }
            val chooseLook = ctx.button("Vzhled", 0, CREAM) {
                val picker = column(ctx).apply {
                    setPadding(ctx.dp(12), ctx.dp(12), ctx.dp(12), ctx.dp(12))
                    isClickable = true
                    background = ctx.glass(theme.panel)
                    addView(ctx.button("Zpět", 0, CREAM) { resetMenu() }, wide(0))
                    addView(ctx.lookPicker {
                        theme = ctx.skin()
                        list.background = ctx.glass(if (theme == GameSkin.ORIGINAL) 0xF01B1F3B.toInt() else theme.panel)
                        board.changeLook(theme)
                        fill()
                        resetMenu()
                    }, wide(0))
                }
                showPanel(picker)
            }
            val top = LinearLayout(ctx).apply { isBaselineAligned = false }
            top.addView(ctx.button("Pokračovat", YELLOW, INK) { resume() }, share(0).apply { height = ctx.dp(60) })
            // Chybu v odkazu jde často poznat až po otočení, tehdy se skladba jen vyřadí z dalších her.
            top.addView(ctx.button("Vyřadit vadnou skladbu", 0, CREAM) {
                val song = table.song
                menu.visibility = View.GONE
                if (table.phase == Table.Phase.PLACING && skip(0)) board.refresh() else Player.resume(ctx)
                onBad(song)
                say("Skladba se v dalších hrách neobjeví. Vrátit ji jde v nastavení.")
            }.apply { textSize = 15f }, share(ctx.dp(12)).apply { height = ctx.dp(60) })
            list.addView(top, wide(0))
            fun switch(name: () -> String, action: () -> Unit): Button {
                lateinit var b: Button
                b = ctx.button(name(), 0, CREAM) { action(); b.text = name() }
                names += { b.text = name() }
                return b
            }
            val lights = switch({ "Podle hudby: " + board.hearing }) {
                // Poslech jde zapnout jen z otevřené aplikace, stůl se potom sám vrátí.
                if (Beat.allowed(ctx)) { Beat.set(ctx, false); Listening.stop(ctx); board.relight() }
                else ctx.startActivity(Intent(ctx, MainActivity::class.java).putExtra(MainActivity.SOUND, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
            val prefs = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE)
            val scenes = switch({ "Vizualizace: " + if (prefs.getBoolean(Stage.SCENES, true)) "zapnuto" else "vypnuto" }) { prefs.edit().putBoolean(Stage.SCENES, !prefs.getBoolean(Stage.SCENES, true)).apply() }
            val part = switch({ if (Player.part(ctx)) "Hraje se úsek" else "Hraje se celá skladba" }) { Player.part(ctx, !Player.part(ctx)) }
            val turn = switch({ "Poloha: " + if (upright(ctx)) "na výšku" else "na šířku" }) {
                prefs.edit().putBoolean("navysku", !upright(ctx)).apply()
                val p = root.layoutParams as WindowManager.LayoutParams
                p.screenOrientation = position(ctx, facing)
                ctx.getSystemService(WindowManager::class.java).updateViewLayout(root, p)
            }
            val probe = switch({ if (board.probe != null) "Ukončit zkoušku zvuku" else "Zkouška zvuku" }) { board.probe(board.probe == null); pill.visibility = View.GONE; resume() }
            val tune = ctx.button("Testovací skladba", 0, CREAM) { menu.visibility = View.GONE; pill.visibility = View.GONE; board.tune() }
            listOf(chooseLook, scenes, lights, turn, part, probe, tune, ctx.button("Zobrazit přehrávač", 0, CREAM) { Player.front(ctx); hide(ctx) }, ctx.button("Ukončit hru", 0, CREAM) { end() }).chunked(2).forEach { part ->
                val row = LinearLayout(ctx).apply { isBaselineAligned = false }
                part.forEachIndexed { i, b -> b.textSize = 15f; b.minHeight = 0; b.setPadding(ctx.dp(8), 0, ctx.dp(8), 0); row.addView(b, share(if (i == 0) 0 else ctx.dp(12)).apply { height = ctx.dp(52) }) }
                list.addView(row, wide(ctx.dp(8)))
            }
            resetMenu()
            addView(scroll, FrameLayout.LayoutParams(ctx.dp(350), FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }

        fun place(w: Int, h: Int) {
            root.removeAllViews()
            root.addView(board.stage, FULL, FULL)
            root.addView(board, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            val wide = w > h && !facing
            val edge = ctx.dp(if (wide) 40 else 18)
            fun frame(width: Int, gravity: Int, top: Int = 0, bottom: Int = 0) = FrameLayout.LayoutParams(width, FrameLayout.LayoutParams.WRAP_CONTENT, gravity)
                .apply { leftMargin = edge; rightMargin = edge; topMargin = top; bottomMargin = bottom }
            (pill.parent as? ViewGroup)?.removeView(pill)
            // Ovládání je po stranách, střed patří kartičce.
            val round = ctx.dp(64)
            // Na výšku je pod tlačítkem Pustit místo pro koš.
            val level = if (wide) ctx.dp(28) else board.middle.toInt() - if (facing) round / 2 else ctx.dp(56)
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
            center.addView(again, if (flat) LinearLayout.LayoutParams(next, ctx.dp(84)) else LinearLayout.LayoutParams(next, ctx.dp(44)).apply { topMargin = ctx.dp(4) })
            val width = if (flat) FrameLayout.LayoutParams.WRAP_CONTENT else maxOf(next, minOf(ctx.dp(236), w - 2 * (edge + round + ctx.dp(8))))
            val tall = ctx.dp(132)
            root.addView(center, FrameLayout.LayoutParams(width, tall, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = maxOf(ctx.dp(30), board.middle.toInt() - tall / 2) })
            // Sdělení nesmí zakrýt kartičky: na šířku je pod tlačítky, na výšku nad skrytou kartičkou, proti sobě pod ní.
            pill.textSize = if (wide) 13f else 14f
            pill.maxWidth = if (wide) (w - board.card.toInt()) / 2 - edge - ctx.dp(16) else minOf(w - 2 * edge - ctx.dp(20), ctx.dp(if (facing) 560 else 440))
            val wrap = FrameLayout.LayoutParams.WRAP_CONTENT
            root.addView(pill, FrameLayout.LayoutParams(wrap, wrap, (if (wide || facing) Gravity.TOP else Gravity.BOTTOM) or if (wide) Gravity.END else Gravity.CENTER_HORIZONTAL).apply {
                rightMargin = if (wide) edge else 0
                topMargin = if (wide) ctx.dp(96) else if (facing) board.middle.toInt() + board.card.toInt() / 2 + ctx.dp(6) else 0
                if (!wide && !facing) bottomMargin = h - board.middle.toInt() + maxOf(board.card.toInt() / 2, ctx.dp(66)) + ctx.dp(12)
            })
            root.addView(menu, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        fill()
        say(if (table.players == 1) START else "Svítí deska toho, kdo je na tahu. $START")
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

    private const val START = "Svítící dílky jsou body. Kartička se přetáhne do osy, nejstarší rok je vlevo nahoře."

    private fun TextView.doOnText(action: (CharSequence) -> Unit) = addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable) = action(s)
    })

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
            // Okno musí umět získat fokus, jinak nemůže schovat systémové lišty. Klávesnici ale nepoužívá.
            WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE)
        p.screenOrientation = position
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        box.setBackgroundColor(0xFF070812.toInt()) // nic pod oknem nesmí prosvítat ani při otáčení
        p.underBars()
        box.fullscreen()
        ctx.getSystemService(WindowManager::class.java).addView(box, p)
        view = box
        active = true
        settled = false
        Listening.start(ctx)
    }

    /** Stůl je aktivní okno, jen tak může schovat systémové lišty. */
    var active = true
        private set

    /** [on] = false přenechá aktivitu přehrávači pod stolem, stůl ho dál celý zakrývá. */
    fun active(on: Boolean) {
        active = on
        val v = view ?: return
        val p = v.layoutParams as WindowManager.LayoutParams
        val flags = if (on) p.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv() else p.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (flags == p.flags) return
        p.flags = flags
        v.context.getSystemService(WindowManager::class.java).updateViewLayout(v, p)
    }

    /**
     * Přehrávač se smí otevřít až pod hotové okno. Dokud se stůl otáčí na šířku, nezakrývá celou obrazovku a přehrávač by pod ním
     * probliknul. Čeká se, až má okno správnou polohu a chvíli se nemění, nejdéle dvě a půl vteřiny.
     */
    fun covered(action: () -> Unit) {
        opening.removeCallbacksAndMessages(null)
        if (view == null || settled) return action()
        var still = 0; var size = 0 to 0; val limit = SystemClock.uptimeMillis() + 2500
        opening.post(object : Runnable {
            override fun run() {
                val v = view ?: return // hra mezitím skončila
                val now = v.width to v.height
                val right = when ((v.layoutParams as WindowManager.LayoutParams).screenOrientation) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE -> now.first > now.second
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT -> now.second > now.first
                    else -> now.first > 0
                }
                still = if (right && now == size) still + 1 else 0
                size = now
                if (still < 6 && SystemClock.uptimeMillis() < limit) { opening.postDelayed(this, 50); return }
                settled = true
                action()
            }
        })
    }

    /** Okno zmizí až v MainActivity, aby mezitím nebyl vidět přehrávač. */
    private fun back(ctx: Context, scan: Boolean, again: Int = 0) {
        Player.stop(ctx)
        ctx.startActivity(Intent(ctx, MainActivity::class.java).putExtra(MainActivity.SCAN, scan).putExtra(MainActivity.AGAIN, again)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }

    fun hide(ctx: Context) {
        view?.let { ctx.applicationContext.getSystemService(WindowManager::class.java).removeView(it); Listening.stop(ctx) }
        view = null
        opening.removeCallbacksAndMessages(null)
        note = null
    }
}
