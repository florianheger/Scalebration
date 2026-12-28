package app.scalebration.recording

import org.junit.Assert.assertEquals
import org.junit.Test

class SampleStatsTest {

    private fun statsOf(vararg timestampsMs: Long) =
        timestampsMs.fold(SampleStats()) { stats, ms -> stats.plus(ms * 1_000_000) }

    @Test
    fun `computes rate from sample timestamps`() {
        assertEquals(200.0, statsOf(1000, 1005, 1010, 1015).rateHz, 0.001)
    }

    @Test
    fun `tracks the largest gap`() {
        assertEquals(45_000_000, statsOf(1000, 1005, 1050, 1055).maxGapNs)
    }

    @Test
    fun `a single sample has no rate or gap`() {
        val stats = statsOf(1000)
        assertEquals(0.0, stats.rateHz, 0.0)
        assertEquals(0, stats.maxGapNs)
    }
}
