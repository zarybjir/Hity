package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private val songs = (1..5).map { Song(1990 + it, "Interpret $it", "Skladba $it", "id$it") }

    @Test fun unheardSongsComeFirst() {
        for (seed in 0..200) {
            val game = Game(Random(seed)).also { it.songs = songs }
            val heard = game.deck().take(3).onEach(game::mark)
            assertEquals(songs.toSet() - heard.toSet(), game.deck().take(2).toSet())
            assertEquals(songs.toSet(), game.deck().toSet())
        }
    }

    @Test fun startsAgainWhenAllWereHeard() {
        val firsts = (0..200).map { seed ->
            val game = Game(Random(seed)).also { it.songs = songs }
            songs.forEach(game::mark)
            game.deck(); game.mark(songs[0]) // po vyčerpání se počítá znovu
            game.deck().last()
        }
        assertEquals(setOf(songs[0]), firsts.toSet())
    }

    @Test fun changedChoiceRemembersHeardSongs() {
        val game = Game().also { it.songs = songs.take(3) }
        songs.take(3).forEach(game::mark)
        game.songs = songs
        assertEquals(songs.drop(3).toSet(), game.deck().take(2).toSet())
    }
}
