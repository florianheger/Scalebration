package app.scalebration.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import kotlinx.serialization.Serializable

/** A brew. Its coffee, method and grinder can't be deleted while it exists. */
@Serializable
@Entity(
    tableName = "brews",
    foreignKeys = [
        ForeignKey(Coffee::class, parentColumns = ["id"], childColumns = ["coffeeId"]),
        ForeignKey(Method::class, parentColumns = ["id"], childColumns = ["methodId"]),
        ForeignKey(Grinder::class, parentColumns = ["id"], childColumns = ["grinderId"]),
    ],
    indices = [Index("coffeeId"), Index("methodId"), Index("grinderId")],
)
data class Brew(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val coffeeId: Long,
    val methodId: Long,
    val grinderId: Long? = null,
    val doseGrams: Double,
    val grindSetting: String = "",
    val celsius: Double? = null,
    val targetGrams: Double? = null,
    @Serializable(TimeSerializer::class) val startedAt: Instant = Instant.EPOCH,
    val durationMs: Long = 0,
    /** Null if it was not measured and not entered. */
    val finalGrams: Double? = null,
    /** 1 to 5, [UNDRINKABLE], or null if not rated. */
    val rating: Int? = null,
    val note: String = "",
) {
    val ratio: Double? get() = finalGrams?.let { it / doseGrams }

    companion object {
        const val UNDRINKABLE = -1
    }
}

fun Brew.uses(entry: Entry): Boolean = when (entry) {
    is Coffee -> coffeeId == entry.id
    is Method -> methodId == entry.id
    is Grinder -> grinderId == entry.id
}
