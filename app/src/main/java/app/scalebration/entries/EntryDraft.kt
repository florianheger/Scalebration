package app.scalebration.entries

import app.scalebration.data.Coffee
import app.scalebration.data.Entry
import app.scalebration.data.EntryKind
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.data.MethodType
import app.scalebration.data.Symbol
import java.io.Serializable
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

/** What is typed into the form; each kind of entry uses only some of the fields. */
data class EntryDraft(
    val name: String = "",
    val symbol: Symbol,
    val image: String? = null,
    val note: String = "",
    val roastery: String = "",
    val roastDate: LocalDate? = null,
    val roastType: String = "",
    val bagGrams: String = "",
    val type: MethodType = MethodType.ESPRESSO,
    val celsius: String = "",
) : Serializable {

    val isBagValid: Boolean get() = bagGrams.isBlank() || (parseNumber(bagGrams) ?: 0.0) > 0
    val isCelsiusValid: Boolean get() = celsius.isBlank() || (parseNumber(celsius) ?: 0.0) in 1.0..100.0
    val isValid: Boolean get() = name.isNotBlank() && isBagValid && isCelsiusValid

    /** Changes [original], or makes a new entry if it is null. */
    fun toEntry(kind: EntryKind, original: Entry?, previousBagId: Long? = null): Entry = when (kind) {
        EntryKind.COFFEE -> (original as Coffee? ?: Coffee(name = "", previousBagId = previousBagId)).copy(
            name = name.trim(),
            roastery = roastery.trim(),
            roastDate = roastDate,
            roastType = roastType.trim(),
            bagGrams = parseNumber(bagGrams),
            symbol = symbol,
            image = image,
            note = note.trim(),
        )
        EntryKind.METHOD -> (original as Method? ?: Method(name = "")).copy(
            name = name.trim(),
            type = type,
            defaultCelsius = parseNumber(celsius),
            symbol = symbol,
            image = image,
            note = note.trim(),
        )
        EntryKind.GRINDER -> (original as Grinder? ?: Grinder(name = "")).copy(
            name = name.trim(),
            symbol = symbol,
            image = image,
            note = note.trim(),
        )
    }

    companion object {
        fun empty(kind: EntryKind): EntryDraft = of(
            when (kind) {
                EntryKind.COFFEE -> Coffee(name = "")
                EntryKind.METHOD -> Method(name = "")
                EntryKind.GRINDER -> Grinder(name = "")
            },
        )

        fun of(entry: Entry): EntryDraft {
            val draft = EntryDraft(entry.name, entry.symbol, entry.image, entry.note)
            return when (entry) {
                is Coffee -> draft.copy(
                    roastery = entry.roastery,
                    roastDate = entry.roastDate,
                    roastType = entry.roastType,
                    bagGrams = entry.bagGrams?.let(::formatNumber).orEmpty(),
                )
                is Method -> draft.copy(
                    type = entry.type,
                    celsius = entry.defaultCelsius?.let(::formatNumber).orEmpty(),
                )
                is Grinder -> draft
            }
        }
    }
}

private val NumberPattern = Regex("""\d{1,6}([.,]\d{1,2})?""")

/** Accepts comma and point. "1.000" is refused, because it could mean one or a thousand. */
fun parseNumber(text: String): Double? =
    text.trim().takeIf(NumberPattern::matches)?.replace(',', '.')?.toDouble()

fun formatNumber(value: Double): String =
    NumberFormat.getInstance(Locale.GERMAN).apply {
        isGroupingUsed = false
        maximumFractionDigits = 2
    }.format(value)
