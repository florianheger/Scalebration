package app.scalebration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.scalebration.detection.PumpDetector
import app.scalebration.recording.RecordedActivity
import app.scalebration.recording.RecorderError
import app.scalebration.recording.RecorderState

@Composable
fun RecorderScreen(
    state: RecorderState,
    onStart: (RecordedActivity) -> Unit,
    onStop: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(RecordedActivity.BREWING) }

    val view = LocalView.current
    DisposableEffect(view, state.isRecording) {
        view.keepScreenOn = state.isRecording
        onDispose { view.keepScreenOn = false }
    }

    Scaffold { insets ->
        Column(
            modifier = Modifier
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.instructions))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecordedActivity.entries.forEach { activity ->
                    FilterChip(
                        selected = activity == selected,
                        onClick = { selected = activity },
                        enabled = !state.isRecording,
                        label = { Text(stringResource(activity.label)) },
                    )
                }
            }

            Button(
                onClick = { if (state.isRecording) onStop() else onStart(selected) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            ) {
                Text(
                    stringResource(if (state.isRecording) R.string.stop else R.string.start),
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            if (state.stats.count > 0) {
                DetectionCard(state)
                Column {
                    Text(stringResource(R.string.duration, state.stats.durationNs / 1e9))
                    Text(stringResource(R.string.samples, state.stats.count))
                    Text(stringResource(R.string.rate, state.stats.rateHz))
                    Text(stringResource(R.string.max_gap, state.stats.maxGapNs / 1e6))
                    state.acceleration?.let { (x, y, z) ->
                        Text(stringResource(R.string.acceleration, x, y, z))
                    }
                }
            }
            state.savedFile?.let { Text(stringResource(R.string.saved, it)) }
            state.error?.let {
                Text(stringResource(it.message), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** Live result of the pump detection; times count from the start of the recording. */
@Composable
private fun DetectionCard(state: RecorderState) {
    val running = state.brews.lastOrNull()?.takeIf { state.isRecording && it.endNs == null }
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (running != null) colors.primaryContainer else colors.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (state.isRecording) {
                Text(
                    if (running != null) {
                        stringResource(R.string.pump_running, (state.stats.durationNs - running.startNs) / 1e9)
                    } else {
                        stringResource(R.string.pump_off)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
            } else if (state.brews.isEmpty()) {
                Text(stringResource(R.string.no_brew))
            }
            state.brews.forEachIndexed { index, brew ->
                val number = index + 1
                val start = brew.startNs / 1e9
                val end = brew.endNs?.let { it / 1e9 }
                Text(
                    when {
                        end != null -> stringResource(R.string.brew_finished, number, end - start, start, end)
                        state.isRecording -> stringResource(R.string.brew_running, number, start)
                        else -> stringResource(R.string.brew_unfinished, number, start)
                    },
                )
            }
            state.pumpStrength?.let {
                Text(stringResource(R.string.pump_strength, it * 1000, PumpDetector.Config().threshold * 1000))
            }
        }
    }
}

private val RecordedActivity.label: Int
    get() = when (this) {
        RecordedActivity.IDLE -> R.string.activity_idle
        RecordedActivity.BREWING -> R.string.activity_brewing
        RecordedActivity.GRINDING -> R.string.activity_grinding
        RecordedActivity.STEAMING -> R.string.activity_steaming
    }

private val RecorderError.message: Int
    get() = when (this) {
        RecorderError.NO_SENSOR -> R.string.error_no_sensor
        RecorderError.STORAGE -> R.string.error_storage
    }
