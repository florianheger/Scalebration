package app.scalebration.timer

import app.scalebration.detection.PumpEvent

enum class TimerPhase {
    IDLE,

    /** Waiting for the pump. */
    READY,
    RUNNING,

    /** Stopped, but may still be continued. */
    STOPPED,
    FINISHED,
}

/**
 * The espresso stopwatch. Every action returns the new state; actions that make no sense in the
 * current phase change nothing. All times are `SystemClock.elapsedRealtimeNanos()`, which is also
 * the clock of the sensor timestamps.
 */
data class EspressoTimer(
    val phase: TimerPhase = TimerPhase.IDLE,
    val startNs: Long = 0,
    val endNs: Long = 0,
    /** Whether the end of the pump vibration stops the timer. */
    val stopsAutomatically: Boolean = true,
    /** Whether the app stopped the timer, so that the user may correct it with [resume]. */
    val canResume: Boolean = false,
) {
    fun ready(): EspressoTimer =
        if (phase == TimerPhase.IDLE || phase == TimerPhase.FINISHED) EspressoTimer(TimerPhase.READY) else this

    fun start(nowNs: Long): EspressoTimer =
        if (phase == TimerPhase.RUNNING || phase == TimerPhase.STOPPED) {
            this
        } else {
            EspressoTimer(TimerPhase.RUNNING, startNs = nowNs)
        }

    fun stop(nowNs: Long): EspressoTimer =
        if (phase == TimerPhase.RUNNING) copy(phase = TimerPhase.STOPPED, endNs = nowNs) else this

    /** Undoes an automatic stop. The time since then counts, and only [stop] ends the timer now. */
    fun resume(): EspressoTimer =
        if (phase == TimerPhase.STOPPED && canResume) {
            copy(phase = TimerPhase.RUNNING, stopsAutomatically = false, canResume = false)
        } else {
            this
        }

    /** Ends the brew, or cancels waiting for the pump. */
    fun finish(): EspressoTimer = when (phase) {
        TimerPhase.READY -> EspressoTimer()
        TimerPhase.STOPPED -> copy(phase = TimerPhase.FINISHED, canResume = false)
        else -> this
    }

    /** The sensor is no longer read. A running timer goes on, but must be stopped by hand. */
    fun detectionLost(): EspressoTimer =
        if (phase == TimerPhase.RUNNING) copy(stopsAutomatically = false) else finish()

    fun onPumpEvent(event: PumpEvent): EspressoTimer = when {
        event is PumpEvent.Started && phase == TimerPhase.READY -> start(event.timestampNs)
        event is PumpEvent.Stopped && phase == TimerPhase.RUNNING && stopsAutomatically ->
            // Never before the start, in case the user pressed Start after the pump had stopped.
            stop(maxOf(event.timestampNs, startNs)).copy(canResume = true)
        else -> this
    }

    fun elapsedNs(nowNs: Long): Long = when (phase) {
        TimerPhase.IDLE, TimerPhase.READY -> 0
        TimerPhase.RUNNING -> (nowNs - startNs).coerceAtLeast(0)
        TimerPhase.STOPPED, TimerPhase.FINISHED -> endNs - startNs
    }
}
