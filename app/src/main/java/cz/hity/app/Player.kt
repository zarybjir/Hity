package cz.hity.app

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.KeyEvent

/** Přehrání skladby v jiné aplikaci přes běžné odkazy, bez Spotify API a YouTube API. */
object Player {
    const val MUSIC = "com.google.android.apps.youtube.music"
    const val YOUTUBE = "com.google.android.youtube"
    private const val SPOTIFY = "com.spotify.music"
    private const val WAIT = 6000L
    private const val PART = "usek"
    private const val PREMIUM = "premium"
    const val SECONDS = 45
    private val main = Handler(Looper.getMainLooper())

    /** Skladba na tahu už opravdu hrála. */
    var heard = false
        private set

    /** Přehrávač se pod stolem nerozehrál, dokud nebyl aktivním oknem. Platí do zavření aplikace. */
    private var shy = false

    /** Nainstalované přehrávače, první má přednost. */
    private fun players(ctx: Context) =
        listOf(MUSIC, YOUTUBE, SPOTIFY).filter { ctx.packageManager.getLaunchIntentForPackage(it) != null }

    fun installed(ctx: Context) = players(ctx).isNotEmpty()

    fun hasMusic(ctx: Context) = MUSIC in players(ctx)

    fun hasYoutube(ctx: Context) = players(ctx).any { it != SPOTIFY }

    fun openMusic(ctx: Context) { ctx.packageManager.getLaunchIntentForPackage(MUSIC)?.let { ctx.startActivity(it) } }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nastaveni", Context.MODE_PRIVATE)

    /** Hraje se jen úsek od výrazné části, jinak celá skladba od začátku. */
    fun part(ctx: Context) = prefs(ctx).getBoolean(PART, false)
    fun part(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(PART, on).apply()

    /** S předplatným YouTube Premium hraje přehrávač i minimalizovaný. */
    fun premium(ctx: Context) = prefs(ctx).getBoolean(PREMIUM, false)
    fun premium(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean(PREMIUM, on).apply(); silent = false }

    private var opened = "" // naposledy otevřený přehrávač
    private var minimized = false
    private var silent = false // po minimalizaci ztichl, do změny volby se už neminimalizuje

    /** Pod stůl místo přehrávače přijde aplikace. Přehrávač, který na pozadí nehraje, se vrátí. */
    private fun minimize(ctx: Context) {
        if (minimized || silent || !premium(ctx) || !Cover.visible) return
        minimized = true
        ctx.startActivity(Intent(ctx, MainActivity::class.java).putExtra(MainActivity.UNDER, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION))
        // Systém minimalizovaný přehrávač zastaví třeba až po deseti vteřinách.
        main.postDelayed(object : Runnable {
            var tries = 0; var quiet = 0
            override fun run() {
                quiet = if (audio(ctx).isMusicActive) 0 else quiet + 1
                if (quiet < 3) { if (++tries < 30) main.postDelayed(this, 500); return }
                main.removeCallbacksAndMessages(null)
                silent = true
                front(ctx)
                resume(ctx)
                Cover.say("Přehrávač na pozadí nehraje, zůstává proto otevřený pod stolem. Volbu YouTube Premium jde vypnout v nastavení.")
            }
        }, 1000)
    }

    /** Vrátí minimalizovaný přehrávač na obrazovku. */
    fun front(ctx: Context) {
        if (!minimized) return
        minimized = false
        ctx.packageManager.getLaunchIntentForPackage(opened)?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)) }
    }

    /** Odkaz na skladbu, nebo null, když pro přehrávač chybí ID. Čas začátku umí jen YouTube a YouTube Music. */
    fun link(player: String, song: Song, part: Boolean): String? = when {
        player == SPOTIFY -> song.spotify.ifEmpty { null }?.let { "spotify:track:$it" }
        song.youtube.isEmpty() -> null
        else -> "https://${if (player == MUSIC) "music" else "www"}.youtube.com/watch?v=${song.youtube}" + if (part && song.hook > 0) "&t=${song.hook}" else ""
    }

    /** Pustit skladbu podle názvu umí jen YouTube Music a Spotify. */
    private fun canSearch(player: String, song: Song) = player != YOUTUBE && song.title.isNotEmpty()

    private fun audio(ctx: Context) = ctx.getSystemService(AudioManager::class.java)

    private fun key(ctx: Context, code: Int) {
        audio(ctx).dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio(ctx).dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    fun toggle(ctx: Context) {
        main.removeCallbacksAndMessages(null) // ticho po pauze není chyba, skladba se nesmí pustit znovu
        key(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun stop(ctx: Context) {
        main.removeCallbacksAndMessages(null)
        key(ctx, KeyEvent.KEYCODE_MEDIA_PAUSE)
    }

    fun resume(ctx: Context) {
        key(ctx, KeyEvent.KEYCODE_MEDIA_PLAY)
        watch(ctx)
    }

    /** Čeká, až skladba opravdu hraje. Úsek od té chvíle po čase skončí pauzou. */
    private fun watch(ctx: Context) {
        val check = object : Runnable {
            var tries = 0
            override fun run() {
                if (audio(ctx).isMusicActive) {
                    heard = true
                    if (!Cover.active) { shy = true; Cover.active(true) }
                    main.postDelayed({ minimize(ctx) }, 1000)
                    if (part(ctx)) main.postDelayed({ key(ctx, KeyEvent.KEYCODE_MEDIA_PAUSE) }, SECONDS * 1000L)
                } else if (++tries < 120) main.postDelayed(this, 250)
            }
        }
        main.postDelayed(check, 1000)
    }

    fun play(ctx: Context, song: Song) {
        stop(ctx) // předchozí skladba musí ztichnout, jinak nejde poznat, zda hraje nová
        heard = false
        Cover.say("")
        val player = players(ctx).firstOrNull { link(it, song, false) != null || canSearch(it, song) }
            ?: return Cover.say("Tuto skladbu nejde v nainstalovaných přehrávačích pustit.")
        Cover.covered { launch(ctx, player, song) }
    }

    /** Čas na spuštění skladby se počítá až od otevření přehrávače. */
    private fun launch(ctx: Context, player: String, song: Song) {
        val link = link(player, song, part(ctx))
        Cover.active(!shy)
        if (link == null) search(ctx, player, song) else open(ctx, player, Intent(Intent.ACTION_VIEW, Uri.parse(link))
            .putExtra(Intent.EXTRA_REFERRER, Uri.parse("android-app://${ctx.packageName}")))
        watch(ctx)
        main.postDelayed({
            if (audio(ctx).isMusicActive) return@postDelayed
            Cover.active(false)
            // Odkaz skladbu jen zobrazil: spustí se vyhledáním podle interpreta a názvu.
            if (link != null && canSearch(player, song)) search(ctx, player, song)
            main.postDelayed({
                if (!audio(ctx).isMusicActive) Cover.say("Skladba se nespustila sama. Spustit ji jde ručně po zobrazení přehrávače.")
            }, WAIT)
        }, WAIT)
    }

    private fun search(ctx: Context, player: String, song: Song) {
        open(ctx, player, Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/audio")
            .putExtra(MediaStore.EXTRA_MEDIA_ARTIST, song.artist)
            .putExtra(MediaStore.EXTRA_MEDIA_TITLE, song.title)
            .putExtra(SearchManager.QUERY, "${song.artist} ${song.title}"))
    }

    private fun open(ctx: Context, player: String, intent: Intent) {
        opened = player
        minimized = false
        runCatching { ctx.startActivity(intent.setPackage(player).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)) }
            .onFailure { Cover.say("Přehrávač se nepodařilo otevřít.") }
    }
}
