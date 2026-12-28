package cz.hity.app

import cz.hity.app.Style.*

/**
 * Podklad a barvy stolu. [glow] je síla neonové záře.
 * První barva musí být vidět i na tmavé paletě karet.
 */
class Look(val base: Int, val colors: IntArray, val glow: Float) {
    /** Světlý podklad potřebuje tmavší obrysy a palety. */
    val bright = (base shr 16 and 255) * 0.3f + (base shr 8 and 255) * 0.59f + (base and 255) * 0.11f > 130

    companion object {
        private fun look(base: Long, a: Long, b: Long, c: Long, d: Long, glow: Float = 0f): Look {
            fun full(v: Long) = v.toInt() or (0xFF shl 24)
            return Look(full(base), intArrayOf(full(a), full(b), full(c), full(d)), glow)
        }

        val PASTEL = look(0xEADFEA, 0xE58FA5, 0x7FB3C8, 0xF2C078, 0x8E7CB8)
        val CLAY = look(0xE9DEC7, 0xB5652F, 0x5F7345, 0x8A3B25, 0x3B3A2C)
        val GOLD = look(0x1B1426, 0xD9B36A, 0xA97C3B, 0xF1DDAA, 0x7A5A8C)
        val SEA = look(0xDCEBEA, 0x2F8F9D, 0xF08A5D, 0xF6C667, 0x1F4E5F)
        // Sytější barvy na skoro černém podkladu pro scény, které svítí
        val ABYSS = look(0x03070F, 0x1FD6C1, 0x2B5CE6, 0xF0568F, 0xDDF7FF)
        val EMBER = look(0x0A0405, 0xFF8A3C, 0xC62B45, 0x7A3FA8, 0xFFE3B0)
        val OPAL = look(0x080910, 0x7DE8D0, 0xA98BF0, 0xFF9DB8, 0xFFF2D6)
        val ROYAL = look(0x05071A, 0xF2B14A, 0x2F4FD0, 0xD8506A, 0xFFF0CF)
        val PEARL = look(0x0B0B0E, 0xE9DDC9, 0x6F7C93, 0xB98F6B, 0xFFFFFF)
        val ORCHID = look(0x0A0414, 0xD45BE0, 0x4169E8, 0xFF8F70, 0xE2F0FF)
        val ELECTRIC = look(0x04030F, 0xFF2BD6, 0x18B8FF, 0xFF8A1F, 0x9B7BFF)
        val TROPIC = look(0x060A12, 0xFF3D6E, 0x00B8A0, 0xFFC02E, 0x5B6CFF)
        val AURUM = look(0x08070A, 0xFFC24D, 0x8A5A2B, 0xFF7A3C, 0xFFF1CF)
        val AQUA = look(0x02070C, 0x2FF0D0, 0x0A7FB0, 0x9BFFD6, 0x2A4DFF)
        val INFERNO = look(0x070304, 0xE8330C, 0x7A1E8C, 0xFF7A14, 0xFFD36B)
        val COSMOS = look(0x03040C, 0xFFC98A, 0x3D6BFF, 0xFF5C8A, 0x8FD0FF)
        val PAPER = look(0xF7F4EE, 0xE8402F, 0x1A8FD0, 0xF7A81B, 0x7B2D98)
        val CHALK = look(0xF3F5F7, 0xE6308A, 0x0FA3A3, 0xFFB31A, 0x2F45B0)
        val CALM = look(0x0D1024, 0x8C80D8, 0x4A83AD, 0xA8648F, 0x3E4FA3, 0.3f)
    }
}

private val ALL = Style.entries.toSet()

/**
 * Vizualizace ze souboru ve složce sceny. [pace] je švih skladeb, na které je stavěná, [styles] žánry, ke kterým se hodí
 * nejvíc, a [looks] vzhledy stolu, ve kterých vynikne.
 */
