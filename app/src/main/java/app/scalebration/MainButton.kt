package app.scalebration

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The most important button of a screen, at most one on each. Its corners get smaller while it is
 * pressed. Changes of [height], [corner] and [color] are animated.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainButton(
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    height: Dp = 64.dp,
    corner: Dp = height / 2,
    color: Color = MaterialTheme.colorScheme.primary,
    @DrawableRes icon: Int? = null,
) {
    val motion = MaterialTheme.motionScheme
    val typography = MaterialTheme.typography
    val shownHeight by animateDpAsState(height, motion.defaultSpatialSpec(), label = "height")
    val shownCorner by animateDpAsState(corner, motion.defaultSpatialSpec(), label = "corner")
    val shownColor by animateColorAsState(color, motion.defaultEffectsSpec(), label = "color")
    Button(
        onClick = onClick,
        shapes = ButtonShapes(RoundedCornerShape(shownCorner), RoundedCornerShape(16.dp)),
        modifier = modifier.fillMaxWidth().heightIn(min = shownHeight),
        enabled = isEnabled,
        // From the colour itself, because the one in between has no matching colour.
        colors = ButtonDefaults.buttonColors(shownColor, MaterialTheme.colorScheme.contentColorFor(color)),
    ) {
        icon?.let {
            Icon(painterResource(it), contentDescription = null, Modifier.size(32.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(
            stringResource(label),
            style = if (height > 80.dp) typography.headlineLargeEmphasized else typography.titleLargeEmphasized,
            textAlign = TextAlign.Center,
        )
    }
}

/** A [MainButton] that stays at the bottom of the screen while the rest scrolls. */
@Composable
fun BottomButton(@StringRes label: Int, isEnabled: Boolean = true, onClick: () -> Unit) {
    MainButton(
        label,
        onClick,
        Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        isEnabled,
    )
}
