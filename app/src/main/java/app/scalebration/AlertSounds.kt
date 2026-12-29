package app.scalebration

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import app.scalebration.timer.ShotAlert

/** Plays a different sound for each alert, at the phone's media volume. */
class AlertSounds {

    // Android throws a RuntimeException if it has no audio channel left.
    private val tones: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME)
    } catch (e: RuntimeException) {
        Log.w("AlertSounds", "No sound available", e)
        null
    }

    fun play(alert: ShotAlert) {
        when (alert) {
            // One long beep
            ShotAlert.WEIGHT_PASSED_TIME -> tones?.startTone(ToneGenerator.TONE_CDMA_ONE_MIN_BEEP, 400)
            // Three short, higher beeps
            ShotAlert.TARGET_REACHED -> tones?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 750)
        }
    }

    fun release() {
        tones?.release()
    }
}
