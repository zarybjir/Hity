package cz.hity.app

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

const val INK = 0xFF1B1F3B.toInt()
const val CREAM = 0xFFFFF8EA.toInt()
const val YELLOW = 0xFFF6C445.toInt()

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
    val shape = GradientDrawable().apply { setColor(back); cornerRadius = dp(16).toFloat(); if (back == 0) setStroke(dp(2), front) }
    background = RippleDrawable(ColorStateList.valueOf(0x33888888), shape, GradientDrawable().apply { setColor(-1); cornerRadius = dp(16).toFloat() })
    setOnClickListener { onClick() }
}

fun column(ctx: Context) = LinearLayout(ctx).apply {
    orientation = LinearLayout.VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
}

fun wide(top: Int) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = top }
