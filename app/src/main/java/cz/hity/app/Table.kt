package cz.hity.app

/** Hra na zařízení: hráči se střídají a řadí skladby do svých časových os. Balíček se během hry neopakuje. */
class Table(val players: Int, private val deck: List<Song>, private val goal: Int = GOAL, /** Žetony za interpreta a název. */ val bonus: Boolean = false) {
    enum class Phase { PLACING, SHOWN, OVER }
    enum class Guess(val label: String) { ARTIST("Interpret +1"), TITLE("Název +1") }

    private val hands = List(players) { mutableListOf(deck[it]) }
    private val purse = IntArray(players)
    private val guessed = mutableSetOf<Guess>()
    private var drawn = players

    /** Po každé změně stavu, aby šla rozehraná hra uložit. */
    var changed: () -> Unit = {}

    var turn = 0
        private set
    var phase = Phase.PLACING
        private set

    /** První tah hry. */
    var first = true
        private set

    /** Skladba na tahu, do umístění skrytá. */
    var song = deck[drawn++]
        private set

    /** Místo, kam ji hráč dal, a zda tam patří. */
    var place = -1
        private set
    var correct = false
        private set

    /** Osa hráče na tahu včetně právě umístěné kartičky, i když je špatně. */
    val hand: List<Song> get() = hands[turn]
    fun hand(player: Int): List<Song> = hands[player]

    /** První, od začátku odkrytá kartička hráče. */
    fun first(player: Int) = deck[player]

    /** Počet správně zařazených kartiček hráče. */
    fun score(player: Int) = hands[player].size - if (player == turn && phase != Phase.PLACING && !correct) 1 else 0

    /** Při dobraném balíčku může být vítězů víc. */
    val winners: List<Int> get() = (0 until players).filter { p -> score(p) == (0 until players).maxOf(::score) }

    val following get() = (turn + 1) % players

    fun put(index: Int) {
        if (phase != Phase.PLACING) return
        first = false
        val line = hands[turn]
        // Stejný rok smí být na kterékoli straně.
        correct = (index == 0 || line[index - 1].year <= song.year) && (index == line.size || song.year <= line[index].year)
        line.add(index, song)
        place = index
        phase = if ((correct && line.size >= goal) || drawn == deck.size) Phase.OVER else Phase.SHOWN
        changed()
    }

    fun tokens(player: Int) = purse[player]
    fun guessed(what: Guess) = what in guessed

    /** Uznání interpreta nebo názvu po odkrytí kartičky, druhé klepnutí ho vrátí. Na správném místě kartičky nezáleží. */
    fun guess(what: Guess) {
        if (!bonus || phase != Phase.SHOWN) return
        if (guessed.add(what)) purse[turn]++ else { guessed.remove(what); purse[turn]-- }
        changed()
    }

    /** V balíčku je skladba na výměnu. */
    val more get() = drawn < deck.size

    /** Vymění skladbu za [price] žetonů, hráč zůstává na tahu. Vrací false, když chybí žetony nebo další skladba. */
    fun skip(price: Int = 0): Boolean {
        if (phase != Phase.PLACING || !more || purse[turn] < price) return false
        purse[turn] -= price
        song = deck[drawn++]
        changed()
        return true
    }

    fun next() {
        if (phase != Phase.SHOWN) return
        if (!correct) hands[turn].removeAt(place)
        guessed.clear()
        turn = following
        song = deck[drawn++]
        place = -1
        correct = false
        phase = Phase.PLACING
        changed()
    }

    /** Celý stav jako text, skladby zastupují ID videí. */
    fun save(): String {
        fun ids(songs: List<Song>) = songs.joinToString(",") { it.youtube }
        return (listOf(listOf(players, goal, bonus, turn, phase, place, correct, first).joinToString(","), purse.joinToString(","), guessed.joinToString(","),
            ids(deck.take(players)), song.youtube, ids(deck.drop(drawn))) + hands.map(::ids)).joinToString("\n")
    }

    /** Stav hry slovy pro čtečku obrazovky. */
    fun describe() = (0 until players).joinToString(". ", if (phase == Phase.PLACING) "Na tahu je ${Mark.NAMES[turn]}. " else "${song.year}, ${song.artist}: ${song.title}, ${if (correct) "správně" else "špatné místo"}. ") { p ->
        "${Mark.NAMES[p]}: body ${score(p)}" + if (bonus) ", žetony ${tokens(p)}" else ""
    }

    companion object {
        const val GOAL = 10

        /** Obnoví hru uloženou přes [save]. Vrací null, když text nesedí nebo některá vyložená skladba už v seznamu není. */
        fun load(text: String, songs: Map<String, Song>): Table? = runCatching {
            val line = text.split("\n")
            fun parts(i: Int) = line[i].split(",").filter { it.isNotEmpty() }
            val (players, goal, bonus, turn) = parts(0)
            val (phase, place, correct, first) = parts(0).drop(4)
            val deck = parts(3).map(songs::getValue) + songs.getValue(line[4]) + parts(5).mapNotNull { songs[it] }
            Table(players.toInt(), deck, goal.toInt(), bonus.toBooleanStrict()).also { t ->
                t.turn = turn.toInt(); t.phase = Phase.valueOf(phase); t.place = place.toInt(); t.correct = correct.toBooleanStrict(); t.first = first.toBooleanStrict()
                parts(1).forEachIndexed { i, n -> t.purse[i] = n.toInt() }
                parts(2).forEach { t.guessed += Guess.valueOf(it) }
                t.hands.forEachIndexed { i, h -> h.clear(); h += parts(6 + i).map(songs::getValue) }
                check(t.turn in 0 until t.players && t.hands.all { it.isNotEmpty() } && (t.phase == Phase.PLACING || t.hand[t.place] === t.song))
            }
        }.getOrNull()
        const val MAX_PLAYERS = 8
        const val PRICE = 2 // žetony za přeskočení

        /** Každý hráč musí dostat první kartičku a aspoň jednu k zařazení. */
        fun needs(players: Int) = players * 2
    }
}