enum class Motif(val pace: IntRange, val styles: Set<Style>, vararg val looks: Look) {
    // Prostor a světlo
    NEBULA(1..3, ALL, Look.ABYSS, Look.ORCHID, Look.EMBER, Look.ROYAL), SOAP(1..3, ALL, Look.OPAL, Look.ROYAL, Look.ORCHID, Look.PEARL), FOLDS(1..3, ALL, Look.PASTEL, Look.ROYAL, Look.SEA, Look.PEARL, Look.CLAY, Look.EMBER),
    CURRENTS(1..4, ALL, Look.EMBER, Look.ABYSS, Look.PEARL, Look.ORCHID, Look.ROYAL), CHLADNI(3..5, ALL, Look.GOLD, Look.OPAL, Look.PEARL, Look.EMBER), CORONA(3..5, ALL, Look.EMBER, Look.PEARL, Look.ABYSS, Look.ROYAL), GEM(4..5, ALL, Look.OPAL, Look.ABYSS, Look.ROYAL, Look.PEARL),
    // Částice, kapaliny a světlo jako z filmu
    CANYON(4..5, ALL, Look.ELECTRIC, Look.TROPIC, Look.ROYAL), HYPER(4..5, ALL, Look.TROPIC, Look.ELECTRIC, Look.INFERNO), TURBINE(4..5, ALL, Look.TROPIC, Look.ELECTRIC, Look.COSMOS),
    BURST(4..5, ALL, Look.ELECTRIC, Look.INFERNO, Look.COSMOS), HALO(3..5, ALL, Look.ELECTRIC, Look.AQUA, Look.INFERNO), SPLASH(3..5, ALL, Look.PAPER, Look.CHALK),
    BLOOM(3..5, ALL, Look.ELECTRIC, Look.AQUA, Look.TROPIC), WHIRL(3..5, ALL, Look.ELECTRIC, Look.AQUA, Look.INFERNO), MIRAGE(2..5, ALL, Look.ELECTRIC, Look.COSMOS, Look.AQUA), NERVE(2..5, ALL, Look.ELECTRIC, Look.INFERNO, Look.COSMOS),
    DUNES(2..5, ALL, Look.AQUA, Look.ELECTRIC, Look.INFERNO), SEQUIN(2..4, ALL, Look.ELECTRIC, Look.TROPIC, Look.INFERNO), SPHERE(2..4, ALL, Look.COSMOS, Look.ELECTRIC, Look.AQUA), PRISM(2..4, ALL, Look.ELECTRIC, Look.COSMOS), NOTES(2..4, ALL, Look.CHALK, Look.PAPER),
    KINTSUGI(1..4, ALL, Look.AURUM, Look.INFERNO), SMOKE(1..4, ALL, Look.ELECTRIC, Look.COSMOS, Look.AQUA), HOLE(1..4, ALL, Look.AURUM, Look.COSMOS, Look.INFERNO), GALAXY(1..3, ALL, Look.COSMOS, Look.AURUM),
    RIBBON(1..3, ALL, Look.ELECTRIC, Look.TROPIC, Look.AQUA), INKS(1..3, ALL, Look.PAPER, Look.CHALK),
    CALM(IntRange.EMPTY, emptySet(), Look.CALM);

    val file get() = if (this == CALM) "nebula" else name.lowercase()

    companion object {
        private val given = HashMap<String, Motif>()
        private val last = HashMap<Motif, Int>()
        private var turn = 0

        /** Vizualizace, které ke skladbě sedí švihem, a když to jde, i žánrem. */
        fun fit(song: Song): List<Motif> {
            val fast = entries.filter { song.pace in it.pace }
            return fast.filter { m -> m.styles.any { it in song.styles } }.ifEmpty { fast }
        }

        /** Vybere vhodnou, která se nejdéle nehrála. Rozehraná skladba si nechává svou i po návratu z přehrávače. */
        fun of(song: Song?): Motif {
            if (song == null) return CALM
            return given.getOrPut(song.youtube + song.title) {
                val list = fit(song); val from = (song.title.hashCode() and 0xFFFF) % list.size
                val m = (list.drop(from) + list.take(from)).minBy { last[it] ?: -1 }
                last[m] = turn++
                m
            }
        }
    }
}
