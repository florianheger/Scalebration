package app.scalebration.timer

import app.scalebration.timer.ShotAlert.TARGET_CLOSE
import app.scalebration.timer.ShotAlert.WEIGHT_PASSED_TIME
import org.junit.Assert.assertEquals
import org.junit.Test

class ShotAlertsTest {

    private val alerts = ShotAlerts(alertGrams = 34.0)

    private fun at(seconds: Double, grams: Double, running: Boolean = true) = alerts.onWeight(seconds, grams, running)

    @Test
    fun `reports each alert once during a normal shot`() {
        assertEquals(emptyList<ShotAlert>(), at(5.0, 0.0))
        assertEquals(emptyList<ShotAlert>(), at(20.0, 18.0))
        assertEquals(listOf(WEIGHT_PASSED_TIME), at(24.0, 24.1))
        assertEquals(emptyList<ShotAlert>(), at(25.0, 24.9))
        assertEquals(emptyList<ShotAlert>(), at(26.0, 26.5))
        assertEquals(listOf(TARGET_CLOSE), at(29.0, 34.0))
        assertEquals(emptyList<ShotAlert>(), at(30.0, 36.0))
    }

    @Test
    fun `ignores the cup until the scale is tared`() {
        assertEquals(emptyList<ShotAlert>(), at(0.4, 212.0))
        assertEquals(emptyList<ShotAlert>(), at(0.6, 0.0))
        assertEquals(emptyList<ShotAlert>(), at(1.5, 0.1))
    }

    @Test
    fun `ignores small changes right after the start`() {
        assertEquals(emptyList<ShotAlert>(), at(0.1, 0.3))
    }

    @Test
    fun `drops after the stop can reach the target but not pass the time`() {
        at(10.0, 0.0)
        assertEquals(emptyList<ShotAlert>(), at(28.0, 30.0, running = false))
        assertEquals(listOf(TARGET_CLOSE), at(28.0, 34.2, running = false))
    }

    @Test
    fun `there is no target alert without a target`() {
        val alerts = ShotAlerts(alertGrams = null)
        alerts.onWeight(10.0, 0.0, isTimerRunning = true)
        assertEquals(listOf(WEIGHT_PASSED_TIME), alerts.onWeight(30.0, 50.0, isTimerRunning = true))
    }
}
