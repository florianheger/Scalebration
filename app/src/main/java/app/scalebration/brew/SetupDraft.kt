package app.scalebration.brew

import app.scalebration.data.Brew
import app.scalebration.entries.Entries
import app.scalebration.entries.canBrew
import app.scalebration.entries.formatNumber
import app.scalebration.entries.parseNumber
import java.io.Serializable

/** What is selected and typed when preparing a brew. */
data class SetupDraft(
    val coffeeId: Long? = null,
    val methodId: Long? = null,
    val grinderId: Long? = null,
    val dose: String = "",
    val grindSetting: String = "",
    val celsius: String = "",
    val target: String = "",
) : Serializable {

    val isDoseValid: Boolean get() = (parseNumber(dose) ?: 0.0) > 0
    val isCelsiusValid: Boolean get() = celsius.isBlank() || (parseNumber(celsius) ?: 0.0) in 1.0..100.0
    val isTargetValid: Boolean get() = target.isBlank() || (parseNumber(target) ?: 0.0) > 0

    /** Puts the values into [brew], or into a new one; null as long as something is missing or wrong. */
    fun toBrew(brew: Brew? = null): Brew? {
        if (coffeeId == null || methodId == null) return null
        if (!isDoseValid || !isCelsiusValid || !isTargetValid) return null
        val doseGrams = parseNumber(dose) ?: return null
        return (brew ?: Brew(coffeeId = coffeeId, methodId = methodId, doseGrams = doseGrams)).copy(
            coffeeId = coffeeId,
            methodId = methodId,
            grinderId = grinderId,
            doseGrams = doseGrams,
            grindSetting = grindSetting.trim(),
            celsius = parseNumber(celsius),
            targetGrams = parseNumber(target),
        )
    }

    companion object {
        fun of(brew: Brew) = SetupDraft(
            coffeeId = brew.coffeeId,
            methodId = brew.methodId,
            grinderId = brew.grinderId,
            dose = formatNumber(brew.doseGrams),
            grindSetting = brew.grindSetting,
            celsius = brew.celsius?.let(::formatNumber).orEmpty(),
            target = brew.targetGrams?.let(::formatNumber).orEmpty(),
        )
    }
}

/** Fills in the values of earlier brews; [brews] must be sorted with the newest first. */
class Prefill(private val brews: List<Brew>, private val entries: Entries) {

    /** The values of the most recent brew. */
    fun newBrew(): SetupDraft {
        val last = brews.firstOrNull()
        val coffeeId = if (last != null) activeBag(last.coffeeId) else onlyActive(entries.coffees.map { it.id to it.isArchived })
        val methodId = if (last != null) {
            last.methodId.takeIf { isMethodActive(it) }
        } else {
            onlyActive(entries.methods.filter { it.canBrew }.map { it.id to it.isArchived })
        }
        val grinderId = if (last == null) onlyActive(entries.grinders.map { it.id to it.isArchived }) else null
        return select(SetupDraft(grinderId = grinderId), coffeeId, methodId)
    }

    /** The values of [brew]; an archived coffee is replaced by the newest bag of it, if there is one. */
    fun repeat(brew: Brew): SetupDraft = SetupDraft.of(brew).copy(
        coffeeId = activeBag(brew.coffeeId),
        methodId = brew.methodId.takeIf(::isMethodActive),
        grinderId = brew.grinderId.takeIf(::isGrinderActive),
    )

    /** Called when the coffee or method changes. */
    fun select(draft: SetupDraft, coffeeId: Long?, methodId: Long?): SetupDraft {
        val selected = draft.copy(coffeeId = coffeeId, methodId = methodId)
        if (coffeeId == null || methodId == null) return selected

        val sameCombination = lastBrew(coffeeId, methodId)
        val sameMethod = brews.find { it.methodId == methodId }
        val earlier = when {
            sameCombination != null -> SetupDraft.of(sameCombination)
            sameMethod != null -> SetupDraft(grinderId = sameMethod.grinderId, dose = formatNumber(sameMethod.doseGrams))
            else -> SetupDraft()
        }
        val default = entries.method(methodId)?.defaultCelsius?.let(::formatNumber).orEmpty()
        val filled = earlier.copy(
            coffeeId = coffeeId,
            methodId = methodId,
            grinderId = earlier.grinderId.takeIf(::isGrinderActive),
            celsius = if (sameCombination != null) earlier.celsius else default,
        )
        val wasComplete = draft.coffeeId != null && draft.methodId != null
        if (wasComplete) return filled
        // Until both were selected, everything in the form was typed by the user and must stay.
        return filled.copy(
            grinderId = draft.grinderId ?: filled.grinderId,
            dose = draft.dose.ifBlank { filled.dose },
            grindSetting = draft.grindSetting.ifBlank { filled.grindSetting },
            celsius = draft.celsius.ifBlank { filled.celsius },
            target = draft.target.ifBlank { filled.target },
        )
    }

    /** The last brew with the coffee, or an earlier bag of it, and the method. */
    fun lastBrew(coffeeId: Long, methodId: Long): Brew? {
        val bags = bagsOf(coffeeId)
        return brews.find { it.methodId == methodId && it.coffeeId in bags }
    }

    /** The coffee and all earlier bags it was copied from. */
    private fun bagsOf(coffeeId: Long): Set<Long> {
        val bags = mutableSetOf<Long>()
        var id: Long? = coffeeId
        while (id != null && bags.add(id)) id = entries.coffee(id)?.previousBagId
        return bags
    }

    private fun activeBag(coffeeId: Long): Long? {
        val active = entries.coffees.filter { !it.isArchived }
        return coffeeId.takeIf { id -> active.any { it.id == id } }
            ?: active.filter { coffeeId in bagsOf(it.id) }.maxOfOrNull { it.id }
    }

    private fun isMethodActive(id: Long) = entries.method(id)?.isArchived == false

    private fun isGrinderActive(id: Long?) = entries.grinder(id)?.isArchived == false

    private fun onlyActive(idsAndArchived: List<Pair<Long, Boolean>>): Long? =
        idsAndArchived.filter { (_, isArchived) -> !isArchived }.singleOrNull()?.first
}
