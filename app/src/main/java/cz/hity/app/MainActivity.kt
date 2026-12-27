package cz.hity.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

class MainActivity : Activity() {
    private lateinit var note: TextView
    private lateinit var coverText: TextView
    private lateinit var coverButton: Button
    private val songs by lazy { Cards.parse(assets.open("skladby.csv").bufferedReader().use { it.readText() }).associateBy { it.id } }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = column(this).apply { setPadding(dp(24), dp(40), dp(24), dp(32)) }
        box.addView(label("Hity", 56f, INK, true), wide(0))
        box.addView(label("Hádání roku českých skladeb", 18f, INK), wide(0))
        box.addView(button("Načíst kartičku", INK, CREAM) { scan() }.apply { textSize = 22f; minHeight = dp(96) }, wide(dp(32)))
        note = label("", 16f, INK, true)
        box.addView(note, wide(dp(12)))

        coverText = label("Pro zakrytí názvu skladby je potřeba povolit zobrazení přes ostatní aplikace. " +
            "Pokud systém volbu blokuje: Nastavení, Aplikace, Hity, nabídka se třemi tečkami, Povolit omezená nastavení.", 16f, INK)
        coverButton = button("Povolit zakrytí", YELLOW, INK) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        box.addView(coverText, wide(dp(20)))
        box.addView(coverButton, wide(dp(12)))

        box.addView(label("Pravidla", 22f, INK, true), wide(dp(32)))
        box.addView(label(RULES, 16f, INK), wide(dp(8)))
        box.addView(button("Zkontrolovat aktualizaci", 0, INK) { Updater.run(applicationContext) }.apply { textSize = 15f }, wide(dp(32)))
        box.addView(label("Verze ${BuildConfig.VERSION_NAME}", 14f, INK), wide(dp(8)))
        setContentView(ScrollView(this).apply { addView(box) })
        Updater.listener = { t -> runOnUiThread { note.text = t } }
        handle(intent)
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
    }

    private fun scan() {
        if (!Player.installed(this)) { note.text = "V telefonu není nainstalované Spotify."; return }
        note.text = ""
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { code ->
                val id = Cards.trackId(code.rawValue.orEmpty())
                if (id == null) note.text = "Kód není kartička s odkazem na Spotify." else play(id)
            }
            .addOnFailureListener { note.text = "Čtečka kódů není připravená (${it.message}). Při prvním použití se stahuje, je potřeba připojení k internetu." }
    }

    private fun play(id: String) {
        val app = applicationContext
        val start = { Player.play(app, id, songs[id]) }
        if (Cover.allowed(this)) Cover.show(app, start)
        start()
    }

    companion object {
        const val SCAN = "scan"
        const val RULES = "1. Každý hráč nebo tým dostane jednu kartičku a položí ji rokem nahoru. To je začátek jeho časové osy.\n\n" +
            "2. Hráč na tahu načte další kartičku QR kódem, stranu s rokem nikdo nevidí. Pustí se skladba.\n\n" +
            "3. Hráč položí kartičku na místo v časové ose, kam podle něj rokem patří. Potom se otočí.\n\n" +
            "4. Správně zařazená kartička zůstává, špatně zařazená se odloží. Stejný rok může být na kterékoli straně.\n\n" +
            "5. Vyhrává první osa s deseti kartičkami.\n\n" +
            "Těžší varianta: k zařazení je potřeba uhodnout i interpreta a název."
    }
}
