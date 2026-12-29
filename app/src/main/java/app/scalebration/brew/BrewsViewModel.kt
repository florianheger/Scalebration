package app.scalebration.brew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.scalebration.data.Brew
import app.scalebration.data.BrewDao
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** The saved brews. */
@HiltViewModel
class BrewsViewModel @Inject constructor(dao: BrewDao) : ViewModel() {

    /** Newest first; null until the database has been read. */
    val brews: StateFlow<List<Brew>?> = dao.brews().stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
