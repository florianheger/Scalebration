package app.scalebration.entries

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.data.Symbol

@Composable
fun SymbolScreen(initial: Symbol, onBack: () -> Unit, onPick: (Symbol) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(initial) }
    SubScreen(stringResource(R.string.pick_symbol), onBack) { insets ->
        Column(Modifier.padding(insets)) {
            LazyVerticalGrid(
                GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp, 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(Symbol.entries) { SymbolChoice(it, it == selected, onClick = { selected = it }) }
            }
            Button(
                onClick = { onPick(selected) },
                modifier = Modifier.fillMaxWidth().padding(20.dp).heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.apply)) }
        }
    }
}

@Composable
private fun SymbolChoice(symbol: Symbol, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLowest,
        border = BorderStroke(2.dp, if (isSelected) colors.primary else colors.outlineVariant),
        modifier = Modifier.heightIn(min = 112.dp),
    ) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            Icon(painterResource(symbol.icon), contentDescription = null, modifier = Modifier.size(44.dp))
            Text(
                stringResource(symbol.label),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}
