package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class FanfareTest {
    private val sound = Fanfare.sound
    private fun power(from: Float, to: Float): Double {
        val a = (from * Fanfare.RATE).toInt() * 2; val b = (to * Fanfare.RATE).toInt() * 2
        var sum = 0.0; for (i in a until b) sum += (sound[i] / 32768.0).let { it * it }
        return sqrt(sum / (b - a))
    }

    @Test fun zvukJeCelyAneprebuzeny() {
        assertEquals((Fanfare.LENGTH * Fanfare.RATE).toInt() * 2, sound.size)
        assertTrue(sound.all { abs(it.toInt()) < 32000 })
        assertTrue(power(0.2f, 5f) > 0.08)
        assertTrue(abs(sound.last().toInt()) < 40)
    }

    @Test fun hlavniUderJeNejsilnejsi() = assertTrue(power(Fanfare.PEAK, Fanfare.PEAK + 1) > power(0.5f, 5f) * 1.2)

    @Test fun ohnostrojDohoriDoKonceFanfary() {
        assertTrue(Fanfare.shells.all { it.at + 2.4f < Fanfare.LENGTH })
        assertEquals(1, Fanfare.shells.count { it.kind == Shell.Kind.MARK && it.at == Fanfare.PEAK })
    }

    @Test fun fanfaraSePripraviPredKoncem() {
        val deck = List(12) { Song(1950 + it, "a$it", "b$it", "") }
        val t = Table(2, deck, goal = 4)
        assertTrue(!t.closing)
        t.put(t.hand.size) // druhá správně zařazená kartička, do čtyř chybí dvě
        assertTrue(t.closing)
    }
}
