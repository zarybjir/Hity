package cz.hity.app

import kotlin.random.Random

/** Balíček pro hru na zařízení. Změna výběru nezapomene, co už zaznělo. */
class Game(private val random: Random = Random.Default) {
    var songs: List<Song> = emptyList()
    private val heard = mutableSetOf<Song>()

    /** Zamíchaný výběr. Co ještě nezaznělo, je první. */
    fun deck(): List<Song> {
        if (heard.containsAll(songs)) heard.removeAll(songs.toSet())
        return songs.shuffled(random).sortedBy { it in heard }
    }

    fun mark(song: Song) { heard += song }
}
