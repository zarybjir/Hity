package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FanfareTest {
    /** Délka zvuku je v poslední stránce souboru Ogg jako počet vzorků. */
    @Test fun zvukOdpovidaDelceOhnostroje() {
        val b = File("src/main/res/raw/fanfara.ogg").readBytes()
        val last = (b.size - 27 downTo 0).first { b[it] == 'O'.code.toByte() && b[it + 1] == 'g'.code.toByte() && b[it + 2] == 'g'.code.toByte() && b[it + 3] == 'S'.code.toByte() }
        var samples = 0L; for (k in 7 downTo 0) samples = samples shl 8 or (b[last + 6 + k].toLong() and 255)
        assertEquals(Fanfare.LENGTH, samples / 44100f, 0.05f)
    }

    @Test fun ohnostrojDohoriDoKonceFanfary() {
        assertTrue(Fanfare.shells.all { it.at + 2.4f < Fanfare.LENGTH })
        assertEquals(1, Fanfare.shells.count { it.kind == Shell.Kind.MARK && it.at == Fanfare.PEAK })
    }
}
