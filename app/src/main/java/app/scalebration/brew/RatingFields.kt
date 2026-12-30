package app.scalebration.brew

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.scalebration.R
import app.scalebration.data.Brew
import app.scalebration.entries.Field
import app.scalebration.entries.NumberField

private const val MAX_STARS = 5

/** Tapping the selected rating again removes it. */
@Composable
fun RatingFields(draft: RatingDraft, onChange: (RatingDraft) -> Unit) {
    fun rate(rating: Int) = onChange(draft.copy(rating = rating.takeIf { it != draft.rating }))

    Surface(
        Modifier.fillMaxWidth(),
        MaterialTheme.shapes.extraLargeIncreased,
        MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (star in 1..MAX_STARS) {
                    IconToggleButton(
                        checked = star == draft.rating,
                        onCheckedChange = { rate(star) },
                        modifier = Modifier.weight(1f).height(64.dp),
                    ) { SpringStar(star, draft.rating ?: 0) }
                }
            }
            Text(ratingText(draft.rating), style = MaterialTheme.typography.titleLargeEmphasized)
        }
    }
    Undrinkable(isSelected = draft.rating == Brew.UNDRINKABLE, onClick = { rate(Brew.UNDRINKABLE) })
    Field(R.string.note, draft.note, isMultiline = true) { onChange(draft.copy(note = it)) }
    NumberField(R.string.final_weight, "g", draft.finalWeight, draft.isWeightValid, R.string.target_error) {
        onChange(draft.copy(finalWeight = it))
    }
}

/** Grows with a bounce when it is filled. */
@Composable
private fun SpringStar(star: Int, rating: Int) {
    val isFilled = star <= rating
    val size by animateFloatAsState(
        if (isFilled) 1f else 0.8f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "star",
    )
    Box(
        Modifier.graphicsLayer {
            scaleX = size
            scaleY = size
        },
    ) { Star(isFilled, pluralStringResource(R.plurals.stars, star, star), 52.dp) }
}

/** Narrow and apart from the stars, because it is not a sixth rating next to them. */
@Composable
private fun Undrinkable(isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        OutlinedButton(
            onClick,
            Modifier.heightIn(min = 48.dp).semantics { selected = isSelected },
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isSelected) colors.error else Color.Transparent,
                contentColor = if (isSelected) colors.onError else colors.error,
            ),
            border = BorderStroke(1.dp, colors.error),
        ) { Text(stringResource(R.string.undrinkable)) }
    }
}

/** The saved rating, as stars or text. */
@Composable
fun Rating(rating: Int?) {
    if (rating == null || rating == Brew.UNDRINKABLE) {
        val color = if (rating == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
        Text(ratingText(rating), color = color)
        return
    }
    val text = ratingText(rating)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = text },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (star in 1..MAX_STARS) Star(isFilled = star <= rating, null, 26.dp)
    }
}

@Composable
private fun Star(isFilled: Boolean, description: String?, size: Dp) {
    Icon(
        painterResource(if (isFilled) R.drawable.ic_star_filled else R.drawable.ic_star),
        description,
        Modifier.size(size),
        tint = MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
private fun ratingText(rating: Int?): String = when (rating) {
    null -> stringResource(R.string.not_rated)
    Brew.UNDRINKABLE -> stringResource(R.string.undrinkable)
    else -> stringResource(R.string.stars_of, "$rating", "$MAX_STARS")
}
