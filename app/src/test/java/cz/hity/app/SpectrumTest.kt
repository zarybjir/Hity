package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class SpectrumTest {
    /** Hudba: kopák, trvalý tón a šum ve výškách. [loud] je hlasitost telefonu. */
    private fun pcm(time: Float, bpm: Int, noise: Random, loud: Float) = ByteArray(1024) { i ->
        val t = time + i / 44100f
        val beat = t % (60f / bpm)
        val v = 80 * exp(-9 * beat) * sin(2 * PI.toFloat() * 60 * t) + 18 * sin(2 * PI.toFloat() * 440 * t) + 12 * (noise.nextFloat() - 0.5f)
        (128 + v * loud).toInt().toByte()
    }

    private fun play(fps: Int, seconds: Int, bpm: Int = 120, loud: Float = 1f, each: (Spectrum) -> Unit = {}): Spectrum {
        val s = Spectrum()
        val noise = Random(3)
        var read = 0f
        for (i in 0 until fps * seconds) {
            val time = i / fps.toFloat()
            if (time >= read) { s.hear(pcm(time, bpm, noise, loud), 44100, 0.025f); read += 0.025f }
            s.step(1f / fps, true)
            each(s)
        }
        return s
    }

    @Test fun `udery odpovidaji rytmu`() {
        assertEquals(40f, play(60, 20).hits.toFloat(), 3f)
        assertEquals(30f, play(60, 20, 90).hits.toFloat(), 3f)
        assertEquals(40f, play(60, 20, loud = 0.15f).hits.toFloat(), 3f) // ztlumený telefon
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
        play(60, 10) { s -> for (b in s.bands.indices) assertTrue(s.caps[b] >= s.bands[b] - 0.001f); if (n++ > 120) { low = minOf(low, s.bands[4]); high = maxOf(high, s.bands[4]) } }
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

    @Test fun `hudba z mikrofonu dava stejne udery a ticho nic`() {
        fun room(seconds: Int, sound: (Int) -> Float): Spectrum {
            val s = Spectrum().apply { tune(true) }
            for (i in 0 until 60 * seconds) {
                s.listen(ShortArray(1024) { k -> sound(i * 735 + k).toInt().toShort() }, 44100, 1 / 60f)
                s.step(1 / 60f, true)
            }
            return s
        }
        val noise = Random(5)
        for (loud in listOf(12000f, 600f)) { // blízko a daleko od reproduktoru
            val s = room(20) { n -> val t = n / 44100f; loud * (exp(-9 * (t % 0.5f)) * sin(2 * PI.toFloat() * 90 * t) + 0.2f * sin(2 * PI.toFloat() * 440 * t)) + 20 * (noise.nextFloat() - 0.5f) }
            assertTrue(s.heard)
            assertEquals(40f, s.hits.toFloat(), 4f)
        }
        val still = room(5) { 0f }
        assertTrue(!still.heard && still.hits == 0)
        assertTrue(!room(5) { 30 * (noise.nextFloat() - 0.5f) }.heard)
    }

    /** Hlas: tón s vyššími harmonickými, který se zvolna nadechne a lehce se chvěje. Slabika trvá 0,7 s. */
    private fun voice(t: Float): Float {
        val k = (t / 0.7f).toInt(); val at = t - k * 0.7f
        val pitch = floatArrayOf(147f, 165f, 131f, 175f, 147f)[k % 5]
        val breath = min(1f, at / 0.07f) * min(1f, (0.7f - at) / 0.12f)
        val phase = 2 * PI.toFloat() * pitch * at + 0.25f * sin(2 * PI.toFloat() * 5.5f * at)
        var v = 0f; for (h in 1..12) v += sin(phase * h) / (h * h * 0.4f + 1)
        return 0.3f * breath * v
    }

    /** Skladba stlačená na jednu hlasitost: hlas a kytara hrají pořád, akord přijde každých 0,6 s. */
    @Test fun `nastupy vyskoci i bez bicich`() {
        val s = Spectrum(); val pcm = ByteArray(1024); var peak = 0f; val rest = mutableListOf<Float>(); var most = 0f; var least = 1f; s.temper(2)
        for (i in 0 until 60 * 15) {
            for (k in pcm.indices) { val t = i / 60f + k / 44100f; val a = t % 0.6f; val n = (t / 0.6f).toInt()
                val loud = if (n % 8 < 4) 1f else 0.45f; var v = 0.25f * voice(t); for (h in 1..6) v += 0.14f * exp(-5 * a) * sin(2 * PI.toFloat() * (196f + 33 * (n % 3)) * h * a)
                pcm[k] = (128 + v * loud * 127).toInt().coerceIn(0, 255).toByte() }
            s.hear(pcm, 44100, 1 / 60f, 0.1f); s.step(1 / 60f, true)
            if (i > 300) { val a = (i / 60f) % 0.6f; if (a < 0.15f) peak = max(peak, s.pulse) else if (a > 0.45f) rest += s.pulse; most = max(most, s.swell); least = min(least, s.swell) }
        }
        assertTrue("nástup $peak, mezi nimi ${rest.average()}", peak > 0.6f && rest.average() < 0.25)
        assertTrue("hlasitost $least až $most", most - least > 0.5f)
        assertTrue("nástupů ${s.accents}", s.accents in 12..40)
    }

    @Test fun `zpev je jemny a bici razne`() {
        fun run(plain: Boolean, pace: Int = 3, sound: (Float) -> Float): Pair<Spectrum, Float> {
            val s = Spectrum(); val pcm = ByteArray(1024); var most = 0f; var seen = 0; s.temper(pace)
            for (i in 0 until 60 * 20) {
                val v = FloatArray(1024) { sound(i / 60f + it / 44100f) }
                val scale = if (plain) 1f else 0.99f / max(1e-4f, v.maxOf { abs(it) })
                for (k in pcm.indices) pcm[k] = (128 + v[k] * scale * 127).toInt().coerceIn(0, 255).toByte()
                s.hear(pcm, 44100, 1 / 60f, if (plain) 0f else 0.05f); s.step(1 / 60f, true)
                if (s.hits > seen) { seen = s.hits; if (i > 180) most = max(most, s.power[0]) }
            }
            return s to most
        }
        val noise = Random(4)
        val drums = { t: Float -> val a = t % 0.5f; val b = (t + 0.5f) % 1f
            0.6f * exp(-12 * a) * sin(2 * PI.toFloat() * (55 * a + 1.2f * (1 - exp(-40 * a)))) + 0.25f * exp(-300 * a) * (noise.nextFloat() * 2 - 1) + 0.3f * exp(-18 * b) * (noise.nextFloat() * 2 - 1) }
        val (calm, soft) = run(true, sound = ::voice)
        assertTrue("zpěv: bicí ${calm.drive}, úder $soft", calm.drive < 0.2f && soft < 0.4f)
        val (dance, hard) = run(true, sound = drums)
        assertTrue("bicí: ${dance.drive}, úder $hard", dance.drive > 0.7f && hard > 0.8f)
        assertTrue(run(false, sound = drums).first.drive > 0.7f)
        val (quiet, tap) = run(true, 1, drums)
        assertTrue("tichá skladba: ${quiet.drive}, úder $tap", quiet.drive <= 0.15f && tap < 0.3f)
        assertTrue(run(true, 5, ::voice).first.drive >= 0.69f)
    }
}
