package app.scalebration

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import app.scalebration.recording.RecorderState
import app.scalebration.timer.EspressoTimer
import app.scalebration.timer.TimerPhase

@Composable
fun TimerScreen(
    timer: EspressoTimer,
    recorder: RecorderState,
    onReady: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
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
        Text(stringResource(R.string.timer_time, timer.elapsedNs(nowNs) / 1e9), fontSize = 72.sp)
        Text(stringResource(timer.hint), textAlign = TextAlign.Center, minLines = 2)

        when (timer.phase) {
            TimerPhase.IDLE, TimerPhase.FINISHED -> {
                MainButton(R.string.timer_ready, onReady)
                SecondaryButton(R.string.timer_start, onStart)
            }
            TimerPhase.READY -> {
                MainButton(R.string.timer_start, onStart)
                SecondaryButton(R.string.timer_cancel, onFinish)
            }
            TimerPhase.RUNNING -> MainButton(R.string.timer_stop, onStop)
            TimerPhase.STOPPED -> {
                MainButton(R.string.timer_finish, onFinish)
                if (timer.canResume) SecondaryButton(R.string.timer_resume, onResume)
            }
        }

        if (timer.phase == TimerPhase.FINISHED) {
            recorder.savedFile?.let { Text(stringResource(R.string.saved, it)) }
        }
        recorder.error?.let {
            Text(stringResource(it.message), color = MaterialTheme.colorScheme.error)
        }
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
        TimerPhase.IDLE, TimerPhase.FINISHED -> R.string.timer_hint_idle
        TimerPhase.READY -> R.string.timer_hint_ready
        TimerPhase.RUNNING ->
            if (stopsAutomatically) R.string.timer_hint_running else R.string.timer_hint_running_manual
        TimerPhase.STOPPED ->
            if (canResume) R.string.timer_hint_stopped_by_app else R.string.timer_hint_stopped
    }
