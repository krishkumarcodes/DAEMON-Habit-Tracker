package com.showden.daemon.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun playComplete(soundPack: String) {
        when (soundPack) {
            "crt" -> playToneSequence(listOf(523.25 to 45, 783.99 to 70), square = true)
            "minimal" -> playToneSequence(listOf(330.0 to 25), square = false, gain = 0.25f)
            "focus_tone" -> playToneSequence(listOf(440.0 to 60, 659.25 to 85), square = false, gain = 0.30f)
            "automaton_pack" -> playToneSequence(listOf(659.25 to 35, 987.77 to 55), square = true, gain = 0.24f)
            "cipher_pack" -> playToneSequence(listOf(740.0 to 28, 1108.73 to 48), square = false, gain = 0.28f)
            else -> playToneSequence(listOf(587.33 to 50, 880.0 to 85), square = false)
        }
    }

    fun playAscended(soundPack: String) {
        when (soundPack) {
            "crt" -> playToneSequence(listOf(523.25 to 55, 659.25 to 55, 783.99 to 55, 1046.5 to 120), square = true)
            "minimal" -> playToneSequence(listOf(440.0 to 40, 660.0 to 70), square = false, gain = 0.3f)
            "focus_tone" -> playToneSequence(listOf(392.0 to 70, 523.25 to 70, 783.99 to 140), square = false, gain = 0.32f)
            "automaton_pack" -> playToneSequence(listOf(587.33 to 45, 783.99 to 45, 1174.66 to 110), square = true, gain = 0.26f)
            "cipher_pack" -> playToneSequence(listOf(659.25 to 45, 880.0 to 45, 1318.5 to 120), square = false, gain = 0.30f)
            else -> playToneSequence(listOf(523.25 to 60, 659.25 to 60, 783.99 to 60, 1046.5 to 130), square = false)
        }
    }

    fun playTimerDone(soundPack: String) {
        playToneSequence(
            listOf(880.0 to 90, 0.0 to 40, 880.0 to 90, 0.0 to 40, 1174.66 to 150),
            square = soundPack == "crt" || soundPack == "automaton_pack"
        )
    }

    private fun playToneSequence(
        notes: List<Pair<Double, Int>>,
        square: Boolean,
        gain: Float = 0.35f
    ) {
        scope.launch {
            try {
                val sampleRate = 22050
                val totalSamples = notes.sumOf { (_, ms) -> (sampleRate * ms) / 1000 }
                if (totalSamples <= 0) return@launch

                val buffer = ShortArray(totalSamples)
                var offset = 0
                for ((freq, ms) in notes) {
                    val count = (sampleRate * ms) / 1000
                    for (i in 0 until count) {
                        val env = exp(-3.5 * i / count.coerceAtLeast(1)).toFloat()
                        val sample = if (freq <= 0.0) {
                            0f
                        } else {
                            val phase = 2.0 * PI * freq * i / sampleRate
                            val raw = if (square) if (sin(phase) >= 0) 1f else -1f else sin(phase).toFloat()
                            raw * gain * env
                        }
                        if (offset < buffer.size) {
                            buffer[offset++] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                val totalMs = notes.sumOf { it.second }.toLong() + 80L
                kotlinx.coroutines.delay(totalMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // AudioTrack may fail in headless test environments; ignore safely
            }
        }
    }
}
