package cz.hity.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/** Neprůhledné okno přes Spotify, aby nebyl vidět název skladby. Drží kontext aplikace, ne aktivity. */
@SuppressLint("StaticFieldLeak")
object Cover {
    private var view: View? = null
    private var note: TextView? = null

    fun allowed(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun say(text: String) { note?.text = text }

    fun show(context: Context, replay: () -> Unit) {
        val ctx = context.applicationContext
        hide(ctx)
        val box = column(ctx).apply {
            setBackgroundColor(INK)
            gravity = Gravity.CENTER
            setPadding(ctx.dp(28), ctx.dp(48), ctx.dp(28), ctx.dp(48))
            isClickable = true // dotyk mimo tlačítka nesmí propadnout do Spotify
        }
        box.addView(ctx.label("?", 120f, YELLOW, true).apply { gravity = Gravity.CENTER }, wide(0))
        box.addView(ctx.label("Ve kterém roce skladba vyšla?", 24f, CREAM, true).apply { gravity = Gravity.CENTER }, wide(0))
        note = ctx.label("", 16f, CREAM).apply { gravity = Gravity.CENTER; minLines = 3 }
        box.addView(note, wide(ctx.dp(12)))
        box.addView(ctx.button("Pauza / pokračovat", YELLOW, INK) { Player.toggle(ctx) }, wide(ctx.dp(12)))
        box.addView(ctx.button("Pustit znovu", 0, CREAM, replay), wide(ctx.dp(12)))
        box.addView(ctx.button("Další kartička", CREAM, INK) { back(ctx, true) }, wide(ctx.dp(36)))
        val row = LinearLayout(ctx)
        fun half(gap: Int) = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = gap }
        row.addView(ctx.button("Zobrazit Spotify", 0, CREAM) { hide(ctx) }.apply { textSize = 15f }, half(0))
        row.addView(ctx.button("Zavřít", 0, CREAM) { back(ctx, false) }.apply { textSize = 15f }, half(ctx.dp(12)))
        box.addView(row, wide(ctx.dp(12)))

        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE)
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        ctx.getSystemService(WindowManager::class.java).addView(box, p)
        view = box
    }

    /** Okno zmizí až v MainActivity, aby mezitím nebylo vidět Spotify. */
    private fun back(ctx: Context, scan: Boolean) {
        Player.stop(ctx)
        ctx.startActivity(Intent(ctx, MainActivity::class.java).putExtra(MainActivity.SCAN, scan)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }

    fun hide(ctx: Context) {
        view?.let { ctx.applicationContext.getSystemService(WindowManager::class.java).removeView(it) }
        view = null
        note = null
    }
}
