package cz.hity.app

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/** Testovací skladba čtená tak, jak ji vrací telefon: po kouscích, se zpožděním a v nepravidelných chvílích. */
class DrumsTest {
    private val song = Score.render()
    private val n = IntArray(6); private val low = FloatArray(6); private val mid = FloatArray(6) // průměrná síla basů a melodie po částech

    /** Časy zachycených úderů. [piece] je kousek zvuku ve vzorcích, [loud] hlasitost, [plain] bez zesílení kousků. */
    private fun listen(piece: Int, loud: Float, plain: Boolean): List<List<Float>> {
        val sound = ByteArray(song.size)
        for (from in song.indices step piece) {
            val to = minOf(song.size, from + piece)
            var peak = 1e-6f; for (i in from until to) peak = max(peak, abs(song[i] * loud / 32768))
            for (i in from until to) sound[i] = (128 + (song[i] * loud / 32768 * (if (plain) 1f else 0.99f / peak) * 128).roundToInt().coerceIn(-128, 127)).toByte()
        }
        val s = Spectrum(); val r = Random(2); val pcm = ByteArray(1024); val out = List(3) { mutableListOf<Float>() }
        var t = 0.05f
        n.fill(0); low.fill(0f); mid.fill(0f)
        while (t < Score.length) {
            val span = 0.009f + 0.006f * r.nextFloat(); t += span
            val end = minOf(song.size, (t * Score.RATE).toInt())
            sound.copyInto(pcm, 0, end - 1024, end)
            val before = s.counts.clone()
            if (pcm.all { it.toInt() == -128 } || pcm.any { abs((it.toInt() and 255) - 128) > (if (plain) 0 else 2) }) s.hear(pcm, Score.RATE, span)
            s.step(span, true)
            Score.parts.indexOfFirst { t > it.from + 1 && t < it.to }.let { if (it >= 0) { n[it]++; low[it] += s.tone(true); mid[it] += s.tone(false) } }
            for (g in 0 until 3) if (s.counts[g] > before[g] && !(g == 0 && Score.bass(t))) out[g] += t
        }
        return out
    }

    @Test fun `testovaci skladba se zachyti cela`() {
        for ((piece, loud, plain) in listOf(Triple(882, 0.05f, false), Triple(1764, 0.05f, false), Triple(1764, 1f, true), Triple(1764, 0.1f, true))) {
            val found = listen(piece, loud, plain)
            val report = StringBuilder("kousek $piece, hlasitost $loud:")
            for (g in 0 until 3) {
                val left = found[g].toMutableList()
                val ok = Score.hits[g].count { h -> left.firstOrNull { it - h in -0.03f..0.09f }?.let { left.remove(it) } == true }
                report.append(" $ok/${Score.hits[g].size} navíc ${left.size} ${left.map { "%.2f".format(it) }}")
            }
            println(report)
            println("kousek basy " + low.indices.joinToString { "%.2f".format(low[it] / n[it]) } + " melodie " + mid.indices.joinToString { "%.2f".format(mid[it] / n[it]) })
            for (g in 0 until 3) {
                val ok = Score.hits[g].count { h -> found[g].any { it - h in -0.03f..0.09f } }
                assertTrue("$report", ok >= Score.hits[g].size * 0.8f && found[g].size - ok <= 12)
            }
        }
    }
}
