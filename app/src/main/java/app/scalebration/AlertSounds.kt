package app.scalebration

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.util.Log
import app.scalebration.timer.ShotAlert
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Plays a different sound for each alert, always on the phone's own speaker. The sounds are alarms, so they are
 * heard even if the phone is silent. Android's alarm volume is only changed while a sound plays.
 * Must be used on the main thread.
 */
class AlertSounds(context: Context) {

    private val audio = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var track: AudioTrack? = null

    /** The user's alarm volume and the one set instead; null while nothing plays. */
    private var changedVolume: ChangedVolume? = null

    fun play(alert: ShotAlert, volumePercent: Int) {
        endSound()
        val samples = when (alert) {
            ShotAlert.WEIGHT_PASSED_TIME -> beeps(count = 1, lengthMs = 400, frequencyHz = 1000.0)
            ShotAlert.TARGET_CLOSE -> beeps(count = 3, lengthMs = 125, frequencyHz = 2000.0)
        }
        // A missing sound must not end the brew, whatever the phone's audio system has to complain about.
        try {
            track = createTrack(samples)
            setVolume(volumePercent)
            track?.play()
        } catch (e: RuntimeException) {
            Log.w(TAG, "No sound available", e)
            endSound()
            return
        }
        handler.postDelayed(::endSound, samples.size * 1000L / SAMPLE_RATE + OUTPUT_DELAY_MS)
    }

    fun release() = endSound()

    private fun createTrack(samples: ShortArray): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
            .build()
        track.write(samples, 0, samples.size)
        // Without this, alarms also play on a connected Bluetooth speaker.
        track.preferredDevice = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        return track
    }

    private fun setVolume(percent: Int) {
        val max = audio.getStreamMaxVolume(STREAM)
        val volume = (max * percent / 100.0).roundToInt().coerceIn(audio.getStreamMinVolume(STREAM), max)
        val before = audio.getStreamVolume(STREAM)
        if (volume == before) return
        changedVolume = ChangedVolume(before, volume)
        audio.setStreamVolume(STREAM, volume, 0)
    }

    private fun endSound() {
        handler.removeCallbacksAndMessages(null)
        track?.release()
        track = null
        // Keeps the volume if the user has changed it in the meantime.
        changedVolume?.let { if (audio.getStreamVolume(STREAM) == it.during) audio.setStreamVolume(STREAM, it.before, 0) }
        changedVolume = null
    }

    private class ChangedVolume(val before: Int, val during: Int)

    private companion object {
        const val TAG = "AlertSounds"
        const val STREAM = AudioManager.STREAM_ALARM
        const val SAMPLE_RATE = 48_000

        /** Silence before the first beep, in which the changed volume takes effect. */
        const val LEAD_MS = 60

        /** The phone may still be playing for this long after the last sample was due. */
        const val OUTPUT_DELAY_MS = 300L

        /** Fades every beep in and out, because it would click otherwise. */
        const val FADE_MS = 5

        /** The pauses between the beeps are as long as the beeps. */
        fun beeps(count: Int, lengthMs: Int, frequencyHz: Double): ShortArray {
            val lead = LEAD_MS * SAMPLE_RATE / 1000
            val length = lengthMs * SAMPLE_RATE / 1000
            val fade = FADE_MS * SAMPLE_RATE / 1000
            val samples = ShortArray(lead + length * (2 * count - 1))
            for (beep in 0 until count) {
                for (i in 0 until length) {
                    val gain = (minOf(i, length - 1 - i) / fade.toDouble()).coerceAtMost(1.0)
                    val value = gain * sin(2 * PI * frequencyHz * i / SAMPLE_RATE)
                    samples[lead + 2 * beep * length + i] = (value * Short.MAX_VALUE).roundToInt().toShort()
                }
            }
            return samples
        }
    }
}
