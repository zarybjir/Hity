package cz.hity.app

/** Hra na obrazovce: hráči se střídají a řadí skladby do svých časových os. Balíček se během hry neopakuje. */
class Table(val players: Int, private val deck: List<Song>, private val goal: Int = GOAL) {
    enum class Phase { PLACING, SHOWN, OVER }

    private val hands = List(players) { mutableListOf(deck[it]) }
    private var drawn = players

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
    }

    /** Vymění skladbu, kterou nejde pustit. Hráč zůstává na tahu. Vrací false, když v balíčku žádná další není. */
    fun skip(): Boolean {
        if (phase != Phase.PLACING || drawn == deck.size) return false
        song = deck[drawn++]
        return true
    }

    fun next() {
        if (phase != Phase.SHOWN) return
        if (!correct) hands[turn].removeAt(place)
        turn = following
        song = deck[drawn++]
        place = -1
        correct = false
        phase = Phase.PLACING
    }

    companion object {
        const val GOAL = 10
        const val MAX_PLAYERS = 8

        /** Každý hráč musí dostat první kartičku a aspoň jednu k zařazení. */
        fun needs(players: Int) = players * 2
    }
}
