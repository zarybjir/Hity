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
        val EARTH = look(0x2E2A1E, 0xC98A3E, 0x8C9A5B, 0xA9502F, 0xE9D8B0)
        val CLAY = look(0xE9DEC7, 0xB5652F, 0x5F7345, 0x8A3B25, 0x3B3A2C)
        val NIGHT = look(0x14213A, 0xE8C27A, 0x4F6FA5, 0x8A6BA0, 0xF0EAD8)
        val FOREST = look(0x16302A, 0xD9B45B, 0x5E9C7C, 0xC4704B, 0xEFE6CC)
        val GOLD = look(0x1B1426, 0xD9B36A, 0xA97C3B, 0xF1DDAA, 0x7A5A8C)
        val DECO = look(0x10302B, 0xDDBB74, 0x8FAE92, 0xF3E3B5, 0xB5803E)
        val CRIMSON = look(0x2A0D12, 0xD64550, 0x8E1F2E, 0xF0A868, 0xF2E3D5)
        val SEPIA = look(0xD9C6A0, 0x9A6236, 0xB98B52, 0x5C3A21, 0x3A281B)
        val DUSK = look(0x2B1F45, 0xF0956B, 0xC0567A, 0x5A4B92, 0xF7D9A8)
        val SEA = look(0xDCEBEA, 0x2F8F9D, 0xF08A5D, 0xF6C667, 0x1F4E5F)
        val CONCRETE = look(0xBDB8AF, 0xE2612D, 0x3A3A3C, 0xF3EFE6, 0x7D7970)
        val CALM = look(0x0D1024, 0x8C80D8, 0x4A83AD, 0xA8648F, 0x3E4FA3, 0.3f)
    }
}

/**
 * Vizualizace ze souboru ve složce sceny. [pace] je švih skladeb, na které je stavěná, [styles] žánry, ke kterým se hodí
 * nejvíc, a [looks] vzhledy stolu, ve kterých vynikne.
 */
