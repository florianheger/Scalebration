package app.scalebration.brew

import app.scalebration.data.Brew
import app.scalebration.data.Coffee
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.entries.Entries
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsageTest {

    private val oldBag = Coffee(id = 1, name = "Morgenrot", roastery = "Nord", bagGrams = 30.0, isArchived = true)
    private val newBag = Coffee(id = 2, name = "morgenrot ", roastery = "Nord", bagGrams = 250.0, previousBagId = 1)
    private val other = Coffee(id = 3, name = "Haus")
    private val method = Method(id = 1, name = "Siebträger")
    private val grinder = Grinder(id = 1, name = "Küche")
    private val entries = Entries(listOf(oldBag, newBag, other), listOf(method), listOf(grinder))

    private fun brew(coffee: Coffee, seconds: Long, final: Double?, target: Double? = null, grinderId: Long? = 1) = Brew(
        id = seconds,
        coffeeId = coffee.id,
        methodId = 1,
        grinderId = grinderId,
        doseGrams = 18.0,
        targetGrams = target,
        startedAt = Instant.ofEpochSecond(seconds),
        finalGrams = final,
    )

    private val brews = listOf(
        brew(other, 40, final = null, grinderId = null),
        brew(newBag, 30, final = 36.0),
        brew(oldBag, 20, final = 34.0, target = 36.0),
        brew(oldBag, 10, final = 40.0, target = 40.0),
    )

    @Test
    fun `sums up the brews and counts bags of a coffee once`() {
        assertEquals(Usage(4, 72.0, 110.0, 2, Instant.ofEpochSecond(40)), Usage.of(method, brews, entries))
        assertEquals(Usage(3, 54.0, 110.0, 1, Instant.ofEpochSecond(30)), Usage.of(grinder, brews, entries))
        assertEquals(Usage(), Usage.of(Grinder(id = 9, name = "neu"), brews, entries))
    }

    @Test
    fun `the stock belongs to one bag and is never negative`() {
        assertEquals(232.0, newBag.remainingGrams(Usage.of(newBag, brews, entries))!!, 0.0)
        assertEquals(0.0, oldBag.remainingGrams(Usage.of(oldBag, brews, entries))!!, 0.0)
        assertNull(other.remainingGrams(Usage.of(other, brews, entries)))
    }

    @Test
    fun `target weights are those of the last brew, also from an earlier bag`() {
        assertEquals(listOf(newBag to 36.0), targetWeights(1, brews.drop(2), entries))
        // The last brew had no target, so there is none to prefill.
        assertEquals(emptyList<Pair<Coffee, Double>>(), targetWeights(1, brews, entries))
    }

    @Test
    fun `weights and amounts are written like in the lists`() {
        assertEquals("18 g / 36 g (1 : 2)", brewWeights(brews[1]))
        assertEquals("18 g / 34 g (1 : 1,9)", brewWeights(brews[2]))
        assertEquals("18 g", brewWeights(brews[0]))
        assertEquals("0,11 l", formatLitres(110.0))
        assertEquals("1,5 l", formatLitres(1512.0))
        assertEquals("0,0", formatTenths(-0.04))
    }

    @Test
    fun `a rating changes only what was entered`() {
        val rated = RatingDraft.of(brews[1]).copy(rating = Brew.UNDRINKABLE, note = " zu fein ").applyTo(brews[1])
        assertEquals(brews[1].copy(rating = -1, note = "zu fein"), rated)
        assertEquals(brews[0], RatingDraft.of(brews[0]).applyTo(brews[0]))
    }
}
