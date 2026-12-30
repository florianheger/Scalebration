package app.scalebration.entries

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollField
import androidx.compose.material3.ScrollFieldDefaults
import androidx.compose.material3.ScrollFieldState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberScrollFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.scalebration.R
import kotlin.math.roundToInt

private val FieldHeight = 112.dp

/**
 * A number to scroll to, or to type while [isTyping] is set. An empty [text] shows an empty field
 * that starts with the usual value when it is tapped.
 *
 * A text that is not on the [scale] is shown in the [typed] field, so that it is never changed
 * without the user noticing.
 */
@Composable
fun ScrollNumberField(
    @StringRes label: Int,
    unit: String,
    text: String,
    scale: NumberScale,
    isTyping: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isOptional: Boolean = true,
    typed: @Composable () -> Unit,
) {
    val index = parseNumber(text)?.let(scale::indexOf)
    // Stays set, because the field would otherwise change its form in the middle of typing.
    var isOffScale by rememberSaveable(isTyping) { mutableStateOf(false) }
    if (text.isNotBlank() && index == null) isOffScale = true
    if (isTyping || isOffScale) {
        Box(modifier) { typed() }
        return
    }

    val name = stringResource(label)
    Column(modifier) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (unit.isEmpty()) name else "$name ($unit)",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isOptional && index != null) {
                IconButton({ onChange("") }, Modifier.size(40.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        stringResource(R.string.clear_value, name),
                        Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (index != null) {
            key(scale) { Scroller(index, scale, name, unit) { onChange(formatNumber(scale.value(it))) } }
        } else {
            EmptyField(onClick = { onChange(formatNumber(scale.startValue)) })
        }
    }
}

/** Switches the scroll fields next to it to typing and back. */
@Composable
fun TypingToggle(isTyping: Boolean, onChange: (Boolean) -> Unit) {
    FilledTonalIconToggleButton(isTyping, onChange) {
        Icon(painterResource(R.drawable.ic_keyboard), stringResource(R.string.type_values))
    }
}

@Composable
private fun EmptyField(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(FieldHeight),
        shape = ScrollFieldDefaults.shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(stringResource(R.string.no_value), style = MaterialTheme.typography.displaySmall)
            Text(
                stringResource(R.string.please_select),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Scroller(index: Int, scale: NumberScale, name: String, unit: String, onSelect: (Int) -> Unit) {
    val state = rememberScrollFieldState(scale.count, index)
    val currentIndex by rememberUpdatedState(index)
    val currentOnSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(state) {
        snapshotFlow { state.selectedOption }.collect { if (it != currentIndex) currentOnSelect(it) }
    }
    LaunchedEffect(index) {
        // Changed from outside, for example by selecting another coffee.
        if (index != state.selectedOption && !state.isScrollInProgress) state.scrollToOption(index)
    }

    val itemHeight = with(LocalDensity.current) { ItemHeight.toPx() }
    ScrollField(
        state = state,
        contentDescription = name,
        modifier = Modifier
            .nestedScroll(remember(state, itemHeight) { Momentum(state, itemHeight) })
            .fillMaxWidth()
            .height(FieldHeight),
        colors = ScrollFieldDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        fieldAccessibilityDescription = { "${scale.text(it)} $unit".trim() },
        field = { option, isSelected, _ -> Number(scale.text(option), isSelected) },
    )
}

@Composable
private fun Number(text: String, isSelected: Boolean) {
    val size by animateFloatAsState(if (isSelected) 1f else 0.7f, label = "size")
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text,
            Modifier.graphicsLayer {
                scaleX = size
                scaleY = size
            },
            style = MaterialTheme.typography.displayMedium,
            fontSize = 42.sp,
            color = if (isSelected) colors.onSurface else colors.outline,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Roughly the height of one number; only decides how far a flick goes. */
private val ItemHeight = 64.dp

/**
 * Lets a quick flick pass many numbers, and a slow one end at the nearest. By itself, the scroll
 * field of Material 1.5 passes only one, and jumps back from less than a full one. Version 1.6 has
 * `flingBehavior` for this.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private class Momentum(private val state: ScrollFieldState, private val itemHeight: Float) : NestedScrollConnection {
    override suspend fun onPreFling(available: Velocity): Velocity {
        // The selected option is already the nearest one.
        val passed = (-available.y * SECONDS / itemHeight).roundToInt()
        state.animateScrollToOption((state.selectedOption + passed).coerceIn(0, state.itemCount - 1))
        return available
    }

    private companion object {
        /** For how long the speed of the finger would carry on. */
        const val SECONDS = 0.25f
    }
}
