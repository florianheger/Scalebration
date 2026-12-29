package app.scalebration.brew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.data.Brew
import app.scalebration.data.EntryKind
import app.scalebration.entries.Entries

/** The last step of a brew. Everything here is optional. */
@Composable
fun RatingScreen(brew: Brew, coffeeName: String, onClose: () -> Unit, onSave: (Brew) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(RatingDraft.of(brew)) }
    FormScreen(stringResource(R.string.rating_title), onClose) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Text("$coffeeName · ${brewWeights(brew)} · ${formatDuration(brew.durationMs)}", color = muted)
        RatingFields(draft) { draft = it }
        Text(stringResource(R.string.rating_hint), color = muted)
        FormButton(R.string.done, isEnabled = draft.isWeightValid) { onSave(draft.applyTo(brew)) }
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
    FormScreen(stringResource(R.string.edit), onClose) {
        SetupFields(setup, entries, onChange = { setup = it }, onPick = { picking = it })
        RatingFields(rating) { rating = it }
        val changed = setup.toBrew(brew)
        FormButton(R.string.save, isEnabled = changed != null && rating.isWeightValid) {
            changed?.let { onSave(rating.applyTo(it)) }
        }
    }
}

@Composable
private fun FormScreen(title: String, onClose: () -> Unit, fields: @Composable ColumnScope.() -> Unit) {
    SubScreen(title, onClose, icon = R.drawable.ic_close, iconLabel = R.string.close) { insets ->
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

@Composable
private fun FormButton(label: Int, isEnabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 56.dp),
    ) { Text(stringResource(label)) }
}
