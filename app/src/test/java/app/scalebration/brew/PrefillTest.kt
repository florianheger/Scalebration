package app.scalebration.brew

import app.scalebration.data.Brew
import app.scalebration.data.Coffee
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.entries.Entries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrefillTest {

    private val entries = Entries(
        coffees = listOf(
            Coffee(id = 1, name = "Morgenrot", isArchived = true),
            Coffee(id = 2, name = "Morgenrot", previousBagId = 1),
            Coffee(id = 3, name = "Haus"),
            Coffee(id = 4, name = "Neu"),
        ),
        methods = listOf(Method(id = 1, name = "Siebträger", defaultCelsius = 93.0), Method(id = 2, name = "Zweite")),
        grinders = listOf(Grinder(id = 1, name = "Küche"), Grinder(id = 2, name = "Alt", isArchived = true)),
    )
    private val haus = Brew(id = 2, coffeeId = 3, methodId = 1, grinderId = 1, doseGrams = 17.5, grindSetting = "14")
    private val morgenrot = Brew(
        id = 1,
        coffeeId = 1,
        methodId = 1,
        grinderId = 1,
        doseGrams = 18.0,
        grindSetting = "12",
        celsius = 94.0,
        targetGrams = 36.0,
    )
    private val prefill = Prefill(listOf(haus, morgenrot), entries)

    private val morgenrotDraft = SetupDraft(2, 1, 1, dose = "18", grindSetting = "12", celsius = "94", target = "36")

    @Test
    fun `a new brew starts like the last one`() {
        assertEquals(SetupDraft(3, 1, 1, dose = "17,5", grindSetting = "14"), prefill.newBrew())
    }

    @Test
    fun `a new bag takes over the values of the old one`() {
        assertEquals(morgenrotDraft, prefill.select(prefill.newBrew(), coffeeId = 2, methodId = 1))
        assertEquals(morgenrotDraft, Prefill(listOf(morgenrot), entries).newBrew())
        assertEquals(morgenrotDraft, prefill.repeat(morgenrot))
    }

    @Test
    fun `a new combination takes grinder and dose from the method`() {
        assertEquals(
            SetupDraft(4, 1, 1, dose = "17,5", celsius = "93"),
            prefill.select(morgenrotDraft, coffeeId = 4, methodId = 1),
        )
    }

    @Test
    fun `a method without brews leaves the fields empty`() {
        assertEquals(SetupDraft(2, 2), prefill.select(morgenrotDraft, coffeeId = 2, methodId = 2))
    }

    @Test
    fun `what the user typed before selecting everything stays`() {
        val typed = SetupDraft(coffeeId = 2, dose = "20")
        assertEquals(morgenrotDraft.copy(dose = "20"), prefill.select(typed, coffeeId = 2, methodId = 1))
    }

    @Test
    fun `archived entries are not selected`() {
        val brew = haus.copy(grinderId = 2)
        assertNull(Prefill(listOf(brew), entries).newBrew().grinderId)
        assertNull(prefill.repeat(brew).grinderId)
    }

    @Test
    fun `without brews, the only entry is selected`() {
        val one = Entries(listOf(Coffee(id = 5, name = "a")), listOf(entries.methods[0]), entries.grinders)
        assertEquals(SetupDraft(5, 1, 1, celsius = "93"), Prefill(emptyList(), one).newBrew())
        assertEquals(SetupDraft(null, null, 1), Prefill(emptyList(), entries).newBrew())
    }

    @Test
    fun `saving needs coffee, method and a valid dose`() {
        assertEquals(morgenrot.copy(id = 0, coffeeId = 2), morgenrotDraft.toBrew())
        assertNull(morgenrotDraft.copy(coffeeId = null).toBrew())
        assertNull(morgenrotDraft.copy(dose = "").toBrew())
        assertNull(morgenrotDraft.copy(target = "x").toBrew())
        assertEquals(haus.copy(rating = 4), SetupDraft.of(haus).toBrew(haus.copy(rating = 4)))
    }
}
