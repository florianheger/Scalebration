package app.scalebration.entries

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.scalebration.BottomButton
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.data.EntryKind
import app.scalebration.data.MethodType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.launch

/** The form for a new or changed entry; starts with [initial]. */
@Composable
fun EntryEditScreen(
    kind: EntryKind,
    title: String,
    initial: EntryDraft,
    onClose: () -> Unit,
    onSave: (EntryDraft) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf(initial) }
    var picksSymbol by rememberSaveable { mutableStateOf(false) }
    if (picksSymbol) {
        BackHandler { picksSymbol = false }
        SymbolScreen(
            initial = draft.symbol,
            onBack = { picksSymbol = false },
            onPick = {
                draft = draft.copy(symbol = it, image = null)
                picksSymbol = false
            },
        )
        return
    }

    SubScreen(
        title,
        onClose,
        icon = R.drawable.ic_close,
        iconLabel = R.string.close,
        bottomBar = { BottomButton(R.string.save, draft.isValid) { onSave(draft) } },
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
            ImageAndSymbol(
                draft,
                onPickSymbol = { picksSymbol = true },
                // The draft may have changed while the image was copied.
                onImage = { draft = draft.copy(image = it) },
            )
            Field(R.string.name, draft.name) { draft = draft.copy(name = it) }
            when (kind) {
                EntryKind.COFFEE -> CoffeeFields(draft) { draft = it }
                EntryKind.METHOD -> MethodFields(draft) { draft = it }
                EntryKind.GRINDER -> Unit
            }
            Field(R.string.note, draft.note, isMultiline = true) { draft = draft.copy(note = it) }
        }
    }
}

@Composable
private fun ImageAndSymbol(draft: EntryDraft, onPickSymbol: () -> Unit, onImage: (String) -> Unit) {
    val images = LocalImageStore.current
    val scope = rememberCoroutineScope()
    var hasFailed by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val name = images.import(uri)
                hasFailed = name == null
                name?.let(onImage)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        EntryTile(draft.symbol, draft.image, 88.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton({ picker.launch(arrayOf("image/*")) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pick_image))
            }
            OutlinedButton(onPickSymbol, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pick_symbol))
            }
        }
    }
    if (hasFailed) Text(stringResource(R.string.image_error), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun CoffeeFields(draft: EntryDraft, onChange: (EntryDraft) -> Unit) {
    Field(R.string.roastery, draft.roastery) { onChange(draft.copy(roastery = it)) }
    DateField(R.string.roast_date, draft.roastDate) { onChange(draft.copy(roastDate = it)) }
    Field(R.string.roast_type, draft.roastType) { onChange(draft.copy(roastType = it)) }
    NumberField(R.string.bag, "g", draft.bagGrams, draft.isBagValid, R.string.bag_error) {
        onChange(draft.copy(bagGrams = it))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MethodFields(draft: EntryDraft, onChange: (EntryDraft) -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        MethodType.entries.forEachIndexed { index, type ->
            ToggleButton(
                checked = type == draft.type,
                onCheckedChange = { onChange(draft.copy(type = type)) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { role = Role.RadioButton },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    MethodType.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) { Text(stringResource(type.label), maxLines = 1) }
        }
    }
    Text(
        stringResource(R.string.type_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    var isTyping by rememberSaveable { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        ScrollNumberField(
            R.string.default_temperature,
            "°C",
            draft.celsius,
            NumberScale.Celsius,
            isTyping,
            onChange = { onChange(draft.copy(celsius = it)) },
            modifier = Modifier.weight(1f),
        ) {
            NumberField(R.string.default_temperature, "°C", draft.celsius, draft.isCelsiusValid, R.string.celsius_error) {
                onChange(draft.copy(celsius = it))
            }
        }
        TypingToggle(isTyping) { isTyping = it }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(label: Int, date: LocalDate?, onChange: (LocalDate?) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    OutlinedButton({ isOpen = true }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        val text = date?.let(::formatDate) ?: stringResource(R.string.pick_date)
        Text("${stringResource(label)}: $text")
    }
    if (!isOpen) return

    // The picker counts in UTC.
    val state = rememberDatePickerState(date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli())
    DatePickerDialog(
        onDismissRequest = { isOpen = false },
        confirmButton = {
            TextButton({
                onChange(state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() })
                isOpen = false
            }) { Text(stringResource(R.string.apply)) }
        },
        dismissButton = {
            TextButton({
                onChange(null)
                isOpen = false
            }) { Text(stringResource(R.string.no_date)) }
        },
    ) { DatePicker(state) }
}
