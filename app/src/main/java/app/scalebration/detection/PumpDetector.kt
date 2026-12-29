package app.scalebration.detection

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Timestamps are on the clock of the samples and backdated to when the pump really started or stopped. */
sealed interface PumpEvent {
    val timestampNs: Long

    data class Started(override val timestampNs: Long) : PumpEvent
    data class Stopped(override val timestampNs: Long) : PumpEvent
}

/**
 * Recognises a running espresso pump in accelerometer samples.
 *
 * Vibration pumps shake the machine at mains frequency. The detector therefore measures only how
 * strong the vibration is at [Config.frequencyHz], which leaves out most knocks and other appliances.
 *
 * Needs clearly more than 200 samples per second: at 200, a grinder running at 150 Hz looks
 * exactly like a pump at 50 Hz.
 */
class PumpDetector(private val config: Config = Config()) {

    data class Config(
        val frequencyHz: Double = 50.0,
        /** Vibration at [frequencyHz] from which the pump counts as running, in m/s² (RMS). */
        val threshold: Double = 0.6,
        /** How long the threshold must be exceeded. Longer than the window, so one knock is not enough. */
        val startHoldNs: Long = 300_000_000,
        /** How long the vibration must be gone. */
        val stopHoldNs: Long = 1_000_000_000,
    )

    /** Latest vibration at the pump frequency in m/s² (RMS). */
    var strength = 0.0
        private set

    private class Sample(val timestampNs: Long, val x: Float, val y: Float, val z: Float)

    private val window = ArrayDeque<Sample>()
    private var lastMeasuredNs: Long? = null
    private var aboveSinceNs: Long? = null
    private var lastAboveNs = 0L
    private var isRunning = false

    /** Takes the next sample (m/s²) and returns an event if it completes a detection. */
    fun onSample(timestampNs: Long, x: Float, y: Float, z: Float): PumpEvent? {
        val previous = window.lastOrNull()
        if (previous != null && timestampNs - previous.timestampNs > MAX_GAP_NS) window.clear()
        window.addLast(Sample(timestampNs, x, y, z))
        while (timestampNs - window.first().timestampNs > WINDOW_NS) window.removeFirst()

        val isFull = timestampNs - window.first().timestampNs > WINDOW_NS * 9 / 10
        val isDue = lastMeasuredNs.let { it == null || timestampNs - it >= MEASURE_INTERVAL_NS }
        if (!isFull || !isDue) return null

        lastMeasuredNs = timestampNs
        strength = measureStrength()
        return update(centerNs = timestampNs - WINDOW_NS / 2)
    }

    private fun update(centerNs: Long): PumpEvent? {
        if (strength >= config.threshold) {
            lastAboveNs = centerNs
            val since = aboveSinceNs ?: centerNs.also { aboveSinceNs = it }
            if (!isRunning && centerNs - since >= config.startHoldNs) {
                isRunning = true
                return PumpEvent.Started(since)
            }
        } else {
            aboveSinceNs = null
            if (isRunning && centerNs - lastAboveNs >= config.stopHoldNs) {
                isRunning = false
                return PumpEvent.Stopped(lastAboveNs)
            }
        }
        return null
    }

    /** RMS over all three axes at the pump frequency: a single Fourier bin with a Hann window. */
    private fun measureStrength(): Double {
        val count = window.size
        val meanX = window.sumOf { it.x.toDouble() } / count
        val meanY = window.sumOf { it.y.toDouble() } / count
        val meanZ = window.sumOf { it.z.toDouble() } / count
        val startNs = window.first().timestampNs
        val spanNs = (window.last().timestampNs - startNs).toDouble()

        var weights = 0.0
        val re = DoubleArray(3)
        val im = DoubleArray(3)
        for (sample in window) {
            val offsetNs = sample.timestampNs - startNs
            val weight = 0.5 - 0.5 * cos(2 * PI * offsetNs / spanNs)
            val phase = 2 * PI * config.frequencyHz * offsetNs / 1e9
            val c = weight * cos(phase)
            val s = weight * sin(phase)
            weights += weight
            re[0] += (sample.x - meanX) * c
            im[0] += (sample.x - meanX) * s
            re[1] += (sample.y - meanY) * c
            im[1] += (sample.y - meanY) * s
            re[2] += (sample.z - meanZ) * c
            im[2] += (sample.z - meanZ) * s
        }
        val power = (0..2).sumOf { re[it] * re[it] + im[it] * im[it] }
        return sqrt(2 * power) / weights
    }

    private companion object {
        /** Ten periods at 50 Hz: long enough to single out the pump, short enough for exact times. */
        const val WINDOW_NS = 200_000_000L
        const val MEASURE_INTERVAL_NS = 20_000_000L
        const val MAX_GAP_NS = 50_000_000L
    }
}
