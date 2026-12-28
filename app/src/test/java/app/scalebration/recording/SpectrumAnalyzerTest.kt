package app.scalebration.recording

import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpectrumAnalyzerTest {

    private val analyzer = SpectrumAnalyzer(16_000)

    private fun sine(hz: Double, amplitude: Double) = ShortArray(SpectrumAnalyzer.WINDOW_SIZE) {
        (amplitude * 32768 * sin(2 * PI * hz * it / 16_000)).toInt().toShort()
    }

    private fun loudestColumn(result: SpectrumAnalyzer.Result) =
        analyzer.columns[result.valuesDb.indices.maxBy { result.valuesDb[it] }]

    @Test
    fun `finds a pump-like hum at the right frequency and level`() {
        val result = analyzer.analyze(sine(hz = 62.5, amplitude = 0.1))
        assertEquals("hz_62.5", loudestColumn(result))
        assertEquals(-20.0, result.valuesDb.max(), 0.1)
        assertEquals(-20.0, result.levelDb, 0.1)
    }

    @Test
    fun `sums high frequencies into bands`() {
        val result = analyzer.analyze(sine(hz = 3500.0, amplitude = 0.1))
        assertEquals("band_3000_4000", loudestColumn(result))
        assertEquals(-20.0, result.valuesDb.max(), 0.1)
    }

    @Test
    fun `silence and constant offset stay at the floor`() {
        val result = analyzer.analyze(ShortArray(SpectrumAnalyzer.WINDOW_SIZE) { 500 })
        assertEquals(SpectrumAnalyzer.SILENCE_DB, result.levelDb, 0.0)
        assertTrue(result.valuesDb.all { it == SpectrumAnalyzer.SILENCE_DB })
    }
}
