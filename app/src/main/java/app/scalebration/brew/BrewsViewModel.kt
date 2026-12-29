package app.scalebration.brew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.scalebration.data.Brew
import app.scalebration.data.BrewDao
import app.scalebration.data.CurvePoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The saved brews. */
@HiltViewModel
class BrewsViewModel @Inject constructor(private val dao: BrewDao) : ViewModel() {

    /** Newest first; null until the database has been read. */
    val brews: StateFlow<List<Brew>?> = dao.brews().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Reads the brew directly, because [brews] may still be a moment behind. */
    suspend fun load(id: Long): Brew? = dao.brew(id)

    /** Empty if the brew was made without a scale. */
    fun curve(brewId: Long): Flow<List<CurvePoint>> = dao.curve(brewId).map { it?.points.orEmpty() }

    fun save(brew: Brew) {
        viewModelScope.launch { dao.update(brew) }
    }

    fun delete(brew: Brew) {
        viewModelScope.launch { dao.delete(brew.id) }
    }
}
