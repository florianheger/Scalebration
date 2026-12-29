package app.scalebration.timer

import app.scalebration.detection.PumpEvent

enum class TimerPhase {
    /** Waiting for the pump. */
    LISTENING,
    RUNNING,
    STOPPED,
}

/**
 * The espresso stopwatch; a new one waits for the pump. Every action returns the new state; actions
 * that make no sense in the current phase change nothing. All times are
 * `SystemClock.elapsedRealtimeNanos()`, which is also the clock of the sensor timestamps.
 */
data class EspressoTimer(
    val phase: TimerPhase = TimerPhase.LISTENING,
    val startNs: Long = 0,
    val endNs: Long = 0,
    /** Whether the end of the pump vibration stops the timer. */
    val stopsAutomatically: Boolean = true,
    /** Whether the app stopped the timer, so that the user may correct it with [resume]. */
    val canResume: Boolean = false,
) {
    fun start(nowNs: Long): EspressoTimer =
        if (phase == TimerPhase.LISTENING) EspressoTimer(TimerPhase.RUNNING, startNs = nowNs) else this

    fun stop(nowNs: Long): EspressoTimer =
        if (phase == TimerPhase.RUNNING) copy(phase = TimerPhase.STOPPED, endNs = nowNs) else this

    /** Undoes an automatic stop. The time since then counts, and only [stop] ends the timer now. */
    fun resume(): EspressoTimer =
        if (phase == TimerPhase.STOPPED && canResume) {
            copy(phase = TimerPhase.RUNNING, stopsAutomatically = false, canResume = false)
        } else {
            this
        }

    /** The sensor is no longer read. A running timer goes on, but must be stopped by hand. */
    fun detectionLost(): EspressoTimer =
        if (phase == TimerPhase.RUNNING) copy(stopsAutomatically = false) else this

    fun onPumpEvent(event: PumpEvent): EspressoTimer = when {
        event is PumpEvent.Started -> start(event.timestampNs)
        event is PumpEvent.Stopped && phase == TimerPhase.RUNNING && stopsAutomatically ->
            // Never before the start, in case the user pressed Start after the pump had stopped.
            stop(maxOf(event.timestampNs, startNs)).copy(canResume = true)
        else -> this
    }

    fun elapsedNs(nowNs: Long): Long = when (phase) {
        TimerPhase.LISTENING -> 0
        TimerPhase.RUNNING -> (nowNs - startNs).coerceAtLeast(0)
        TimerPhase.STOPPED -> endNs - startNs
    }
}
