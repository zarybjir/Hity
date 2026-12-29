package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CardsTest {
    private val video = "ppWwHsvaWS0"
    private val track = "4FK4Lei3UK3XArHzkn3vld"
    private val song = Song(1994, "Lucie", "Amerika", video, track)

    @Test fun readsLinks() {
        for (link in listOf("https://youtu.be/$video", "https://youtu.be/$video?si=abc", "https://www.youtube.com/watch?v=$video",
            "https://music.youtube.com/watch?list=x&v=$video&t=1", "https://open.spotify.com/track/$track",
            "https://open.spotify.com/intl-cs/track/$track?si=abc", "spotify:track:$track"))
            assertEquals(link, song, Cards.song(link, listOf(song)))
    }

    @Test fun unknownSongHasOnlyLink() {
        assertEquals(Song(0, "", "", "abcdefghijk"), Cards.song("https://youtu.be/abcdefghijk", listOf(song)))
        assertEquals(Song(0, "", "", "", "2".repeat(22)), Cards.song("spotify:track:" + "2".repeat(22), listOf(song)))
    }

    @Test fun rejectsOtherCodes() {
        for (text in listOf("", "https://open.spotify.com/album/$track", "https://open.spotify.com/track/kratke",
            "https://open.spotify.com/track/${track}X", "https://youtu.be/kratke", "https://youtu.be/${video}X", "https://example.com/watch?v=$video"))
            assertNull(text, Cards.song(text, listOf(song)))
    }

    @Test fun parsesAllColumns() {
        val songs = Cards.parse("rok;interpret;nazev;youtube;spotify;puvod;styly;cislo;refren;svih\n1994;Lucie;Amerika;$video;$track;CZ;rock;1;62;4\n1975;ABBA;SOS;$video;;SVET;pop,tanec;2;0;5\n")
        assertEquals(listOf(62, 0), songs.map { it.hook })
        assertEquals(listOf(4, 5), songs.map { it.pace })
        assertEquals(listOf(track, ""), songs.map { it.spotify })
        assertEquals(listOf(Origin.CZ, Origin.WORLD), songs.map { it.origin })
        assertEquals(setOf(Style.POP, Style.DANCE), songs[1].styles)
    }

    @Test fun songListIsValid() {
        val csv = File("src/main/assets/skladby.csv").readText()
        val songs = Cards.parse(csv)
        val numbers = csv.trim().lines().drop(1).map { it.split(';')[7].toInt() }
        assertEquals(songs.size, numbers.toSet().size) // číslo vyřazené skladby zůstává volné
        assertTrue(numbers.min() > 0)
        assertTrue(songs.isNotEmpty())
        assertEquals(songs.size, songs.map { it.youtube }.toSet().size)
        assertEquals(songs.size, songs.map { it.artist + it.title }.toSet().size)
        songs.forEach {
            assertEquals(it, Cards.song("https://youtu.be/${it.youtube}", songs))
            assertTrue(it.title, it.pace in 1..5)
            assertTrue(it.title, it.year in 1900..2100)
            assertTrue(it.title, it.spotify.isEmpty() || it == Cards.song("spotify:track:${it.spotify}", songs))
        }
    }
}
