package app.scalebration.brew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.scalebration.BarIcon
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.data.Brew
import app.scalebration.data.CurvePoint
import app.scalebration.entries.CoffeeName
import app.scalebration.entries.DeleteDialog
import app.scalebration.entries.Entries
import app.scalebration.entries.Facts
import app.scalebration.entries.formatNumber

@Composable
fun BrewDetailScreen(
    brew: Brew,
    curve: List<CurvePoint>,
    entries: Entries,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onRepeat: () -> Unit,
    onDelete: () -> Unit,
) {
    var asksToDelete by rememberSaveable { mutableStateOf(false) }
    if (asksToDelete) {
        DeleteDialog(
            title = stringResource(R.string.delete_brew_title),
            onDelete = {
                asksToDelete = false
                onDelete()
            },
            onCancel = { asksToDelete = false },
        )
    }

    SubScreen(
        title = stringResource(R.string.brew),
        onBack = onBack,
        actions = { BarIcon(R.drawable.ic_edit, R.string.edit, onEdit) },
    ) { insets ->
        Column(
            Modifier
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                entries.coffee(brew.coffeeId)?.let { CoffeeName(it) }
                Text(formatTime(brew.startedAt), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${brewWeights(brew)} · ${formatDuration(brew.durationMs)}",
                style = MaterialTheme.typography.headlineSmall,
            )
            if (curve.isNotEmpty()) BrewChart(curve, brew.durationMs, brew.targetGrams, height = 250.dp)
            Facts(
                R.string.method to entries.method(brew.methodId)?.name.orEmpty(),
                R.string.temperature to brew.celsius?.let { stringResource(R.string.celsius, formatNumber(it)) }.orEmpty(),
                R.string.grinder to entries.grinder(brew.grinderId)?.name.orEmpty(),
                R.string.grind_setting to brew.grindSetting,
                R.string.target_weight to brew.targetGrams?.let(::formatGrams).orEmpty(),
                R.string.average_flow to averageFlow(brew)?.let { stringResource(R.string.flow, formatTenths(it)) }.orEmpty(),
            )
            Text(
                stringResource(R.string.rating),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Rating(brew.rating)
            if (brew.note.isNotEmpty()) Text(brew.note)

            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onRepeat, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.repeat))
                }
                TextButton(
                    onClick = { asksToDelete = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.delete_brew)) }
            }
        }
    }
}

private fun averageFlow(brew: Brew): Double? =
    brew.finalGrams?.takeIf { brew.durationMs > 0 }?.let { it / (brew.durationMs / 1000.0) }
