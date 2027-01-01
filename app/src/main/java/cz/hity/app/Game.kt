package cz.hity.app

import kotlin.random.Random

/** Balíček pro hru na zařízení. Změna výběru nezapomene, co už zaznělo. [heard] jsou ID videí, [save] je po změně uloží. */
class Game(private val random: Random = Random.Default, heard: Set<String> = emptySet(), private val save: (Set<String>) -> Unit = {}) {
    var songs: List<Song> = emptyList()
    private val heard = heard.toMutableSet()

    /** Zamíchaný výběr. Co ještě nezaznělo, je první. */
    fun deck(): List<Song> {
        if (songs.all { it.youtube in heard }) { heard -= songs.map { it.youtube }.toSet(); save(heard.toSet()) }
        return songs.shuffled(random).sortedBy { it.youtube in heard }
    }

    fun mark(song: Song) { if (heard.add(song.youtube)) save(heard.toSet()) }
}
