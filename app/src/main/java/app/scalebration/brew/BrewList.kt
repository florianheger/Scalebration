package app.scalebration.brew

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.scalebration.R
import app.scalebration.data.Brew
import app.scalebration.entries.CoffeeName
import app.scalebration.entries.Entries

@Composable
fun BrewList(
    brews: List<Brew>,
    entries: Entries,
    onOpen: (Brew) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = contentPadding) {
        if (brews.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.no_brews),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                )
            }
        }
        items(brews, key = { it.id }) { brew ->
            BrewRow(brew, entries, onClick = { onOpen(brew) })
            HorizontalDivider()
        }
    }
}

@Composable
private fun BrewRow(brew: Brew, entries: Entries, onClick: () -> Unit) {
    val typography = MaterialTheme.typography
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        entries.coffee(brew.coffeeId)?.let { CoffeeName(it) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(brewWeights(brew), style = typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(formatDuration(brew.durationMs), style = typography.bodyLarge)
        }
        val details = listOfNotNull(
            entries.method(brew.methodId)?.name,
            entries.grinder(brew.grinderId)?.name,
            brew.grindSetting.ifEmpty { null }?.let { stringResource(R.string.grind_setting_value, it) },
        )
        Text(formatTime(brew.startedAt), style = typography.bodyMedium, color = muted)
        Text(details.joinToString(" · "), style = typography.bodyMedium, color = muted)
    }
}
