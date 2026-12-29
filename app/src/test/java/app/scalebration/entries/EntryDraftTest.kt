package app.scalebration.entries

import app.scalebration.data.Coffee
import app.scalebration.data.EntryKind
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.data.MethodType
import app.scalebration.data.Symbol
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryDraftTest {

    private val coffee = Coffee(
        id = 7,
        name = "Morgenrot",
        roastery = "Rösterei Nordlicht",
        roastDate = LocalDate.of(2026, 12, 8),
        roastType = "Espressoröstung",
        bagGrams = 250.5,
        symbol = Symbol.CUP,
        note = "Notiz",
        isArchived = true,
        previousBagId = 3,
    )
    private val method = Method(id = 2, name = "Phin", type = MethodType.OTHER, defaultCelsius = 93.0)

    @Test
    fun `saving an unchanged form changes nothing`() {
        val grinder = Grinder(id = 4, name = "Handmühle", note = "fein", isArchived = true)
        assertEquals(coffee, EntryDraft.of(coffee).toEntry(EntryKind.COFFEE, coffee, previousBagId = coffee.id))
        assertEquals(method, EntryDraft.of(method).toEntry(EntryKind.METHOD, method))
        assertEquals(grinder, EntryDraft.of(grinder).toEntry(EntryKind.GRINDER, grinder))
    }

    @Test
    fun `a new bag is a new, active entry that knows its previous bag`() {
        val bag = EntryDraft.of(coffee).copy(roastDate = null)
            .toEntry(EntryKind.COFFEE, original = null, previousBagId = coffee.id)
        assertEquals(coffee.copy(id = 0, roastDate = null, isArchived = false, previousBagId = 7), bag)
    }

    @Test
    fun `empty optional fields stay empty`() {
        val draft = EntryDraft.empty(EntryKind.COFFEE).copy(name = " Haus ")
        assertTrue(draft.isValid)
        assertEquals(Coffee(name = "Haus"), draft.toEntry(EntryKind.COFFEE, original = null))
    }

    @Test
    fun `only a name is required, but numbers must make sense`() {
        val draft = EntryDraft.empty(EntryKind.METHOD)
        assertFalse(draft.isValid)
        assertFalse(draft.copy(name = " ").isValid)
        assertFalse(draft.copy(name = "a", bagGrams = "0").isValid)
        assertFalse(draft.copy(name = "a", bagGrams = "viel").isValid)
        assertFalse(draft.copy(name = "a", celsius = "101").isValid)
        assertTrue(draft.copy(name = "a", celsius = "92,5").isValid)
    }

    @Test
    fun `numbers are read with comma or point`() {
        assertEquals(18.5, parseNumber(" 18,5 ")!!, 0.0)
        assertEquals(18.5, parseNumber("18.5")!!, 0.0)
        assertNull(parseNumber("1.000"))
        assertNull(parseNumber("-5"))
        assertNull(parseNumber(""))
    }

    @Test
    fun `numbers are written in German and without needless decimals`() {
        assertEquals("1000", formatNumber(1000.0))
        assertEquals("18,5", formatNumber(18.5))
    }

    @Test
    fun `entries are sorted by name, the freshest bag first`() {
        fun bag(name: String, day: Int?) = Coffee(name = name, roastDate = day?.let { LocalDate.of(2026, 12, it) })
        val sorted = listOf(bag("Zebra", 1), bag("äthiopien", null), bag("Äthiopien", 5), bag("Bali", 1), bag("Bali", 9))
            .sortedWith(EntryOrder)
        assertEquals(listOf("äthiopien", "Äthiopien", "Bali", "Bali", "Zebra"), sorted.map { it.name })
        assertEquals(9, (sorted[2] as Coffee).roastDate?.dayOfMonth)
    }
}
