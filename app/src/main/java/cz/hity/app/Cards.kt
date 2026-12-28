package cz.hity.app

/** youtube je ID videa, spotify nepovinné ID skladby. Skladba z cizí kartičky má jen jedno z nich, bez názvu. */
data class Song(val year: Int, val artist: String, val title: String, val youtube: String, val spotify: String = "",
                val origin: Origin = Origin.CZ, val styles: Set<Style> = emptySet(),
                /** Začátek výrazné části v sekundách, 0 když není známý. */ val hook: Int = 0,
                /** Švih od 1 (tichý zpěv) po 5 (divoká), podle něj se vybírá vizualizace. */ val pace: Int = 3)

/** Čtení kartiček. Bez závislosti na Androidu, aby šlo testovat. */
object Cards {
    private val video = Regex("""(?:youtu\.be/|(?:www\.|music\.|m\.)?youtube\.com/watch\?(?:[^#\s]*&)?v=)([A-Za-z0-9_-]{11})(?![A-Za-z0-9_-])""")
    private val track = Regex("""(?:open\.spotify\.com/(?:intl-[a-z-]+/)?track/|spotify:track:)([A-Za-z0-9]{22})(?![A-Za-z0-9])""")

    /** Vrátí skladbu podle odkazu z kartičky, u jiného textu null. */
    fun song(text: String, songs: List<Song>): Song? {
        video.find(text)?.groupValues?.get(1)?.let { id -> return songs.firstOrNull { it.youtube == id } ?: Song(0, "", "", id) }
        track.find(text)?.groupValues?.get(1)?.let { id -> return songs.firstOrNull { it.spotify == id } ?: Song(0, "", "", "", id) }
        return null
    }

    fun parse(csv: String): List<Song> = csv.lineSequence().drop(1).filter { it.isNotBlank() }.map {
        val f = it.trim().split(';')
        require(f.size == 10) { "Chybný řádek: $it" }
        Song(f[0].toInt(), f[1], f[2], f[3], f[4], Origin.entries.first { o -> o.key == f[5] },
            f[6].split(',').map { k -> Style.entries.first { s -> s.key == k } }.toSet(), f[8].toInt(), f[9].toInt())
    }.toList()
}
