package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CardsTest {
    private val id = "4FK4Lei3UK3XArHzkn3vld"

    @Test fun readsLinks() {
        assertEquals(id, Cards.trackId("https://open.spotify.com/track/$id"))
        assertEquals(id, Cards.trackId("https://open.spotify.com/intl-cs/track/$id?si=abc"))
        assertEquals(id, Cards.trackId("spotify:track:$id"))
    }

    @Test fun rejectsOtherCodes() {
        assertNull(Cards.trackId(""))
        assertNull(Cards.trackId("https://open.spotify.com/album/$id"))
        assertNull(Cards.trackId("https://open.spotify.com/track/kratke"))
        assertNull(Cards.trackId("https://open.spotify.com/track/${id}X"))
    }

    @Test fun songListIsValid() {
        val songs = Cards.parse(File("src/main/assets/skladby.csv").readText())
        assertTrue(songs.isNotEmpty())
        assertEquals(songs.size, songs.map { it.id }.toSet().size)
        songs.forEach {
            assertEquals(it.id, Cards.trackId("spotify:track:${it.id}"))
            assertTrue(it.year in 1900..2100)
        }
    }
}
