package cz.hity.app

/**
 * Podklad a barvy stolu. [glow] je síla neonové záře, [light] barevných světel v pozadí, [solid] krytí tvarů (0 průsvitné, 1 jako tisk).
 * První barva musí být vidět i na tmavé paletě karet.
 */
class Look(val base: Int, val colors: IntArray, val glow: Float, val light: Float, val solid: Float) {
    /** Světlý podklad potřebuje tmavší obrysy a palety. */
    val bright = (base shr 16 and 255) * 0.3f + (base shr 8 and 255) * 0.59f + (base and 255) * 0.11f > 130

    companion object {
        private fun look(base: Long, a: Long, b: Long, c: Long, d: Long, glow: Float = 0f, light: Float = 0f, solid: Float = 1f): Look {
            fun full(v: Long) = v.toInt() or (0xFF shl 24)
            return Look(full(base), intArrayOf(full(a), full(b), full(c), full(d)), glow, light, solid)
        }

        val NEON = look(0x070812, 0xFF2EC4, 0x00D5F5, 0x8A4DFF, 0xFFE14D, 1f, 0.8f, 0f)
        val NEON_COLD = look(0x070812, 0x33E6A0, 0x4D6BFF, 0xFF4D7D, 0x5CE1FF, 1f, 0.8f, 0f)
        val RETRO = look(0xF1E2C4, 0xD9572B, 0xE9A23B, 0x2F7F79, 0x6B2F2A)
        val RETRO_DARK = look(0x3A1F1B, 0xE0692F, 0xEDB04A, 0x3E9188, 0xF3DFBB, light = 0.15f)
        val PRIMARY = look(0xF4EFE4, 0xD8352A, 0xF0BE2E, 0x23509E, 0x1A1A1A)
        val INK = look(0xEDE9E1, 0xC8402E, 0x1B1B1D, 0x77736C, 0x1B1B1D)
        val INK_DARK = look(0x0F0F11, 0xEDE9E1, 0x8B8882, 0xC8402E, 0xEDE9E1)
        val PASTEL = look(0xEADFEA, 0xE58FA5, 0x7FB3C8, 0xF2C078, 0x8E7CB8, solid = 0.8f)
        val MINT = look(0xDDEBE3, 0xEF8F7A, 0x5E9FA3, 0xF4CF7B, 0xB07BAC, solid = 0.8f)
        val EARTH = look(0x2E2A1E, 0xC98A3E, 0x8C9A5B, 0xA9502F, 0xE9D8B0, light = 0.2f)
        val CLAY = look(0xE9DEC7, 0xB5652F, 0x5F7345, 0x8A3B25, 0x3B3A2C)
        val NIGHT = look(0x14213A, 0xE8C27A, 0x4F6FA5, 0x8A6BA0, 0xF0EAD8, light = 0.25f, solid = 0.5f)
        val FOREST = look(0x16302A, 0xD9B45B, 0x5E9C7C, 0xC4704B, 0xEFE6CC, light = 0.2f, solid = 0.7f)
        val GOLD = look(0x1B1426, 0xD9B36A, 0xA97C3B, 0xF1DDAA, 0x7A5A8C, light = 0.15f, solid = 0.6f)
        val DECO = look(0x10302B, 0xDDBB74, 0x8FAE92, 0xF3E3B5, 0xB5803E, solid = 0.8f)
        val CRIMSON = look(0x2A0D12, 0xD64550, 0x8E1F2E, 0xF0A868, 0xF2E3D5, light = 0.2f, solid = 0.7f)
        val SEPIA = look(0xD9C6A0, 0x9A6236, 0xB98B52, 0x5C3A21, 0x3A281B)
        val DUSK = look(0x2B1F45, 0xF0956B, 0xC0567A, 0x5A4B92, 0xF7D9A8, light = 0.25f, solid = 0.7f)
        val SEA = look(0xDCEBEA, 0x2F8F9D, 0xF08A5D, 0xF6C667, 0x1F4E5F)
        val CONCRETE = look(0xBDB8AF, 0xE2612D, 0x3A3A3C, 0xF3EFE6, 0x7D7970)
        val CALM = look(0x0D1024, 0x8C80D8, 0x4A83AD, 0xA8648F, 0x3E4FA3, 0.3f, 0.6f, 0f)
    }
}

