package cz.hity.app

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

/** Vizualizace ze souboru [file] ve složce sceny a vzhledy stolu, ve kterých vynikne. */
enum class Motif(vararg val looks: Look) {
    MARBLE(Look.SEA, Look.DUSK, Look.PASTEL), MILK(Look.NIGHT, Look.NEON, Look.DUSK), SCOPE(Look.CRIMSON, Look.FOREST, Look.NEON_COLD), RIDGES(Look.INK_DARK, Look.SEPIA, Look.DUSK),
    BARS(Look.DUSK, Look.CONCRETE, Look.NEON_COLD), RING(Look.NEON, Look.NEON_COLD, Look.GOLD), TUNNEL(Look.RETRO, Look.DUSK, Look.INK), LAVA(Look.RETRO_DARK, Look.DUSK, Look.MINT),
    KALEIDO(Look.SEA, Look.RETRO_DARK, Look.PRIMARY), OPART(Look.INK, Look.INK_DARK, Look.RETRO), DOTS(Look.PRIMARY, Look.MINT, Look.NIGHT), TILES(Look.PRIMARY, Look.RETRO, Look.PASTEL),
    BLOCKS(Look.CONCRETE, Look.SEA, Look.DUSK), FLAMES(Look.CRIMSON, Look.RETRO), SILK(Look.GOLD, Look.FOREST, Look.NIGHT), WATER(Look.SEA, Look.NIGHT, Look.FOREST),
    SUNBURST(Look.RETRO, Look.SEA, Look.PRIMARY), BURSTS(Look.NIGHT, Look.MINT, Look.INK_DARK), STRINGS(Look.EARTH, Look.CLAY), STITCH(Look.CLAY, Look.PRIMARY, Look.FOREST),
    BLOTS(Look.INK, Look.MINT, Look.SEPIA), HILLS(Look.EARTH, Look.CLAY, Look.DUSK), DECO(Look.DECO, Look.GOLD, Look.CRIMSON), SHARDS(Look.CRIMSON, Look.CONCRETE, Look.NIGHT),
    WARP(Look.INK_DARK, Look.NIGHT, Look.NEON),
    CALM(Look.CALM);

    val file get() = if (this == CALM) "silk" else name.lowercase()
}

/** Nálada stolu podle žánru: vizualizace, které se střídají. */
enum class Mood(val style: Style?, vararg val motifs: Motif) {
    RAP(Style.RAP, Motif.BARS, Motif.TILES, Motif.BLOCKS, Motif.SCOPE, Motif.DOTS, Motif.TUNNEL, Motif.WARP, Motif.SHARDS),
    FILM(Style.FILM, Motif.DECO, Motif.WARP, Motif.HILLS, Motif.RIDGES, Motif.SILK, Motif.TUNNEL, Motif.STRINGS),
    SLOW(Style.SLOW, Motif.MARBLE, Motif.SILK, Motif.WATER, Motif.BLOTS, Motif.MILK, Motif.HILLS, Motif.LAVA),
    FOLK(Style.FOLK, Motif.STITCH, Motif.HILLS, Motif.STRINGS, Motif.BLOTS, Motif.KALEIDO, Motif.WATER, Motif.FLAMES),
    ROCK(Style.ROCK, Motif.FLAMES, Motif.OPART, Motif.SHARDS, Motif.SCOPE, Motif.RIDGES, Motif.BARS, Motif.STRINGS),
    DANCE(Style.DANCE, Motif.LAVA, Motif.MILK, Motif.RING, Motif.KALEIDO, Motif.TUNNEL, Motif.BURSTS, Motif.OPART, Motif.BARS),
    SUMMER(Style.SUMMER, Motif.SUNBURST, Motif.BURSTS, Motif.WATER, Motif.KALEIDO, Motif.DOTS, Motif.LAVA, Motif.MARBLE),
    POP(Style.POP, Motif.TILES, Motif.DOTS, Motif.MILK, Motif.RING, Motif.MARBLE, Motif.SUNBURST, Motif.DECO, Motif.BARS),
    CALM(null, Motif.CALM);

    companion object {
        private val given = HashMap<String, Motif>()
        private val last = HashMap<Mood, Int>()

        fun of(song: Song?) = entries.firstOrNull { song != null && it.style in song.styles } ?: if (song == null) CALM else POP

        /** Motivy se u stejného žánru střídají. Rozehraná skladba si nechává svůj i po návratu z přehrávače. */
        fun motif(song: Song?): Motif {
            if (song == null) return Motif.CALM
            val mood = of(song)
            return given.getOrPut(song.youtube + song.title) {
                val next = ((last[mood] ?: (song.title.hashCode() and 0xFFFF)) + 1) % mood.motifs.size
                last[mood] = next
                mood.motifs[next]
            }
        }
    }
}
