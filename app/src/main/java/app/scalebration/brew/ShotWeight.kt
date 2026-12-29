package app.scalebration.brew

import kotlin.math.abs

/** The weight at one moment of a shot; [timeMs] counts from the start of the timer. */
data class CurvePoint(val timeMs: Long, val grams: Double, val flow: Double)

/**
 * Follows the weight during one shot and finds the final weight after the timer has stopped.
 *
 * Weights are ignored until the first one near zero, because the cup is still included before the
 * scale has reacted to the tare command.
 */
class ShotWeight {

    var curve: List<CurvePoint> = emptyList()
        private set

    /** Set once the weight has settled or was taken. */
    var finalGrams: Double? = null
        private set

    private var stoppedMs: Long? = null

    val lastGrams: Double? get() = curve.lastOrNull()?.grams

    /** Takes a new weight; returns false if it is ignored. */
    fun add(point: CurvePoint): Boolean {
        if (finalGrams != null) return false
        if (curve.isEmpty() && abs(point.grams) > TARED_GRAMS) return false
        curve = curve + point
        if (stoppedMs != null) findFinalWeight()
        return true
    }

    fun onTimerStopped(timeMs: Long) {
        stoppedMs = timeMs
    }

    fun onTimerResumed() {
        stoppedMs = null
        finalGrams = null
    }

    /** Uses the last weight, whether it has settled or not. */
    fun takeLast() {
        if (finalGrams == null) finalGrams = lastGrams
    }

    private fun findFinalWeight() {
        val stoppedMs = stoppedMs ?: return
        val nowMs = curve.last().timeMs
        // The app notices a stop only a second later, and the cup may be gone by then.
        val recent = curve.filter { it.timeMs >= maxOf(stoppedMs, nowMs) - LOOK_BACK_MS }
        val liftedAt = recent.indices.find { i ->
            val before = recent.take(i).filter { it.timeMs >= recent[i].timeMs - LIFT_MS }
            before.isNotEmpty() && before.maxOf { it.grams } - recent[i].grams >= LIFT_GRAMS
        }
        if (liftedAt != null) {
            // Touching the cup already disturbs the weight, so go back a little further.
            val untilMs = recent[liftedAt].timeMs - TOUCH_MS
            val last = recent.lastOrNull { it.timeMs <= untilMs } ?: recent.first()
            curve = curve.takeWhile { it.timeMs <= last.timeMs }
            finalGrams = last.grams
            return
        }
        val settling = curve.filter { it.timeMs >= maxOf(stoppedMs, nowMs - SETTLED_MS) }
        val isLongEnough = nowMs - settling.first().timeMs >= SETTLED_MS - SAMPLE_TOLERANCE_MS
        if (isLongEnough && settling.maxOf { it.grams } - settling.minOf { it.grams } <= SETTLED_GRAMS) {
            finalGrams = curve.last().grams
        }
    }

    private companion object {
        const val TARED_GRAMS = 2.0

        const val SETTLED_MS = 2_000L
        const val SETTLED_GRAMS = 0.1 + 1e-6
        /** Samples don't arrive exactly two seconds apart. */
        const val SAMPLE_TOLERANCE_MS = 150L

        const val LOOK_BACK_MS = 2_000L
        const val LIFT_MS = 1_000L
        const val LIFT_GRAMS = 3.0
        const val TOUCH_MS = 500L
    }
}
