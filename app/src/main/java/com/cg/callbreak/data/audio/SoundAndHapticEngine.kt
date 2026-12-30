package com.cg.callbreak.data.audio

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
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates crisp, lightweight procedural audio cues (card snaps, shuffles, wooden taps,
 * trick-win chimes, and victory fanfare) on a dedicated background audio thread so card
 * interactions stay locked at 60/120fps with zero worker-thread contention.
 */
class SoundAndHapticEngine(context: Context) {

    private val appContext = context.applicationContext
    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "callbreak-sfx").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }
    }
    private val sfxPending = AtomicInteger(0)
    private val musicScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var soundVolume: Float = 0.85f

    @Volatile
    var musicEnabled: Boolean = false

    @Volatile
    var musicVolume: Float = 0.35f

    @Volatile
    var vibrationEnabled: Boolean = true

    private var musicJob: kotlinx.coroutines.Job? = null

    fun setMusicActive(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled && musicJob?.isActive != true) {
            musicJob = musicScope.launch {
                val chords = listOf(
                    doubleArrayOf(220.0, 261.63, 329.63), // Am
                    doubleArrayOf(174.61, 220.0, 261.63), // F
                    doubleArrayOf(196.0, 246.94, 293.66), // G
                    doubleArrayOf(164.81, 196.0, 246.94)  // Em
                )
                var idx = 0
                while (musicEnabled) {
                    val chord = chords[idx % chords.size]
                    idx++
                    playAmbientChord(chord, durationMs = 2400)
                }
            }
        } else if (!enabled) {
            musicJob?.cancel()
            musicJob = null
        }
    }

    private fun playAmbientChord(freqs: DoubleArray, durationMs: Int) {
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return
        val samples = ShortArray(count)
        val gain = (0.09f * musicVolume).coerceIn(0f, 0.25f)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = sin(PI * t)
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * i / sampleRate)
            }
            val value = (sum / freqs.size) * env * gain
            samples[i] = (value * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(samples)
    }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun enqueueSfx(block: () -> Unit) {
        if (sfxPending.get() >= 2) return
        sfxPending.incrementAndGet()
        audioExecutor.execute {
            try {
                block()
            } finally {
                sfxPending.decrementAndGet()
            }
        }
    }

    fun playTap() {
        hapticTick(16)
        if (!soundEnabled) return
        enqueueSfx { playTone(freqStart = 520.0, freqEnd = 360.0, durationMs = 36, volume = 0.25f) }
    }

    fun playShuffle() {
        hapticTick(24)
        if (!soundEnabled) return
        enqueueSfx {
            repeat(3) {
                playNoiseBurst(durationMs = 30, volume = 0.24f)
                Thread.sleep(28)
            }
        }
    }

    fun playDeal() {
        if (!soundEnabled) return
        enqueueSfx { playNoiseBurst(durationMs = 24, volume = 0.20f) }
    }

    fun playCardPlace() {
        hapticTick(20)
        if (!soundEnabled) return
        enqueueSfx {
            playNoiseBurst(durationMs = 28, volume = 0.30f)
            playTone(freqStart = 210.0, freqEnd = 130.0, durationMs = 40, volume = 0.22f)
        }
    }

    fun playTrickWin(isHumanWinner: Boolean) {
        if (isHumanWinner) hapticTick(42)
        if (!soundEnabled) return
        enqueueSfx {
            if (isHumanWinner) {
                playTone(523.25, 523.25, 70, 0.26f)
                Thread.sleep(45)
                playTone(659.25, 659.25, 85, 0.28f)
                Thread.sleep(50)
                playTone(783.99, 783.99, 130, 0.30f)
            } else {
                playTone(392.0, 329.63, 95, 0.20f)
            }
        }
    }

    fun playRoundComplete() {
        hapticTick(50)
        if (!soundEnabled) return
        enqueueSfx {
            listOf(440.0, 554.37, 659.25, 880.0).forEachIndexed { idx, freq ->
                playTone(freq, freq, if (idx == 3) 180 else 75, 0.26f)
                Thread.sleep(55)
            }
        }
    }

    fun playVictory() {
        hapticTick(80)
        if (!soundEnabled) return
        enqueueSfx {
            val melody = listOf(523.25 to 100, 659.25 to 100, 783.99 to 110, 1046.5 to 260)
            for ((freq, ms) in melody) {
                playTone(freq, freq, ms, 0.32f)
                Thread.sleep((ms * 0.65).toLong())
            }
        }
    }

    fun hapticTick(durationMs: Long = 22) {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun playTone(freqStart: Double, freqEnd: Double, durationMs: Int, volume: Float) {
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return
        val samples = ShortArray(count)
        var phase = 0.0
        val gain = (volume * soundVolume).coerceIn(0f, 1f)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 5.0) * (1.0 - exp(-t * 60.0))
            val value = sin(phase) * env * gain
            samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(samples)
    }

    private fun playNoiseBurst(durationMs: Int, volume: Float) {
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return
        val samples = ShortArray(count)
        val rng = Random.Default
        val gain = (volume * soundVolume).coerceIn(0f, 1f)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val raw = rng.nextDouble(-1.0, 1.0)
            // Soft band-pass approximation so card snaps sound crisp, not harsh
            val filtered = (raw - prev * 0.6) * 0.7
            prev = raw
            val env = exp(-t * 14.0)
            samples[i] = (filtered * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(samples)
    }

    private fun writePcm(samples: ShortArray) {
        runCatching {
            val byteSize = samples.size * 2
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
                .setBufferSizeInBytes(maxOf(byteSize, AudioTrack.getMinBufferSize(
                    sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                )))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
            track.release()
        }
    }
}
