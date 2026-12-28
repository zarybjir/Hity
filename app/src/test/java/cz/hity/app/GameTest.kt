package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private val songs = (1..5).map { Song(1990 + it, "Interpret $it", "Skladba $it", "id$it") }

    @Test fun playsAllSongsBeforeRepeating() {
        for (seed in 0..200) {
            val game = Game(Random(seed)).also { it.songs = songs }
            val first = List(5) { game.next() }
            assertEquals(songs.toSet(), first.toSet())
            val second = List(5) { game.next() }
            assertEquals(songs.toSet(), second.toSet())
            assertNotEquals(first.last(), second.first())
        }
    }

    @Test fun waitsForReveal() {
        val game = Game().also { it.songs = songs }
        assertNull(game.song)
        game.reveal()
        assertFalse(game.revealed)
        val song = game.next()
        assertEquals(song, game.song)
        assertFalse(game.revealed)
        game.reveal()
        assertTrue(game.revealed)
        assertEquals(song, game.song)
        game.next()
        assertFalse(game.revealed)
        game.close()
        assertNull(game.song)
    }

    @Test fun closingDoesNotRepeatSongs() {
        val game = Game().also { it.songs = songs }
        val heard = List(5) { game.next().also { game.close() } }
        assertEquals(5, heard.toSet().size)
    }

    @Test fun singleSongWorks() {
        val game = Game().also { it.songs = songs.take(1) }
        assertEquals(game.next(), game.next())
    }

    @Test fun changedChoiceRemembersHeardSongs() {
        val game = Game().also { it.songs = songs.take(3) }
        val heard = List(3) { game.next() }
        game.songs = songs
        assertEquals(songs.toSet() - heard.toSet(), List(2) { game.next() }.toSet())
        game.songs = songs.take(2)
        assertEquals(songs.take(2).toSet(), List(2) { game.next() }.toSet())
    }

    @Test fun flipNeedsHalfSecondFaceDown() {
        val flip = Flip()
        assertFalse(flip.update(9.8f, 0))
        assertFalse(flip.update(-9.8f, 100))
        assertFalse(flip.update(-9.8f, 500))
        assertTrue(flip.update(-9.8f, 600))
        assertFalse(flip.update(-9.8f, 2000)) // podruhé až po otočení zpět
        assertFalse(flip.update(9.8f, 3000))
        assertFalse(flip.update(-9.8f, 4000))
        assertTrue(flip.update(-9.8f, 4500))
    }

    @Test fun flipIgnoresShakingAndStartFaceDown() {
        val shaken = Flip()
        shaken.update(9.8f, 0)
        for (i in 1..20) assertFalse(shaken.update(if (i % 2 == 0) -9.8f else 0f, i * 300L))
        val down = Flip()
        for (i in 0..20) assertFalse(down.update(-9.8f, i * 300L))
    }

    @Test fun unknownRevealFallsBack() {
        assertEquals(Reveal.FLIP, Reveal.of(null))
        assertEquals(Reveal.FLIP, Reveal.of("jine"))
        Reveal.entries.forEach { assertEquals(it, Reveal.of(it.name)) }
    }
}
