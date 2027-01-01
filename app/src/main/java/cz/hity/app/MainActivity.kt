package cz.hity.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.drawable.InsetDrawable
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

class MainActivity : Activity() {
    private enum class Page { HOME, SETTINGS, HELP }

    private var shownLook = GameSkin.ORIGINAL
    private var page = Page.HOME
    private var after: (() -> Unit)? = null // čeká se na odpověď o oprávnění
    private var message = "" // zůstane i po přechodu na jinou stránku
    private var note: TextView? = null
    private var count: TextView? = null
    private var clear: View? = null
    private var lights: Switch? = null
    private var permit: View? = null
    private lateinit var frame: FrameLayout
    private lateinit var content: FrameLayout
    private val list by lazy { Cards.parse(assets.open("skladby.csv").bufferedReader().use { it.readText() }) }
    private val prefs by lazy { getSharedPreferences("nastaveni", MODE_PRIVATE) }
    private val game by lazy { round ?: applicationContext.getSharedPreferences("nastaveni", MODE_PRIVATE).let { p ->
        Game(heard = p.getStringSet(HEARD, emptySet())!!) { p.edit().putStringSet(HEARD, it).apply() }.also { round = it }
    } }
    /** Vyřazené vadné skladby podle ID videa. S opraveným odkazem se skladba vrátí sama. */
    private val bad get() = prefs.getStringSet(BAD, emptySet())!!
    private val good get() = bad.let { off -> list.filter { it.youtube !in off } }
    private val saved get() = prefs.getString(SAVED, null)
    private var shownSaved: String? = null
    private val filter get() = Filter(chosen(Origin.entries), chosen(Decade.entries), chosen(Style.entries))
    private val landscape get() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (prefs.getBoolean(Stage.SCENES, true)) Shaders.prepare(this)
        page = Page.entries[state?.getInt(PAGE) ?: 0]
        frame = FrameLayout(this).apply { dp(9).let { setPadding(it, it, it, it) } } // obsah nezasahuje na hranu skla
        content = FrameLayout(this).apply { addView(Glass(context) { null }); addView(frame) }
        setContentView(content)
        window.decorView.fullscreen()
        open(page)
        Updater.listener = { t -> runOnUiThread { say(t) } }
        handle(intent)
    }

    override fun onSaveInstanceState(state: Bundle) { super.onSaveInstanceState(state); state.putInt(PAGE, page.ordinal) }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        open(page)
    }

    @Deprecated("Předek ho nahrazuje až od Androidu 13")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (page == Page.HOME) super.onBackPressed() else { message = ""; open(Page.HOME) }
    }

    private fun say(text: String) {
        message = text
        note?.let { it.text = text; it.visibility = if (text.isEmpty()) View.GONE else View.VISIBLE }
    }

    /** Stránka se skládá vždy znovu, stav drží nastavení. */
    private fun open(next: Page) {
        val moved = next != page
        page = next
        shownLook = skin()
        shownSaved = saved
        content.getChildAt(0).visibility = if (shownLook == GameSkin.ORIGINAL) View.VISIBLE else View.GONE
        frame.setBackgroundColor(when {
            shownLook == GameSkin.ORIGINAL -> 0
            next == Page.HOME -> shownLook.paper
            else -> shownLook.panel
        })
        count = null; clear = null; lights = null; permit = null
        note = label("", 16f, CREAM, true).apply { gravity = Gravity.CENTER }
        frame.removeAllViews()
        val view = when (next) {
            Page.HOME -> home()
            Page.SETTINGS -> sub("Nastavení", settings())
            Page.HELP -> sub("Nápověda", help())
        }
        frame.addView(view)
        say(message)
        refresh()
        if (moved) { view.alpha = 0f; view.translationY = dp(16).toFloat(); view.animate().alpha(1f).translationY(0f).setDuration(180) }
    }

    private fun home(): View {
        val side = landscape
        val themed = shownLook != GameSkin.ORIGINAL
        val box = column(this).apply { gravity = Gravity.CENTER; setPadding(dp(16), dp(8), dp(16), dp(8)) }
        val name = if (themed) SleeveLogo(this, shownLook) else column(this).apply {
            for ((text, size, color) in listOf(Triple("Hity", if (side) 44f else 60f, CREAM), Triple("Hádání roku skladeb", 17f, SOFT_CREAM)))
                addView(label(text, size, color, size > 20).apply { if (!side) gravity = Gravity.CENTER }, wide(0))
        }
        val modes = LinearLayout(this).apply { orientation = if (side && !themed) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL }
        listOf(
            mode(Pic.Kind.DEVICE, "Hrát na zařízení", "Pro 1 až ${Table.MAX_PLAYERS} hráčů u jednoho telefonu nebo tabletu", side && !themed, shownLook) { offerSound(::choosePlayers) },
            mode(Pic.Kind.CARDS, "Hrát s kartami", "S vytištěnými kartičkami, skladbu pustí QR kód", side && !themed, shownLook) { offerSound { load { beginLook(); scan() } } },
        ).forEachIndexed { i, v ->
            modes.addView(v, if (side && !themed) LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { if (i > 0) marginStart = dp(16) } else wide(if (i > 0) dp(16) else 0))
        }
        val options = small(Pic.Kind.SETTINGS, "Nastavení") { message = ""; open(Page.SETTINGS) }
        val guide = small(Pic.Kind.HELP, "Nápověda") { message = ""; open(Page.HELP) }
        val close = button("", 0, CREAM) { quit() }.apply {
            contentDescription = "Ukončit hru"; minWidth = 0; minimumWidth = 0; setPadding(0, 0, 0, 0)
            foreground = InsetDrawable(Pic(Pic.Kind.CLOSE, CREAM), dp(14))
        }
        // V rohu je křížek jen tam, kde nezakryje jiné tlačítko, jinak stojí v řadě vedle nápovědy.
        val most = dp(1000) // na velkém tabletu by se volby zbytečně roztáhly
        val room = resources.displayMetrics.widthPixels - most
        val corner = !side || room / 2 >= dp(76)
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        if (themed) {
            val hero = LinearLayout(this).apply {
                orientation = if (side) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            val logoHeight = dp(if (side) 188 else 148)
            hero.addView(name, if (side) share(0).apply { height = logoHeight } else LinearLayout.LayoutParams(-1, logoHeight))
            hero.addView(modes, if (side) share(dp(16)).apply { weight = 1.25f } else wide(dp(12)))
            row.addView(options, share(0)); row.addView(guide, share(dp(10)))
            if (!corner) row.addView(close, LinearLayout.LayoutParams(dp(52), dp(52)).apply { marginStart = dp(10) })
            box.addView(hero, wide(0)); goOn()?.let { box.addView(it, wide(dp(14))) }; box.addView(row, wide(dp(14)))
            note?.setTextColor(shownLook.ink)
        } else if (side) {
            fun own() = LinearLayout.LayoutParams(dp(168), LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(12) }
            row.addView(name, share(0)); row.addView(options, own()); row.addView(guide, own())
            if (!corner) row.addView(close, LinearLayout.LayoutParams(dp(52), dp(52)).apply { marginStart = dp(12) })
            box.addView(row, wide(0)); goOn()?.let { box.addView(it, wide(dp(14))) }; box.addView(modes, wide(dp(if (shownSaved == null) 18 else 14)))
        } else {
            row.addView(options, share(0)); row.addView(guide, share(dp(12)))
            box.addView(name, wide(0)); goOn()?.let { box.addView(it, wide(dp(24))) }; box.addView(modes, wide(dp(if (shownSaved == null) 32 else 16))); box.addView(row, wide(dp(20)))
        }
        count = label("", 15f, SOFT_CREAM).apply { gravity = Gravity.CENTER }
        if (themed) count?.setTextColor(shownLook.ink)
        box.addView(count, wide(dp(14)))
        box.addView(note, wide(dp(10)))
        permit = panel(Pic.Kind.APP, "Zakrytí názvu skladby") {
            addView(label(COVER, 15f, SOFT_CREAM), wide(dp(8)))
            addView(button("Povolit zakrytí", YELLOW, INK) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }, wide(dp(12)))
        }
        box.addView(permit, wide(dp(14)))
        showPermit()
        if (room > 0) box.setPadding(room / 2, dp(16), room / 2, dp(16))
        return FrameLayout(this).apply {
            addView(ScrollView(context).apply { isFillViewport = true; addView(box) })
            if (corner) addView(close, FrameLayout.LayoutParams(dp(52), dp(52), Gravity.TOP or Gravity.END).apply { setMargins(dp(12), dp(12), dp(12), dp(12)) })
        }
    }

    /** Tlačítko pro návrat k rozehrané hře, bez ní null. */
    private fun goOn(): View? {
        val t = shownSaved?.let(::restore) ?: return null
        val plain = shownLook == GameSkin.ORIGINAL
        val who = when (t.players) { 1 -> "1 hráč"; in 2..4 -> "${t.players} hráči"; else -> "${t.players} hráčů" }
        return button("Pokračovat ve hře: $who", if (plain) YELLOW else shownLook.ink, if (plain) INK else shownLook.paper) { offerSound(::resumeGame) }
    }

    private fun restore(text: String) = Table.load(text, list.associateBy { it.youtube })

    /** Zavře celou aplikaci i s hudbou, kterou pustila. */
    private fun quit() {
        if (Player.heard) Player.stop(this)
        Listening.stop(this)
        finishAndRemoveTask()
    }

    /** Samostatná stránka s návratem. Na šířku jsou oddíly ve dvou sloupcích. */
    private fun sub(title: String, parts: List<List<View>>): View {
        val head = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(8))
            addView(button("", 0, CREAM) { @Suppress("DEPRECATION") onBackPressed() }.apply {
                contentDescription = "Zpět"; minWidth = 0; minimumWidth = 0; setPadding(0, 0, 0, 0)
                foreground = Pic(Pic.Kind.BACK, YELLOW).let { InsetDrawable(it, dp(14)) }
            }, LinearLayout.LayoutParams(dp(52), dp(52)))
            addView(label(title, 28f, CREAM, true), share(dp(16)))
        }
        val body = LinearLayout(this).apply { orientation = if (landscape) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(12), dp(16)) }
        parts.forEachIndexed { i, part ->
            val col = column(this)
            part.forEach { col.addView(it, wide(dp(12))) }
            body.addView(col, if (landscape) share(if (i > 0) dp(14) else 0) else wide(0))
        }
        return column(this).apply {
            addView(head, wide(0))
            addView(ScrollView(context).apply { addView(body) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        }
    }

    private fun settings() = listOf(
        listOf(panel(Pic.Kind.SONGS, "Výběr skladeb") {
            addView(label("Platí pro hru na zařízení. Skupina bez výběru znamená všechno.", 14f, SOFT_CREAM), wide(dp(6)))
            chips(this, "Původ", Origin.entries, 2)
            chips(this, "Dekády", Decade.entries, if (resources.configuration.fontScale > 1.1f) 2 else 4)
            chips(this, "Žánr a nálada", Style.entries, 2)
            count = label("", 16f, YELLOW, true)
            clear = button("Zrušit výběr", 0, CREAM) { prefs.edit().remove(FILTER).apply(); message = ""; open(page) }.apply { textSize = 15f; minHeight = dp(48) }
            addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; minimumHeight = dp(48); addView(count, share(0)); addView(clear) }, wide(dp(14)))
        }) + listOfNotNull(dropped()),
        listOf(panel(Pic.Kind.SETTINGS, "Vzhled") {
            addView(lookPicker { open(page) }, wide(dp(4)))
        }, panel(Pic.Kind.PLAY, "Hra") {
            addView(label("Přehrávaná část", 17f, CREAM, true), wide(dp(10)))
            addView(segment(listOf("Celá skladba", "Úsek ${Player.SECONDS} s"), if (Player.part(context)) 1 else 0) { Player.part(context, it == 1) }, wide(dp(8)))
            addView(label("Úsek obvykle obsahuje refrén.", 14f, SOFT_CREAM), wide(dp(6)))
            if (Player.hasYoutube(context)) toggle(this, "YouTube Premium", "Po spuštění skladby se přehrávač minimalizuje a hraje na pozadí. Bez předplatného by ztichl.", Player.premium(context)) { Player.premium(context, it) }
            toggle(this, "Žetony", "Bonus za interpreta a název ve hře na zařízení. Platí od další hry.", prefs.getBoolean(BONUS, true)) { prefs.edit().putBoolean(BONUS, it).apply() }
        }, panel(Pic.Kind.LIGHT, "Vizualizace") {
            toggle(this, "Obraz pod sklem", "Bez něj zůstane jen barva stolu.", prefs.getBoolean(Stage.SCENES, true)) {
                prefs.edit().putBoolean(Stage.SCENES, it).apply()
                if (it) Shaders.prepare(context)
            }
            lights = toggle(this, "Podle hudby", "Obraz reaguje na hranou skladbu. Vyžaduje oprávnění k mikrofonu.", Beat.allowed(context)) { on ->
                if (on && !Beat.permitted(context)) askLights {} else setLights(on)
            }
        }, panel(Pic.Kind.APP, "Aplikace") {
            if (Player.hasMusic(context)) {
                addView(label("Hlasitost skladeb vyrovnává YouTube Music, postup je v nápovědě.", 14f, SOFT_CREAM), wide(dp(8)))
                addView(button("Otevřít YouTube Music", 0, CREAM) { Player.openMusic(context) }.apply { textSize = 15f; minHeight = dp(48) }, wide(dp(8)))
            }
            addView(button("Zkontrolovat aktualizaci", 0, CREAM) { Updater.run(applicationContext) }.apply { textSize = 15f; minHeight = dp(48) }, wide(dp(10)))
            addView(note, wide(dp(8)))
            addView(label("Verze ${BuildConfig.VERSION_NAME}", 14f, SOFT_CREAM).apply { gravity = Gravity.CENTER }, wide(dp(8)))
        }),
    )

    /** Seznam vyřazených skladeb s návratem do hry, prázdný se neukazuje. */
    private fun dropped(): View? {
        val songs = bad.let { off -> list.filter { it.youtube in off } }.ifEmpty { return null }
        return panel(Pic.Kind.CLOSE, "Vyřazené skladby") {
            addView(label("Ve hře na zařízení se neobjeví. Vyřazují se v nabídce pod Pauzou.", 14f, SOFT_CREAM), wide(dp(6)))
            songs.forEach { s ->
                addView(LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(label("${s.artist}: ${s.title}", 15f, CREAM), share(0))
                    addView(button("Vrátit", 0, CREAM) { prefs.edit().putStringSet(BAD, bad - s.youtube).apply(); open(page) }.apply { textSize = 15f; minHeight = dp(48) })
                }, wide(dp(8)))
            }
            addView(button("Sdílet seznam", 0, CREAM) {
                val text = songs.joinToString("\n") { "${it.artist}: ${it.title} https://youtu.be/${it.youtube}" }
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Sdílet seznam"))
            }.apply { textSize = 15f; minHeight = dp(48) }, wide(dp(10)))
        }
    }

    private fun help(): List<List<View>> {
        fun part(kind: Pic.Kind, title: String, vararg lines: String, steps: Boolean = false) = panel(kind, title) {
            lines.forEachIndexed { i, line ->
                addView(LinearLayout(context).apply {
                    if (steps) addView(label("${i + 1}", 16f, YELLOW, true), LinearLayout.LayoutParams(dp(26), LinearLayout.LayoutParams.WRAP_CONTENT))
                    addView(label(line, 16f, CREAM), share(0))
                }, wide(dp(10)))
            }
        }
        return listOf(
            listOf(
                part(Pic.Kind.DEVICE, "Hrát na zařízení", steps = true, lines = arrayOf(
                    "Hráči se střídají u jednoho telefonu nebo tabletu. Každý má svou časovou osu.",
                    "Hraje skladba a uprostřed leží skrytá kartička. Hráč na tahu ji přetáhne do své osy tam, kam podle něj rokem patří.",
                    "Kartička se otočí. Správně zařazená zůstává, špatně zařazená se odloží. Stejný rok může být na kterékoli straně.",
                    "Vyhrává první osa s deseti kartičkami.",
                )),
                part(Pic.Kind.PLAY, "Žetony a přeskočení",
                    "Hráč řekne interpreta a název nahlas, než kartičku umístí. Po otočení ostatní klepnutím uznají, co bylo správně. Za každou správnou odpověď je jeden žeton.",
                    "Skladbu přeskočí přetažení kartičky na koš. Se zapnutými žetony to stojí ${Table.PRICE} žetony. Skladba, která se nespustila, se mění zdarma.",
                    "Na tabletu mohou dva hráči sedět proti sobě, každý má osu na své straně.",
                    "Přerušená hra se uloží a v hlavním menu na ni jde navázat. Skladby, které už zazněly, přijdou na řadu znovu až po vyčerpání výběru.",
                    "Když hraje jiná píseň nebo odkaz nefunguje, skladbu vyřadí tlačítko v nabídce pod Pauzou."),
            ),
            listOf(
                part(Pic.Kind.CARDS, "Hrát s kartami", steps = true, lines = arrayOf(
                    "Každý hráč nebo tým dostane jednu kartičku a položí ji rokem nahoru. To je začátek jeho časové osy.",
                    "Hráč na tahu načte další kartičku QR kódem. Stranu s rokem nikdo nevidí. Pustí se skladba.",
                    "Hráč položí kartičku na místo v ose, kam podle něj rokem patří. Potom ji otočí.",
                    "Správně zařazená kartička zůstává, špatně zařazená se odloží. Vyhrává první osa s deseti kartičkami.",
                    "Těžší varianta: k zařazení je potřeba uhodnout i interpreta a název.",
                )),
                part(Pic.Kind.LIGHT, "Vizualizace podle hudby", SOUND_USE),
                part(Pic.Kind.SONGS, "Stejná hlasitost skladeb", VOLUME),
                part(Pic.Kind.APP, "Zakrytí názvu skladby", COVER),
            ),
        )
    }

    private fun showPermit() { permit?.visibility = if (Cover.allowed(this)) View.GONE else View.VISIBLE }

    private fun <T : Choice> chosen(all: List<T>) = prefs.getStringSet(FILTER, emptySet())!!.let { on -> all.filter { it.key in on }.toSet() }

    private fun <T : Choice> chips(box: LinearLayout, title: String, all: List<T>, perRow: Int) {
        box.addView(label(title, 17f, CREAM, true), wide(dp(14)))
        val on = chosen(all)
        all.chunked(perRow).forEach { part ->
            val row = LinearLayout(this)
            part.forEachIndexed { i, c ->
                row.addView(chip(c.label, c in on) { checked ->
                    val keys = prefs.getStringSet(FILTER, emptySet())!!
                    prefs.edit().putStringSet(FILTER, if (checked) keys + c.key else keys - c.key).apply()
                    refresh()
                }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { if (i > 0) marginStart = dp(8) })
            }
            box.addView(row, wide(dp(8)))
        }
    }

    private fun refresh() {
        val songs = filter.pick(good); val all = filter == Filter()
        if (songs.isNotEmpty()) game.songs = songs
        clear?.visibility = if (all) View.GONE else View.VISIBLE
        count?.text = if (songs.isEmpty()) "Výběru neodpovídá žádná skladba." else if (all) "Všechny skladby: ${songs.size}" else "Ve výběru: ${songs.size} z ${list.size} skladeb"
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        if (skin() != shownLook || saved != shownSaved) open(page)
        showPermit()
        content.visibility = if (Cover.visible) View.INVISIBLE else View.VISIBLE // pod stolem se nic nekreslí
        if (after == null) uncover()
    }

    private fun uncover() {
        // Návrat z odkrytého přehrávače: rozehraná skladba dál čeká na tip.
        val t = table
        if (t != null && !Cover.visible) {
            if (Cover.allowed(this)) show(t) else table = null
        }
    }

    override fun onDestroy() {
        Updater.listener = null
        super.onDestroy()
    }

    private fun handle(intent: Intent) {
        if (intent.getBooleanExtra(UNDER, false)) return // jen vystřídala přehrávač pod stolem
        Cover.hide(this)
        if (intent.getBooleanExtra(SCAN, false)) {
            intent.removeExtra(SCAN)
            open(Page.HOME)
            scan()
        }
        val again = intent.getIntExtra(AGAIN, 0)
        if (again > 0) {
            intent.removeExtra(AGAIN)
            open(Page.HOME)
            start(again)
        }
        if (intent.getBooleanExtra(SOUND, false)) {
            intent.removeExtra(SOUND)
            askLights {}
        }
    }

    private fun ready(): Boolean {
        val ok = Player.installed(this)
        say(if (ok) "" else "V telefonu není nainstalované YouTube Music, YouTube ani Spotify.")
        return ok
    }

    private fun setLights(on: Boolean) {
        prefs.edit().putBoolean(Beat.ON, on).apply()
        lights?.isChecked = on
    }

    /** [then] pokračuje po odpovědi. Do té doby se stůl nevrací, zakryl by systémový dotaz. */
    private fun askLights(then: () -> Unit) {
        after = then
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        setLights(Beat.permitted(this))
        val then = after ?: return
        after = null
        if (table == null) then() else uncover()
    }

    /** Před první hrou nabídne vizualizaci podle hudby, potom už jen v nastavení a v nabídce hry. */
    private fun offerSound(then: () -> Unit) {
        if (prefs.contains(Beat.ON) || !prefs.getBoolean(Stage.SCENES, true) || !ready()) return then()
        AlertDialog.Builder(this).setTitle("Vizualizace podle hudby").setMessage(SOUND_USE)
            .setPositiveButton("Povolit") { _, _ -> askLights(then) }
            .setNegativeButton("Bez zvuku") { _, _ -> setLights(false); then() }.show().fullscreen()
    }

    private fun choosePlayers() {
        if (!ready()) return
        if (!Cover.allowed(this)) { say("Hra na zařízení vyžaduje povolené zakrytí názvu."); return }
        val box = column(this).apply { setPadding(dp(20), dp(12), dp(20), dp(20)) }
        val dialog = AlertDialog.Builder(this).setTitle("Počet hráčů").setView(box).create()
        fun choose(players: Int, opposite: Boolean) { dialog.dismiss(); facing = opposite; start(players) }
        (1..Table.MAX_PLAYERS).chunked(4).forEach { part ->
            val row = LinearLayout(this)
            part.forEachIndexed { i, n -> row.addView(button("$n", 0, CREAM) { choose(n, false) }.apply { minWidth = 0; minimumWidth = 0 }, share(if (i == 0) 0 else dp(10))) }
            box.addView(row, wide(dp(10)))
        }
        if (resources.configuration.smallestScreenWidthDp >= 600) box.addView(button("2 hráči proti sobě", YELLOW, INK) { choose(2, true) }, wide(dp(10)))
        dialog.show()
        dialog.fullscreen()
    }

    private fun start(players: Int) {
        if (filter.pick(good).size < Table.needs(players)) { say("Výběr obsahuje pro tento počet hráčů málo skladeb. Změna je možná v nastavení."); return }
        say("")
        load { begin(players) }
    }

    /** První kolo začne, až jsou vizualizace připravené, aby se během skladby nic nenačítalo. */
    private fun load(then: () -> Unit) {
        if (!prefs.getBoolean(Stage.SCENES, true)) return then()
        Shaders.prepare(this)
        if (Shaders.ready) return then()
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100; progressTintList = ColorStateList.valueOf(YELLOW) }
        val box = column(this).apply { setPadding(dp(24), dp(16), dp(24), dp(24)); addView(label("Poprvé po instalaci nebo aktualizaci to trvá déle.", 15f, CREAM), wide(0)); addView(bar, wide(dp(16))) }
        val dialog = AlertDialog.Builder(this).setTitle("Načítají se vizualizace").setView(box).setCancelable(false).show().fullscreen()
        val limit = SystemClock.uptimeMillis() + 40_000
        bar.post(object : Runnable {
            override fun run() {
                if (isDestroyed) return
                bar.progress = (100 * Shaders.progress).toInt()
                if (!Shaders.ready && SystemClock.uptimeMillis() < limit) { bar.postDelayed(this, 60); return }
                dialog.dismiss()
                if (!isFinishing) then()
            }
        })
    }

    private fun begin(players: Int) {
        beginLook()
        val t = Table(players, game.deck(), bonus = prefs.getBoolean(BONUS, true))
        table = t
        repeat(players) { game.mark(t.first(it)) }
        game.mark(t.song)
        keep(t)
        show(t)
        Player.play(applicationContext, t.song)
    }

    private fun resumeGame() {
        if (!ready()) return
        if (!Cover.allowed(this)) { say("Hra na zařízení vyžaduje povolené zakrytí názvu."); return }
        val t = saved?.let(::restore) ?: return
        say("")
        load {
            facing = prefs.getBoolean(SAVED_FACING, false)
            table = t
            keep(t)
            show(t)
            if (t.phase == Table.Phase.PLACING) Player.play(applicationContext, t.song)
        }
    }

    /** Ukládá hru po každé změně, aby přežila zavření aplikace. Dohraná se zapomene. */
    private fun keep(t: Table) {
        val p = applicationContext.getSharedPreferences("nastaveni", MODE_PRIVATE); val opposite = facing
        t.changed = {
            if (t.phase == Table.Phase.OVER) p.edit().remove(SAVED).apply() else p.edit().putString(SAVED, t.save()).putBoolean(SAVED_FACING, opposite).apply()
        }
        t.changed()
    }

    private fun show(t: Table) {
        val g = game; val p = applicationContext.getSharedPreferences("nastaveni", MODE_PRIVATE)
        Cover.table(this, t, facing, onTurn = g::mark, onEnd = { table = null }, onBad = { p.edit().putStringSet(BAD, p.getStringSet(BAD, emptySet())!! + it.youtube).apply() })
    }

    private fun scan() {
        if (!ready()) return
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { code ->
                val song = Cards.song(code.rawValue.orEmpty(), list)
                if (song == null) say("Kód není kartička s odkazem na skladbu.") else play(song)
            }
            .addOnFailureListener { say("Čtečka kódů není připravená (${it.message}). Při prvním použití se stahuje, je potřeba připojení k internetu.") }
    }

    private fun play(song: Song) {
        val app = applicationContext
        val start = { Player.play(app, song) }
        if (Cover.allowed(this)) Cover.card(app, song, start)
        start()
    }

    companion object {
        const val SCAN = "scan"
        const val AGAIN = "znovu"
        private const val HEARD = "hralo"
        private const val BAD = "vadne"
        private const val SAVED = "hra"
        private const val SAVED_FACING = "hraNaproti"
        const val UNDER = "podStolem"
        private const val PAGE = "stranka"
        private const val FILTER = "vyber"
        private var table: Table? = null
        private var facing = false
        private var round: Game? = null // přežije zavření aktivity, okno nad přehrávačem ji potřebuje
        private const val BONUS = "zetony"
        const val SOUND = "zvuk"
        private const val SOUND_USE = "Vizualizace může reagovat na právě hranou skladbu. Potřebuje k tomu oprávnění k mikrofonu: když telefon nepředá zvuk přehrávače přímo, aplikace během hry poslouchá hudbu z reproduktoru. Zvuk se neukládá ani neodesílá. Bez oprávnění se obraz jen klidně vlní."
        private const val VOLUME = "Hlasitost vyrovnává YouTube Music. Zapnutí: Nastavení, Přehrávání, Stálá hlasitost (Consistent volume). " +
            "Názvy se mohou podle verze lišit."
        private const val COVER = "Pro zakrytí názvu skladby je potřeba povolit zobrazení přes ostatní aplikace. " +
            "Pokud systém volbu blokuje: Nastavení, Aplikace, Hity, nabídka se třemi tečkami, Povolit omezená nastavení."
    }
}
