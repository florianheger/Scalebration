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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.scalebration.timer.TimerPhase

/** The espresso timer and the plain recording as two tabs, with the scale below. */
@Composable
fun AppScreen(viewModel: RecorderViewModel) {
    val recorder by viewModel.state.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val scale by viewModel.scale.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val isBusy = recorder.isRecording || timer.phase == TimerPhase.RUNNING
    val view = LocalView.current
    DisposableEffect(view, isBusy) {
        view.keepScreenOn = isBusy
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        topBar = {
            PrimaryTabRow(selectedTabIndex = tab, modifier = Modifier.statusBarsPadding()) {
                listOf(R.string.tab_timer, R.string.tab_recording).forEachIndexed { index, title ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        enabled = !isBusy,
                        text = { Text(stringResource(title)) },
                    )
                }
            }
        },
        bottomBar = {
            ScaleBar(scale, onPermissionGranted = viewModel.scale::start, onTare = viewModel.scale::tare)
        },
    ) { insets ->
        val modifier = Modifier.padding(insets)
        if (tab == 0) {
            TimerScreen(
                timer = timer,
                recorder = recorder,
                onReady = viewModel::timerReady,
                onStart = viewModel::timerStart,
                onStop = viewModel::timerStop,
                onResume = viewModel::timerResume,
                onFinish = viewModel::timerFinish,
                modifier = modifier,
            )
        } else {
            RecorderScreen(
                state = recorder,
                onStart = viewModel::startRecording,
                onStop = viewModel::stopRecording,
                modifier = modifier,
            )
        }
    }
}