enum class Motif(val pace: IntRange, val styles: Set<Style>, vararg val looks: Look) {
    // Klidné
    LANTERNS(1..2, setOf(SLOW, FILM, POP), Look.NIGHT, Look.DUSK, Look.FOREST), JELLY(1..2, setOf(SLOW, POP, RAP), Look.NIGHT, Look.DUSK),
    AURORA(1..2, setOf(SLOW, ROCK, FOLK), Look.FOREST, Look.NIGHT), ZEN(1..2, setOf(FOLK, FILM, SLOW), Look.CLAY, Look.SEPIA, Look.PASTEL),
    BLOOM(1..3, setOf(SLOW, POP, FILM), Look.PASTEL, Look.MINT, Look.SEA, Look.NIGHT), THREADS(1..3, setOf(SLOW, FOLK, POP, SUMMER), Look.SEA, Look.PASTEL, Look.RETRO, Look.DUSK),
    SEA(1..3, setOf(SLOW, FOLK, ROCK, SUMMER), Look.DUSK, Look.NIGHT), KOI(1..3, setOf(SLOW, FOLK, FILM, SUMMER), Look.SEA, Look.FOREST),
    SILK(1..2, setOf(SLOW, FILM), Look.GOLD, Look.FOREST, Look.NIGHT), MARBLE(1..3, setOf(SLOW, POP), Look.SEA, Look.DUSK, Look.PASTEL),
    BLOTS(1..3, setOf(SLOW, FOLK), Look.INK, Look.MINT, Look.SEPIA), WATER(1..3, setOf(SLOW, SUMMER, FOLK), Look.SEA, Look.NIGHT, Look.FOREST),
    HILLS(1..3, setOf(FOLK, FILM), Look.EARTH, Look.CLAY, Look.DUSK), LAVA(2..3, setOf(SLOW, DANCE, SUMMER), Look.RETRO_DARK, Look.DUSK, Look.MINT),
    // Střední
    GLASS(2..4, setOf(POP, ROCK, FILM), Look.SEA, Look.DUSK, Look.PRIMARY), TRAIN(3..4, setOf(FOLK, FILM, SUMMER, POP), Look.RETRO, Look.CLAY, Look.DUSK, Look.SEA),
    STRINGS(2..4, setOf(FOLK, ROCK), Look.EARTH, Look.CLAY), DECO(3..4, setOf(FILM, POP), Look.DECO, Look.GOLD, Look.CRIMSON), STITCH(3..4, setOf(FOLK), Look.CLAY, Look.PRIMARY, Look.FOREST),
    RIDGES(3..4, setOf(ROCK, FILM), Look.INK_DARK, Look.SEPIA, Look.DUSK), KALEIDO(3..4, setOf(SUMMER, FOLK, DANCE), Look.SEA, Look.RETRO_DARK, Look.PRIMARY),
    FERRO(3..5, setOf(RAP, ROCK, DANCE), Look.NIGHT, Look.DUSK, Look.CRIMSON), GEARS(3..5, setOf(ROCK, RAP, FILM), Look.GOLD, Look.DECO, Look.CRIMSON),
    CITY(3..5, setOf(RAP, POP, DANCE), Look.DUSK, Look.RETRO, Look.NIGHT, Look.SEA), WARP(3..5, setOf(RAP, FILM), Look.INK_DARK, Look.NIGHT, Look.NEON),
    TILES(3..4, setOf(POP, RAP), Look.PRIMARY, Look.RETRO, Look.PASTEL), DOTS(3..4, setOf(POP, SUMMER), Look.PRIMARY, Look.MINT, Look.NIGHT),
    // Divoké
    MONSTERS(4..5, setOf(SUMMER, POP, DANCE, FILM, FOLK, ROCK), Look.RETRO, Look.MINT, Look.PASTEL, Look.DUSK), DANCERS(4..5, setOf(DANCE, SUMMER, POP, FOLK), Look.PRIMARY, Look.RETRO, Look.SEA, Look.DUSK),
    DISCO(4..5, setOf(DANCE, SUMMER, POP), Look.DUSK, Look.NEON, Look.GOLD), TURING(4..5, setOf(DANCE, RAP, ROCK), Look.PRIMARY, Look.INK, Look.INK_DARK, Look.RETRO),
    STORM(4..5, setOf(ROCK), Look.NIGHT, Look.CRIMSON, Look.INK_DARK), FLAMES(4..5, setOf(ROCK, FOLK), Look.CRIMSON, Look.RETRO), SHARDS(4..5, setOf(ROCK, RAP), Look.CRIMSON, Look.CONCRETE, Look.NIGHT),
    SCOPE(4..5, setOf(ROCK, RAP), Look.CRIMSON, Look.FOREST, Look.NEON_COLD), BARS(4..5, setOf(RAP, ROCK, DANCE), Look.DUSK, Look.CONCRETE, Look.NEON_COLD), BLOCKS(4..5, setOf(RAP), Look.CONCRETE, Look.SEA, Look.DUSK),
    MILK(4..5, setOf(DANCE, POP), Look.NIGHT, Look.NEON, Look.DUSK), RING(4..5, setOf(DANCE, POP), Look.NEON, Look.NEON_COLD, Look.GOLD), TUNNEL(4..5, setOf(DANCE, RAP), Look.RETRO, Look.DUSK, Look.INK),
    OPART(4..5, setOf(DANCE, ROCK), Look.INK, Look.INK_DARK, Look.RETRO), SUNBURST(4..5, setOf(SUMMER, POP), Look.RETRO, Look.SEA, Look.PRIMARY), BURSTS(4..5, setOf(SUMMER, DANCE), Look.NIGHT, Look.MINT, Look.INK_DARK),
    CALM(IntRange.EMPTY, emptySet(), Look.CALM);

    val file get() = if (this == CALM) "silk" else name.lowercase()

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
