package app.scalebration.timer

enum class ShotAlert {
    /** The weight in grams has overtaken the time in seconds. */
    WEIGHT_PASSED_TIME,
    TARGET_REACHED,
}

/**
 * Decides when to alert during one shot; each alert comes at most once.
 *
 * Nothing is reported until the time leads by [REQUIRED_LEAD]. This skips the cup's weight before
 * the scale has reacted to the tare command, and small weight changes in the first moments.
 */
class ShotAlerts(private val targetGrams: Double = TARGET_GRAMS) {

    private var isArmed = false
    private val reported = mutableSetOf<ShotAlert>()

    /** Takes a new weight. After the timer has stopped, only the target can still be reached. */
    fun onWeight(elapsedSeconds: Double, grams: Double, isTimerRunning: Boolean): List<ShotAlert> {
        if (elapsedSeconds - grams >= REQUIRED_LEAD) isArmed = true
        if (!isArmed) return emptyList()
        return buildList {
            if (isTimerRunning && grams > elapsedSeconds) add(ShotAlert.WEIGHT_PASSED_TIME)
            if (grams >= targetGrams) add(ShotAlert.TARGET_REACHED)
        }.filter(reported::add)
    }

    companion object {
        const val TARGET_GRAMS = 34.0
        private const val REQUIRED_LEAD = 1.0
    }
}
