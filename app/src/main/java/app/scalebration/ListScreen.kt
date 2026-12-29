package app.scalebration

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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

/** The frame around one of the four lists. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    tab: ListTab,
    onSelectTab: (ListTab) -> Unit,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    list: @Composable () -> Unit,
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
        bottomBar = { BottomMenu(tab, onSelectTab) },
    ) { insets ->
        Column(
            Modifier.padding(insets).fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest),
        ) {
            HorizontalDivider()
            Box(Modifier.weight(1f)) { list() }
            HorizontalDivider()
        }
    }
}

@Composable
private fun BottomMenu(selected: ListTab, onSelect: (ListTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    NavigationBar {
        ListTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.menuLabel), maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.primary,
                    selectedTextColor = colors.primary,
                    indicatorColor = colors.primaryContainer,
                ),
            )
        }
    }
}
