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

        val NEON = look(0x070812, 0xFF2EC4, 0x00D5F5, 0x8A4DFF, 0xFFE14D, 1f)
        val NEON_COLD = look(0x070812, 0x33E6A0, 0x4D6BFF, 0xFF4D7D, 0x5CE1FF, 1f)
        val RETRO = look(0xF1E2C4, 0xD9572B, 0xE9A23B, 0x2F7F79, 0x6B2F2A)
        val RETRO_DARK = look(0x3A1F1B, 0xE0692F, 0xEDB04A, 0x3E9188, 0xF3DFBB)
        val PRIMARY = look(0xF4EFE4, 0xD8352A, 0xF0BE2E, 0x23509E, 0x1A1A1A)
        val INK = look(0xEDE9E1, 0xC8402E, 0x1B1B1D, 0x77736C, 0x1B1B1D)
        val INK_DARK = look(0x0F0F11, 0xEDE9E1, 0x8B8882, 0xC8402E, 0xEDE9E1)
        val PASTEL = look(0xEADFEA, 0xE58FA5, 0x7FB3C8, 0xF2C078, 0x8E7CB8)
        val MINT = look(0xDDEBE3, 0xEF8F7A, 0x5E9FA3, 0xF4CF7B, 0xB07BAC)
        val CLAY = look(0xE9DEC7, 0xB5652F, 0x5F7345, 0x8A3B25, 0x3B3A2C)
        val NIGHT = look(0x14213A, 0xE8C27A, 0x4F6FA5, 0x8A6BA0, 0xF0EAD8)
        val FOREST = look(0x16302A, 0xD9B45B, 0x5E9C7C, 0xC4704B, 0xEFE6CC)
        val GOLD = look(0x1B1426, 0xD9B36A, 0xA97C3B, 0xF1DDAA, 0x7A5A8C)
        val CRIMSON = look(0x2A0D12, 0xD64550, 0x8E1F2E, 0xF0A868, 0xF2E3D5)
        val SEPIA = look(0xD9C6A0, 0x9A6236, 0xB98B52, 0x5C3A21, 0x3A281B)
        val DUSK = look(0x2B1F45, 0xF0956B, 0xC0567A, 0x5A4B92, 0xF7D9A8)
        val SEA = look(0xDCEBEA, 0x2F8F9D, 0xF08A5D, 0xF6C667, 0x1F4E5F)
        // Sytější barvy na skoro černém podkladu pro scény, které svítí
        val ABYSS = look(0x03070F, 0x1FD6C1, 0x2B5CE6, 0xF0568F, 0xDDF7FF)
        val EMBER = look(0x0A0405, 0xFF8A3C, 0xC62B45, 0x7A3FA8, 0xFFE3B0)
        val OPAL = look(0x080910, 0x7DE8D0, 0xA98BF0, 0xFF9DB8, 0xFFF2D6)
        val ROYAL = look(0x05071A, 0xF2B14A, 0x2F4FD0, 0xD8506A, 0xFFF0CF)
        val PEARL = look(0x0B0B0E, 0xE9DDC9, 0x6F7C93, 0xB98F6B, 0xFFFFFF)
        val ORCHID = look(0x0A0414, 0xD45BE0, 0x4169E8, 0xFF8F70, 0xE2F0FF)
        val CALM = look(0x0D1024, 0x8C80D8, 0x4A83AD, 0xA8648F, 0x3E4FA3, 0.3f)
    }
}

private val ALL = Style.entries.toSet()

/**
 * Vizualizace ze souboru ve složce sceny. [pace] je švih skladeb, na které je stavěná, [styles] žánry, ke kterým se hodí
 * nejvíc, a [looks] vzhledy stolu, ve kterých vynikne.
 */
enum class Motif(val pace: IntRange, val styles: Set<Style>, vararg val looks: Look) {
    // Prostor a světlo, hodí se ke všem žánrům
    NEBULA(1..3, ALL, Look.ABYSS, Look.ORCHID, Look.EMBER, Look.ROYAL), LOOM(1..4, ALL, Look.ORCHID, Look.ABYSS, Look.ROYAL, Look.PEARL, Look.EMBER),
    SOAP(1..3, ALL, Look.OPAL, Look.ROYAL, Look.ORCHID, Look.PEARL), FOLDS(1..3, ALL, Look.PASTEL, Look.ROYAL, Look.SEA, Look.PEARL, Look.CLAY, Look.EMBER),
    CURRENTS(1..4, ALL, Look.EMBER, Look.ABYSS, Look.PEARL, Look.ORCHID, Look.ROYAL), HORIZON(2..5, ALL, Look.EMBER, Look.ABYSS, Look.ROYAL, Look.PEARL),
    TIDE(2..5, ALL, Look.ABYSS, Look.ROYAL, Look.EMBER, Look.OPAL), CHLADNI(3..5, ALL, Look.GOLD, Look.OPAL, Look.PEARL, Look.EMBER),
    CORONA(3..5, ALL, Look.EMBER, Look.PEARL, Look.ABYSS, Look.ROYAL), VAULT(4..5, ALL, Look.ROYAL, Look.ABYSS, Look.ORCHID, Look.EMBER), GEM(4..5, ALL, Look.OPAL, Look.ABYSS, Look.ROYAL, Look.PEARL),
    // Hmota, tisk a vzor pro zpestření
    MARBLE(1..3, setOf(SLOW, POP), Look.SEA, Look.DUSK, Look.PASTEL), AURORA(1..2, setOf(SLOW, ROCK, FOLK, FILM), Look.FOREST, Look.NIGHT), WATER(1..3, setOf(SLOW, SUMMER, FOLK), Look.SEA, Look.NIGHT, Look.FOREST),
    BLOTS(1..3, setOf(SLOW, FOLK, FILM), Look.INK, Look.MINT, Look.SEPIA), LAVA(2..3, setOf(SLOW, DANCE, SUMMER), Look.RETRO_DARK, Look.DUSK, Look.MINT), GLASS(2..4, setOf(POP, ROCK, FILM, FOLK), Look.SEA, Look.DUSK, Look.PRIMARY),
    KALEIDO(3..4, setOf(SUMMER, FOLK, DANCE), Look.SEA, Look.RETRO_DARK, Look.PRIMARY), RIDGES(3..4, setOf(ROCK, FILM), Look.INK_DARK, Look.SEPIA, Look.DUSK), FERRO(3..5, setOf(RAP, ROCK, DANCE), Look.NIGHT, Look.DUSK, Look.CRIMSON),
    TURING(4..5, setOf(DANCE, RAP, ROCK), Look.PRIMARY, Look.INK, Look.INK_DARK, Look.RETRO), MILK(4..5, setOf(DANCE, POP, SUMMER), Look.NIGHT, Look.NEON, Look.DUSK), RING(4..5, setOf(DANCE, POP), Look.NEON, Look.NEON_COLD, Look.GOLD),
    TUNNEL(4..5, setOf(DANCE, RAP), Look.RETRO, Look.DUSK, Look.INK), OPART(4..5, setOf(DANCE, ROCK), Look.INK, Look.INK_DARK, Look.RETRO),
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
