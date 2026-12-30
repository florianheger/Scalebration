package app.scalebration.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.scalebration.R
import app.scalebration.entries.formatNumber
import app.scalebration.entries.parseNumber
import app.scalebration.message
import app.scalebration.rememberScalePermission
import app.scalebration.scale.ScaleState
import app.scalebration.scale.ScaleStatus
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: Settings,
    onChange: ((Settings) -> Settings) -> Unit,
    scale: ScaleState,
    onConnectScale: () -> Unit,
    onDisconnectScale: () -> Unit,
    onPlaySample: () -> Unit,
    onRecordVibration: () -> Unit,
    backup: @Composable () -> Unit,
    contentPadding: PaddingValues,
) {
    Column(
        Modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Section(R.string.settings_scale) { ScaleRow(settings.usesScale, scale, onConnectScale, onDisconnectScale) }
        Section(R.string.settings_sounds) {
            SwitchRow(R.string.sound_weight, R.string.sound_weight_hint, settings.beepsWhenWeightPassesTime) { isOn ->
                onChange { it.copy(beepsWhenWeightPassesTime = isOn) }
            }
            HorizontalDivider()
            SwitchRow(R.string.sound_target, R.string.sound_target_hint, settings.beepsBeforeTarget) { isOn ->
                onChange { it.copy(beepsBeforeTarget = isOn) }
            }
            HorizontalDivider()
            OffsetRow(settings.targetOffsetGrams) { grams -> onChange { it.copy(targetOffsetGrams = grams) } }
            HorizontalDivider()
            VolumeRow(settings.soundVolumePercent, onPlaySample) { percent ->
                onChange { it.copy(soundVolumePercent = percent) }
            }
        }
        Section(R.string.settings_vibration) {
            SwitchRow(R.string.record_shots, R.string.record_shots_hint, settings.recordsShots) { isOn ->
                onChange { it.copy(recordsShots = isOn) }
            }
            HorizontalDivider()
            SettingRow(
                stringResource(R.string.settings_record),
                modifier = Modifier.clickable(onClick = onRecordVibration),
            ) { Icon(painterResource(R.drawable.ic_next), contentDescription = null) }
        }
        backup()
    }
}

@Composable
fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLowest),
            content = content,
        )
    }
}

@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    control: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            detail?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        control()
    }
}

@Composable
private fun SwitchRow(@StringRes title: Int, @StringRes detail: Int, isOn: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(
        stringResource(title),
        Modifier.toggleable(isOn, role = Role.Switch, onValueChange = onChange),
        stringResource(detail),
    ) { Switch(isOn, onCheckedChange = null) }
}

@Composable
private fun ScaleRow(isUsed: Boolean, scale: ScaleState, onConnect: () -> Unit, onDisconnect: () -> Unit) {
    val askPermission = rememberScalePermission(onConnect)
    val needsPermission = isUsed && scale.status == ScaleStatus.NO_PERMISSION
    SettingRow(
        stringResource(R.string.scale_name),
        detail = stringResource(if (isUsed) scale.status.message else R.string.scale_disconnected),
    ) {
        FilledTonalButton(
            when {
                needsPermission -> askPermission
                isUsed -> onDisconnect
                else -> onConnect
            },
        ) {
            Text(
                stringResource(
                    when {
                        needsPermission -> R.string.scale_allow
                        isUsed -> R.string.scale_disconnect
                        else -> R.string.scale_connect
                    },
                ),
            )
        }
    }
}

/** Takes over every valid number while it is typed. */
@Composable
private fun OffsetRow(grams: Double, onChange: (Double) -> Unit) {
    var text by rememberSaveable { mutableStateOf(formatNumber(grams)) }
    // An import can change the number while it is shown.
    LaunchedEffect(grams) { if (parseNumber(text) != grams) text = formatNumber(grams) }
    SettingRow(stringResource(R.string.target_offset), detail = stringResource(R.string.target_offset_hint)) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                parseNumber(it)?.let(onChange)
            },
            suffix = { Text("g") },
            isError = parseNumber(text) == null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.width(104.dp),
        )
    }
}

/** Plays a sample when the slider is let go. */
@Composable
private fun VolumeRow(percent: Int, onPlaySample: () -> Unit, onChange: (Int) -> Unit) {
    val title = stringResource(R.string.sound_volume)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title)
            Text(stringResource(R.string.percent, percent))
        }
        Text(
            stringResource(R.string.sound_volume_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = percent.toFloat(),
            onValueChange = { onChange((it / 10).roundToInt() * 10) },
            onValueChangeFinished = onPlaySample,
            valueRange = 10f..100f,
            steps = 8, // Every 10 %
            modifier = Modifier.semantics { contentDescription = title },
        )
    }
}
