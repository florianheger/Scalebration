package app.scalebration.entries

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.scalebration.GroupGap
import app.scalebration.R
import app.scalebration.brew.Usage
import app.scalebration.brew.formatGrams
import app.scalebration.brew.formatLitres
import app.scalebration.brew.formatTime
import app.scalebration.brew.remainingGrams
import app.scalebration.data.Coffee
import app.scalebration.data.Entry
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.groupPadding
import app.scalebration.groupRow
import app.scalebration.groupShape

/** The entries, or [emptyText]. Below them a link to the archive, unless [archivedCount] is 0. */
@Composable
fun EntryList(
    entries: List<Entry>,
    usage: (Entry) -> Usage,
    emptyText: String,
    onOpen: (Entry) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    archivedCount: Int = 0,
    onOpenArchive: () -> Unit = {},
) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = groupPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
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
        itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
            EntryRow(
                entry,
                usage(entry),
                Modifier.groupRow(groupShape(index, entries.size)).clickable { onOpen(entry) },
            )
        }
        if (archivedCount > 0) {
            item {
                Row(
                    Modifier
                        .padding(top = 12.dp)
                        .groupRow(groupShape(0, 1))
                        .clickable(onClick = onOpenArchive)
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 18.dp),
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
private fun EntryRow(entry: Entry, usage: Usage, modifier: Modifier) {
    Row(
        modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryTile(entry)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            when (entry) {
                is Coffee -> CoffeeLines(entry, usage)
                is Method -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        TypeLabel(entry)
                    }
                    UsageLines(usage, R.string.used_amount, showsMade = true)
                }
                is Grinder -> {
                    Text(entry.name, style = MaterialTheme.typography.titleMedium)
                    UsageLines(usage, R.string.ground_amount, showsMade = false)
                }
            }
        }
    }
}

@Composable
private fun UsageLines(usage: Usage, amountLabel: Int, showsMade: Boolean) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val lastUsed = usage.lastUsed
    if (lastUsed == null) {
        Text(stringResource(R.string.not_used), style = MaterialTheme.typography.bodyMedium, color = muted)
        return
    }
    val facts = listOfNotNull(
        pluralStringResource(R.plurals.brew_count, usage.brewCount, usage.brewCount),
        stringResource(amountLabel, formatGrams(usage.coffeeGrams)),
        if (showsMade) stringResource(R.string.made_amount, formatLitres(usage.madeGrams)) else null,
        pluralStringResource(R.plurals.coffee_count, usage.coffeeCount, usage.coffeeCount),
    )
    Text(facts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
    Text(
        stringResource(R.string.last_used_on, formatTime(lastUsed)),
        style = MaterialTheme.typography.bodyMedium,
        color = muted,
    )
}

@Composable
private fun CoffeeLines(coffee: Coffee, usage: Usage) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    CoffeeName(coffee)
    val roast = listOfNotNull(
        coffee.roastDate?.let { stringResource(R.string.roasted_on, formatDate(it)) },
        coffee.roastType.ifEmpty { null },
    )
    if (roast.isNotEmpty()) {
        Text(roast.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = muted)
    }
    Row {
        Text(stockText(coffee, usage), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(
            pluralStringResource(R.plurals.brew_count, usage.brewCount, usage.brewCount),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    StockBar(coffee, usage)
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

/** The name, with the roastery smaller behind it. */
@Composable
fun CoffeeName(coffee: Coffee) {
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
}

/** "55 g von 250 g (195 g)", or only what was used if the size of the bag is unknown. */
@Composable
fun stockText(coffee: Coffee, usage: Usage): String {
    val used = formatGrams(usage.coffeeGrams)
    val bag = coffee.bagGrams ?: return stringResource(R.string.used_amount, used)
    val remaining = coffee.remainingGrams(usage) ?: 0.0
    return stringResource(R.string.stock, used, formatGrams(bag), formatGrams(remaining))
}

/** Shows how much of the bag is left. */
@Composable
fun StockBar(coffee: Coffee, usage: Usage) {
    val bag = coffee.bagGrams ?: return
    val remaining = coffee.remainingGrams(usage) ?: return
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).background(colors.outlineVariant, CircleShape)) {
        val share = (remaining / bag).toFloat()
        Box(Modifier.fillMaxWidth(share).fillMaxHeight().background(colors.primary, CircleShape))
    }
}
