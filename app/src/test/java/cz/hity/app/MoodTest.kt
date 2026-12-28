package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MoodTest {
    private fun song(n: Int, pace: Int, vararg styles: Style) = Song(2000, "Interpret", "Skladba $n", "id$n", styles = styles.toSet(), pace = pace)

    @Test fun `kazda skladba ma vizualizace podle svihu a na vyber`() {
        for (s in Cards.parse(File("src/main/assets/skladby.csv").readText())) {
            val fit = Motif.fit(s)
            assertTrue("${s.title}: $fit", fit.size >= 3 && fit.all { s.pace in it.pace })
        }
    }

    @Test fun `tichy zpev nedostane divokou vizualizaci`() {
        val calm = Motif.fit(song(1, 1, Style.FILM, Style.SLOW)); val wild = Motif.fit(song(2, 5, Style.DANCE))
        assertTrue(calm.none { it in wild } && Motif.MONSTERS in wild && Motif.LANTERNS in calm)
    }

    @Test fun `vhodne vizualizace se vystridaji vsechny`() {
        val fit = Motif.fit(song(10, 5, Style.RAP))
        assertEquals(fit.toSet(), fit.indices.map { Motif.of(song(10 + it, 5, Style.RAP)) }.toSet())
    }

    @Test fun `stejna skladba si vizualizaci nechava`() {
        val first = Motif.of(song(50, 2, Style.FOLK))
        assertNotEquals(first, Motif.of(song(51, 2, Style.FOLK)))
        assertEquals(first, Motif.of(song(50, 2, Style.FOLK)))
        assertEquals(Motif.CALM, Motif.of(null))
    }

    @Test fun `kazda vizualizace ma soubor a nekde se hraje`() {
        val songs = Cards.parse(File("src/main/assets/skladby.csv").readText())
        for (m in Motif.entries) assertTrue(m.name, File("src/main/assets/sceny/${m.file}.glsl").isFile)
        assertEquals(Motif.entries.toSet() - Motif.CALM, songs.flatMap { Motif.fit(it) }.toSet())
    }
}
