package com.vortex.upipaymentannouncer.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Synthesises every chime at runtime, so the APK ships no audio assets.
 * Each chime is a mix of decaying sine partials.
 */
object ChimePlayer {
    private const val RATE = 22050

    private class Buf(ms: Int) {
        val data = FloatArray(RATE * ms / 1000)
        fun tone(startMs: Int, freq: Double, durMs: Int, amp: Double, decay: Double, partials: List<Pair<Double, Double>> = listOf(1.0 to 1.0), bendTo: Double? = null) {
            val start = RATE * startMs / 1000
            val len = RATE * durMs / 1000
            for (i in 0 until len) {
                val idx = start + i
                if (idx >= data.size) break
                val t = i.toDouble() / RATE
                val progress = i.toDouble() / len
                val f = if (bendTo != null) freq + (bendTo - freq) * progress else freq
                val attack = min(1.0, i / (RATE * 0.004))
                val env = attack * exp(-decay * t)
                var s = 0.0
                for ((mult, a) in partials) s += a * sin(2 * PI * f * mult * t)
                data[idx] += (amp * env * s).toFloat()
            }
        }

        fun pcm(): ShortArray {
            val peak = data.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1f)
            val gain = 0.9f / peak
            return ShortArray(data.size) { (data[it] * gain * Short.MAX_VALUE).toInt().toShort() }
        }
    }

    private fun build(id: String): Buf? = when (id) {
        "beep" -> Buf(420).apply {
            tone(0, 1046.5, 140, 0.8, 6.0)
            tone(170, 1318.5, 240, 0.8, 5.0)
        }
        "kaching" -> Buf(800).apply {
            tone(0, 2093.0, 120, 0.5, 18.0)
            tone(40, 2637.0, 120, 0.5, 18.0)
            tone(80, 3136.0, 700, 0.7, 6.0, listOf(1.0 to 1.0, 2.0 to 0.25))
            tone(90, 4186.0, 600, 0.35, 7.0)
        }
        "coin" -> Buf(900).apply {
            var t = 0
            var gap = 220
            var amp = 0.9
            repeat(6) {
                tone(t, 2900.0, 160, amp, 22.0, listOf(1.0 to 1.0, 1.5 to 0.4))
                t += gap; gap = (gap * 0.65).toInt(); amp *= 0.75
            }
        }
        "bell" -> Buf(1300).apply {
            tone(0, 1568.0, 900, 0.8, 4.0, listOf(1.0 to 1.0, 2.0 to 0.5, 3.0 to 0.25))
            tone(380, 1568.0, 900, 0.55, 4.5, listOf(1.0 to 1.0, 2.0 to 0.5, 3.0 to 0.25))
        }
        "temple" -> Buf(2000).apply {
            tone(0, 392.0, 2000, 0.9, 1.6, listOf(1.0 to 1.0, 2.76 to 0.45, 5.4 to 0.25, 8.9 to 0.1))
        }
        "tabla" -> Buf(600).apply {
            tone(0, 190.0, 260, 1.0, 12.0, bendTo = 110.0)
            tone(220, 520.0, 220, 0.7, 16.0, listOf(1.0 to 1.0, 2.0 to 0.3))
            tone(330, 620.0, 240, 0.6, 16.0, listOf(1.0 to 1.0, 2.0 to 0.3))
        }
        "ding" -> Buf(700).apply {
            tone(0, 1760.0, 700, 0.8, 5.0, listOf(1.0 to 1.0, 1.5 to 0.3))
        }
        else -> null
    }

    private val cache = HashMap<String, ShortArray>()

    /** Plays the chime and blocks until it finishes. Call off the main thread. */
    fun playBlocking(id: String, times: Int = 1) {
        val pcm = synchronized(cache) { cache.getOrPut(id) { build(id)?.pcm() ?: return } }
        repeat(times) {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(pcm.size * 1000L / RATE + 60)
            } catch (_: Exception) {
            } finally {
                runCatching { track.stop() }
                track.release()
            }
        }
    }
}
