package app.scalebration.brew

import app.scalebration.data.CurvePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShotWeightTest {

    private val weight = ShotWeight()

    private fun add(timeMs: Long, grams: Double) = weight.add(CurvePoint(timeMs, grams, 0.0))

    /** 0 g for 5 s, then 1.5 g/s until 28 s: 34.5 g. */
    private fun pour() {
        for (t in 0L..28_000L step 100) add(t, maxOf(0.0, (t - 5_000) * 0.0015))
    }

    /** Feeds [grams] every 100 ms until there is a final weight; returns when that was. */
    private fun feedUntilFinal(fromMs: Long, untilMs: Long, grams: (Long) -> Double): Long? =
        (fromMs..untilMs step 100).find { t ->
            add(t, grams(t))
            weight.finalGrams != null
        }

    @Test
    fun `the cup is not part of the curve`() {
        assertFalse(add(500, 212.4))
        assertFalse(add(700, 90.0))
        assertTrue(add(900, 0.1))
        assertTrue(add(9_000, 5.0))
        assertEquals(listOf(0.1, 5.0), weight.curve.map { it.grams })
    }

    @Test
    fun `is final once it has changed by no more than a tenth for two seconds`() {
        pour()
        weight.onTimerStopped(28_000)
        // Drips 0.5 g/s for 3 s, then stays.
        val finalMs = feedUntilFinal(28_100, 60_000) { t -> 34.5 + minOf(t - 28_000, 3_000L) * 0.0005 }
        assertEquals(36.0, weight.finalGrams!!, 0.01)
        assertTrue("at $finalMs", finalMs in 32_500L..33_100L)
    }

    @Test
    fun `slow dripping is not final until the user takes it`() {
        pour()
        weight.onTimerStopped(28_000)
        assertNull(feedUntilFinal(28_100, 60_000) { t -> 34.5 + (t - 28_000) * 0.0001 })
        weight.takeLast()
        assertEquals(37.7, weight.finalGrams!!, 0.01)
    }

    @Test
    fun `lifting the cup keeps the weight from before`() {
        pour()
        weight.onTimerStopped(28_000)
        val lifted = listOf(35.4, 34.0, 20.0, -120.0, -212.0)
        feedUntilFinal(28_100, 40_000) { t ->
            if (t < 29_500) 34.5 + (t - 28_000) * 0.0005 else lifted[((t - 29_500) / 100).toInt().coerceAtMost(4)]
        }
        assertEquals(35.0, weight.finalGrams!!, 0.2)
        assertTrue(weight.curve.all { it.grams in 0.0..35.3 })
    }

    @Test
    fun `lifting the cup before the app has noticed the stop counts too`() {
        pour()
        for (t in 28_100L..28_900L step 100) add(t, if (t < 28_600) 34.5 else -212.0)
        weight.onTimerStopped(28_000)
        add(29_000, -212.0)
        assertEquals(34.5, weight.finalGrams!!, 0.5)
    }

    @Test
    fun `resuming the timer discards the final weight`() {
        pour()
        weight.onTimerStopped(28_000)
        feedUntilFinal(28_100, 60_000) { 34.5 }
        weight.onTimerResumed()
        assertNull(weight.finalGrams)
        assertTrue(add(32_000, 36.0))
        assertNull(weight.finalGrams)
    }

    @Test
    fun `there is no final weight without a tared scale`() {
        add(1_000, 212.0)
        weight.onTimerStopped(2_000)
        weight.takeLast()
        assertNull(weight.finalGrams)
    }
}
