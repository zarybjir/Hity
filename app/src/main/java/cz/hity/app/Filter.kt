package cz.hity.app

/** Hodnota filtru. Klíč se ukládá do nastavení, proto se nesmí měnit. */
interface Choice { val key: String; val label: String }

enum class Origin(override val key: String, override val label: String) : Choice {
    CZ("CZ", "České písničky"), WORLD("SVET", "Světové");
}

enum class Style(override val key: String, override val label: String) : Choice {
    SUMMER("leto", "Letní party"), DANCE("tanec", "Disco a taneční"), POP("pop", "Pop"), ROCK("rock", "Rock a metal"),
    SLOW("plouzaky", "Ploužáky"), FOLK("folk", "Folk a táborák"), RAP("rap", "Rap a hip hop"), FILM("film", "Film a pohádky");
}

enum class Decade(override val key: String, override val label: String) : Choice {
    OLD("1950", "Do 1959"), S60("1960", "60. léta"), S70("1970", "70. léta"), S80("1980", "80. léta"),
    S90("1990", "90. léta"), S00("2000", "2000–09"), S10("2010", "2010–19"), S20("2020", "Od 2020");

    companion object {
        fun of(year: Int) = entries.last { it == OLD || year >= it.key.toInt() }
    }
}

/** Výběr skladeb do hry. Skupina, ve které není vybráno nic, neomezuje. */
data class Filter(val origins: Set<Origin> = emptySet(), val decades: Set<Decade> = emptySet(), val styles: Set<Style> = emptySet()) {
    fun pick(songs: List<Song>) = songs.filter { s ->
        (origins.isEmpty() || s.origin in origins) && (decades.isEmpty() || Decade.of(s.year) in decades) &&
            (styles.isEmpty() || s.styles.any { it in styles })
    }
}
