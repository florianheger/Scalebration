package app.scalebration.entries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.scalebration.data.Coffee
import app.scalebration.data.Entry
import app.scalebration.data.EntryDao
import app.scalebration.data.EntryKind
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Collator
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** All coffees, methods and grinders, including archived ones, each sorted with [EntryOrder]. */
class Entries(val coffees: List<Coffee>, val methods: List<Method>, val grinders: List<Grinder>) {
    fun of(kind: EntryKind): List<Entry> = when (kind) {
        EntryKind.COFFEE -> coffees
        EntryKind.METHOD -> methods
        EntryKind.GRINDER -> grinders
    }

    fun coffee(id: Long?): Coffee? = coffees.find { it.id == id }
    fun method(id: Long?): Method? = methods.find { it.id == id }
    fun grinder(id: Long?): Grinder? = grinders.find { it.id == id }
}

@HiltViewModel
class EntriesViewModel @Inject constructor(
    private val dao: EntryDao,
    private val images: ImageStore,
) : ViewModel() {

    /** Null until the database has been read. */
    val entries: StateFlow<Entries?> =
        combine(dao.coffees(), dao.methods(), dao.grinders()) { coffees, methods, grinders ->
            Entries(
                coffees = coffees.sortedWith(EntryOrder),
                methods = methods.sortedWith(EntryOrder),
                grinders = grinders.sortedWith(EntryOrder),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            val all = entries.filterNotNull().first()
            images.deleteUnused(EntryKind.entries.flatMap(all::of).mapNotNull { it.image }.toSet())
        }
    }

    fun save(entry: Entry) {
        viewModelScope.launch {
            when (entry) {
                is Coffee -> dao.save(entry)
                is Method -> dao.save(entry)
                is Grinder -> dao.save(entry)
            }
        }
    }

    fun delete(entry: Entry) {
        viewModelScope.launch {
            when (entry) {
                is Coffee -> dao.delete(entry)
                is Method -> dao.delete(entry)
                is Grinder -> dao.delete(entry)
            }
        }
    }
}

/** By name, and bags of the same coffee with the freshest first. */
val EntryOrder: Comparator<Entry> =
    compareBy<Entry, String>(Collator.getInstance(Locale.GERMAN)) { it.name }
        .thenByDescending { (it as? Coffee)?.roastDate ?: LocalDate.MIN }
