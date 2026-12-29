package app.scalebration.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import kotlin.math.roundToLong
import kotlinx.serialization.Serializable

/** The weight at one moment of a shot; [timeMs] counts from the start of the timer. */
data class CurvePoint(val timeMs: Long, val grams: Double, val flow: Double)

/** The weight during a brew. Apart from [Brew], because the lists don't need it. */
@Serializable
@Entity(
    tableName = "curves",
    foreignKeys = [
        ForeignKey(Brew::class, parentColumns = ["id"], childColumns = ["brewId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class Curve(
    @PrimaryKey val brewId: Long,
    @Serializable(PointsSerializer::class) val points: List<CurvePoint>,
)

/** Points as text: "milliseconds,grams × 100,flow × 100", separated by spaces. The scale measures no finer. */
object CurveText {
    fun write(points: List<CurvePoint>): String =
        points.joinToString(" ") { "${it.timeMs},${(it.grams * 100).roundToLong()},${(it.flow * 100).roundToLong()}" }

    fun read(text: String): List<CurvePoint> =
        text.split(' ').filter { it.isNotEmpty() }.map { point ->
            val (timeMs, grams, flow) = point.split(',').map { it.toLong() }
            CurvePoint(timeMs, grams / 100.0, flow / 100.0)
        }
}
