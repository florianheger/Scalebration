package app.scalebration.brew

import app.scalebration.data.Brew
import app.scalebration.entries.formatNumber
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/** "28,0"; rounds first, because -0.04 would otherwise become "-0,0". */
fun formatTenths(value: Double): String = "%.1f".format(Locale.GERMAN, roundToTenths(value))

/** "1 : 2" or "1 : 1,9". */
fun formatRatio(ratio: Double): String = "1 : " + formatTenths(ratio).removeSuffix(",0")

/** "18 g" or "18,5 g". */
fun formatGrams(grams: Double): String = formatNumber(roundToTenths(grams)) + " g"

/** One gram counts as one millilitre. */
fun formatLitres(grams: Double): String =
    (if (grams < 1000) formatNumber(grams / 1000) else formatTenths(grams / 1000)) + " l"

/** "18 g / 36 g (1 : 2)", or only the dose without a final weight. */
fun brewWeights(brew: Brew): String {
    val made = brew.finalGrams ?: return formatGrams(brew.doseGrams)
    return "${formatGrams(brew.doseGrams)} / ${formatGrams(made)} (${formatRatio(made / brew.doseGrams)})"
}

fun formatDuration(durationMs: Long): String = "${(durationMs / 1000.0).roundToLong()} s"

fun formatTime(time: Instant): String = time.atZone(ZoneId.systemDefault()).format(TimeFormat)

private val TimeFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")

private fun roundToTenths(value: Double): Double = (value * 10).roundToLong() / 10.0
