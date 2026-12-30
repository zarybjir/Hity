package cz.hity.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch

/** Kreslené značky v menu. Plocha je 24 × 24 dílků. */
class Pic(private val kind: Kind, private val color: Int) : Drawable() {
    enum class Kind { DEVICE, CARDS, SETTINGS, HELP, BACK, SONGS, PLAY, LIGHT, APP, CLOSE }

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = this@Pic.color; style = Paint.Style.STROKE; strokeWidth = 1.7f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val full = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = this@Pic.color }

    override fun draw(c: Canvas) {
        val side = minOf(bounds.width(), bounds.height()) / 24f
        c.save()
        c.translate(bounds.exactCenterX() - 12 * side, bounds.exactCenterY() - 12 * side)
        c.scale(side, side)
        fun box(l: Float, t: Float, r: Float, b: Float, round: Float, p: Paint = line) = c.drawRoundRect(l, t, r, b, round, round, p)
        fun lines(vararg p: Float) = c.drawLines(p, line)
        when (kind) {
            Kind.DEVICE -> { box(1.5f, 4.5f, 22.5f, 19.5f, 3f); for (x in listOf(5f, 13.5f)) box(x, 9f, x + 5.5f, 15f, 1f, full); lines(12f, 8f, 12f, 16f) }
            Kind.CARDS -> {
                c.save(); c.rotate(-10f, 8f, 13f); box(2.5f, 5f, 13.5f, 16f, 1.6f); c.restore()
                full.color = INK; box(9.5f, 8.5f, 21.5f, 20.5f, 1.6f, full); full.color = color
                box(9.5f, 8.5f, 21.5f, 20.5f, 1.6f)
                for ((x, y) in listOf(12f to 11f, 16.4f to 11f, 12f to 15.4f)) box(x, y, x + 2.6f, y + 2.6f, 0.4f, full)
                box(17.2f, 16.2f, 18.6f, 17.6f, 0.2f, full)
            }
            Kind.SETTINGS -> for ((y, x) in listOf(6f to 15f, 12f to 8f, 18f to 13f)) { lines(3f, y, x - 2.4f, y, x + 2.4f, y, 21f, y); c.drawCircle(x, y, 2.4f, line) }
            Kind.HELP -> { c.drawCircle(12f, 12f, 9.5f, line); c.drawArc(9f, 6.4f, 15f, 12.4f, 180f, 235f, false, line); lines(12f, 12.9f, 12f, 14.2f); c.drawCircle(12f, 17.3f, 1.1f, full) }
            Kind.BACK -> lines(20f, 12f, 4f, 12f, 4f, 12f, 10.5f, 5.5f, 4f, 12f, 10.5f, 18.5f)
            Kind.SONGS -> { lines(9f, 17f, 9f, 5f, 9f, 5f, 19f, 3.5f, 19f, 3.5f, 19f, 15f); c.drawOval(4.4f, 14.6f, 9.8f, 19.4f, full); c.drawOval(14.4f, 12.6f, 19.8f, 17.4f, full) }
            Kind.PLAY -> { c.drawCircle(12f, 12f, 9.5f, line); lines(10f, 8f, 16f, 12f, 16f, 12f, 10f, 16f, 10f, 16f, 10f, 8f) }
            Kind.LIGHT -> for ((i, h) in listOf(3f, 7f, 9.5f, 5f, 8f, 3f).withIndex()) { val x = 3.5f + 3.4f * i; lines(x, 12 - h, x, 12 + h) }
            Kind.CLOSE -> lines(6f, 6f, 18f, 18f, 18f, 6f, 6f, 18f)
            Kind.APP -> { box(6f, 1.5f, 18f, 22.5f, 2.6f); lines(10.5f, 19f, 13.5f, 19f) }
        }
        c.restore()
    }

    override fun setAlpha(alpha: Int) { line.alpha = alpha; full.alpha = alpha }
    override fun setColorFilter(filter: ColorFilter?) { line.colorFilter = filter; full.colorFilter = filter }
    @Deprecated("Vyžaduje ho předek", ReplaceWith("PixelFormat.TRANSLUCENT")) override fun getOpacity() = PixelFormat.TRANSLUCENT
}

const val SOFT_CREAM = 0xFFC9CCDD.toInt()

fun Context.pic(kind: Pic.Kind, color: Int = YELLOW) = ImageView(this).apply { setImageDrawable(Pic(kind, color)); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }

private fun Context.press(back: Drawable, radius: Int) = RippleDrawable(ColorStateList.valueOf(0x44F6C445), back, GradientDrawable().apply { setColor(-1); cornerRadius = dp(radius).toFloat() })

/** Velká volba na úvodní obrazovce. Všechny režimy vypadají stejně. [tall]: značka je nad textem. */
fun Context.mode(kind: Pic.Kind, title: String, text: String, tall: Boolean, onClick: () -> Unit) = LinearLayout(this).apply {
    orientation = if (tall) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
    gravity = if (tall) Gravity.CENTER else Gravity.CENTER_VERTICAL
    val large = resources.configuration.smallestScreenWidthDp >= 600
    minimumHeight = dp(if (large) 230 else if (tall) 168 else 124)
    setPadding(dp(18), dp(14), dp(18), dp(14))
    background = press(glass(0xD0202A52.toInt(), 22).apply { setStroke(dp(2), YELLOW) }, 22)
    val size = dp(if (large) 84 else if (tall) 52 else 60)
    addView(pic(kind), LinearLayout.LayoutParams(size, size))
    val words = column(context).apply {
        addView(label(title, if (large) 30f else 23f, CREAM, true).apply { if (tall) gravity = Gravity.CENTER }, wide(0))
        addView(label(text, if (large) 18f else 15f, SOFT_CREAM).apply { if (tall) gravity = Gravity.CENTER }, wide(dp(2)))
    }
    addView(words, if (tall) wide(dp(10)) else share(dp(18)))
    tap("$title. $text", onClick)
}

