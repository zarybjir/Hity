package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FilterTest {
    private val old = Song(1939, "A", "a", "1", origin = Origin.CZ, styles = setOf(Style.FILM))
    private val party = Song(1998, "B", "b", "2", origin = Origin.WORLD, styles = setOf(Style.SUMMER, Style.POP))
    private val rock = Song(1994, "C", "c", "3", origin = Origin.CZ, styles = setOf(Style.ROCK))
    private val songs = listOf(old, party, rock)

    @Test fun emptyGroupDoesNotLimit() = assertEquals(songs, Filter().pick(songs))

    @Test fun groupsCombine() {
        assertEquals(listOf(old, rock), Filter(origins = setOf(Origin.CZ)).pick(songs))
        assertEquals(listOf(party, rock), Filter(decades = setOf(Decade.S90)).pick(songs))
        assertEquals(listOf(rock), Filter(setOf(Origin.CZ), setOf(Decade.S90)).pick(songs))
        assertEquals(listOf(old, party), Filter(styles = setOf(Style.SUMMER, Style.FILM)).pick(songs))
        assertTrue(Filter(setOf(Origin.CZ), styles = setOf(Style.SUMMER)).pick(songs).isEmpty())
    }

    @Test fun decadeBorders() {
        val expected = mapOf(1905 to Decade.OLD, 1959 to Decade.OLD, 1960 to Decade.S60, 1999 to Decade.S90, 2000 to Decade.S00, 2019 to Decade.S10, 2026 to Decade.S20)
        expected.forEach { (year, decade) -> assertEquals(decade, Decade.of(year)) }
    }

    @Test fun keysAreUnique() {
        val keys = (Origin.entries + Decade.entries + Style.entries).map { it.key }
        assertEquals(keys.size, keys.toSet().size)
    }

    /** Každá volba filtru musí v seznamu něco najít. */
    @Test fun everyChoiceHasSongs() {
        val all = Cards.parse(File("src/main/assets/skladby.csv").readText())
        Origin.entries.forEach { assertTrue(it.label, Filter(origins = setOf(it)).pick(all).isNotEmpty()) }
        Decade.entries.forEach { assertTrue(it.label, Filter(decades = setOf(it)).pick(all).isNotEmpty()) }
        Style.entries.forEach { assertTrue(it.label, Filter(styles = setOf(it)).pick(all).isNotEmpty()) }
    }
}
