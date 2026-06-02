package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sin

class SoundSynth {
    var volume: Float = 0.5f // Range 0.0f to 1.0f

    suspend fun playTone(frequency: Double, durationMs: Int, type: ToneType = ToneType.SINE) = withContext(Dispatchers.Default) {
        if (volume <= 0.01f) return@withContext
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
            val sample = DoubleArray(numSamples)
            val generatedSnd = ShortArray(numSamples)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                sample[i] = when (type) {
                    ToneType.SINE -> sin(2.0 * Math.PI * frequency * t)
                    ToneType.SQUARE -> if (sin(2.0 * Math.PI * frequency * t) >= 0.0) 0.6 else -0.6
                    ToneType.TRIANGLE -> {
                        val period = 1.0 / frequency
                        val progress = (t % period) / period
                        if (progress < 0.5) {
                            -1.0 + 4.0 * progress
                        } else {
                            3.0 - 4.0 * progress
                        }
                    }
                }
                // Fade out & in gently to avoid clicks or speaker pop
                val fadePercent = 0.15
                val fadeSamples = (numSamples * fadePercent).toInt()
                val gain = when {
                    i < fadeSamples -> i.toDouble() / fadeSamples
                    i > numSamples - fadeSamples -> (numSamples - i).toDouble() / fadeSamples
                    else -> 1.0
                }
                generatedSnd[i] = (sample[i] * 32767.0 * volume * gain).toInt().coerceIn(-32768, 32767).toShort()
            }

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(generatedSnd.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(generatedSnd, 0, generatedSnd.size)
            audioTrack.play()
            
            // Wait for completion and recycle resources
            kotlinx.coroutines.delay(durationMs.toLong() + 30)
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun playPaddleHit() {
        playTone(587.33, 80, ToneType.TRIANGLE) // D5 note, pleasant synth sound
    }

    suspend fun playWallBounce() {
        playTone(392.00, 60, ToneType.SINE) // G4 note
    }

    suspend fun playScorePoint() {
        playTone(880.00, 150, ToneType.SINE) // A5 note
    }

    suspend fun playMachScorePoint() {
        playTone(220.00, 200, ToneType.SQUARE) // A3 drone buzzer
    }

    suspend fun playGameOverWin() {
        playTone(523.25, 100, ToneType.SINE) // C5
        playTone(659.25, 100, ToneType.SINE) // E5
        playTone(783.99, 250, ToneType.TRIANGLE) // G5
    }

    suspend fun playGameOverLose() {
        playTone(220.00, 120, ToneType.SQUARE)
        playTone(196.00, 120, ToneType.SQUARE)
        playTone(164.81, 300, ToneType.SQUARE)
    }

    enum class ToneType { SINE, SQUARE, TRIANGLE }
}
