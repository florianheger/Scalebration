package app.scalebration.detection

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PumpDetectorTest {

    /** Feeds [seconds] of [signal] (time in s -> m/s²) at 400 Hz and returns the events. */
    private fun detect(seconds: Double, signal: (Double) -> Double): List<PumpEvent> {
        val detector = PumpDetector()
        return (0 until (seconds * 400).toInt()).mapNotNull {
            detector.onSample(START_NS + it * 2_500_000L, 0f, 0f, (9.81 + signal(it / 400.0)).toFloat())
        }
    }

    private fun hum(t: Double, hz: Double = 50.0) = 2.0 * sin(2 * PI * hz * t)

    private fun assertTime(expectedSeconds: Double, event: PumpEvent, tolerance: Double = 0.1) {
        val actual = (event.timestampNs - START_NS) / 1e9
        assertTrue("expected $expectedSeconds s, was $actual s", abs(actual - expectedSeconds) < tolerance)
    }

    @Test
    fun `backdates start and stop to the real pump times`() {
        val events = detect(10.0) { if (it in 2.0..6.0) hum(it) else 0.0 }
        assertEquals(2, events.size)
        assertTime(2.0, events[0] as PumpEvent.Started)
        assertTime(6.0, events[1] as PumpEvent.Stopped)
    }

    @Test
    fun `a pause shorter than a second does not end the brew`() {
        val events = detect(12.0) { if (it in 2.0..4.0 || it in 4.7..8.0) hum(it) else 0.0 }
        assertEquals(2, events.size)
        assertTime(8.0, events[1])
    }

    @Test
    fun `a longer pause makes two brews`() {
        assertEquals(4, detect(12.0) { if (it in 2.0..4.0 || it in 6.0..8.0) hum(it) else 0.0 }.size)
    }

    @Test
    fun `ignores a hard knock`() {
        assertEquals(emptyList<PumpEvent>(), detect(5.0) { if (it in 2.0..2.02) 20.0 else 0.0 })
    }

    @Test
    fun `ignores strong vibration at other frequencies`() {
        assertEquals(emptyList<PumpEvent>(), detect(5.0) { hum(it, hz = 150.0) + hum(it, hz = 30.0) })
    }

    @Test
    fun `reports the stop after a gap in the samples`() {
        val detector = PumpDetector()
        val times = (0 until 1200).map { it * 2_500_000L } + (0 until 400).map { 10_000_000_000 + it * 2_500_000L }
        val events = times.mapNotNull { ns ->
            val t = ns / 1e9
            detector.onSample(START_NS + ns, 0f, 0f, if (t < 3) hum(t).toFloat() else 0f)
        }
        assertEquals(2, events.size)
        // The window never sees the end itself, so it can be off by half a window.
        assertTime(3.0, events[1], tolerance = 0.15)
    }

    private companion object {
        const val START_NS = 1_398_516_714_077_476
    }
}
