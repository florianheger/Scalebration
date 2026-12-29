package app.scalebration

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.scalebration.data.EntryKind

/** The lists in the bottom menu, in their order there. */
enum class ListTab(
    @param:StringRes val title: Int,
    @param:StringRes val menuLabel: Int,
    @param:DrawableRes val icon: Int,
    @param:StringRes val addLabel: Int,
    /** Null for the brews. */
    val kind: EntryKind?,
) {
    BREWS(R.string.brews, R.string.brews, R.drawable.ic_cup, R.string.add_brew, null),
    COFFEES(R.string.coffees, R.string.coffees, R.drawable.ic_bean, R.string.add_coffee, EntryKind.COFFEE),
    METHODS(
        R.string.methods,
        R.string.methods_short,
        R.drawable.ic_espresso_machine,
        R.string.add_method,
        EntryKind.METHOD,
    ),
    GRINDERS(
        R.string.grinders,
        R.string.grinders,
        R.drawable.ic_hand_grinder,
        R.string.add_grinder,
        EntryKind.GRINDER,
    ),
}

/** The frame around one of the four lists, which must leave the given space free at its end. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    tab: ListTab,
    onSelectTab: (ListTab) -> Unit,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    list: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(tab.title), maxLines = 1) },
                navigationIcon = { BarIcon(R.drawable.ic_menu, R.string.settings, onSettings) },
                actions = {
                    Button(
                        onClick = onAdd,
                        modifier = Modifier.padding(end = 12.dp),
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(tab.addLabel))
                    }
                },
            )
        },
    ) { insets ->
        Box(
            Modifier
                .padding(top = insets.calculateTopPadding())
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        ) {
            // The list scrolls beneath the menu, but its end can be scrolled above it.
            val bottom = insets.calculateBottomPadding()
            list(PaddingValues(bottom = bottom + MenuMargin + MenuHeight + MenuMargin))
            HorizontalDivider()
            FloatingMenu(
                tab,
                onSelectTab,
                Modifier.align(Alignment.BottomCenter).padding(bottom = bottom + MenuMargin),
            )
        }
    }
}

private val MenuHeight = 64.dp
private val MenuMargin = 16.dp

/** A floating toolbar with the four lists. Only the selected one shows its name, to keep it narrow. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingMenu(selected: ListTab, onSelect: (ListTab) -> Unit, modifier: Modifier) {
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier.selectableGroup(),
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        expandedShadowElevation = 3.dp,
    ) {
        ListTab.entries.forEach { tab -> MenuItem(tab, tab == selected, onClick = { onSelect(tab) }) }
    }
}

@Composable
private fun MenuItem(tab: ListTab, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(tab.menuLabel)
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (isSelected) colors.surfaceContainer else Color.Transparent)
            .selectable(isSelected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(tab.icon), contentDescription = if (isSelected) null else label)
        if (isSelected) Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
