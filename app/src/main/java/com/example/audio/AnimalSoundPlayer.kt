package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.AnimalSoundKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class AnimalSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    fun playAnimalSound(kind: AnimalSoundKind) {
        scope.launch {
            val samples = when (kind) {
                AnimalSoundKind.CAT -> concat(
                    glideTone(520.0, 820.0, 260, 0.45),
                    glideTone(820.0, 460.0, 320, 0.40)
                )
                AnimalSoundKind.DOG -> concat(
                    glideTone(320.0, 170.0, 140, 0.55),
                    silence(90),
                    glideTone(340.0, 160.0, 160, 0.55)
                )
                AnimalSoundKind.BIRD -> concat(
                    glideTone(1400.0, 2200.0, 110, 0.35),
                    silence(50),
                    glideTone(1600.0, 2400.0, 110, 0.35),
                    silence(50),
                    glideTone(1500.0, 2300.0, 130, 0.35)
                )
                AnimalSoundKind.COW -> glideTone(165.0, 125.0, 680, 0.50)
                AnimalSoundKind.LION -> concat(
                    glideTone(140.0, 95.0, 350, 0.60),
                    glideTone(115.0, 75.0, 420, 0.55)
                )
                AnimalSoundKind.ELEPHANT -> concat(
                    glideTone(280.0, 620.0, 260, 0.50),
                    glideTone(620.0, 440.0, 320, 0.45)
                )
                AnimalSoundKind.SHEEP -> concat(
                    vibratoTone(340.0, 12.0, 220, 0.45),
                    silence(60),
                    vibratoTone(330.0, 12.0, 260, 0.42)
                )
                AnimalSoundKind.FROG -> concat(
                    glideTone(190.0, 320.0, 130, 0.50),
                    silence(100),
                    glideTone(200.0, 360.0, 150, 0.50)
                )
                AnimalSoundKind.DUCK -> concat(
                    glideTone(430.0, 290.0, 140, 0.50),
                    silence(70),
                    glideTone(420.0, 280.0, 150, 0.50)
                )
                AnimalSoundKind.RABBIT -> concat(
                    glideTone(440.0, 780.0, 110, 0.38),
                    silence(60),
                    glideTone(520.0, 920.0, 120, 0.38)
                )
            }
            playPcm(samples)
        }
    }

    fun playSuccessChime() {
        scope.launch {
            val samples = concat(
                glideTone(523.25, 523.25, 110, 0.40),
                glideTone(659.25, 659.25, 110, 0.40),
                glideTone(783.99, 783.99, 190, 0.45)
            )
            playPcm(samples)
        }
    }

    fun playBadgeFanfare() {
        scope.launch {
            val samples = concat(
                glideTone(523.25, 523.25, 110, 0.40),
                glideTone(659.25, 659.25, 110, 0.40),
                glideTone(783.99, 783.99, 120, 0.42),
                glideTone(1046.5, 1046.5, 280, 0.48)
            )
            playPcm(samples)
        }
    }

    private fun glideTone(startHz: Double, endHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val envelope = when {
                t < 0.08 -> t / 0.08
                t > 0.80 -> (1.0 - t) / 0.20
                else -> 1.0
            }
            val wave = sin(phase) * 0.75 + sin(phase * 2.0) * 0.25
            out[i] = (wave * envelope * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun vibratoTone(baseHz: Double, vibratoHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val timeSec = i.toDouble() / sampleRate
            val freq = baseHz + sin(2.0 * PI * vibratoHz * timeSec) * 28.0
            phase += 2.0 * PI * freq / sampleRate
            val envelope = exp(-t * 1.4) * (if (t < 0.08) t / 0.08 else 1.0)
            out[i] = (sin(phase) * envelope * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun silence(durationMs: Int): ShortArray {
        return ShortArray((sampleRate * durationMs) / 1000)
    }

    private fun concat(vararg arrays: ShortArray): ShortArray {
        val total = arrays.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (arr in arrays) {
            arr.copyInto(result, offset)
            offset += arr.size
        }
        return result
    }

    private fun playPcm(samples: ShortArray) {
        try {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samples.size * 2)
            val paddedSamples = if (samples.size * 2 < minBuffer) {
                samples.copyOf(minBuffer / 2)
            } else {
                samples
            }
            val bufferSize = maxOf(minBuffer, paddedSamples.size * 2)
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(paddedSamples, 0, paddedSamples.size)
            track.play()
            val durationMs = (samples.size * 1000L) / sampleRate + 150L
            Thread.sleep(durationMs)
            track.stop()
            track.release()
        } catch (_: Exception) {
        }
    }
}
