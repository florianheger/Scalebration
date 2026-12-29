package app.scalebration.entries

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.scalebration.BarIcon
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.data.Coffee
import app.scalebration.data.Entry
import app.scalebration.data.Grinder
import app.scalebration.data.Method

@Composable
fun EntryDetailScreen(
    entry: Entry,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNewBag: () -> Unit,
    onArchive: (Boolean) -> Unit,
    /** Null if the entry is used in a brew. */
    onDelete: (() -> Unit)?,
) {
    var asksToDelete by rememberSaveable { mutableStateOf(false) }
    if (asksToDelete && onDelete != null) {
        DeleteDialog(
            name = entry.name,
            onDelete = {
                asksToDelete = false
                onDelete()
            },
            onCancel = { asksToDelete = false },
        )
    }

    SubScreen(
        title = entry.name,
        onBack = onBack,
        actions = { BarIcon(R.drawable.ic_edit, R.string.edit, onEdit) },
    ) { insets ->
        Column(
            Modifier
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SymbolTile(entry.symbol, 80.dp)
                Column {
                    Text(entry.name, style = MaterialTheme.typography.headlineSmall)
                    if (entry.isArchived) {
                        Text(stringResource(R.string.archived), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Facts(entry)
            if (entry.note.isNotEmpty()) Fact(R.string.note, entry.note)

            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (entry is Coffee) {
                    Button(onNewBag, WideButton) { Text(stringResource(R.string.new_bag)) }
                }
                OutlinedButton({ onArchive(!entry.isArchived) }, WideButton) {
                    Text(stringResource(if (entry.isArchived) R.string.restore else R.string.to_archive))
                }
                if (onDelete != null) {
                    TextButton(
                        onClick = { asksToDelete = true },
                        modifier = WideButton,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text(stringResource(R.string.delete)) }
                }
            }
        }
    }
}

private val WideButton = Modifier.fillMaxWidth().heightIn(min = 52.dp)

@Composable
private fun Facts(entry: Entry) {
    val facts = when (entry) {
        is Coffee -> listOf(
            R.string.roastery to entry.roastery,
            R.string.roast_date to entry.roastDate?.let(::formatDate).orEmpty(),
            R.string.roast_type to entry.roastType,
            R.string.bag to entry.bagGrams?.let { stringResource(R.string.grams, formatNumber(it)) }.orEmpty(),
        )
        is Method -> listOf(
            R.string.type to stringResource(entry.type.label),
            R.string.default_temperature to
                entry.defaultCelsius?.let { stringResource(R.string.celsius, formatNumber(it)) }.orEmpty(),
        )
        is Grinder -> emptyList()
    }.filter { (_, value) -> value.isNotEmpty() }

    facts.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            pair.forEach { (label, value) -> Fact(label, value, Modifier.weight(1f)) }
            if (pair.size == 1) Column(Modifier.weight(1f)) {}
        }
    }
}

@Composable
private fun Fact(label: Int, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun DeleteDialog(name: String, onDelete: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.delete_title, name)) },
        text = { Text(stringResource(R.string.delete_text)) },
        confirmButton = { TextButton(onDelete) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}
