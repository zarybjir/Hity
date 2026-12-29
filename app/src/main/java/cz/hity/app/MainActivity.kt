package cz.hity.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

class MainActivity : Activity() {
    private lateinit var note: TextView
    private var after: (() -> Unit)? = null // čeká se na odpověď o oprávnění
    private lateinit var coverText: TextView
    private lateinit var coverButton: Button
    private val list by lazy { Cards.parse(assets.open("skladby.csv").bufferedReader().use { it.readText() }) }
    private val prefs by lazy { getSharedPreferences("nastaveni", MODE_PRIVATE) }
    private val mode get() = Reveal.of(prefs.getString(MODE, null))
    private val game by lazy { round ?: Game().also { round = it } }
    private lateinit var count: TextView
    private lateinit var front: LinearLayout
    private lateinit var rest: LinearLayout
    private lateinit var frame: FrameLayout
    private lateinit var lights: CheckBox
    private val filter get() = Filter(chosen(Origin.entries), chosen(Decade.entries), chosen(Style.entries))

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (prefs.getBoolean(Stage.SCENES, true)) Shaders.prepare(this)
        val box = column(this).apply { setPadding(dp(24), dp(12), dp(24), dp(16)) }
        val more = column(this).apply { setPadding(dp(24), dp(8), dp(24), dp(32)) }
        box.addView(label("Hity", 48f, CREAM, true), wide(0))
        box.addView(label("Hádání roku skladeb", 18f, CREAM), wide(0))
        box.addView(button("Hrát na obrazovce", YELLOW, INK) { offerSound(::choosePlayers) }.apply { textSize = 22f; minHeight = dp(72) }, wide(dp(16)))
        box.addView(button("Hrát bez kartiček", CREAM, INK) { offerSound(::play) }, wide(dp(12)))
        count = label("", 16f, CREAM).apply { gravity = Gravity.CENTER }
        box.addView(count, wide(dp(8)))
        val settings = column(this).apply { visibility = View.GONE }
        val row = LinearLayout(this)
        row.addView(button("Nastavení", 0, CREAM) { settings.visibility = if (settings.visibility == View.GONE) View.VISIBLE else View.GONE }.apply { textSize = 15f }, share(0))
        row.addView(button("Načíst kartičku", 0, CREAM) { scan() }.apply { textSize = 15f }, share(dp(12)))
        box.addView(row, wide(dp(12)))
        more.addView(settings, wide(0))
        settings.addView(label("Bez výběru ve skupině se hraje všechno.", 16f, CREAM), wide(dp(16)))
        chips(settings, "Skladby", Origin.entries, 2)
        chips(settings, "Dekády", Decade.entries, 4)
        chips(settings, "Žánr a nálada", Style.entries, 2)
        settings.addView(label("Přehrávání skladby", 18f, CREAM, true), wide(dp(20)))
        settings.addView(radio(listOf("Celá od začátku", "Úsek ${Player.SECONDS} s, obvykle s refrénem"), if (Player.part(this)) 1 else 0) { Player.part(this, it == 1) }, wide(0))
        settings.addView(label("Bonusy ve hře na obrazovce", 18f, CREAM, true), wide(dp(20)))
        settings.addView(chip("Žetony za interpreta a název", prefs.getBoolean(BONUS, true)) { prefs.edit().putBoolean(BONUS, it).apply() }, wide(dp(8)))
        settings.addView(label(TOKENS, 16f, CREAM), wide(dp(4)))
        settings.addView(label("Zobrazení odpovědi", 18f, CREAM, true), wide(dp(20)))
        settings.addView(radio(Reveal.entries.map { it.label }, mode.ordinal) { prefs.edit().putString(MODE, Reveal.entries[it].name).apply() }, wide(0))
        settings.addView(label("Vizualizace a světla", 18f, CREAM, true), wide(dp(20)))
        lights = chip("Podle hudby", Beat.allowed(this)) { on -> if (on && !Beat.permitted(this)) askLights {} else setLights(on) }
        val shown = chip("Vizualizace", prefs.getBoolean(Stage.SCENES, true)) { prefs.edit().putBoolean(Stage.SCENES, it).apply() }
        settings.addView(LinearLayout(this).apply { addView(shown, share(0)); addView(lights, share(dp(8))) }, wide(dp(8)))
        settings.addView(label(LIGHTS, 16f, CREAM), wide(dp(4)))
        settings.addView(label("Stejná hlasitost skladeb", 18f, CREAM, true), wide(dp(20)))
        settings.addView(label(VOLUME, 16f, CREAM), wide(dp(4)))
        if (Player.hasMusic(this)) settings.addView(button("Otevřít YouTube Music", 0, CREAM) { Player.openMusic(this) }.apply { textSize = 15f }, wide(dp(8)))
        refresh()
        note = label("", 16f, CREAM, true)
        box.addView(note, wide(dp(12)))

