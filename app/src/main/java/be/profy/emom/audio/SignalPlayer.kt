package be.profy.emom.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.util.Log
import be.profy.emom.core.MS_PER_SECOND
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Plays the audio cues used during a workout by synthesizing short sine-wave tones
 * with AudioTrack: a soft tick for the 3-2-1 warning, and a gentle two-note chime
 * (rather than a harsh beep) marking the start of prep/each new minute.
 */
class SignalPlayer {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun playWarningBeep() {
        playSamples(generateTone(frequencyHz = 880.00, durationMs = 160, amplitude = 0.7)) // A5
    }

    fun playStartTone() {
        val first = generateTone(frequencyHz = 392.00, durationMs = 110, amplitude = 0.28) // G4
        val second = generateTone(frequencyHz = 587.33, durationMs = 260, amplitude = 0.28) // D5
        playSamples(first + second)
    }

    /**
     * Heads-up that the next round is the special one: a rising three-note arpeggio,
     * deliberately unlike both the single warning tick and the two-note round start.
     */
    fun playSpecialWarning() {
        val first = generateTone(frequencyHz = 523.25, durationMs = 130, amplitude = 0.32) // C5
        val second = generateTone(frequencyHz = 659.25, durationMs = 130, amplitude = 0.32) // E5
        val third = generateTone(frequencyHz = 783.99, durationMs = 320, amplitude = 0.32) // G5
        playSamples(first + second + third)
    }

    fun release() = Unit

    private fun generateTone(
        frequencyHz: Double,
        durationMs: Int,
        amplitude: Double,
    ): ShortArray {
        val sampleCount = (SAMPLE_RATE * durationMs / MS_PER_SECOND).toInt()
        val fadeSamples = (SAMPLE_RATE * FADE_MS / MS_PER_SECOND).toInt().coerceAtLeast(1)
        val samples = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            val angle = 2.0 * PI * i * frequencyHz / SAMPLE_RATE
            val fadeIn = (i.toDouble() / fadeSamples).coerceIn(0.0, 1.0)
            val fadeOut = ((sampleCount - i).toDouble() / fadeSamples).coerceIn(0.0, 1.0)
            val envelope = min(fadeIn, fadeOut)
            samples[i] = (sin(angle) * envelope * amplitude * Short.MAX_VALUE).toInt().toShort()
        }
        return samples
    }

    private fun playSamples(samples: ShortArray) {
        runCatching {
            val attributes =
                AudioAttributes
                    .Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            val format =
                AudioFormat
                    .Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            val track =
                AudioTrack(
                    attributes,
                    format,
                    samples.size * 2,
                    AudioTrack.MODE_STATIC,
                    AudioManager.AUDIO_SESSION_ID_GENERATE,
                )
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = samples.size * MS_PER_SECOND / SAMPLE_RATE
            mainHandler.postDelayed({ track.release() }, durationMs + RELEASE_MARGIN_MS)
        }.onFailure { Log.w(TAG, "Could not play a sound", it) }
    }

    companion object {
        private const val TAG = "SignalPlayer"
        private const val SAMPLE_RATE = 44100
        private const val FADE_MS = 15
        private const val RELEASE_MARGIN_MS = 100L
    }
}
