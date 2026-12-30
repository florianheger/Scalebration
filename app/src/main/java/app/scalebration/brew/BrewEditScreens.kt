package app.scalebration.brew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.scalebration.BottomButton
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.data.Brew
import app.scalebration.data.EntryKind
import app.scalebration.entries.Entries

/** The last step of a brew. Everything here is optional. */
@Composable
fun RatingScreen(brew: Brew, coffeeName: String, onClose: () -> Unit, onSave: (Brew) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(RatingDraft.of(brew)) }
    FormScreen(
        stringResource(R.string.rating_title),
        onClose,
        button = { BottomButton(R.string.done, isEnabled = draft.isWeightValid) { onSave(draft.applyTo(brew)) } },
    ) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Text("$coffeeName · ${brewWeights(brew)} · ${formatDuration(brew.durationMs)}", color = muted)
        RatingFields(draft) { draft = it }
        Text(stringResource(R.string.rating_hint), color = muted)
    }
}

/** Changes everything about a saved brew except its date, time and curve. */
@Composable
fun BrewEditScreen(
    brew: Brew,
    entries: Entries,
    onAddEntry: (EntryKind) -> Unit,
    onClose: () -> Unit,
    onSave: (Brew) -> Unit,
) {
    var setup by rememberSaveable { mutableStateOf(SetupDraft.of(brew)) }
    var rating by rememberSaveable { mutableStateOf(RatingDraft.of(brew)) }
    var picking by rememberSaveable { mutableStateOf<EntryKind?>(null) }
    picking?.let { kind ->
        SetupPicker(kind, entries, setup, onAddEntry, onDone = { picking = null }) { setup = it }
        return
    }
    val changed = setup.toBrew(brew)
    FormScreen(
        stringResource(R.string.edit),
        onClose,
        button = {
            BottomButton(R.string.save, isEnabled = changed != null && rating.isWeightValid) {
                changed?.let { onSave(rating.applyTo(it)) }
            }
        },
    ) {
        SetupFields(setup, entries, onChange = { setup = it }, onPick = { picking = it })
        RatingFields(rating) { rating = it }
    }
}

@Composable
private fun FormScreen(
    title: String,
    onClose: () -> Unit,
    button: @Composable () -> Unit,
    fields: @Composable ColumnScope.() -> Unit,
) {
    SubScreen(title, onClose, icon = R.drawable.ic_close, iconLabel = R.string.close, bottomBar = button) { insets ->
        Column(
            Modifier
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = fields,
        )
    }
}
