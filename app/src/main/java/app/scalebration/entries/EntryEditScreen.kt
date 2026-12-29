package app.scalebration.entries

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.data.EntryKind
import app.scalebration.data.MethodType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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
                draft = draft.copy(symbol = it)
                picksSymbol = false
            },
        )
        return
    }

    SubScreen(title, onClose, icon = R.drawable.ic_close, iconLabel = R.string.close) { insets ->
        Column(
            Modifier
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SymbolTile(draft.symbol, 80.dp)
                OutlinedButton({ picksSymbol = true }, Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.pick_symbol))
                }
            }
            Field(R.string.name, draft.name) { draft = draft.copy(name = it) }
            when (kind) {
                EntryKind.COFFEE -> CoffeeFields(draft) { draft = it }
                EntryKind.METHOD -> MethodFields(draft) { draft = it }
                EntryKind.GRINDER -> Unit
            }
            Field(R.string.note, draft.note, isMultiline = true) { draft = draft.copy(note = it) }
            Button(
                onClick = { onSave(draft) },
                enabled = draft.isValid,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.save)) }
        }
    }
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

@Composable
private fun MethodFields(draft: EntryDraft, onChange: (EntryDraft) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        MethodType.entries.forEachIndexed { index, type ->
            SegmentedButton(
                selected = type == draft.type,
                onClick = { onChange(draft.copy(type = type)) },
                shape = SegmentedButtonDefaults.itemShape(index, MethodType.entries.size),
                icon = {},
            ) { Text(stringResource(type.label), maxLines = 1) }
        }
    }
    Text(
        stringResource(R.string.type_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    NumberField(R.string.default_temperature, "°C", draft.celsius, draft.isCelsiusValid, R.string.celsius_error) {
        onChange(draft.copy(celsius = it))
    }
}

@Composable
private fun Field(label: Int, value: String, isMultiline: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = !isMultiline,
        minLines = if (isMultiline) 3 else 1,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun NumberField(
    label: Int,
    unit: String,
    value: String,
    isValid: Boolean,
    error: Int,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        suffix = { Text(unit) },
        isError = !isValid,
        supportingText = if (isValid) null else ({ Text(stringResource(error)) }),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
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
