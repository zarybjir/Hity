package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TableTest {
    private fun songs(vararg years: Int) = years.mapIndexed { i, y -> Song(y, "I$i", "S$i", "id$i") }

    @Test fun correctCardStaysAndTurnMoves() {
        val t = Table(2, songs(1980, 1990, 1970, 2000, 1985))
        assertEquals(1970, t.song.year)
        t.put(0)
        assertTrue(t.correct)
        assertEquals(listOf(1970, 1980), t.hand.map { it.year })
        assertEquals(2, t.score(0))
        t.next()
        assertEquals(1, t.turn)
        assertEquals(2000, t.song.year)
        t.put(1)
        assertTrue(t.correct)
        t.next()
        assertEquals(0, t.turn)
        assertEquals(listOf(1970, 1980), t.hand.map { it.year })
    }

    @Test fun wrongCardIsShownThenDiscarded() {
        val t = Table(1, songs(1980, 1990, 1995, 1999))
        t.put(0)
        assertFalse(t.correct)
        assertEquals(listOf(1990, 1980), t.hand.map { it.year })
        assertEquals(1, t.score(0))
        t.next()
        assertEquals(listOf(1980), t.hand.map { it.year })
    }

    @Test fun sameYearFitsBothSides() {
        for (side in 0..1) assertTrue(Table(1, songs(1980, 1980, 1990)).also { it.put(side) }.correct)
    }

    @Test fun everyPlaceIsJudged() {
        for (place in 0..3) {
            val t = Table(1, songs(1970, 1980, 1990, 1985, 2000))
            t.put(1); t.next(); t.put(2); t.next()
            t.put(place)
            assertEquals(place == 2, t.correct)
        }
    }

    @Test fun firstToGoalWins() {
        val t = Table(2, songs(1950, 1950, 1960, 1960, 1970, 1970, 1980), goal = 3)
        t.put(1); t.next(); t.put(1); t.next(); t.put(2)
        assertEquals(Table.Phase.OVER, t.phase)
        assertEquals(listOf(0), t.winners)
        t.next()
        assertEquals(0, t.turn)
    }

    @Test fun emptyDeckEndsGame() {
        val t = Table(2, songs(1950, 1950, 1960, 1960))
        t.put(1); t.next(); t.put(0)
        assertEquals(Table.Phase.OVER, t.phase)
        assertEquals(listOf(0), t.winners)
        val tie = Table(2, songs(1950, 1950, 1960, 1960))
        tie.put(1); tie.next(); tie.put(1)
        assertEquals(listOf(0, 1), tie.winners)
    }

    @Test fun secondPlacementIsIgnored() {
        val t = Table(1, songs(1980, 1990, 1995))
        t.put(1); t.put(0)
        assertEquals(2, t.hand.size)
    }

    @Test fun deckStartsWithUnheardSongs() {
        val all = songs(*IntArray(20) { 1950 + it })
        val game = Game(Random(1)).also { it.songs = all }
        val heard = game.deck().take(5).onEach(game::mark).toSet()
        val deck = game.deck()
        assertEquals(all.toSet(), deck.toSet())
        assertEquals(heard, deck.takeLast(5).toSet())
    }

    @Test fun smallestDeckWorksForEveryCount() {
        for (n in 1..Table.MAX_PLAYERS) {
            val t = Table(n, songs(*IntArray(Table.needs(n)) { 1950 + it }))
            while (t.phase != Table.Phase.OVER) { t.put(t.hand.size); t.next() }
            repeat(n) { assertEquals(2, t.score(it)) }
        }
    }

    @Test fun skippedCardIsReplacedAndTurnStays() {
        val t = Table(2, songs(1980, 1990, 1970, 2000, 1985))
        assertTrue(t.skip())
        assertEquals(0, t.turn)
        assertEquals(2000, t.song.year)
        assertTrue(t.first)
        assertEquals(1, t.score(0))
        t.put(1)
        assertTrue(t.correct)
        assertFalse(t.skip()) // po umístění už ne
        t.next()
        assertEquals(1985, t.song.year)
        assertFalse(t.skip()) // balíček je prázdný
        assertEquals(1985, t.song.year)
    }

    @Test fun tokensPayForSkip() {
        val t = Table(2, songs(1980, 1990, 1970, 2000, 1985, 1986, 1987, 1988), bonus = true)
        t.guess(Table.Guess.ARTIST) // před odkrytím nejde
        assertEquals(0, t.tokens(0))
        assertFalse(t.skip(2))
        t.put(1) // i při špatném místě
        assertFalse(t.correct)
        t.guess(Table.Guess.ARTIST); t.guess(Table.Guess.TITLE)
        assertEquals(2, t.tokens(0))
        t.guess(Table.Guess.TITLE) // oprava omylu
        assertEquals(1, t.tokens(0))
        t.guess(Table.Guess.TITLE)
        t.next()
        assertFalse(t.guessed(Table.Guess.ARTIST))
        assertEquals(0, t.tokens(1))
        assertFalse(t.skip(2)) // žetony soupeře neplatí
        assertTrue(t.skip()) // vadná skladba zdarma
        t.put(0); t.next()
        assertTrue(t.skip(2))
        assertEquals(0, t.turn)
        assertEquals(0, t.tokens(0))
        assertEquals(1, t.score(0))
    }

    @Test fun noTokensWithoutBonus() {
        val t = Table(1, songs(1980, 1990, 1970))
        t.put(1)
        t.guess(Table.Guess.ARTIST)
        assertEquals(0, t.tokens(0))
    }

    /** Uložená a obnovená hra pokračuje úplně stejně jako ta původní. */
    @Test fun savedGameContinuesTheSame() {
        for (seed in 0..60) {
            val r = Random(seed); val songs = List(40) { Song(1950 + r.nextInt(70), "I$it", "S$it", "id-_$it") }; val all = songs.associateBy { it.youtube }
            var a = Table(1 + seed % 4, songs, goal = 5, bonus = seed % 2 == 0)
            var steps = 0
            while (a.phase != Table.Phase.OVER && steps++ < 200) {
                val text = a.save(); val b = Table.load(text, all)!!
                assertEquals(text, b.save()); assertEquals(List(a.players, a::hand), List(a.players, b::hand)); assertEquals(List(a.players, a::score), List(a.players, b::score)); assertEquals(a.first(0), b.first(0)); assertEquals(a.more, b.more)
                a = b
                when {
                    a.phase == Table.Phase.SHOWN && r.nextInt(3) == 0 -> a.guess(Table.Guess.entries.random(r))
                    a.phase == Table.Phase.SHOWN -> a.next()
                    r.nextInt(6) == 0 && a.more -> a.skip()
                    else -> a.put(r.nextInt(a.hand.size + 1))
                }
            }
            assertEquals(Table.Phase.OVER, a.phase)
        }
    }

    @Test fun savedGameWithUnknownSongs() {
        val songs = songs(1980, 1990, 1970, 2000, 1985, 1995); val text = Table(2, songs).save()
        fun without(i: Int) = Table.load(text, (songs - songs[i]).associateBy { it.youtube })
        assertEquals(null, without(0)) // vyložená kartička
        assertEquals(null, without(2)) // skladba na tahu
        val t = without(4)!! // skladba v balíčku jen vypadne
        t.skip(); assertEquals(2000, t.song.year); t.skip(); assertEquals(1995, t.song.year); assertFalse(t.more)
        assertEquals(null, Table.load("nesmysl", emptyMap()))
    }

    @Test fun everyChangeIsAnnounced() {
        var n = 0
        val t = Table(2, songs(1980, 1990, 1970, 2000, 1985, 1995), bonus = true).apply { changed = { n++ } }
        t.skip(); t.put(0); t.guess(Table.Guess.TITLE); t.next()
        assertEquals(4, n)
    }
}
