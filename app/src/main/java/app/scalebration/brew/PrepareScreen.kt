package app.scalebration.brew

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import app.scalebration.entries.PickScreen
import app.scalebration.entries.canBrew
import app.scalebration.entries.formatNumber
import app.scalebration.settings.Settings

/** The first step of a brew. Starts with the values of [repeated], or else of the last brew. */
@Composable
fun PrepareScreen(
    entries: Entries,
    brews: List<Brew>,
    repeated: Brew?,
    settings: Settings,
    onAddEntry: (EntryKind) -> Unit,
    onClose: () -> Unit,
    onNext: (Brew) -> Unit,
) {
    val prefill = Prefill(brews, entries)
    var draft by rememberSaveable {
        mutableStateOf(if (repeated != null) prefill.repeat(repeated) else prefill.newBrew())
    }
    var picking by rememberSaveable { mutableStateOf<EntryKind?>(null) }
    picking?.let { kind ->
        SetupPicker(kind, entries, draft, onAddEntry, onDone = { picking = null }) { changed ->
            draft = if (kind == EntryKind.GRINDER) changed else prefill.select(draft, changed.coffeeId, changed.methodId)
        }
        return
    }

    SubScreen(
        title = stringResource(R.string.prepare),
        onBack = onClose,
        icon = R.drawable.ic_close,
        iconLabel = R.string.close,
        bottomBar = {
            // Always visible, because the scroll fields leave little room to scroll the page itself.
            val brew = draft.toBrew()?.takeIf { entries.method(it.methodId)?.canBrew == true }
            Button(
                onClick = { brew?.let(onNext) },
                enabled = brew != null,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
            ) { Text(stringResource(R.string.to_brewing), style = MaterialTheme.typography.titleLarge) }
        },
    ) { insets ->
        Column(
            Modifier
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SetupFields(draft, entries, onChange = { draft = it }, onPick = { picking = it })
            Text(
                if (settings.beepsBeforeTarget) {
                    stringResource(R.string.target_hint, formatNumber(settings.targetOffsetGrams))
                } else {
                    stringResource(R.string.optional_hint)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Selects one entry of [kind] for [draft]. Archived ones are only shown if already selected. */
@Composable
fun SetupPicker(
    kind: EntryKind,
    entries: Entries,
    draft: SetupDraft,
    onAddEntry: (EntryKind) -> Unit,
    onDone: () -> Unit,
    onChange: (SetupDraft) -> Unit,
) {
    val selectedId = when (kind) {
        EntryKind.COFFEE -> draft.coffeeId
        EntryKind.METHOD -> draft.methodId
        EntryKind.GRINDER -> draft.grinderId
    }
    BackHandler(onBack = onDone)
    PickScreen(
        kind = kind,
        entries = entries.of(kind).filter { !it.isArchived || it.id == selectedId },
        selectedId = selectedId,
        onPick = {
            onChange(
                when (kind) {
                    EntryKind.COFFEE -> draft.copy(coffeeId = it.id)
                    EntryKind.METHOD -> draft.copy(methodId = it.id)
                    EntryKind.GRINDER -> draft.copy(grinderId = it.id)
                },
            )
            onDone()
        },
        onAdd = { onAddEntry(kind) },
        onBack = onDone,
    )
}
