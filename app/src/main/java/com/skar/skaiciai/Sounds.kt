package com.skar.skaiciai

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Short sound effects, made from sine tones so the app needs no audio files. */
class Sounds {
    private val right = track(listOf(1047.0 to 90, 1319.0 to 170))
    private val wrong = track(listOf(330.0 to 150, 247.0 to 260))
    private val finish = track(listOf(784.0 to 110, 988.0 to 110, 1175.0 to 110, 1568.0 to 320))

    fun right() = play(right)
    fun wrong() = play(wrong)
    fun finish() = play(finish)

    fun release() {
        listOf(right, wrong, finish).forEach { it?.release() }
    }

    private fun play(track: AudioTrack?) {
        if (track == null) return
        try {
            track.stop()
            track.reloadStaticData()
            track.play()
        } catch (_: IllegalStateException) {
            // A missing sound is never worth a crash.
        }
    }

    /** Builds a static track from notes given as (frequency in Hz, length in ms). */
    private fun track(notes: List<Pair<Double, Int>>): AudioTrack? {
        val samples = ArrayList<Short>()
        for ((freq, ms) in notes) {
            val n = RATE * ms / 1000
            val attack = RATE * 5 / 1000
            for (i in 0 until n) {
                val t = i.toDouble() / RATE
                val envelope = minOf(1.0, i.toDouble() / attack) * exp(-3.0 * i / n)
                samples += (sin(2 * PI * freq * t) * envelope * VOLUME * Short.MAX_VALUE).toInt().toShort()
            }
        }
        val data = samples.toShortArray()
        return try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(data.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
                .also { it.write(data, 0, data.size) }
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        const val RATE = 44_100
        const val VOLUME = 0.35
    }
}