        coverText = label("Pro zakrytí názvu skladby je potřeba povolit zobrazení přes ostatní aplikace. " +
            "Pokud systém volbu blokuje: Nastavení, Aplikace, Hity, nabídka se třemi tečkami, Povolit omezená nastavení.", 16f, CREAM)
        coverButton = button("Povolit zakrytí", YELLOW, INK) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        box.addView(coverText, wide(dp(20)))
        box.addView(coverButton, wide(dp(12)))

        more.addView(label("Pravidla", 22f, CREAM, true), wide(dp(24)))
        more.addView(label(RULES, 16f, CREAM), wide(dp(8)))
        more.addView(button("Zkontrolovat aktualizaci", 0, CREAM) { Updater.run(applicationContext) }.apply { textSize = 15f }, wide(dp(32)))
        more.addView(label("Verze ${BuildConfig.VERSION_NAME}", 14f, CREAM), wide(dp(8)))
        front = box
        rest = more
        frame = FrameLayout(this)
        setContentView(FrameLayout(this).apply { addView(Glass(context) { null }); addView(frame) })
        arrange()
        Updater.listener = { t -> runOnUiThread { note.text = t } }
        handle(intent)
    }

    /** Na šířku jsou tlačítka vlevo, nastavení a pravidla vpravo. */
    private fun arrange() {
        listOf(front, rest).forEach { (it.parent as? ViewGroup)?.removeView(it) }
        frame.removeAllViews()
        fun scroll(v: View) = ScrollView(this).apply { addView(v) }
        if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            val row = LinearLayout(this).apply { setPadding(dp(24), dp(12), dp(24), dp(12)) }
            for (v in listOf(front, rest)) row.addView(scroll(v), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
            frame.addView(row)
        } else frame.addView(scroll(column(this).apply { addView(front, wide(0)); addView(rest, wide(0)) }))
    }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        arrange()
    }

    private fun <T : Choice> chosen(all: List<T>) = prefs.getStringSet(FILTER, emptySet())!!.let { on -> all.filter { it.key in on }.toSet() }

    private fun <T : Choice> chips(box: LinearLayout, title: String, all: List<T>, perRow: Int) {
        box.addView(label(title, 18f, CREAM, true), wide(dp(20)))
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

    private fun radio(names: List<String>, on: Int, pick: (Int) -> Unit) = RadioGroup(this).apply {
        names.forEachIndexed { i, name ->
            addView(RadioButton(context).apply {
                id = i + 1; text = name; textSize = 16f; minHeight = dp(48)
                setTextColor(CREAM); buttonTintList = ColorStateList.valueOf(YELLOW)
            }, wide(0))
        }
        check(on + 1)
        setOnCheckedChangeListener { _, id -> pick(id - 1) }
    }

    private fun refresh() {
        val songs = filter.pick(list)
        if (songs.isNotEmpty()) game.songs = songs
        count.text = if (songs.isEmpty()) "Výběru neodpovídá žádná skladba." else "Počet skladeb ve výběru: ${songs.size}"
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        val missing = if (Cover.allowed(this)) View.GONE else View.VISIBLE
        coverText.visibility = missing
        coverButton.visibility = missing
        if (after == null) uncover()
    }

    private fun uncover() {
        // Návrat z odkrytého přehrávače: rozehraná skladba dál čeká na tip.
        val t = table
        if (t != null && !Cover.visible) {
            if (Cover.allowed(this)) show(t) else table = null
        } else if (game.song != null && !Cover.visible) {
            if (Cover.allowed(this)) Cover.game(this, game, mode) else game.close()
        }
    }

    override fun onDestroy() {
        Updater.listener = null
        super.onDestroy()
    }

    private fun handle(intent: Intent) {
        Cover.hide(this)
        if (intent.getBooleanExtra(SCAN, false)) {
            intent.removeExtra(SCAN)
            scan()
        }
        if (intent.getBooleanExtra(SOUND, false)) {
            intent.removeExtra(SOUND)
            askLights {}
        }
    }

    private fun ready(): Boolean {
        val ok = Player.installed(this)
        note.text = if (ok) "" else "V telefonu není nainstalované YouTube Music, YouTube ani Spotify."
        return ok
    }

    private fun play() {
        if (!ready()) return
        if (!Cover.allowed(this)) { note.text = "Hra bez kartiček vyžaduje povolené zakrytí názvu."; return }
        if (filter.pick(list).isEmpty()) { note.text = "Výběru neodpovídá žádná skladba. Změna je možná v nastavení."; return }
        val song = game.next()
        Cover.game(this, game, mode)
        Player.play(applicationContext, song)
    }

    private fun setLights(on: Boolean) {
        prefs.edit().putBoolean(Beat.ON, on).apply()
        lights.isChecked = on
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
        if (table == null && game.song == null) then() else uncover()
    }

    /** Před první hrou nabídne vizualizaci podle hudby, potom už jen v nastavení a v nabídce hry. */
    private fun offerSound(then: () -> Unit) {
        if (prefs.contains(Beat.ON) || !prefs.getBoolean(Stage.SCENES, true) || !ready()) return then()
        AlertDialog.Builder(this).setTitle("Vizualizace podle hudby").setMessage(SOUND_USE)
            .setPositiveButton("Povolit") { _, _ -> askLights(then) }
            .setNegativeButton("Bez zvuku") { _, _ -> setLights(false); then() }.show()
    }

    private fun choosePlayers() {
        if (!ready()) return
        if (!Cover.allowed(this)) { note.text = "Hra na obrazovce vyžaduje povolené zakrytí názvu."; return }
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
    }

    private fun start(players: Int) {
        if (filter.pick(list).size < Table.needs(players)) { note.text = "Výběr obsahuje pro tento počet hráčů málo skladeb. Změna je možná v nastavení."; return }
        note.text = ""
        load { begin(players) }
    }

    /** První kolo začne, až jsou vizualizace připravené, aby se během skladby nic nenačítalo. */
    private fun load(then: () -> Unit) {
        if (!prefs.getBoolean(Stage.SCENES, true)) return then()
        Shaders.prepare(this)
        if (Shaders.ready) return then()
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100; progressTintList = ColorStateList.valueOf(YELLOW) }
        val box = column(this).apply { setPadding(dp(24), dp(16), dp(24), dp(24)); addView(label("Poprvé po instalaci nebo aktualizaci to trvá déle.", 15f, CREAM), wide(0)); addView(bar, wide(dp(16))) }
        val dialog = AlertDialog.Builder(this).setTitle("Načítají se vizualizace").setView(box).setCancelable(false).show()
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
        game.close()
        val t = Table(players, game.deck(), bonus = prefs.getBoolean(BONUS, true))
        table = t
        repeat(players) { game.mark(t.first(it)) }
        game.mark(t.song)
        show(t)
        Player.play(applicationContext, t.song)
    }

    private fun show(t: Table) = game.let { g -> Cover.table(this, t, facing, onTurn = g::mark, onEnd = { table = null }) }

    private fun scan() {
        if (!ready()) return
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { code ->
                val song = Cards.song(code.rawValue.orEmpty(), list)
                if (song == null) note.text = "Kód není kartička s odkazem na skladbu." else play(song)
            }
            .addOnFailureListener { note.text = "Čtečka kódů není připravená (${it.message}). Při prvním použití se stahuje, je potřeba připojení k internetu." }
    }

    private fun play(song: Song) {
        val app = applicationContext
        val start = { Player.play(app, song) }
        if (Cover.allowed(this)) Cover.card(app, song, start)
        start()
    }

    companion object {
        const val SCAN = "scan"
        private const val MODE = "odhaleni"
        private const val FILTER = "vyber"
        private var table: Table? = null
        private var facing = false
        private var round: Game? = null // přežije zavření aktivity, okno nad přehrávačem ji potřebuje
        private const val BONUS = "zetony"
        const val TOKENS = "Hráč řekne interpreta a název nahlas, než kartičku umístí. Po otočení kartičky ostatní klepnutím uznají, co bylo správně. Za každou správnou odpověď je jeden žeton. " +
            "Za ${Table.PRICE} žetony jde skladbu přeskočit přetažením kartičky na koš. Skladba, která se nespustila, se mění zdarma. Změna platí od další hry."
        const val SOUND = "zvuk"
        private const val SOUND_USE = "Vizualizace může reagovat na právě hranou skladbu. Potřebuje k tomu oprávnění k mikrofonu: když telefon nepředá zvuk přehrávače přímo, aplikace během hry poslouchá hudbu z reproduktoru. Zvuk se neukládá ani neodesílá. Bez oprávnění se obraz jen klidně vlní."
        const val LIGHTS = "Vypnutá vizualizace nechá jen barvu stolu. Volba Podle hudby: $SOUND_USE"
        const val VOLUME = "Hlasitost vyrovnává YouTube Music. Zapnutí: Nastavení, Přehrávání, Stálá hlasitost (Consistent volume). " +
            "Názvy se mohou podle verze lišit."
        const val RULES = "Bez kartiček: aplikace pustí náhodnou skladbu. Každý napíše svůj tip na rok na papírek. " +
            "Odpověď se zobrazí podle zvolené možnosti nebo tlačítkem. Bod získává nejbližší tip.\n\nNa obrazovce: až 8 hráčů se střídá u jednoho telefonu nebo tabletu. Každý má svou časovou osu a skrytou kartičku " +
            "do ní vkládá přetažením. Po umístění se kartička otočí. Správně zařazená zůstává, špatná se odloží. Vyhrává první osa s deseti kartičkami. Skladbu přeskočí přetažení kartičky na koš. Se zapnutými bonusy to stojí ${Table.PRICE} žetony, skladba, která se nespustila, se mění zdarma. Na tabletu mohou dva hráči sedět proti sobě, každý má osu na své straně.\n\nS tištěnými kartičkami:\n\n1. Každý hráč nebo tým dostane jednu kartičku a položí ji rokem nahoru. To je začátek jeho časové osy.\n\n" +
            "2. Hráč na tahu načte další kartičku QR kódem, stranu s rokem nikdo nevidí. Pustí se skladba.\n\n" +
            "3. Hráč položí kartičku na místo v časové ose, kam podle něj rokem patří. Potom se otočí.\n\n" +
            "4. Správně zařazená kartička zůstává, špatně zařazená se odloží. Stejný rok může být na kterékoli straně.\n\n" +
            "5. Vyhrává první osa s deseti kartičkami.\n\n" +
            "Těžší varianta: k zařazení je potřeba uhodnout i interpreta a název."
    }
}