/** Vizualizace a vzhledy stolu, ve kterých vynikne. */
enum class Motif(vararg val looks: Look) {
    // Abstraktní
    BAUHAUS(Look.PRIMARY, Look.RETRO), MONDRIAN(Look.PRIMARY), MEMPHIS(Look.PASTEL, Look.MINT), KALEIDOSCOPE(Look.SEA, Look.RETRO_DARK), FIELDS(Look.CRIMSON, Look.NIGHT),
    MARBLE(Look.SEA, Look.PASTEL), BLOTS(Look.INK, Look.MINT), OP_ART(Look.INK, Look.INK_DARK), FACETS(Look.CRIMSON, Look.CONCRETE), RIDGES(Look.INK_DARK, Look.SEPIA),
    TRUCHET(Look.CONCRETE, Look.RETRO), TUNNEL(Look.RETRO, Look.DUSK), SUPREMA(Look.PRIMARY, Look.INK), EMBROIDERY(Look.CLAY, Look.PRIMARY), BRUSH(Look.INK, Look.CLAY),
    DECO(Look.DECO, Look.GOLD), SPIROGRAPH(Look.GOLD, Look.SEPIA), CUTOUTS(Look.SEA, Look.PRIMARY), SUNBURST(Look.RETRO, Look.SEA), LAVA(Look.RETRO_DARK, Look.DUSK), MILK(Look.NIGHT, Look.INK_DARK, Look.DUSK), SCOPE(Look.FOREST, Look.CRIMSON, Look.RETRO_DARK), RAINBOW(Look.RETRO, Look.RETRO_DARK),
    // Podle námětu
    SUN(Look.DUSK), GARLAND(Look.NIGHT), CONFETTI(Look.MINT), FIREWORKS(Look.NIGHT), FLOWERS(Look.PASTEL, Look.RETRO),
    RING(Look.NEON, Look.NEON_COLD), MIRROR_BALL(Look.GOLD), LASERS(Look.NEON_COLD), FLOOR(Look.NEON), SPECTRUM(Look.CONCRETE, Look.DUSK),
    LIGHTNING(Look.INK_DARK), METERS(Look.SEPIA), SHARDS(Look.PRIMARY), FLAMES(Look.RETRO, Look.CRIMSON), STROBE(Look.INK_DARK),
    BUBBLES(Look.PASTEL, Look.SEA), VINYL(Look.RETRO), HALFTONE(Look.PRIMARY, Look.MINT), HEARTS(Look.PASTEL), STRIPES(Look.MINT),
    RIBBONS(Look.GOLD), RIPPLES(Look.SEA), AURORA(Look.FOREST), MOON(Look.NIGHT), PETALS(Look.MINT),
    STRINGS(Look.EARTH), TREE_RINGS(Look.CLAY), MEADOW(Look.CLAY, Look.EARTH), HILLS(Look.EARTH, Look.CLAY), LEAVES(Look.FOREST),
    BLOCKS(Look.CONCRETE), CITY(Look.DUSK), SCRATCH(Look.INK), SPEAKERS(Look.RETRO_DARK), SQUARE_WAVE(Look.INK_DARK),
    COUNTDOWN(Look.SEPIA), FILM_STRIP(Look.INK_DARK), PROJECTOR(Look.NIGHT), WARP(Look.INK_DARK), CURTAIN(Look.CRIMSON),
    CALM(Look.CALM);
}

/** Nálada stolu podle žánru: tempo bez čtení zvuku a motivy, které se střídají. */
enum class Mood(val style: Style?, val bpm: Int, vararg val motifs: Motif) {
    RAP(Style.RAP, 92, Motif.TRUCHET, Motif.SCOPE, Motif.SPECTRUM, Motif.CITY, Motif.TUNNEL, Motif.SPEAKERS, Motif.SUPREMA, Motif.SQUARE_WAVE, Motif.BLOCKS, Motif.SCRATCH),
    FILM(Style.FILM, 88, Motif.DECO, Motif.COUNTDOWN, Motif.SPIROGRAPH, Motif.CURTAIN, Motif.RIDGES, Motif.PROJECTOR, Motif.FILM_STRIP, Motif.WARP),
    SLOW(Style.SLOW, 70, Motif.MARBLE, Motif.MILK, Motif.MOON, Motif.FIELDS, Motif.RIPPLES, Motif.BLOTS, Motif.RIBBONS, Motif.PETALS, Motif.AURORA),
    FOLK(Style.FOLK, 98, Motif.EMBROIDERY, Motif.HILLS, Motif.BRUSH, Motif.STRINGS, Motif.TREE_RINGS, Motif.LEAVES, Motif.MEADOW, Motif.CUTOUTS),
    ROCK(Style.ROCK, 124, Motif.OP_ART, Motif.SCOPE, Motif.SPECTRUM, Motif.FLAMES, Motif.FACETS, Motif.LIGHTNING, Motif.SHARDS, Motif.RIDGES, Motif.METERS, Motif.STROBE),
    DANCE(Style.DANCE, 126, Motif.LAVA, Motif.MILK, Motif.SCOPE, Motif.RING, Motif.KALEIDOSCOPE, Motif.MIRROR_BALL, Motif.RAINBOW, Motif.FLOOR, Motif.SPECTRUM, Motif.LASERS),
    SUMMER(Style.SUMMER, 116, Motif.SUNBURST, Motif.GARLAND, Motif.CUTOUTS, Motif.CONFETTI, Motif.RAINBOW, Motif.FIREWORKS, Motif.FLOWERS, Motif.SUN),
    POP(Style.POP, 108, Motif.BAUHAUS, Motif.MILK, Motif.BUBBLES, Motif.MONDRIAN, Motif.VINYL, Motif.MEMPHIS, Motif.HALFTONE, Motif.STRIPES, Motif.HEARTS),
    CALM(null, 60, Motif.CALM);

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
