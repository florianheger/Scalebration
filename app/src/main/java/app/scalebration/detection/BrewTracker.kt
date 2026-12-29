package app.scalebration.detection

/** A detected brew; [endNs] is null while the pump is still running. */
data class DetectedBrew(val startNs: Long, val endNs: Long? = null)

/** Runs the detector over one recording and lists the brews, with times counted from the first sample. */
class BrewTracker(config: PumpDetector.Config = PumpDetector.Config()) {

    private val detector = PumpDetector(config)
    private var firstTimestampNs: Long? = null

    var brews: List<DetectedBrew> = emptyList()
        private set

    val strength: Double get() = detector.strength

    /** Returns true if [brews] changed. */
    fun onSample(timestampNs: Long, x: Float, y: Float, z: Float): Boolean {
        val first = firstTimestampNs ?: timestampNs.also { firstTimestampNs = it }
        when (val event = detector.onSample(timestampNs, x, y, z)) {
            is PumpEvent.Started -> brews = brews + DetectedBrew(event.timestampNs - first)
            is PumpEvent.Stopped -> brews = brews.dropLast(1) + brews.last().copy(endNs = event.timestampNs - first)
            null -> return false
        }
        return true
    }
}
