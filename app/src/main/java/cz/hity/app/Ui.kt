package cz.hity.app

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView

const val INK = 0xFF1B1F3B.toInt()
const val CREAM = 0xFFFFF8EA.toInt()
const val YELLOW = 0xFFF6C445.toInt()
const val GOOD = 0xFF2E9E5B.toInt()
const val BAD = 0xFFD64545.toInt()

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

fun Context.label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
    this.text = text
    textSize = size
    setTextColor(color)
    if (bold) typeface = Typeface.DEFAULT_BOLD
}

fun Context.button(text: String, back: Int, front: Int, onClick: () -> Unit) = Button(this).apply {
    this.text = text
    isAllCaps = false
    textSize = 18f
    typeface = Typeface.DEFAULT_BOLD
    setTextColor(front)
    stateListAnimator = null
    minHeight = dp(56)
    val shape = if (back == 0) glass(0xB81C2238.toInt(), 16) else GradientDrawable().apply { setColor(back); cornerRadius = dp(16).toFloat() }
    background = RippleDrawable(ColorStateList.valueOf(0x33888888), shape, GradientDrawable().apply { setColor(-1); cornerRadius = dp(16).toFloat() })
    setOnClickListener { onClick() }
}

/** Přepínač ve filtru, vybraný je žlutý. */
fun Context.chip(text: String, on: Boolean, off: Int = 0x701C2238, onChange: (Boolean) -> Unit) = CheckBox(this).apply {
    this.text = text
    textSize = 15f
    gravity = Gravity.CENTER
    buttonDrawable = null
    minHeight = dp(48)
    setPadding(dp(4), dp(4), dp(4), dp(4))
    pill(this, off)
    isChecked = on
    setOnCheckedChangeListener { _, c -> onChange(c) }
}

/** Vybraná možnost je žlutá, ostatní skleněné. */
fun Context.pill(view: TextView, off: Int = 0x701C2238) {
    val checked = intArrayOf(android.R.attr.state_checked)
    view.setTextColor(ColorStateList(arrayOf(checked, intArrayOf()), intArrayOf(INK, CREAM)))
    view.background = StateListDrawable().apply { addState(checked, glass(YELLOW, 12)); addState(intArrayOf(), glass(off, 12)) }
}

fun Context.glass(color: Int, radius: Int = 14) = GradientDrawable().apply {
    // Horní část skla je světlejší, jako by na ni dopadalo světlo.
    fun lit(k: Float): Int {
        fun part(shift: Int) = (color shr shift and 255).let { (it + (255 - it) * k).toInt() shl shift }
        return (color and (0xFF shl 24)) or part(16) or part(8) or part(0)
    }
    orientation = GradientDrawable.Orientation.TOP_BOTTOM
    colors = intArrayOf(lit(0.26f), lit(0.05f), color)
    cornerRadius = dp(radius).toFloat()
    setStroke(dp(1), 0x80E4FFFA.toInt())
}

fun share(gap: Int) = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = gap }

fun column(ctx: Context) = LinearLayout(ctx).apply {
    orientation = LinearLayout.VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
}

fun wide(top: Int) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = top }
