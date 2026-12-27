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

/** Přehrání skladby v aplikaci Spotify přes běžné odkazy, bez Spotify API. */
object Player {
    private const val SPOTIFY = "com.spotify.music"
    private const val WAIT = 4000L
    private val main = Handler(Looper.getMainLooper())

    fun installed(ctx: Context) = ctx.packageManager.getLaunchIntentForPackage(SPOTIFY) != null

    private fun audio(ctx: Context) = ctx.getSystemService(AudioManager::class.java)

    private fun key(ctx: Context, code: Int) {
        audio(ctx).dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio(ctx).dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    fun toggle(ctx: Context) = key(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)

    fun stop(ctx: Context) {
        main.removeCallbacksAndMessages(null)
        key(ctx, KeyEvent.KEYCODE_MEDIA_PAUSE)
    }

    /** song je null u kartičky, která není v seznamu aplikace. */
    fun play(ctx: Context, id: String, song: Song?) {
        stop(ctx) // předchozí skladba musí ztichnout, jinak nejde poznat, zda hraje nová
        Cover.say("")
        open(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("spotify:track:$id"))
            .putExtra(Intent.EXTRA_REFERRER, Uri.parse("android-app://${ctx.packageName}")))
        main.postDelayed({
            if (audio(ctx).isMusicActive) return@postDelayed
            // Odkaz skladbu jen zobrazil: spustí se vyhledáním podle interpreta a názvu.
            if (song != null) open(ctx, Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
                .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/audio")
                .putExtra(MediaStore.EXTRA_MEDIA_ARTIST, song.artist)
                .putExtra(MediaStore.EXTRA_MEDIA_TITLE, song.title)
                .putExtra(SearchManager.QUERY, "${song.artist} ${song.title}"))
            main.postDelayed({
                if (!audio(ctx).isMusicActive) Cover.say("Skladba se nespustila sama. Tlačítko Zobrazit Spotify odkryje obrazovku se skladbou.")
            }, WAIT)
        }, WAIT)
    }

    private fun open(ctx: Context, intent: Intent) {
        runCatching { ctx.startActivity(intent.setPackage(SPOTIFY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Cover.say("Spotify se nepodařilo otevřít.") }
    }
}
