package app.scalebration

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.scalebration.recording.RecorderError
import app.scalebration.scale.ScaleState
import app.scalebration.timer.EspressoTimer
import app.scalebration.timer.ShotAlert
import app.scalebration.timer.ShotAlerts
import app.scalebration.timer.TimerPhase

@Composable
fun TimerScreen(
    timer: EspressoTimer,
    scale: ScaleState,
    alertTimes: Map<ShotAlert, Double>,
    error: RecorderError?,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onResume: () -> Unit,
    onNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nowNs by produceState(SystemClock.elapsedRealtimeNanos(), timer.phase) {
        while (timer.phase == TimerPhase.RUNNING) {
            withFrameNanos { }
            value = SystemClock.elapsedRealtimeNanos()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            BigValue(R.string.label_time, timer.elapsedNs(nowNs) / 1e9, Modifier.weight(1f))
            BigValue(R.string.label_weight, scale.weightGrams?.let(::roundToTenths), Modifier.weight(1f))
        }
        Text(
            stringResource(R.string.flow_rate, formatted(scale.flowGramsPerSecond?.let(::roundToTenths))),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(stringResource(timer.hint), textAlign = TextAlign.Center, minLines = 2)

        when (timer.phase) {
            TimerPhase.LISTENING -> MainButton(R.string.timer_start, onStart)
            TimerPhase.RUNNING -> MainButton(R.string.timer_stop, onStop)
            TimerPhase.STOPPED -> {
                MainButton(R.string.timer_new, onNew)
                if (timer.canResume) SecondaryButton(R.string.timer_resume, onResume)
            }
        }

        alertTimes[ShotAlert.WEIGHT_PASSED_TIME]?.let { Text(stringResource(R.string.weight_passed_time, it)) }
        alertTimes[ShotAlert.TARGET_REACHED]?.let {
            Text(stringResource(R.string.target_reached, ShotAlerts.TARGET_GRAMS, it))
        }
        error?.let { Text(stringResource(it.message), color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun formatted(value: Double?): String =
    if (value != null) stringResource(R.string.one_decimal, value) else stringResource(R.string.no_value)

@Composable
private fun BigValue(label: Int, value: Double?, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        Text(formatted(value), fontSize = 60.sp, maxLines = 1)
    }
}

@Composable
private fun MainButton(label: Int, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 96.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun SecondaryButton(label: Int, onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleLarge)
    }
}

private val EspressoTimer.hint: Int
    get() = when (phase) {
        TimerPhase.LISTENING -> R.string.timer_hint_listening
        TimerPhase.RUNNING ->
            if (stopsAutomatically) R.string.timer_hint_running else R.string.timer_hint_running_manual
        TimerPhase.STOPPED ->
            if (canResume) R.string.timer_hint_stopped_by_app else R.string.timer_hint_stopped
    }
