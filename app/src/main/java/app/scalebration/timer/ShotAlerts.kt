package app.scalebration.timer

enum class ShotAlert {
    /** The weight in grams has overtaken the time in seconds. */
    WEIGHT_PASSED_TIME,
    /** The target weight is close enough to stop the machine. */
    TARGET_CLOSE,
}

/**
 * Decides when to alert during one shot; each alert comes at most once.
 *
 * [alertGrams] is the weight for [ShotAlert.TARGET_CLOSE]; without it, that alert never comes.
 *
 * Nothing is reported until the time leads by [REQUIRED_LEAD]. This skips the cup's weight before
 * the scale has reacted to the tare command, and small weight changes in the first moments.
 */
class ShotAlerts(private val alertGrams: Double?) {

    private var isArmed = false
    private val reported = mutableSetOf<ShotAlert>()

    /** Takes a new weight. After the timer has stopped, only the target can still get close. */
    fun onWeight(elapsedSeconds: Double, grams: Double, isTimerRunning: Boolean): List<ShotAlert> {
        if (elapsedSeconds - grams >= REQUIRED_LEAD) isArmed = true
        if (!isArmed) return emptyList()
        return buildList {
            if (isTimerRunning && grams > elapsedSeconds) add(ShotAlert.WEIGHT_PASSED_TIME)
            if (alertGrams != null && grams >= alertGrams) add(ShotAlert.TARGET_CLOSE)
        }.filter(reported::add)
    }

    private companion object {
        const val REQUIRED_LEAD = 1.0
    }
}
