package app.scalebration.timer

import app.scalebration.detection.PumpEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EspressoTimerTest {

    private val running = EspressoTimer().ready().onPumpEvent(PumpEvent.Started(1_000))
    private val stoppedByApp = running.onPumpEvent(PumpEvent.Stopped(29_000))

    @Test
    fun `the pump starts and stops the timer at the backdated times`() {
        assertEquals(TimerPhase.RUNNING, running.phase)
        assertEquals(400, running.elapsedNs(1_400))
        assertEquals(TimerPhase.STOPPED, stoppedByApp.phase)
        assertEquals(28_000, stoppedByApp.elapsedNs(99_000))
    }

    @Test
    fun `the pump is ignored before Ready`() {
        assertEquals(EspressoTimer(), EspressoTimer().onPumpEvent(PumpEvent.Started(1_000)))
    }

    @Test
    fun `Continue counts the pause and leaves stopping to the user`() {
        val resumed = stoppedByApp.resume()
        assertEquals(31_000, resumed.elapsedNs(32_000))
        assertEquals(resumed, resumed.onPumpEvent(PumpEvent.Stopped(35_000)))
        assertEquals(39_000, resumed.stop(40_000).elapsedNs(99_000))
    }

    @Test
    fun `Continue is only offered after an automatic stop`() {
        assertTrue(stoppedByApp.canResume)
        assertFalse(running.stop(5_000).canResume)
        assertFalse(stoppedByApp.resume().stop(40_000).canResume)
    }

    @Test
    fun `a manually started timer still stops with the pump`() {
        val timer = EspressoTimer().start(500).onPumpEvent(PumpEvent.Started(1_000))
        assertEquals(500, timer.startNs)
        assertEquals(28_500, timer.onPumpEvent(PumpEvent.Stopped(29_000)).elapsedNs(99_000))
    }

    @Test
    fun `without the sensor a running timer goes on and waiting is cancelled`() {
        val timer = running.detectionLost()
        assertEquals(TimerPhase.RUNNING, timer.phase)
        assertFalse(timer.stopsAutomatically)
        assertEquals(EspressoTimer(), EspressoTimer().ready().detectionLost())
    }

    @Test
    fun `Ready starts over after a finished brew`() {
        assertEquals(EspressoTimer(TimerPhase.READY), stoppedByApp.finish().ready())
    }
}
