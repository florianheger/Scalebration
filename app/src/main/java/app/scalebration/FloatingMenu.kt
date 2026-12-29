package app.scalebration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private const val SLIDE_MS = 350
private val ItemSize = 48.dp

/** The height of the toolbar, and the size of the button next to it. */
private val MenuHeight = 64.dp
private val Elevation = 3.dp

val FloatingMenuMargin = 16.dp

/** The height of the menu with a margin above and below. */
val FloatingMenuSpace = MenuHeight + FloatingMenuMargin * 2

/** A floating toolbar with the main screens, and next to it the button to add something to the open one. */
@Composable
fun FloatingMenu(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    onAdd: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Tabs(selected, onSelect)
        AnimatedVisibility(
            visible = selected.addLabel != null,
            // Not clipped, because that would cut off the shadow.
            enter = expandHorizontally(slide(), clip = false) + scaleIn(slide()) + fadeIn(slide()),
            exit = shrinkHorizontally(slide(), clip = false) + scaleOut(slide()) + fadeOut(slide()),
        ) {
            FloatingActionButton(
                onClick = { onAdd(selected) },
                modifier = Modifier.padding(start = 8.dp).size(MenuHeight),
                containerColor = MaterialTheme.colorScheme.primary,
                elevation = FloatingActionButtonDefaults.elevation(Elevation, Elevation, Elevation, Elevation),
            ) {
                Icon(painterResource(R.drawable.ic_add), selected.addLabel?.let { stringResource(it) })
            }
        }
    }
}

/** A circle marks the selected screen and slides along when another one is selected. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Tabs(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val markColor = MaterialTheme.colorScheme.surfaceContainer
    val position by animateFloatAsState(selected.ordinal.toFloat(), slide(), label = "selected tab")
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        expandedShadowElevation = Elevation,
    ) {
        Row(
            Modifier.selectableGroup().drawBehind {
                val radius = ItemSize.toPx() / 2
                drawCircle(markColor, radius, Offset(radius + position * ItemSize.toPx(), radius))
            },
        ) {
            MainTab.entries.forEach { tab ->
                Box(
                    Modifier
                        .size(ItemSize)
                        // The sliding circle already shows the tap; the usual ripple would only cover it.
                        .selectable(
                            selected = tab == selected,
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(tab) },
                        ),
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(tab.icon), stringResource(tab.title)) }
            }
        }
    }
}

/** The same for all parts of the menu, so that they move together. */
private fun <T> slide() = tween<T>(SLIDE_MS, easing = FastOutSlowInEasing)
