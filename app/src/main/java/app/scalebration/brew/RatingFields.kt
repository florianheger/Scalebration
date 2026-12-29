package app.scalebration.brew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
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

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (star in 1..MAX_STARS) {
            IconToggleButton(
                checked = star == draft.rating,
                onCheckedChange = { rate(star) },
                modifier = Modifier.size(60.dp),
            ) {
                Star(isFilled = star <= (draft.rating ?: 0), pluralStringResource(R.plurals.stars, star, star), 48.dp)
            }
        }
    }
    val error = MaterialTheme.colorScheme.error
    val undrinkable = @Composable { Text(stringResource(R.string.undrinkable)) }
    val modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    if (draft.rating == Brew.UNDRINKABLE) {
        Button({ rate(Brew.UNDRINKABLE) }, modifier, colors = ButtonDefaults.buttonColors(error)) { undrinkable() }
    } else {
        OutlinedButton(
            { rate(Brew.UNDRINKABLE) },
            modifier,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = error),
        ) { undrinkable() }
    }
    Text(
        ratingText(draft.rating),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Field(R.string.note, draft.note, isMultiline = true) { onChange(draft.copy(note = it)) }
    NumberField(R.string.final_weight, "g", draft.finalWeight, draft.isWeightValid, R.string.target_error) {
        onChange(draft.copy(finalWeight = it))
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