/** Menší tlačítko se značkou. */
fun Context.small(kind: Pic.Kind, text: String, onClick: () -> Unit) = LinearLayout(this).apply {
    gravity = Gravity.CENTER
    minimumHeight = dp(56)
    setPadding(dp(8), dp(4), dp(8), dp(4))
    background = press(glass(0xB81C2238.toInt(), 16), 16)
    addView(pic(kind), LinearLayout.LayoutParams(dp(24), dp(24)))
    addView(label(text, 17f, CREAM, true), LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(10) })
    tap(text, onClick)
}

/** Skupina prvků, která se chová a hlásí jako jedno tlačítko. */
private fun View.tap(name: String, onClick: () -> Unit) {
    contentDescription = name
    isFocusable = true
    accessibilityDelegate = object : View.AccessibilityDelegate() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) { super.onInitializeAccessibilityNodeInfo(host, info); info.className = Button::class.java.name }
    }
    setOnClickListener { onClick() }
}

/** Oddíl nastavení nebo nápovědy: skleněný panel s nadpisem. */
fun Context.panel(kind: Pic.Kind, title: String, fill: LinearLayout.() -> Unit) = column(this).apply {
    background = glass(0xC0161B36.toInt(), 20)
    setPadding(dp(16), dp(14), dp(16), dp(16))
    addView(LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(pic(kind), LinearLayout.LayoutParams(dp(24), dp(24)))
        addView(label(title, 20f, CREAM, true), share(dp(12)))
    }, wide(0))
    fill()
}

/** Řádek s vypínačem: název, vysvětlení a stav. Klepnout jde na celý řádek. */
fun Context.toggle(box: LinearLayout, title: String, text: String, on: Boolean, onChange: (Boolean) -> Unit): Switch {
    val switch = Switch(this).apply {
        isChecked = on
        contentDescription = title
        val states = arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(0xFF5A6078.toInt(), YELLOW, SOFT_CREAM))
        trackTintList = ColorStateList(states, intArrayOf(0x40FFFFFF, 0xA0F6C445.toInt(), 0x60FFFFFF))
        setOnCheckedChangeListener { _, c -> onChange(c) }
    }
    val words = column(this).apply {
        addView(label(title, 17f, CREAM, true), wide(0))
        addView(label(text, 14f, SOFT_CREAM), wide(0))
    }
    box.addView(LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(56)
        addView(words, share(0))
        addView(switch, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(12) })
        setOnClickListener { if (switch.isEnabled) switch.toggle() }
    }, wide(dp(10)))
    return switch
}

/** Výběr jedné z možností vedle sebe. */
fun Context.segment(names: List<String>, on: Int, pick: (Int) -> Unit) = RadioGroup(this).apply {
    orientation = LinearLayout.HORIZONTAL
    names.forEachIndexed { i, name ->
        addView(RadioButton(context).apply {
            id = i + 1; text = name; textSize = 15f; minHeight = dp(48); buttonDrawable = null; gravity = Gravity.CENTER
            setPadding(dp(6), 0, dp(6), 0)
            pill(this)
        }, RadioGroup.LayoutParams(0, RadioGroup.LayoutParams.MATCH_PARENT, 1f).apply { if (i > 0) marginStart = dp(8) })
    }
    check(on + 1)
    setOnCheckedChangeListener { _, id -> pick(id - 1) }
}

/** Stejné akce a popisy pro čtečku jako v původním menu. */
fun LinearLayout.styleMode(look: Look, index: Int) {
    val edge = if (index == 0) look.second else look.accent
    val radius = if (look == Look.MINIMAL) 24 else 14
    val dark = look == Look.MINIMAL && index == 0
    val front = if (dark) look.paper else look.ink
    minimumHeight = context.dp(88)
    setPadding(context.dp(14), context.dp(10), context.dp(14), context.dp(10))
    background = context.press(GradientDrawable().apply {
        setColor(if (dark) look.ink else if (look == Look.MINIMAL) look.accent else look.paper)
        cornerRadius = context.dp(radius).toFloat()
        setStroke(context.dp(3), edge)
    }, radius)
    val icon = getChildAt(0) as ImageView
    icon.layoutParams = LinearLayout.LayoutParams(context.dp(40), context.dp(40))
    icon.setImageDrawable(Pic(if (index == 0) Pic.Kind.DEVICE else Pic.Kind.CARDS, if (look == Look.NEON) edge else front))
    val words = getChildAt(1) as LinearLayout
    val title = words.getChildAt(0) as android.widget.TextView
    title.typeface = look.font()
    title.setTextColor(front)
    (words.getChildAt(1) as android.widget.TextView).apply { setTextColor(front); textSize = 14f }
}
