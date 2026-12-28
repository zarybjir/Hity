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
    private const val MUSIC = "com.google.android.apps.youtube.music"
    private const val YOUTUBE = "com.google.android.youtube"
    private const val SPOTIFY = "com.spotify.music"
    private const val WAIT = 6000L
    private val main = Handler(Looper.getMainLooper())

    /** Nainstalované přehrávače, první má přednost. */
    private fun players(ctx: Context) =
        listOf(MUSIC, YOUTUBE, SPOTIFY).filter { ctx.packageManager.getLaunchIntentForPackage(it) != null }

    fun installed(ctx: Context) = players(ctx).isNotEmpty()

    fun hasMusic(ctx: Context) = MUSIC in players(ctx)

    fun openMusic(ctx: Context) { ctx.packageManager.getLaunchIntentForPackage(MUSIC)?.let { ctx.startActivity(it) } }

    /** Odkaz na skladbu, nebo null, když pro přehrávač chybí ID. */
    private fun link(player: String, song: Song) = when {
        player == SPOTIFY -> song.spotify.ifEmpty { null }?.let { "spotify:track:$it" }
        song.youtube.isEmpty() -> null
        player == MUSIC -> "https://music.youtube.com/watch?v=${song.youtube}"
        else -> "https://www.youtube.com/watch?v=${song.youtube}"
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

    fun resume(ctx: Context) = key(ctx, KeyEvent.KEYCODE_MEDIA_PLAY)

    fun play(ctx: Context, song: Song) {
        stop(ctx) // předchozí skladba musí ztichnout, jinak nejde poznat, zda hraje nová
        Cover.say("")
        val player = players(ctx).firstOrNull { link(it, song) != null || canSearch(it, song) }
            ?: return Cover.say("Tuto skladbu nejde v nainstalovaných přehrávačích pustit.")
        val link = link(player, song)
        if (link == null) search(ctx, player, song) else open(ctx, player, Intent(Intent.ACTION_VIEW, Uri.parse(link))
            .putExtra(Intent.EXTRA_REFERRER, Uri.parse("android-app://${ctx.packageName}")))
        main.postDelayed({
            if (audio(ctx).isMusicActive) return@postDelayed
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
        runCatching { ctx.startActivity(intent.setPackage(player).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Cover.say("Přehrávač se nepodařilo otevřít.") }
    }
}
