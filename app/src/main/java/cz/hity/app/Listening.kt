package cz.hity.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log

/** Bez této služby by Android mikrofon ztišil, jakmile se nad hrou otevře přehrávač. Běží jen během hry se zapnutou volbou. */
class Listening : Service() {
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(ID, "Vizualizace podle hudby", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val note = Notification.Builder(this, ID).setSmallIcon(R.drawable.play).setContentTitle("Vizualizace podle hudby")
            .setContentText("Hity poslouchá hranou skladbu. Zvuk se neukládá ani neodesílá.").setContentIntent(open).setOngoing(true).build()
        try {
            if (Build.VERSION.SDK_INT >= 30) startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(1, note)
            running = true
        } catch (e: Exception) {
            Log.w("Hity", "Poslech na pozadí nejde spustit", e)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() { running = false; super.onDestroy() }

    companion object {
        private const val ID = "poslech"
        @Volatile var running = false
            private set

        /** Android ho dovolí spustit, jen dokud je aplikace na obrazovce. */
        fun start(ctx: Context) {
            if (Beat.allowed(ctx)) runCatching { ctx.startService(Intent(ctx, Listening::class.java)) }.onFailure { Log.w("Hity", "Poslech na pozadí nejde spustit", it) }
        }

        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, Listening::class.java)) }
    }
}
