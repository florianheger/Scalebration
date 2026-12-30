package app.scalebration.entries

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.scalebration.GroupGap
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.data.Coffee
import app.scalebration.data.Entry
import app.scalebration.data.EntryKind
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.data.MethodType
import app.scalebration.groupPadding
import app.scalebration.groupRow
import app.scalebration.groupShape

/** Selects the coffee, method or grinder of a brew. */
@Composable
fun PickScreen(
    kind: EntryKind,
    entries: List<Entry>,
    selectedId: Long?,
    onPick: (Entry) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    SubScreen(stringResource(kind.pickTitle), onBack) { insets ->
        LazyColumn(
            Modifier.padding(insets).fillMaxSize(),
            contentPadding = groupPadding(),
            verticalArrangement = Arrangement.spacedBy(GroupGap),
        ) {
            // The last row of the group is the one that adds an entry.
            val rowCount = entries.size + 1
            itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                PickRow(entry, entry.id == selectedId, groupShape(index, rowCount), onClick = { onPick(entry) })
            }
            item {
                Row(
                    Modifier
                        .groupRow(groupShape(rowCount - 1, rowCount))
                        .clickable(onClick = onAdd)
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val color = MaterialTheme.colorScheme.primary
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = color)
                    Text(stringResource(kind.newTitle), color = color)
                }
            }
        }
    }
}

@Composable
private fun PickRow(entry: Entry, isSelected: Boolean, shape: Shape, onClick: () -> Unit) {
    val isAvailable = entry !is Method || entry.canBrew
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .groupRow(shape, if (isSelected) colors.primaryContainer else colors.surfaceContainer)
            .clickable(enabled = isAvailable, onClick = onClick)
            .alpha(if (isAvailable) 1f else 0.6f)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryTile(entry)
        Column(Modifier.weight(1f)) {
            Text(entry.name, style = MaterialTheme.typography.titleMedium)
            val details = when (entry) {
                is Coffee -> listOf(entry.roastery, entry.roastDate?.let(::formatDate).orEmpty())
                is Method -> listOf(
                    stringResource(entry.type.label),
                    if (isAvailable) "" else stringResource(R.string.not_available),
                )
                is Grinder -> emptyList()
            }.filter { it.isNotEmpty() }
            if (details.isNotEmpty()) {
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** Only espresso is built so far. */
val Method.canBrew: Boolean get() = type == MethodType.ESPRESSO

private val EntryKind.pickTitle: Int
    get() = when (this) {
        EntryKind.COFFEE -> R.string.pick_coffee
        EntryKind.METHOD -> R.string.pick_method
        EntryKind.GRINDER -> R.string.pick_grinder
    }
