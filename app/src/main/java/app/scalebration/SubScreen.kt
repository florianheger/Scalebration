package app.scalebration

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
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

/**
 * A screen outside the main ones: no floating menu, but a way back.
 * A large title gets as small as the others when the screen is scrolled.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubScreen(
    title: String,
    onBack: () -> Unit,
    @DrawableRes icon: Int = R.drawable.ic_back,
    @StringRes iconLabel: Int = R.string.back,
    hasLargeTitle: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrolling =
        if (hasLargeTitle) TopAppBarDefaults.exitUntilCollapsedScrollBehavior() else TopAppBarDefaults.pinnedScrollBehavior()
    val titleText = @Composable { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    val backIcon = @Composable { BarIcon(icon, iconLabel, onBack) }
    val barColors = TopAppBarDefaults.topAppBarColors(
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
    Scaffold(
        modifier = Modifier.nestedScroll(scrolling.nestedScrollConnection),
        topBar = {
            if (hasLargeTitle) {
                MediumFlexibleTopAppBar(
                    title = titleText,
                    navigationIcon = backIcon,
                    actions = actions,
                    colors = barColors,
                    scrollBehavior = scrolling,
                )
            } else {
                TopAppBar(
                    title = titleText,
                    navigationIcon = backIcon,
                    actions = actions,
                    colors = barColors,
                    scrollBehavior = scrolling,
                )
            }
        },
        bottomBar = bottomBar,
        content = content,
    )
}

@Composable
fun BarIcon(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(icon), stringResource(label)) }
}
