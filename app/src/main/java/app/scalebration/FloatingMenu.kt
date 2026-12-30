package app.scalebration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.floor

val FloatingMenuMargin = 16.dp

/** The height of the menu with a margin above and below. */
val FloatingMenuSpace = 64.dp + FloatingMenuMargin * 2

/**
 * A floating toolbar with the main screens. Only the selected one shows its name, to keep it narrow.
 * A pill marks it and slides along when another one is selected.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingMenu(selected: MainTab, onSelect: (MainTab) -> Unit, modifier: Modifier = Modifier) {
    val pillColor = MaterialTheme.colorScheme.surfaceContainer
    val position by animateFloatAsState(selected.ordinal.toFloat(), MaterialTheme.motionScheme.defaultSpatialSpec(), label = "pill")
    val bounds = remember { mutableStateMapOf<Int, Rect>() }

    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        expandedShadowElevation = 3.dp,
    ) {
        Row(
            Modifier.selectableGroup().drawBehind {
                // Between two items, the pill is between their places and sizes.
                // The spring may carry it a little past the first or last one.
                val left = floor(position).toInt().coerceIn(0, MainTab.entries.size - 2)
                val from = bounds[left] ?: return@drawBehind
                val to = bounds[left + 1] ?: return@drawBehind
                val pill = lerp(from, to, position - left)
                drawRoundRect(pillColor, pill.topLeft, pill.size, CornerRadius(pill.height / 2))
            },
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selected
                MenuItem(
                    tab,
                    isSelected,
                    onClick = { onSelect(tab) },
                    // The selected one gets what the others leave, in case its name is too long.
                    modifier = (if (isSelected) Modifier.weight(1f, fill = false) else Modifier)
                        .onPlaced { bounds[tab.ordinal] = it.boundsInParent() },
                )
            }
        }
    }
}

@Composable
private fun MenuItem(tab: MainTab, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val label = stringResource(tab.menuLabel)
    // The same springs as for the pill, so that the names move with it.
    val motion = MaterialTheme.motionScheme
    Row(
        modifier
            .clip(CircleShape)
            // The sliding pill already shows the tap; the usual ripple would only cover it.
            .selectable(isSelected, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick)
            .height(48.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(tab.icon), contentDescription = if (isSelected) null else label)
        AnimatedVisibility(
            isSelected,
            enter = expandHorizontally(motion.defaultSpatialSpec(), Alignment.Start) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkHorizontally(motion.defaultSpatialSpec(), Alignment.Start) + fadeOut(motion.fastEffectsSpec()),
        ) {
            Text(
                label,
                Modifier.padding(start = 8.dp, end = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                // Without the dots while there is not enough space only because of the animation.
                overflow = if (transition.isRunning) TextOverflow.Clip else TextOverflow.Ellipsis,
            )
        }
    }
}
