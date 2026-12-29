package app.scalebration.brew

import java.util.Locale
import kotlin.math.roundToLong

/** "28,0"; rounds first, because -0.04 would otherwise become "-0,0". */
fun formatTenths(value: Double): String = "%.1f".format(Locale.GERMAN, (value * 10).roundToLong() / 10.0)

/** "1 : 2" or "1 : 1,9". */
fun formatRatio(ratio: Double): String = "1 : " + formatTenths(ratio).removeSuffix(",0")
