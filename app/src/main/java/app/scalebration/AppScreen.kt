package app.scalebration

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.scalebration.timer.TimerPhase

/** The espresso timer and the plain recording as two tabs, with the scale below. */
@Composable
fun AppScreen(viewModel: RecorderViewModel) {
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val recorder by viewModel.state.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val alertTimes by viewModel.alertTimes.collectAsStateWithLifecycle()
    val scale by viewModel.scale.state.collectAsStateWithLifecycle()

    val isBusy = when (tab) {
        AppTab.TIMER -> timer.phase == TimerPhase.RUNNING
        AppTab.RECORDING -> recorder.isRecording
    }
    // The sensor only works while the screen is on, so it must also stay on while waiting for the pump.
    val keepScreenOn = isBusy || (tab == AppTab.TIMER && timer.phase == TimerPhase.LISTENING)
    val view = LocalView.current
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        topBar = {
            PrimaryTabRow(selectedTabIndex = tab.ordinal, modifier = Modifier.statusBarsPadding()) {
                AppTab.entries.forEach {
                    Tab(
                        selected = it == tab,
                        onClick = { viewModel.selectTab(it) },
                        enabled = !isBusy,
                        text = { Text(stringResource(it.title)) },
                    )
                }
            }
        },
        bottomBar = {
            ScaleBar(
                state = scale,
                showWeight = tab != AppTab.TIMER, // The timer shows it next to the time.
                onPermissionGranted = viewModel.scale::start,
                onTare = viewModel.scale::tare,
            )
        },
    ) { insets ->
        val modifier = Modifier.padding(insets)
        when (tab) {
            AppTab.TIMER -> TimerScreen(
                timer = timer,
                scale = scale,
                alertTimes = alertTimes,
                error = recorder.error,
                onStart = viewModel::timerStart,
                onStop = viewModel::timerStop,
                onResume = viewModel::timerResume,
                onNew = viewModel::timerNew,
                modifier = modifier,
            )
            AppTab.RECORDING -> RecorderScreen(
                state = recorder,
                onStart = viewModel::startRecording,
                onStop = viewModel::stopRecording,
                modifier = modifier,
            )
        }
    }
}

private val AppTab.title: Int
    get() = when (this) {
        AppTab.TIMER -> R.string.tab_timer
        AppTab.RECORDING -> R.string.tab_recording
    }
