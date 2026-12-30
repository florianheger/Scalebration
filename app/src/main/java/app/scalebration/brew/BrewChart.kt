package app.scalebration.brew

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.scalebration.FlowColor
import app.scalebration.R
import app.scalebration.data.CurvePoint
import app.scalebration.entries.formatNumber
import kotlin.math.ceil

/** The ends of the axes. One gram on the left is as high as a tenth of a gram per second on the right. */
data class ChartRange(val seconds: Int, val grams: Int) {
    companion object {
        fun of(points: List<CurvePoint>, stopMs: Long?, targetGrams: Double?): ChartRange {
            val seconds = maxOf(points.lastOrNull()?.timeMs ?: 0, stopMs ?: 0) / 1000.0
            val grams = maxOf(points.maxOfOrNull { maxOf(it.grams, it.flow * 10) } ?: 0.0, targetGrams ?: 0.0)
            return ChartRange(seconds = maxOf(35, nextTen(seconds + 1)), grams = maxOf(40, nextTen(grams + 1)))
        }

        private fun nextTen(value: Double): Int = ceil(value / 10).toInt() * 10
    }
}

/** Weight and flow rate over time. [stopMs] is when the timer stopped. */
@Composable
fun BrewChart(
    points: List<CurvePoint>,
    stopMs: Long?,
    targetGrams: Double?,
    modifier: Modifier = Modifier,
    alertGrams: Double? = null,
    height: Dp = 280.dp,
) {
    val colors = MaterialTheme.colorScheme
    val flowColor = FlowColor
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val description = stringResource(R.string.chart_description)
    val weightTitle = stringResource(R.string.chart_weight)
    val flowTitle = stringResource(R.string.chart_flow)
    val timeTitle = stringResource(R.string.chart_time)
    val targetText = targetGrams?.let { stringResource(R.string.chart_target, formatNumber(it)) }
    val alertText = alertGrams?.let { stringResource(R.string.chart_alert, formatNumber(it)) }
    val range = ChartRange.of(points, stopMs, targetGrams)

    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        val left = 30.dp.toPx()
        val right = size.width - 30.dp.toPx()
        val top = 26.dp.toPx()
        val bottom = size.height - 40.dp.toPx()
        fun x(timeMs: Long) = left + (right - left) * timeMs / (range.seconds * 1000f)
        fun y(grams: Double) = (bottom - (bottom - top) * (grams / range.grams)).toFloat()
        fun text(text: String, x: Float, y: Float, color: Color, align: Float) =
            label(measurer, text, style.copy(color = color), x, y, align)

        text(weightTitle, 0f, 8.dp.toPx(), colors.tertiary, 0f)
        text(flowTitle, size.width, 8.dp.toPx(), flowColor, 1f)
        text(timeTitle, (left + right) / 2, size.height - 8.dp.toPx(), colors.onSurfaceVariant, 0.5f)

        // At most six lines, also for heavy or long brews.
        val gramStep = ((range.grams + 59) / 60) * 10
        for (grams in 0..range.grams step gramStep) {
            val lineY = y(grams.toDouble())
            drawLine(colors.outlineVariant, Offset(left, lineY), Offset(right, lineY))
            text("$grams", left - 6.dp.toPx(), lineY, colors.tertiary, 1f)
            text("${grams / 10}", right + 6.dp.toPx(), lineY, flowColor, 0f)
        }
        val secondStep = ((range.seconds + 59) / 60) * 10
        for (second in 0..range.seconds step secondStep) {
            text("$second", x(second * 1000L), bottom + 11.dp.toPx(), colors.onSurfaceVariant, 0.5f)
        }

        if (targetGrams != null && targetText != null) {
            markedLine(y(targetGrams), left, right, colors.tertiary, dash = 4.dp.toPx())
            text(targetText, left + 6.dp.toPx(), y(targetGrams) - 8.dp.toPx(), colors.tertiary, 0f)
        }
        if (alertGrams != null && alertText != null && alertGrams > 0) {
            markedLine(y(alertGrams), left, right, colors.onSurfaceVariant, dash = 1.5.dp.toPx())
            text(alertText, left + 6.dp.toPx(), y(alertGrams) + 9.dp.toPx(), colors.onSurfaceVariant, 0f)
        }

        val shown = points.filter { it.timeMs >= 0 }
        curve(shown.map { Offset(x(it.timeMs), y(it.flow.coerceAtLeast(0.0) * 10)) }, flowColor, 2.dp, dash = 6.dp)
        val weights = shown.map { Offset(x(it.timeMs), y(it.grams.coerceAtLeast(0.0))) }
        curve(weights, colors.tertiary, 3.dp, dash = null)
        weights.lastOrNull()?.let { drawCircle(colors.tertiary, 4.5.dp.toPx(), it) }
        if (stopMs != null) {
            drawLine(colors.onSurface, Offset(x(stopMs), top), Offset(x(stopMs), bottom), 1.5.dp.toPx())
        }
    }
}

/** [align] is the part of the text left of [x]: 0 starts there, 1 ends there. [y] is the middle. */
private fun DrawScope.label(measurer: TextMeasurer, text: String, style: TextStyle, x: Float, y: Float, align: Float) {
    val layout = measurer.measure(text, style, softWrap = false, maxLines = 1)
    drawText(layout, topLeft = Offset(x - layout.size.width * align, y - layout.size.height / 2f))
}

private fun DrawScope.markedLine(y: Float, left: Float, right: Float, color: Color, dash: Float) {
    val effect = PathEffect.dashPathEffect(floatArrayOf(dash, 4.dp.toPx()))
    drawLine(color, Offset(left, y), Offset(right, y), 1.dp.toPx(), pathEffect = effect)
}

private fun DrawScope.curve(points: List<Offset>, color: Color, width: Dp, dash: Dp?) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    val effect = dash?.let { PathEffect.dashPathEffect(floatArrayOf(it.toPx(), it.toPx() / 2)) }
    drawPath(path, color, style = Stroke(width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect))
}
