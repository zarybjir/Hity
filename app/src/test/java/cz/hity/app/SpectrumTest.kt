package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.exp
import kotlin.random.Random

class SpectrumTest {
    /** Hudba: rytmus basů, šum ve vyšších pásmech. */
    private fun fft(time: Float, bpm: Int, noise: Random) = ByteArray(1024).also { f ->
        val beat = time % (60f / bpm)
        for (i in 1..6) f[2 * i] = (110 * exp(-9 * beat)).toInt().toByte()
        for (i in 7..300) f[2 * i] = (30 * noise.nextFloat() / (1 + i / 60f)).toInt().toByte()
    }

    private fun play(fps: Int, seconds: Int, bpm: Int = 120, each: (Spectrum) -> Unit = {}): Spectrum {
        val s = Spectrum()
        val noise = Random(3)
        var read = 0f
        for (i in 0 until fps * seconds) {
            val time = i / fps.toFloat()
            if (time >= read) { s.hear(fft(time, bpm, noise), ByteArray(1024) { (128 + 40 * noise.nextFloat()).toInt().toByte() }, 0.025f); read += 0.025f }
            s.step(1f / fps, true)
            each(s)
        }
        return s
    }

    @Test fun `udery odpovidaji rytmu`() {
        assertEquals(40f, play(60, 20).hits.toFloat(), 3f)
        assertEquals(30f, play(60, 20, 90).hits.toFloat(), 3f)
    }

    @Test fun `pocet snimku za sekundu nemeni vysledek`() {
        fun mean(fps: Int): Float { var sum = 0f; var n = 0; play(fps, 10) { sum += it.level; n++ }; return sum / n }
        assertEquals(mean(30), mean(120), 0.06f)
    }

    @Test fun `jas neblika`() {
        val last = FloatArray(Spectrum.BANDS)
        var jump = 0f
        play(60, 10) { s -> for (b in last.indices) { jump = maxOf(jump, abs(s.soft[b] - last[b])); last[b] = s.soft[b] } }
        assertTrue("skok $jump", jump < 0.09f)
    }

    @Test fun `spicky jsou nad sloupci a basy tepou`() {
        var low = 1f; var high = 0f; var n = 0
        play(60, 10) { s -> for (b in s.bands.indices) assertTrue(s.caps[b] >= s.bands[b] - 0.001f); if (n++ > 120) { low = minOf(low, s.bands[1]); high = maxOf(high, s.bands[1]) } }
        assertTrue("$low az $high", high > 0.8f && low < 0.3f)
    }

    @Test fun `bez zvuku klid a po pauze ticho`() {
        val s = Spectrum()
        var last = 0f; var jump = 0f
        repeat(600) { s.step(1 / 60f, true); if (it > 60) jump = maxOf(jump, abs(s.level - last)); last = s.level }
        assertTrue(!s.heard && jump < 0.02f && s.level > 0.1f)
        repeat(300) { s.step(1 / 60f, false) }
        assertTrue(s.bands.all { it < 0.01f } && s.level < 0.01f)
    }
}
