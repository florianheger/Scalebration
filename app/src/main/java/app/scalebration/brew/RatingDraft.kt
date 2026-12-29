package app.scalebration.brew

import app.scalebration.data.Brew
import app.scalebration.entries.formatNumber
import app.scalebration.entries.parseNumber
import java.io.Serializable

/** What can be said about a brew afterwards. */
data class RatingDraft(val rating: Int?, val note: String, val finalWeight: String) : Serializable {

    val isWeightValid: Boolean get() = finalWeight.isBlank() || (parseNumber(finalWeight) ?: 0.0) > 0

    fun applyTo(brew: Brew): Brew =
        brew.copy(rating = rating, note = note.trim(), finalGrams = parseNumber(finalWeight))

    companion object {
        fun of(brew: Brew) = RatingDraft(
            rating = brew.rating,
            note = brew.note,
            // A scale that ended slightly below zero has not measured anything useful.
            finalWeight = brew.finalGrams?.takeIf { it > 0 }?.let(::formatNumber).orEmpty(),
        )
    }
}
