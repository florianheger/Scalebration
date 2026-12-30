package app.scalebration.brew

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.scalebration.Group
import app.scalebration.R
import app.scalebration.data.EntryKind
import app.scalebration.entries.Entries
import app.scalebration.entries.Field
import app.scalebration.entries.NumberField
import app.scalebration.entries.NumberScale
import app.scalebration.entries.ScrollNumberField
import app.scalebration.entries.TypingToggle
import app.scalebration.entries.label
import app.scalebration.groupRow

/** The fields that describe how a brew is made. */
@Composable
fun SetupFields(draft: SetupDraft, entries: Entries, onChange: (SetupDraft) -> Unit, onPick: (EntryKind) -> Unit) {
    val coffee = entries.coffee(draft.coffeeId)
    val method = entries.method(draft.methodId)
    var isTyping by rememberSaveable { mutableStateOf(false) }
    Group {
        Picker(R.string.coffee, coffee?.name, coffee?.roastery) { onPick(EntryKind.COFFEE) }
        Picker(R.string.grinder, entries.grinder(draft.grinderId)?.name) { onPick(EntryKind.GRINDER) }
        Picker(R.string.method, method?.name, method?.let { stringResource(it.type.label) }) { onPick(EntryKind.METHOD) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ValuesTitle(isTyping) { isTyping = it }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ScrollNumberField(
                R.string.dose,
                "g",
                draft.dose,
                NumberScale.Dose,
                isTyping,
                onChange = { onChange(draft.copy(dose = it)) },
                modifier = Modifier.weight(1f),
                isOptional = false,
            ) {
                // An empty field is not wrong yet; the button below stays disabled.
                val isValid = draft.dose.isBlank() || draft.isDoseValid
                NumberField(R.string.dose, "g", draft.dose, isValid, R.string.dose_error) { onChange(draft.copy(dose = it)) }
            }
            ScrollNumberField(
                R.string.grind_setting,
                "",
                draft.grindSetting,
                NumberScale.GrindSetting,
                isTyping,
                onChange = { onChange(draft.copy(grindSetting = it)) },
                modifier = Modifier.weight(1f),
            ) { Field(R.string.grind_setting, draft.grindSetting) { onChange(draft.copy(grindSetting = it)) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ScrollNumberField(
                R.string.temperature,
                "°C",
                draft.celsius,
                NumberScale.Celsius,
                isTyping,
                onChange = { onChange(draft.copy(celsius = it)) },
                modifier = Modifier.weight(1f),
            ) {
                NumberField(R.string.temperature, "°C", draft.celsius, draft.isCelsiusValid, R.string.celsius_error) {
                    onChange(draft.copy(celsius = it))
                }
            }
            ScrollNumberField(
                R.string.target_weight,
                "g",
                draft.target,
                NumberScale.TargetWeight,
                isTyping,
                onChange = { onChange(draft.copy(target = it)) },
                modifier = Modifier.weight(1f),
            ) {
                NumberField(R.string.target_weight, "g", draft.target, draft.isTargetValid, R.string.target_error) {
                    onChange(draft.copy(target = it))
                }
            }
        }
    }
}

@Composable
private fun ValuesTitle(isTyping: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.values), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        TypingToggle(isTyping, onChange)
    }
}

@Composable
private fun Picker(label: Int, name: String?, detail: String? = null, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.groupRow().clickable(onClick = onClick).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                listOfNotNull(name ?: stringResource(R.string.please_select), detail?.ifEmpty { null })
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                color = if (name != null) colors.onSurface else colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(painterResource(R.drawable.ic_next), contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}
