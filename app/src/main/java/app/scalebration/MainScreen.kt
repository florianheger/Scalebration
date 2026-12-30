package app.scalebration

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
    val scrolling = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrolling.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(tab.title),
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = { tab.addLabel?.let { AddButton(it, onAdd) } },
                expandedHeight = 80.dp,
                colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = colors.surfaceContainerHigh),
                scrollBehavior = scrolling,
            )
        },
    ) { insets ->
        Box(Modifier.padding(top = insets.calculateTopPadding()).fillMaxSize()) {
            content(PaddingValues(bottom = insets.calculateBottomPadding() + FloatingMenuSpace))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddButton(@StringRes label: Int, onClick: () -> Unit) {
    val height = ButtonDefaults.MediumContainerHeight
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapesFor(height),
        modifier = Modifier.padding(end = 12.dp).heightIn(min = height),
        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
    ) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null)
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(label), style = MaterialTheme.typography.titleMediumEmphasized)
    }
}
