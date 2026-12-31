package cz.hity.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.util.Log
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Testovací skladba pro zkoušku zvuku. Nástroje hrají nejdřív každý sám, na konci všechny najednou. Časy úderů jsou známé,
 * takže jde spočítat, kolik jich aplikace zachytila. Zvuk vzniká výpočtem, bez souboru.
 */
object Score {
    const val RATE = 44100
    private const val BEAT = 0.5f
    class Part(val name: String, val from: Float, val beats: Int, val kick: Boolean = false, val snare: Boolean = false, val hat: Boolean = false, val bass: Boolean = false, val lead: Boolean = false) { val to = from + beats * BEAT }

    val parts = listOf(
        Part("jen kopák", 0.5f, 8, kick = true),
        Part("jen virbl", 5.5f, 8, snare = true),
        Part("jen činel", 10.5f, 8, hat = true),
        Part("jen basa", 15.5f, 8, bass = true),
        Part("jen melodie, bez úderů", 20.5f, 8, lead = true),
        Part("všechno najednou", 25.5f, 24, kick = true, snare = true, hat = true, bass = true, lead = true))
    val length = parts.last().to + 0.5f

    /** Časy úderů kopáku, virblu a činelu v sekundách. */
    val hits: List<List<Float>> = listOf(
        parts.filter { it.kick }.flatMap { p -> List(p.beats) { p.from + it * BEAT } },
        parts.filter { it.snare }.flatMap { p -> List(p.beats) { it }.filter { !p.kick || it % 2 == 1 }.map { p.from + it * BEAT } },
        parts.filter { it.hat }.flatMap { p -> List(p.beats * 2) { it }.filter { !p.kick || it % 2 == 1 }.map { p.from + it * BEAT / 2 } })

    /** Tóny basy se od kopáku nedají odlišit, světlo basů proto rozsvítí právem. */
    fun bass(time: Float) = parts.any { it.bass && !it.kick && time > it.from - 0.1f && time < it.to + 0.2f }

    fun part(time: Float) = parts.lastOrNull { time >= it.from - 0.4f }

    fun render(): ShortArray {
        val x = FloatArray((length * RATE).toInt())
        val noise = Random(4)
        val pi = 2 * PI.toFloat()
        fun add(at: Float, long: Float, wave: (Float) -> Float) {
            val from = (at * RATE).toInt()
            for (i in 0 until (long * RATE).toInt()) if (from + i < x.size) x[from + i] += wave(i / RATE.toFloat())
        }
        fun tone(at: Float, long: Float, f: Float, loud: Float, over: Int, fade: Float) = add(at, long) { t ->
            var v = 0f; for (k in 1..over) v += sin(pi * f * k * t) / k
            loud * v * min(1f, t * 120) * min(1f, (long - t) * 50) * exp(-t * fade)
        }
        for (t in hits[0]) add(t, 0.28f) { 0.75f * exp(-it * 13) * sin(pi * (52 * it + 3.2f * (1 - exp(-it * 32)))) }
        for (t in hits[1]) add(t, 0.2f) { 0.42f * exp(-it * 22) * (noise.nextFloat() * 2 - 1) + 0.26f * exp(-it * 26) * sin(pi * 190 * it) }
        for (t in hits[2]) { var a = 0f; var b = 0f; add(t, 0.08f) { val n = noise.nextFloat() * 2 - 1; val h = n - 2 * a + b; b = a; a = n; 0.12f * exp(-it * 55) * h } }
        for (p in parts) for (i in 0 until p.beats) {
            val t = p.from + i * BEAT
            if (p.bass) { val f = BASS[i / 4 % 4]; tone(t, BEAT * 0.45f, f, 0.2f, 5, 2f); tone(t + BEAT / 2, BEAT * 0.45f, f * 2, 0.16f, 5, 2f) }
            if (p.lead) for (k in 0..1) tone(t + k * BEAT / 2, BEAT * 0.45f, LEAD[(i * 2 + k) % LEAD.size], 0.13f, 4, 3f)
        }
        return ShortArray(x.size) { (x[it].coerceIn(-1f, 1f) * 32000).toInt().toShort() }
    }

    private val BASS = floatArrayOf(55f, 43.65f, 65.41f, 49f)
    private val LEAD = floatArrayOf(440f, 523.25f, 659.25f, 523.25f, 349.23f, 440f, 523.25f, 440f, 392f, 523.25f, 659.25f, 783.99f, 587.33f, 493.88f, 392f, 493.88f)
}

/** Přehraje vypočítaný zvuk stejnou cestou jako hudební přehrávač, bez zadání testovací skladbu [Score]. */
class Tune(private val length: Float = Score.length, private val channels: Int = 1, sound: () -> ShortArray = Score::render) {
    @Volatile private var track: AudioTrack? = null
    @Volatile private var run = true
    private val stamp = AudioTimestamp()
    /** Skladba dohrála. */
    @Volatile var over = false
        private set

    init {
        Thread({
            try { play(sound()) } catch (e: Exception) { Log.w("Hity", "Zvuk nejde přehrát", e) }
            over = true
            track?.let { track = null; it.release() }
        }, "skladba").start()
    }

    private fun play(sound: ShortArray) {
        val mask = if (channels == 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO
        val least = AudioTrack.getMinBufferSize(Score.RATE, mask, AudioFormat.ENCODING_PCM_16BIT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(Score.RATE).setChannelMask(mask).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(maxOf(least, Score.RATE / 2 * channels)).build()
        track = t
        t.play()
        var at = 0
        while (run && at < sound.size) { val n = t.write(sound, at, minOf(2048, sound.size - at)); check(n >= 0) { "zápis $n" }; at += n }
        if (run) { t.stop(); Thread.sleep(400) } else { t.pause(); t.flush() }
    }

    /** Které místo skladby je právě slyšet, v sekundách. */
    @Synchronized fun time(): Float {
        if (over) return length
        val t = track ?: return 0f
        return runCatching {
            if (t.getTimestamp(stamp) && stamp.framePosition > 0) (stamp.framePosition + (System.nanoTime() - stamp.nanoTime) * Score.RATE / 1_000_000_000L) / Score.RATE.toFloat()
            else (t.playbackHeadPosition.toLong() and 0xFFFFFFFFL) / Score.RATE.toFloat()
        }.getOrDefault(0f)
    }

    fun stop() { run = false }
}
