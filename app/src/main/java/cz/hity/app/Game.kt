package cz.hity.app

import kotlin.random.Random

/** Hra bez kartiček. Skladba se zopakuje, až když zazní všechny ostatní z výběru. */
class Game(private val random: Random = Random.Default) {
    /** Vybrané skladby. Změna výběru nezapomene, co už zaznělo. */
    var songs: List<Song> = emptyList()
    private val heard = mutableSetOf<Song>()

    /** Skladba, která čeká na tip nebo už je odhalená. Mimo hru null. */
    var song: Song? = null
        private set
    var revealed = false
        private set
    private var last: Song? = null

    fun next(): Song {
        if (heard.containsAll(songs)) heard.removeAll(songs.toSet())
        val rest = songs.filter { it !in heard }
        val s = (rest - setOfNotNull(last)).ifEmpty { rest }.random(random)
        heard += s
        last = s
        song = s
        revealed = false
        return s
    }

    /** Zamíchaný výběr pro hru na obrazovce. Co ještě nezaznělo, je první. */
    fun deck(): List<Song> = songs.shuffled(random).sortedBy { it in heard }

    fun mark(song: Song) { heard += song }

    fun reveal() { revealed = song != null }

    fun close() { song = null; revealed = false }
}

/** Kdy se v hře bez kartiček zobrazí odpověď. Tlačítko funguje vždy. */
enum class Reveal(val label: String, val hint: String) {
    FLIP("Po otočení telefonu displejem dolů", "Odpověď se zobrazí po otočení telefonu displejem dolů."),
    TIMER("Po 3 sekundách hraní", "Odpověď se zobrazí po 3 sekundách hraní.");

    companion object {
        fun of(name: String?) = entries.firstOrNull { it.name == name } ?: FLIP
    }
}

/** Pozná otočení displejem dolů ze zrychlení v ose kolmé na displej. */
class Flip {
    private var up = false
    private var since = -1L

    /** Vrátí true jednou, když telefon po poloze displejem nahoru leží půl sekundy displejem dolů. */
    fun update(z: Float, ms: Long): Boolean {
        if (z > 3f) up = true
        if (z > -7f) { since = -1; return false }
        if (since < 0) since = ms
        if (!up || ms - since < 500) return false
        up = false
        return true
    }
}
