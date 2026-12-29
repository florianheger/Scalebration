package app.scalebration.brew

import app.scalebration.data.Brew
import app.scalebration.data.Coffee
import app.scalebration.data.Entry
import app.scalebration.data.EntryKind
import app.scalebration.data.uses
import app.scalebration.entries.Entries
import java.time.Instant

/** How much a coffee, method or grinder was used. */
data class Usage(
    val brewCount: Int = 0,
    val coffeeGrams: Double = 0.0,
    /** Brews without a final weight are missing here. */
    val madeGrams: Double = 0.0,
    /** Bags of the same coffee count once. */
    val coffeeCount: Int = 0,
    val lastUsed: Instant? = null,
) {
    companion object {
        fun of(entry: Entry, brews: List<Brew>, entries: Entries): Usage {
            val used = brews.filter { it.uses(entry) }
            return Usage(
                brewCount = used.size,
                coffeeGrams = used.sumOf { it.doseGrams },
                madeGrams = used.sumOf { it.finalGrams ?: 0.0 },
                coffeeCount = used.mapNotNull { entries.coffee(it.coffeeId) }.distinctBy(::identity).size,
                lastUsed = used.maxOfOrNull { it.startedAt },
            )
        }

        private fun identity(coffee: Coffee) = coffee.name.trim().lowercase() to coffee.roastery.trim().lowercase()
    }
}

/** Never negative, even if more was brewed than the bag is supposed to hold. */
fun Coffee.remainingGrams(usage: Usage): Double? = bagGrams?.let { (it - usage.coffeeGrams).coerceAtLeast(0.0) }

/** The coffees brewed with the method and their target weights, as they would be prefilled. */
fun targetWeights(methodId: Long, brews: List<Brew>, entries: Entries): List<Pair<Coffee, Double>> {
    val prefill = Prefill(brews, entries)
    return entries.of(EntryKind.COFFEE).filterIsInstance<Coffee>().filter { !it.isArchived }.mapNotNull { coffee ->
        prefill.lastBrew(coffee.id, methodId)?.targetGrams?.let { coffee to it }
    }
}
