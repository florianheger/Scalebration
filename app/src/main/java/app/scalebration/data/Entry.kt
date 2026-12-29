package app.scalebration.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** What the user sets up once and then selects for each brew. */
enum class EntryKind { COFFEE, METHOD, GRINDER }

/** The names of the fields are part of the backup format, see [app.scalebration.backup.BackupData]. */
sealed interface Entry {
    /** 0 until it has been saved. */
    val id: Long
    val name: String
    val symbol: Symbol

    /** The name of a file in the image folder; shown instead of the symbol. */
    val image: String?
    val note: String
    val isArchived: Boolean
}

/** One bag of coffee. */
@Serializable
@Entity(tableName = "coffees")
data class Coffee(
    @PrimaryKey(autoGenerate = true) override val id: Long = 0,
    override val name: String,
    val roastery: String = "",
    @Serializable(DateSerializer::class) val roastDate: LocalDate? = null,
    val roastType: String = "",
    val bagGrams: Double? = null,
    override val symbol: Symbol = Symbol.BEAN,
    override val note: String = "",
    override val isArchived: Boolean = false,
    override val image: String? = null,
    /** The bag this one was copied from; it may have been deleted since. */
    val previousBagId: Long? = null,
) : Entry

/** Determines how a brew with the method works. Saved by name, so don't rename. */
enum class MethodType { ESPRESSO, POUR_OVER, OTHER }

/** A machine or a device to brew with. */
@Serializable
@Entity(tableName = "methods")
data class Method(
    @PrimaryKey(autoGenerate = true) override val id: Long = 0,
    override val name: String,
    val type: MethodType = MethodType.ESPRESSO,
    val defaultCelsius: Double? = null,
    override val symbol: Symbol = Symbol.ESPRESSO_MACHINE,
    override val note: String = "",
    override val isArchived: Boolean = false,
    override val image: String? = null,
) : Entry

@Serializable
@Entity(tableName = "grinders")
data class Grinder(
    @PrimaryKey(autoGenerate = true) override val id: Long = 0,
    override val name: String,
    override val symbol: Symbol = Symbol.HAND_GRINDER,
    override val note: String = "",
    override val isArchived: Boolean = false,
    override val image: String? = null,
) : Entry

val Entry.kind: EntryKind
    get() = when (this) {
        is Coffee -> EntryKind.COFFEE
        is Method -> EntryKind.METHOD
        is Grinder -> EntryKind.GRINDER
    }

fun Entry.withArchived(isArchived: Boolean): Entry = when (this) {
    is Coffee -> copy(isArchived = isArchived)
    is Method -> copy(isArchived = isArchived)
    is Grinder -> copy(isArchived = isArchived)
}
