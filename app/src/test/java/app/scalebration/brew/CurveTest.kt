package app.scalebration.brew

import app.scalebration.data.CurvePoint
import app.scalebration.data.CurveText
import org.junit.Assert.assertEquals
import org.junit.Test

class CurveTest {

    @Test
    fun `a curve survives being saved`() {
        val points = listOf(CurvePoint(420, -0.04, 0.0), CurvePoint(520, 0.29, 1.85), CurvePoint(28_100, 36.0, 0.07))
        assertEquals(points, CurveText.read(CurveText.write(points)))
        assertEquals(emptyList<CurvePoint>(), CurveText.read(CurveText.write(emptyList())))
    }

    @Test
    fun `the axes have room for a normal shot and grow when needed`() {
        assertEquals(ChartRange(35, 40), ChartRange.of(emptyList(), null, null))
        assertEquals(ChartRange(35, 40), ChartRange.of(listOf(CurvePoint(28_000, 36.0, 2.0)), 28_000, 36.0))
        assertEquals(ChartRange(50, 60), ChartRange.of(listOf(CurvePoint(41_000, 45.0, 5.2)), 38_000, 36.0))
        assertEquals(ChartRange(35, 70), ChartRange.of(emptyList(), null, 60.0))
    }
}
