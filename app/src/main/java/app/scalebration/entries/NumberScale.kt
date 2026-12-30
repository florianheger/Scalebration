package app.scalebration.entries

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The values of a scroll field. Everything is counted in tenths, because decimal steps like 0.1
 * can't be added up exactly. [start] is selected when a value is entered for the first time.
 */
class NumberScale(private val tenths: IntRange, private val step: Int, private val start: Int) {

    val count: Int = (tenths.last - tenths.first) / step + 1

    val startValue: Double get() = start / 10.0

    fun value(index: Int): Double = (tenths.first + index * step) / 10.0

    /** With one decimal, unless all values are whole numbers. */
    fun text(index: Int): String =
        if (step % 10 == 0) "${value(index).roundToInt()}" else "%.1f".format(Locale.GERMAN, value(index))

    /** Null if the scale doesn't have exactly this value. */
    fun indexOf(value: Double): Int? {
        val rounded = (value * 10).roundToInt()
        if (abs(value * 10 - rounded) > 1e-6 || rounded !in tenths) return null
        return ((rounded - tenths.first) / step).takeIf { tenths.first + it * step == rounded }
    }

    companion object {
        val Dose = NumberScale(50..400, step = 1, start = 180)
        val GrindSetting = NumberScale(0..1000, step = 1, start = 100)
        val Celsius = NumberScale(500..1000, step = 10, start = 930)
        val TargetWeight = NumberScale(50..1500, step = 10, start = 360)
    }
}
