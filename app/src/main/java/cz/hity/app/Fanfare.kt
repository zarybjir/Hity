package cz.hity.app

/** Jedna raketa. [at] je okamžik výbuchu v sekundách, [x] a [y] místo v podílu stolu, [size] poloměr v podílu výšky. */
class Shell(val at: Float, val x: Float, val y: Float, val size: Float, val kind: Kind, val tint: Int) {
    enum class Kind { SPHERE, WILLOW, RING, CRACKLE, MARK, MINE }
}

/**
 * Doby fanfáry pro vítěze. Zvuk `res/raw/fanfara.ogg` skládá `zvuk/fanfara.py` z nahrávek skutečných žesťů a bicích.
 * Rakety vybuchují na jeho doby a skript bere rány ze stejného seznamu [shells], po změně je potřeba zvuk složit znovu.
 */
object Fanfare {
    private const val BEAT = 0.44f
    /** Hlavní úder, ve kterém se objeví značka vítěze. */
    const val PEAK = 16 * BEAT
    const val LENGTH = 12.6f
    /** Značka vítěze je po obou stranách, uprostřed bývá tlačítko a kartička. */
    const val SIDE = 0.2f

    val shells: List<Shell> = buildList {
        fun add(beat: Float, x: Float, y: Float, size: Float, kind: Shell.Kind, tint: Int) = add(Shell(beat * BEAT, x, y, size, kind, tint))
        val s = Shell.Kind.SPHERE; val w = Shell.Kind.WILLOW; val r = Shell.Kind.RING; val c = Shell.Kind.CRACKLE; val m = Shell.Kind.MINE
        add(0.05f, 0.04f, 1f, 0.62f, m, 1); add(0.05f, 0.96f, 1f, 0.62f, m, 1)
        add(2f, 0.24f, 0.30f, 0.30f, s, 0); add(3f, 0.77f, 0.26f, 0.30f, s, 2)
        add(4f, 0.50f, 0.20f, 0.26f, r, 1); add(5f, 0.13f, 0.42f, 0.32f, c, 0); add(6f, 0.87f, 0.40f, 0.32f, c, 0); add(7f, 0.36f, 0.24f, 0.30f, s, 3)
        add(8f, 0.66f, 0.30f, 0.30f, r, 0); add(9f, 0.20f, 0.24f, 0.36f, w, 1); add(10f, 0.82f, 0.24f, 0.30f, s, 0); add(11f, 0.42f, 0.34f, 0.34f, c, 2)
        add(12f, 0.10f, 0.28f, 0.30f, s, 0); add(12.7f, 0.90f, 0.32f, 0.28f, r, 3); add(13f, 0.62f, 0.20f, 0.34f, s, 1)
        // Zrychlení před hlavním úderem.
        add(14f, 0.06f, 1f, 0.70f, m, 0); add(14.33f, 0.28f, 1f, 0.70f, m, 1); add(14.67f, 0.72f, 1f, 0.70f, m, 1); add(15f, 0.94f, 1f, 0.70f, m, 0)
        // Kolem značky po stranách zůstane tma, aby byla čitelná.
        add(16f, SIDE, 0.59f, 0.19f, Shell.Kind.MARK, 0)
        add(16f, 0.50f, 0.20f, 0.46f, w, 1); add(16.3f, 0.34f, 0.80f, 0.24f, s, 0); add(16.5f, 0.66f, 0.80f, 0.24f, s, 0)
        add(17.3f, 0.50f, 0.30f, 0.34f, c, 3); add(17.8f, 0.05f, 0.90f, 0.24f, s, 2); add(18.3f, 0.95f, 0.90f, 0.24f, s, 2); add(18.8f, 0.50f, 0.52f, 0.28f, r, 0); add(19.6f, 0.38f, 0.22f, 0.32f, s, 0); add(20.1f, 0.62f, 0.22f, 0.32f, s, 3)
        add(21f, 0.22f, 0.22f, 0.46f, w, 1); add(21f, 0.50f, 0.16f, 0.50f, w, 0); add(21f, 0.78f, 0.22f, 0.46f, w, 1); add(21.4f, 0.36f, 0.46f, 0.30f, c, 1); add(21.7f, 0.64f, 0.46f, 0.30f, c, 1)
    }
}
