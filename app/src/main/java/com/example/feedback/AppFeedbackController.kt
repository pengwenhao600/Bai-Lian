package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

internal data class ToneSegment(
    val frequencyHz: Double,
    val startMs: Int,
    val durationMs: Int,
    val attackMs: Int = 14,
    val releaseMs: Int = 45,
    val harmonicMix: Double = 0.08,
    val gain: Double = 0.16
)

enum class FeedbackCue(
    val vibrationTimings: LongArray,
    val vibrationAmplitudes: IntArray
) {
    /** Answering correctly on Check: bright energetic short-short-strong upward burst. */
    ANSWER_CORRECT(
        vibrationTimings = longArrayOf(0L, 18L, 28L, 24L, 34L, 78L),
        vibrationAmplitudes = intArrayOf(0, 135, 0, 175, 0, 225)
    ),

    /** Answering incorrectly on Check: low grounded long-short downward thud. */
    ANSWER_WRONG(
        vibrationTimings = longArrayOf(0L, 110L, 48L, 36L),
        vibrationAmplitudes = intArrayOf(0, 185, 0, 135)
    ),

    /** Normal unit study completion: celebratory short-short-long cadence. */
    LESSON_COMPLETE(
        vibrationTimings = longArrayOf(0L, 24L, 34L, 38L, 42L, 145L),
        vibrationAmplitudes = intArrayOf(0, 135, 0, 175, 0, 225)
    ),

    /** Review passed (error rate <= 40%): uplifting short-medium-long celebration. */
    REVIEW_PASS(
        vibrationTimings = longArrayOf(0L, 24L, 28L, 40L, 32L, 62L, 38L, 160L),
        vibrationAmplitudes = intArrayOf(0, 140, 0, 170, 0, 200, 0, 235)
    ),

    /** Review failed (error rate > 40%): deep double-long + short tail. */
    REVIEW_FAIL(
        vibrationTimings = longArrayOf(0L, 145L, 55L, 175L, 45L, 32L),
        vibrationAmplitudes = intArrayOf(0, 195, 0, 220, 0, 130)
    )
}

internal object FeedbackToneSynth {
    const val SAMPLE_RATE = 44_100

    fun segmentsFor(cue: FeedbackCue): List<ToneSegment> = when (cue) {
        // Spirited, uplifting ascending D-major fanfare for correct answers
        FeedbackCue.ANSWER_CORRECT -> listOf(
            ToneSegment(frequencyHz = 587.33, startMs = 0, durationMs = 110, attackMs = 8, releaseMs = 42, harmonicMix = 0.09, gain = 0.21),
            ToneSegment(frequencyHz = 739.99, startMs = 58, durationMs = 115, attackMs = 8, releaseMs = 45, harmonicMix = 0.09, gain = 0.22),
            ToneSegment(frequencyHz = 880.00, startMs = 116, durationMs = 130, attackMs = 8, releaseMs = 50, harmonicMix = 0.10, gain = 0.22),
            ToneSegment(frequencyHz = 1174.66, startMs = 176, durationMs = 270, attackMs = 10, releaseMs = 130, harmonicMix = 0.12, gain = 0.21)
        )

        // Mellow, low-pitched, descending cadence for wrong answers (non-harsh)
        FeedbackCue.ANSWER_WRONG -> listOf(
            ToneSegment(frequencyHz = 293.66, startMs = 0, durationMs = 165, attackMs = 14, releaseMs = 70, harmonicMix = 0.05, gain = 0.19),
            ToneSegment(frequencyHz = 220.00, startMs = 115, durationMs = 255, attackMs = 16, releaseMs = 115, harmonicMix = 0.04, gain = 0.21)
        )

        // Warm celebratory ascending arpeggio on unit study completion
        FeedbackCue.LESSON_COMPLETE -> listOf(
            ToneSegment(frequencyHz = 523.25, startMs = 0, durationMs = 130, attackMs = 10, releaseMs = 50, harmonicMix = 0.07, gain = 0.18),
            ToneSegment(frequencyHz = 659.25, startMs = 72, durationMs = 135, attackMs = 10, releaseMs = 50, harmonicMix = 0.08, gain = 0.19),
            ToneSegment(frequencyHz = 783.99, startMs = 144, durationMs = 150, attackMs = 10, releaseMs = 55, harmonicMix = 0.09, gain = 0.20),
            ToneSegment(frequencyHz = 1046.50, startMs = 220, durationMs = 310, attackMs = 12, releaseMs = 145, harmonicMix = 0.10, gain = 0.20)
        )

        // Inspiring, bright triumphant cadence when review passes (<= 40% wrong)
        FeedbackCue.REVIEW_PASS -> listOf(
            ToneSegment(frequencyHz = 392.00, startMs = 0, durationMs = 120, attackMs = 10, releaseMs = 45, harmonicMix = 0.07, gain = 0.18),
            ToneSegment(frequencyHz = 493.88, startMs = 65, durationMs = 125, attackMs = 10, releaseMs = 45, harmonicMix = 0.08, gain = 0.19),
            ToneSegment(frequencyHz = 587.33, startMs = 130, durationMs = 135, attackMs = 10, releaseMs = 50, harmonicMix = 0.09, gain = 0.20),
            ToneSegment(frequencyHz = 783.99, startMs = 198, durationMs = 155, attackMs = 10, releaseMs = 60, harmonicMix = 0.10, gain = 0.21),
            ToneSegment(frequencyHz = 987.77, startMs = 270, durationMs = 310, attackMs = 12, releaseMs = 150, harmonicMix = 0.11, gain = 0.20)
        )

        // Deep, gentle downward 3-note cadence when review fails (> 40% wrong)
        FeedbackCue.REVIEW_FAIL -> listOf(
            ToneSegment(frequencyHz = 349.23, startMs = 0, durationMs = 155, attackMs = 16, releaseMs = 65, harmonicMix = 0.05, gain = 0.17),
            ToneSegment(frequencyHz = 293.66, startMs = 115, durationMs = 165, attackMs = 16, releaseMs = 70, harmonicMix = 0.04, gain = 0.18),
            ToneSegment(frequencyHz = 220.00, startMs = 235, durationMs = 270, attackMs = 18, releaseMs = 125, harmonicMix = 0.04, gain = 0.19)
        )
    }

