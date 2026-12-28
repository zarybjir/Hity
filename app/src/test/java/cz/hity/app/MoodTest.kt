package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodTest {
    private fun song(n: Int, vararg styles: Style) = Song(2000, "Interpret", "Skladba $n", "id$n", styles = styles.toSet())

    @Test fun `nalada podle nejvyraznejsiho zanru`() {
        assertEquals(Mood.SLOW, Mood.of(song(1, Style.POP, Style.SLOW)))
        assertEquals(Mood.ROCK, Mood.of(song(2, Style.SUMMER, Style.ROCK)))
        assertEquals(Mood.POP, Mood.of(song(3)))
        assertEquals(Mood.CALM, Mood.of(null))
    }

    @Test fun `vizualizace se u zanru vystridaji vsechny`() {
        val motifs = Mood.RAP.motifs
        assertEquals(motifs.toSet(), motifs.indices.map { Mood.motif(song(10 + it, Style.RAP)) }.toSet())
    }

    @Test fun `stejna skladba si vizualizaci nechava`() {
        val first = Mood.motif(song(50, Style.FOLK))
        assertNotEquals(first, Mood.motif(song(51, Style.FOLK)))
        assertEquals(first, Mood.motif(song(50, Style.FOLK)))
    }

    @Test fun `kazda vizualizace ma soubor a nekde se hraje`() {
        for (m in Motif.entries) assertTrue(m.name, java.io.File("src/main/assets/sceny/${m.file}.glsl").isFile)
        assertEquals(Motif.entries.toSet(), Mood.entries.flatMap { it.motifs.toList() }.toSet())
    }
}
