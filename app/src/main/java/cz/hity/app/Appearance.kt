package cz.hity.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import kotlin.math.sin

private fun Context.options() = getSharedPreferences("nastaveni", Context.MODE_PRIVATE)
private fun Context.choice() = options().let { LookChoice(it.getString("vzhled", null), it.getString("motivHry", null)) }
fun Context.skin() = choice().active

fun Context.beginLook() {
    val choice = choice()
    choice.begin()
    options().edit().putString("motivHry", choice.active.name).apply()
}

/** Stejná nabídka v nastavení i v okně nad přehrávačem. */
fun Context.lookPicker(changed: () -> Unit): View {
    val choice = choice()
    return column(this).apply {
        fun select(value: GameSkin?) {
            choice.choose(value)
            options().edit().putString("vzhled", value?.name ?: GameSkin.RANDOM)
                .putString("motivHry", choice.active.name).apply()
            changed()
        }
        for (pair in GameSkin.entries.chunked(2)) {
            val row = LinearLayout(context).apply { isBaselineAligned = false }
            pair.forEachIndexed { index, item ->
                val selected = choice.selected == item
                val preview = column(context).apply {
                    isSelected = selected
                    contentDescription = item.title
                    isFocusable = true
                    background = GradientDrawable().apply {
                        setColor(item.paper)
                        cornerRadius = dp(12).toFloat()
                        setStroke(dp(if (selected) 3 else 1), if (selected) YELLOW else SOFT_CREAM)
                    }
                    setPadding(dp(4), dp(4), dp(4), dp(8))
                    addView(SleeveLogo(context, item), LinearLayout.LayoutParams(-1, dp(64)))
                    addView(label((if (selected) "✓ " else "") + item.title, 14f, item.ink, true).apply {
                        gravity = Gravity.CENTER
                    }, wide(0))
                    setOnClickListener { select(item) }
                }
                row.addView(preview, share(if (index == 0) 0 else dp(8)))
            }
            addView(row, wide(dp(8)))
        }
        val random = choice.selected == null
        addView(button(if (random) "✓ Náhodný vzhled" else "Náhodný vzhled",
            if (random) YELLOW else 0, if (random) INK else CREAM) { select(null) }, wide(dp(8)))
        addView(label("Náhodný vzhled se losuje při zahájení nové hry.", 14f, SOFT_CREAM), wide(dp(6)))
    }
}

fun GameSkin.font(): Typeface = when (this) {
    GameSkin.VINYL -> Typeface.create("serif", Typeface.BOLD_ITALIC)
    GameSkin.NEON -> Typeface.create("sans-serif-black", Typeface.ITALIC)
    GameSkin.MINIMAL -> Typeface.create("sans-serif-black", Typeface.NORMAL)
    GameSkin.ORIGINAL -> Typeface.DEFAULT_BOLD
}

/** Obal desky ve vektorové kresbě, stejný pro náhled i hlavní stránku. */
class SleeveLogo(ctx: Context, private val skin: GameSkin) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val font = skin.font()
    init { contentDescription = "Hity" }
    override fun onDraw(c: Canvas) {
        val scale = minOf(width / 210f, height / 120f)
        c.save()
        c.translate(width * .5f, height * .5f)
        c.scale(scale, scale)
        val p = paint
        p.style = Paint.Style.FILL
        when (skin) {
            GameSkin.VINYL, GameSkin.MINIMAL -> {
                val retro = skin == GameSkin.VINYL
                val x = if (retro) 0f else -40f
                p.color = if (retro) skin.ink else 0xffe6e2d9.toInt()
                c.drawCircle(x, 0f, 58f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = .85f
                p.color = if (retro) 0xff424047.toInt() else -1
                for (i in 8..22) c.drawCircle(x, 0f, i * 2.5f, p)
                p.style = Paint.Style.FILL
                p.color = skin.accent
                c.drawCircle(x, 0f, 19f, p)
                if (retro) {
                    c.rotate(-10f)
                    for (i in 0..2) {
                        p.color = when (i) { 0 -> skin.accent; 1 -> YELLOW; else -> skin.second }
                        val y = 31f + 6f * i
                        c.drawRoundRect(-86f, y, 81f - i * 14, y + 6f, 3f, 3f, p)
                    }
                }
            }
            GameSkin.NEON -> {
                for (i in -19..19) {
                    p.color = if (i < 0) skin.second else skin.accent
                    val h = 8f + 27f * sin(i * .57f) * sin(i * .57f)
                    p.alpha = if (i in -12..12) 65 else 175
                    c.drawRoundRect(i * 5f, -h, i * 5f + 3, h, 1f, 1f, p)
                }
                c.rotate(-7f)
                p.color = skin.second
                c.drawRoundRect(-54f, 33f, 51f, 36f, 2f, 2f, p)
            }
            GameSkin.ORIGINAL -> Unit
        }
        p.textAlign = Paint.Align.CENTER
        p.typeface = font
        p.textSize = 74f
        if (skin == GameSkin.VINYL || skin == GameSkin.NEON) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 6f
            p.color = if (skin == GameSkin.VINYL) skin.ink else skin.accent
            c.drawText("Hity", 0f, 20f, p)
        }
        p.style = Paint.Style.FILL
        p.color = if (skin == GameSkin.VINYL) skin.paper else skin.ink
        c.drawText("Hity", 0f, 20f, p)
        c.restore()
    }
}
