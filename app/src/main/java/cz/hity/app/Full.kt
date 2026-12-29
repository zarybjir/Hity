package cz.hity.app

import android.app.AlertDialog
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager

/** Celá obrazovka bez systémových lišt. Lišty řídí jen okno, které má fokus, proto se při každém jeho získání schovají znovu. */
fun View.fullscreen() {
    fun hide() {
        if (Build.VERSION.SDK_INT >= 30) windowInsetsController?.let {
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(WindowInsets.Type.systemBars())
        } else @Suppress("DEPRECATION") {
            systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
    }
    addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) {
            v.viewTreeObserver.addOnWindowFocusChangeListener { if (it) hide() }
            hide()
        }
        override fun onViewDetachedFromWindow(v: View) {}
    })
    if (isAttachedToWindow) { viewTreeObserver.addOnWindowFocusChangeListener { if (it) hide() }; hide() }
}

/** Dialog má vlastní okno. Bez tohoto by po dobu otevření lišty vrátil. */
fun AlertDialog.fullscreen() = apply { window?.decorView?.fullscreen() }

/** Okno nad přehrávačem sahá i pod lišty, jinak by u nich byl přehrávač vidět. */
fun WindowManager.LayoutParams.underBars() {
    if (Build.VERSION.SDK_INT >= 30) fitInsetsTypes = 0
}
