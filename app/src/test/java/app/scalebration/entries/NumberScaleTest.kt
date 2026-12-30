package app.scalebration.entries

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberScaleTest {

    private val scales = with(NumberScale) { listOf(Dose, GrindSetting, Celsius, TargetWeight) }

    @Test
    fun `every value survives being saved as text and read again`() {
        for (scale in scales) {
            for (index in 0 until scale.count) {
                assertEquals(index, scale.indexOf(parseNumber(formatNumber(scale.value(index)))!!))
                assertEquals(index, scale.indexOf(parseNumber(scale.text(index))!!))
            }
        }
    }

    @Test
    fun `the start value is on its scale`() {
        scales.forEach { assertEquals(it.startValue, it.value(it.indexOf(it.startValue)!!), 0.0) }
    }

    @Test
    fun `the steps are tenths or whole numbers`() {
        assertEquals("18,1", NumberScale.Dose.run { text(indexOf(18.0)!! + 1) })
        assertEquals("12,0", NumberScale.GrindSetting.run { text(indexOf(12.0)!!) })
        assertEquals("94", NumberScale.Celsius.run { text(indexOf(93.0)!! + 1) })
        assertEquals("100", NumberScale.Celsius.run { text(count - 1) })
    }

    @Test
    fun `values between the steps or outside are not on the scale`() {
        assertNull(NumberScale.Dose.indexOf(18.25))
        assertNull(NumberScale.Celsius.indexOf(92.5))
        assertNull(NumberScale.Celsius.indexOf(20.0))
        assertNull(NumberScale.TargetWeight.indexOf(500.0))
    }
}
