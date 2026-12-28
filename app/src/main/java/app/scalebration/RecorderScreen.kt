package app.scalebration

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import app.scalebration.recording.MicrophoneStatus
import app.scalebration.recording.RecordedActivity
import app.scalebration.recording.RecorderError
import app.scalebration.recording.RecorderState
import app.scalebration.recording.SpectrumAnalyzer

@Composable
fun RecorderScreen(
    state: RecorderState,
    onStart: (RecordedActivity) -> Unit,
    onStop: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(RecordedActivity.BREWING) }

    // Asks only if needed. Without the permission, the vibration is still recorded.
    val startWithPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onStart(selected) }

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
                onClick = {
                    if (state.isRecording) onStop() else startWithPermission.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            ) {
                Text(
                    stringResource(if (state.isRecording) R.string.stop else R.string.start),
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            if (state.stats.count > 0) {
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
            MicrophoneText(state)
            state.savedFiles.forEach { Text(stringResource(R.string.saved, it)) }
            state.error?.let {
                Text(stringResource(it.message), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun MicrophoneText(state: RecorderState) {
    val level = state.audioLevelDb
    when (state.microphone) {
        MicrophoneStatus.NO_PERMISSION -> Text(stringResource(R.string.audio_no_permission))
        MicrophoneStatus.FAILED ->
            Text(stringResource(R.string.audio_failed), color = MaterialTheme.colorScheme.error)
        MicrophoneStatus.RECORDING if level == SpectrumAnalyzer.SILENCE_DB ->
            Text(stringResource(R.string.audio_silent), color = MaterialTheme.colorScheme.error)
        MicrophoneStatus.RECORDING if level != null -> Text(stringResource(R.string.audio_level, level))
        else -> Unit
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
