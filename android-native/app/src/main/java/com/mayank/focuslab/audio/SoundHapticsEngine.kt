package com.mayank.focuslab.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Web-Audio-equivalent procedural PCM tone synthesizer + VibrationEffect haptics,
 * controlled by a SINGLE unified Sound toggle (ON = soft tones + haptics, Silent = muted).
 * Matches exact frequencies, durations, envelopes, and haptic patterns from www/index.html L23608-23735.
 */
class SoundHapticsEngine(context: Context) {

    @Volatile
    var enabled: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 44100

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val tapScale = doubleArrayOf(440.0, 493.88, 523.25, 587.33, 659.25)

    fun tap(step: Int = 0) {
        if (!enabled) return
        vibrateTap()
        val freq = tapScale[abs(step) % tapScale.size]
        playTone(freq = freq, durationSec = 0.12, gain = 0.12, wave = Wave.SINE)
    }

    fun softMiss() {
        if (!enabled) return
        vibratePattern(longArrayOf(0, 15, 24, 15), intArrayOf(0, 140, 0, 180))
        playTone(freq = 196.0, durationSec = 0.16, gain = 0.10, wave = Wave.SINE)
    }

    fun celebrate(isBoss: Boolean = false) {
        if (!enabled) return
        vibratePattern(longArrayOf(0, 18, 26, 20), intArrayOf(0, 140, 0, 190))
        val notes = if (isBoss) {
            doubleArrayOf(392.0, 493.88, 587.33, 783.99)
        } else {
            doubleArrayOf(392.0, 493.88, 587.33)
        }
        scope.launch {
            notes.forEachIndexed { idx, freq ->
                if (idx > 0) delay(85)
                playTone(freq = freq, durationSec = 0.24, gain = 0.12, wave = Wave.SINE)
            }
        }
    }

    fun whoosh() {
        if (!enabled) return
        playSweep(startFreq = 320.0, endFreq = 640.0, durationSec = 0.11, gain = 0.06)
    }

    fun tone(freq: Double, durationSec: Double = 0.09, gain: Double = 0.12, wave: Wave = Wave.SINE) {
        if (!enabled) return
        playTone(freq, durationSec, gain.coerceIn(0.03, 0.18), wave)
    }

    fun beatTick(accent: Boolean = false) {
        if (!enabled) return
        vibrateTap()
        playTone(if (accent) 660.0 else 440.0, durationSec = 0.055, gain = if (accent) 0.13 else 0.08, wave = Wave.SINE)
    }

    enum class Wave { SINE, SQUARE, SAW }

    private fun vibrateTap() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            vib.vibrate(VibrationEffect.createOneShot(8L, 120))
        }
    }

    private fun vibratePattern(timings: LongArray, amplitudes: IntArray) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    private fun playTone(freq: Double, durationSec: Double, gain: Double, wave: Wave) {
        scope.launch {
            runCatching {
                val count = (sampleRate * durationSec).toInt().coerceAtLeast(128)
                val samples = ShortArray(count)
                val attack = (sampleRate * 0.01).toInt().coerceAtLeast(1)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val phase = 2.0 * PI * freq * t
                    val raw = when (wave) {
                        Wave.SINE -> sin(phase)
                        Wave.SQUARE -> if (sin(phase) >= 0.0) 1.0 else -1.0
                        Wave.SAW -> 2.0 * ((freq * t) % 1.0) - 1.0
                    }
                    val env = if (i < attack) {
                        i.toDouble() / attack
                    } else {
                        val decayT = (i - attack).toDouble() / (count - attack).coerceAtLeast(1)
                        exp(-4.5 * decayT)
                    }
                    val v = (raw * gain * env * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    samples[i] = v.toShort()
                }
                emitPcm(samples)
            }
        }
    }

    private fun playSweep(startFreq: Double, endFreq: Double, durationSec: Double, gain: Double) {
        scope.launch {
            runCatching {
                val count = (sampleRate * durationSec).toInt().coerceAtLeast(128)
                val samples = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val frac = i.toDouble() / count
                    val freq = startFreq + (endFreq - startFreq) * frac
                    phase += 2.0 * PI * freq / sampleRate
                    val env = sin(PI * frac)
                    samples[i] = (sin(phase) * gain * env * Short.MAX_VALUE)
                        .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                emitPcm(samples)
            }
        }
    }

    private fun emitPcm(samples: ShortArray) {
        val byteLen = samples.size * 2
        val track = AudioTrack.Builder()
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
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(byteLen)
            .build()
        track.write(samples, 0, samples.size)
        track.setNotificationMarkerPosition(samples.size)
        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(t: AudioTrack) {
                runCatching { t.release() }
            }
            override fun onPeriodicNotification(t: AudioTrack) = Unit
        })
        track.play()
    }
}