    fun synthesizePcm(cue: FeedbackCue): ShortArray {
        val segments = segmentsFor(cue)
        val totalMs = segments.maxOfOrNull { it.startMs + it.durationMs }?.coerceAtLeast(24) ?: 24
        val totalSamples = (SAMPLE_RATE * totalMs) / 1000
        val mixBuffer = DoubleArray(totalSamples)

        for (seg in segments) {
            val startSample = (SAMPLE_RATE * seg.startMs) / 1000
            val toneSamples = ((SAMPLE_RATE * seg.durationMs) / 1000).coerceAtLeast(1)
            val attackSamples = min((SAMPLE_RATE * seg.attackMs) / 1000, toneSamples / 2).coerceAtLeast(1)
            val releaseSamples = min((SAMPLE_RATE * seg.releaseMs) / 1000, toneSamples / 2).coerceAtLeast(1)

            for (i in 0 until toneSamples) {
                val idx = startSample + i
                if (idx >= mixBuffer.size) break

                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val progress = i.toDouble() / toneSamples.toDouble()

                val attack = if (i < attackSamples) {
                    0.5 * (1.0 - cos(PI * i.toDouble() / attackSamples.toDouble()))
                } else {
                    1.0
                }
                val rem = toneSamples - 1 - i
                val release = if (rem < releaseSamples) {
                    0.5 * (1.0 - cos(PI * rem.toDouble() / releaseSamples.toDouble()))
                } else {
                    1.0
                }
                val decay = exp(-2.5 * progress)
                val envelope = attack * decay * release

                val fundamental = sin(2.0 * PI * seg.frequencyHz * t)
                val harmonic2 = sin(2.0 * PI * (seg.frequencyHz * 2.0) * t) * seg.harmonicMix
                val mixed = (fundamental + harmonic2) / (1.0 + seg.harmonicMix)

                mixBuffer[idx] += mixed * envelope * seg.gain
            }
        }

        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val clamped = mixBuffer[i].coerceIn(-0.92, 0.92)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}

class AppFeedbackController(context: Context) {
    private val appContext = context.applicationContext
    private val scheduler: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor()
    private val pcmCache = ConcurrentHashMap<FeedbackCue, ShortArray>()
    private val playSequence = AtomicLong(0L)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticEnabled: Boolean = true

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var released = false

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    fun play(cue: FeedbackCue) {
        if (released) return
        if (hapticEnabled) {
            triggerVibration(cue)
        }
        if (soundEnabled) {
            val seq = playSequence.incrementAndGet()
            triggerSound(cue, seq)
        }
    }

    private fun triggerVibration(cue: FeedbackCue) {
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitudes = if (vib.hasAmplitudeControl()) {
                    cue.vibrationAmplitudes
                } else {
                    cue.vibrationAmplitudes.map { if (it == 0) 0 else VibrationEffect.DEFAULT_AMPLITUDE }.toIntArray()
                }
                vib.vibrate(VibrationEffect.createWaveform(cue.vibrationTimings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(cue.vibrationTimings, -1)
            }
        }
    }

    private fun triggerSound(cue: FeedbackCue, seq: Long) {
        if (released || scheduler.isShutdown) return
        scheduler.execute {
            if (released || !soundEnabled || seq != playSequence.get()) return@execute
            runCatching {
                val samples = pcmCache.getOrPut(cue) { FeedbackToneSynth.synthesizePcm(cue) }
                if (samples.isEmpty()) return@runCatching

                val byteBufferSize = samples.size * 2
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
                            .setSampleRate(FeedbackToneSynth.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteBufferSize)
                    .build()

                activeTrack?.let { prev ->
                    runCatching {
                        if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) prev.stop()
                        prev.release()
                    }
                }
                activeTrack = track

                track.write(samples, 0, samples.size)
                track.setVolume(0.55f)
                track.play()

                val durationMs = (samples.size * 1000L) / FeedbackToneSynth.SAMPLE_RATE
                scheduler.schedule(
                    {
                        if (activeTrack === track) {
                            activeTrack = null
                        }
                        runCatching {
                            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
                            track.release()
                        }
                    },
                    durationMs + 90L,
                    TimeUnit.MILLISECONDS
                )
            }
        }
    }

    fun release() {
        released = true
        runCatching {
            activeTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
                track.release()
            }
            activeTrack = null
            scheduler.shutdownNow()
        }
    }
}

val LocalAppFeedback = staticCompositionLocalOf<AppFeedbackController?> { null }
