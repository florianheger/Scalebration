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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.scalebration.GroupGap
import app.scalebration.R
import app.scalebration.data.Brew
import app.scalebration.entries.CoffeeName
import app.scalebration.entries.Entries
import app.scalebration.groupPadding
import app.scalebration.groupRow
import app.scalebration.groupShape

@Composable
fun BrewList(
    brews: List<Brew>,
    entries: Entries,
    onOpen: (Brew) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = groupPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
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
        itemsIndexed(brews, key = { _, brew -> brew.id }) { index, brew ->
            BrewRow(brew, entries, Modifier.groupRow(groupShape(index, brews.size)).clickable { onOpen(brew) })
        }
    }
}

@Composable
private fun BrewRow(brew: Brew, entries: Entries, modifier: Modifier) {
    val typography = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            entries.coffee(brew.coffeeId)?.let { CoffeeName(it) }
            Text(brewWeights(brew), style = typography.bodyLargeEmphasized)
            val details = listOfNotNull(
                entries.method(brew.methodId)?.name,
                entries.grinder(brew.grinderId)?.name,
                brew.grindSetting.ifEmpty { null }?.let { stringResource(R.string.grind_setting_value, it) },
            )
            Text(formatTime(brew.startedAt), style = typography.bodyMedium, color = colors.onSurfaceVariant)
            Text(details.joinToString(" · "), style = typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        Text(formatDuration(brew.durationMs), style = typography.headlineSmallEmphasized, color = colors.primary)
    }
}
