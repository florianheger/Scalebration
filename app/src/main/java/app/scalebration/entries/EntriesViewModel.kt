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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** All coffees, methods and grinders, including archived ones. */
@HiltViewModel
class EntriesViewModel @Inject constructor(private val dao: EntryDao) : ViewModel() {

    /** Null until the database has been read. */
    val entries: StateFlow<Map<EntryKind, List<Entry>>?> =
        combine(dao.coffees(), dao.methods(), dao.grinders()) { coffees, methods, grinders ->
            mapOf(
                EntryKind.COFFEE to coffees.sortedWith(EntryOrder),
                EntryKind.METHOD to methods.sortedWith(EntryOrder),
                EntryKind.GRINDER to grinders.sortedWith(EntryOrder),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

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
