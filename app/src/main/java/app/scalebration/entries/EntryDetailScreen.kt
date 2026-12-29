package app.scalebration.entries

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.scalebration.BarIcon
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.brew.Usage
import app.scalebration.brew.brewWeights
import app.scalebration.brew.formatDuration
import app.scalebration.brew.formatGrams
import app.scalebration.brew.formatLitres
import app.scalebration.brew.formatTime
import app.scalebration.brew.remainingGrams
import app.scalebration.brew.targetWeights
import app.scalebration.data.Brew
import app.scalebration.data.Coffee
import app.scalebration.data.Entry
import app.scalebration.data.Grinder
import app.scalebration.data.Method

@Composable
fun EntryDetailScreen(
    entry: Entry,
    /** The brews with this entry, newest first. */
    brews: List<Brew>,
    entries: Entries,
    onOpenBrew: (Brew) -> Unit,
    onOpenAllBrews: () -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNewBag: () -> Unit,
    onArchive: (Boolean) -> Unit,
    /** Null if the entry is used in a brew. */
    onDelete: (() -> Unit)?,
) {
    val usage = Usage.of(entry, brews, entries)
    var asksToDelete by rememberSaveable { mutableStateOf(false) }
    if (asksToDelete && onDelete != null) {
        DeleteDialog(
            title = stringResource(R.string.delete_title, entry.name),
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
                Column(Modifier.weight(1f)) { Summary(entry, usage) }
            }
            EntryFacts(entry, usage)
            if (entry.note.isNotEmpty()) Fact(R.string.note, entry.note)
            if (entry is Method) TargetWeights(targetWeights(entry.id, brews, entries))
            if (brews.isNotEmpty()) LatestBrews(brews, entry, entries, onOpenBrew, onOpenAllBrews)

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
private fun Summary(entry: Entry, usage: Usage) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val remaining = (entry as? Coffee)?.remainingGrams(usage)
    val brewCount = pluralStringResource(R.plurals.brew_count, usage.brewCount, usage.brewCount)
    Text(
        if (remaining != null) stringResource(R.string.remaining, formatGrams(remaining)) else brewCount,
        style = MaterialTheme.typography.headlineSmall,
    )
    if (entry is Coffee) {
        Text(stockText(entry, usage), color = muted)
        StockBar(entry, usage)
    } else {
        val lastUsed = usage.lastUsed?.let { stringResource(R.string.last_used_on, formatTime(it)) }
        Text(lastUsed ?: stringResource(R.string.not_used), color = muted)
    }
    if (entry.isArchived) Text(stringResource(R.string.archived), color = muted)
}

@Composable
private fun EntryFacts(entry: Entry, usage: Usage) = when (entry) {
    is Coffee -> Facts(
        R.string.roastery to entry.roastery,
        R.string.roast_date to entry.roastDate?.let(::formatDate).orEmpty(),
        R.string.roast_type to entry.roastType,
        R.string.bag to entry.bagGrams?.let(::formatGrams).orEmpty(),
        R.string.brews to "${usage.brewCount}",
        R.string.last_used to usage.lastUsed?.let(::formatTime).orEmpty(),
    )
    is Method -> Facts(
        R.string.type to stringResource(entry.type.label),
        R.string.default_temperature to
            entry.defaultCelsius?.let { stringResource(R.string.celsius, formatNumber(it)) }.orEmpty(),
        R.string.used_label to formatGrams(usage.coffeeGrams),
        R.string.made_label to formatLitres(usage.madeGrams),
        R.string.coffee_kinds to "${usage.coffeeCount}",
    )
    is Grinder -> Facts(
        R.string.ground_label to formatGrams(usage.coffeeGrams),
        R.string.coffee_kinds to "${usage.coffeeCount}",
    )
}

/** Labels and values in two columns; empty values are left out. */
@Composable
fun Facts(vararg facts: Pair<Int, String>) {
    facts.filter { (_, value) -> value.isNotEmpty() }.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            pair.forEach { (label, value) -> Fact(label, value, Modifier.weight(1f)) }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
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
private fun TargetWeights(targets: List<Pair<Coffee, Double>>) {
    if (targets.isEmpty()) return
    Section(R.string.target_weights) {
        targets.forEach { (coffee, grams) ->
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(coffee.name, Modifier.weight(1f))
                Text(formatGrams(grams))
            }
        }
    }
}

@Composable
private fun LatestBrews(
    brews: List<Brew>,
    entry: Entry,
    entries: Entries,
    onOpen: (Brew) -> Unit,
    onOpenAll: () -> Unit,
) = Section(R.string.latest_brews) {
    brews.take(LATEST_BREWS).forEach { brew ->
        Column(
            Modifier
                .fillMaxWidth()
                .clickable { onOpen(brew) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            val coffee = entries.coffee(brew.coffeeId)?.name.takeIf { entry !is Coffee }
            Text(listOfNotNull(coffee, brewWeights(brew), formatDuration(brew.durationMs)).joinToString(" · "))
            val setting = brew.grindSetting.ifEmpty { null }?.let { stringResource(R.string.grind_setting_value, it) }
            Text(
                listOfNotNull(formatTime(brew.startedAt), setting).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()
    }
    Text(
        stringResource(R.string.all_brews, brews.size),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAll).padding(16.dp),
    )
}

private const val LATEST_BREWS = 3

@Composable
private fun Section(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        OutlinedCard(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.outlinedCardColors(MaterialTheme.colorScheme.surfaceContainerLowest),
            content = content,
        )
    }
}

@Composable
fun DeleteDialog(title: String, onDelete: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = { Text(stringResource(R.string.delete_text)) },
        confirmButton = { TextButton(onDelete) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}
