package app.scalebration

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.scalebration.data.EntryKind

/** The screens in the floating menu, in their order there. */
enum class MainTab(
    @param:StringRes val title: Int,
    @param:StringRes val menuLabel: Int,
    @param:DrawableRes val icon: Int,
    /** Null if nothing can be added there. */
    @param:StringRes val addLabel: Int? = null,
    /** What the list shows, if it is one of coffees, methods or grinders. */
    val kind: EntryKind? = null,
) {
    BREWS(R.string.brews, R.string.brews, R.drawable.ic_cup, R.string.add_brew),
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
    SETTINGS(R.string.settings, R.string.settings, R.drawable.ic_settings),
}

/**
 * The frame around one of the main screens. [content] scrolls beneath the floating menu, so it must
 * leave the given space free at its end.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(tab: MainTab, onAdd: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(tab.title), maxLines = 1) },
                actions = { tab.addLabel?.let { AddButton(it, onAdd) } },
            )
        },
        containerColor = if (tab == MainTab.SETTINGS) colors.background else colors.surfaceContainerLowest,
    ) { insets ->
        Box(Modifier.padding(top = insets.calculateTopPadding()).fillMaxSize()) {
            content(PaddingValues(bottom = insets.calculateBottomPadding() + FloatingMenuSpace))
            HorizontalDivider()
        }
    }
}

@Composable
private fun AddButton(@StringRes label: Int, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.padding(end = 12.dp),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null)
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(label))
    }
}
