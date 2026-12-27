package cz.hity.app

data class Song(val year: Int, val artist: String, val title: String, val id: String)

/** Čtení kartiček. Bez závislosti na Androidu, aby šlo testovat. */
object Cards {
    private val link = Regex("""(?:open\.spotify\.com/(?:intl-[a-z-]+/)?track/|spotify:track:)([A-Za-z0-9]{22})(?![A-Za-z0-9])""")

    /** Vrátí ID skladby z odkazu na Spotify, u jiného textu null. */
    fun trackId(text: String): String? = link.find(text)?.groupValues?.get(1)

    fun parse(csv: String): List<Song> = csv.lineSequence().drop(1).filter { it.isNotBlank() }.map {
        val f = it.trim().split(';')
        require(f.size == 4) { "Chybný řádek: $it" }
        Song(f[0].toInt(), f[1], f[2], f[3])
    }.toList()
}
