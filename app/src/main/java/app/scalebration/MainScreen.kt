package app.scalebration

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.scalebration.data.EntryKind

/** The screens in the floating menu, in their order there. */
enum class MainTab(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    /** Describes the button to add something; null if nothing can be added there. */
    @param:StringRes val addLabel: Int? = null,
    /** What the list shows, if it is one of coffees, methods or grinders. */
    val kind: EntryKind? = null,
) {
    BREWS(R.string.brews, R.drawable.ic_cup, R.string.prepare),
    COFFEES(R.string.coffees, R.drawable.ic_bean, R.string.new_coffee, EntryKind.COFFEE),
    METHODS(R.string.methods, R.drawable.ic_espresso_machine, R.string.new_method, EntryKind.METHOD),
    GRINDERS(R.string.grinders, R.drawable.ic_hand_grinder, R.string.new_grinder, EntryKind.GRINDER),
    SETTINGS(R.string.settings, R.drawable.ic_settings),
}

/**
 * The frame around one of the main screens. [content] scrolls beneath the floating menu, so it must
 * leave the given space free at its end.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(tab: MainTab, content: @Composable (PaddingValues) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(tab.title), maxLines = 1) })
        },
        containerColor = if (tab == MainTab.SETTINGS) colors.background else colors.surfaceContainerLowest,
    ) { insets ->
        Box(Modifier.padding(top = insets.calculateTopPadding()).fillMaxSize()) {
            content(PaddingValues(bottom = insets.calculateBottomPadding() + FloatingMenuSpace))
            HorizontalDivider()
        }
    }
}
