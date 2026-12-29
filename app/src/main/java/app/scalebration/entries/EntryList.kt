package app.scalebration.entries

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.scalebration.R
import app.scalebration.data.Coffee
import app.scalebration.data.Entry
import app.scalebration.data.Grinder
import app.scalebration.data.Method

/** The entries, or [emptyText]. Below them a link to the archive, unless [archivedCount] is 0. */
@Composable
fun EntryList(
    entries: List<Entry>,
    emptyText: String,
    onOpen: (Entry) -> Unit,
    modifier: Modifier = Modifier,
    archivedCount: Int = 0,
    onOpenArchive: () -> Unit = {},
) {
    LazyColumn(modifier.fillMaxSize()) {
        if (entries.isEmpty()) {
            item {
                Text(
                    emptyText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                )
            }
        }
        items(entries, key = { it.id }) { entry ->
            EntryRow(entry, onClick = { onOpen(entry) })
            HorizontalDivider()
        }
        if (archivedCount > 0) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenArchive)
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val color = MaterialTheme.colorScheme.primary
                    Text(stringResource(R.string.archive_count, archivedCount), color = color)
                    Icon(painterResource(R.drawable.ic_next), contentDescription = null, tint = color)
                }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: Entry, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolTile(entry.symbol)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            when (entry) {
                is Coffee -> CoffeeLines(entry)
                is Method, is Grinder -> Text(entry.name, style = MaterialTheme.typography.titleMedium)
            }
        }
        if (entry is Method) TypeLabel(entry)
    }
}

@Composable
private fun CoffeeLines(coffee: Coffee) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        buildAnnotatedString {
            append(coffee.name)
            if (coffee.roastery.isNotEmpty()) {
                val small = MaterialTheme.typography.bodyMedium.toSpanStyle()
                withStyle(small.merge(SpanStyle(color = muted))) { append("  ${coffee.roastery}") }
            }
        },
        style = MaterialTheme.typography.titleMedium,
    )
    val roast = listOfNotNull(
        coffee.roastDate?.let { stringResource(R.string.roasted_on, formatDate(it)) },
        coffee.roastType.ifEmpty { null },
    )
    if (roast.isNotEmpty()) {
        Text(roast.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = muted)
    }
    coffee.bagGrams?.let { Text(stringResource(R.string.grams, formatNumber(it))) }
}

@Composable
private fun TypeLabel(method: Method) {
    val colors = MaterialTheme.colorScheme
    Text(
        stringResource(method.type.label),
        style = MaterialTheme.typography.labelLarge,
        color = colors.onPrimaryContainer,
        modifier = Modifier
            .background(colors.primaryContainer, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp),
    )
}
