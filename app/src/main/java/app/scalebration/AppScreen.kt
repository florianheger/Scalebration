package app.scalebration

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.scalebration.timer.TimerPhase

/** Routes of the screens outside the bottom menu. The lists use the names of [ListTab]. */
private object Route {
    const val BREW = "brew"
    const val SETTINGS = "settings"
    const val RECORDING = "recording"
}

@Composable
fun AppScreen(viewModel: RecorderViewModel) {
    val navController = rememberNavController()
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    LaunchedEffect(route) {
        // Null only until the first screen is known, also after a rotation, which must not end a shot.
        if (route != null) viewModel.useSensorFor(sensorUse(route))
    }
    KeepScreenOn(viewModel)

    NavHost(navController, startDestination = ListTab.BREWS.name) {
        ListTab.entries.forEach { tab ->
            composable(tab.name) {
                ListScreen(
                    tab = tab,
                    onSelectTab = navController::openTab,
                    onSettings = { navController.open(Route.SETTINGS) },
                    onAdd = if (tab == ListTab.BREWS) ({ navController.open(Route.BREW) }) else null,
                )
            }
        }
        composable(Route.BREW) { BrewScreen(viewModel, onClose = { navController.closeScreen(Route.BREW) }) }
        composable(Route.SETTINGS) {
            SubScreen(R.string.settings, onBack = { navController.closeScreen(Route.SETTINGS) }) { insets ->
                SettingsScreen(
                    onRecordVibration = { navController.open(Route.RECORDING) },
                    modifier = Modifier.padding(insets),
                )
            }
        }
        composable(Route.RECORDING) {
            RecordingScreen(viewModel, onBack = { navController.closeScreen(Route.RECORDING) })
        }
    }
}

private fun sensorUse(route: String): SensorUse = when (route) {
    Route.BREW -> SensorUse.TIMER
    Route.RECORDING -> SensorUse.RECORDING
    else -> SensorUse.NONE
}

private fun NavHostController.open(route: String) = navigate(route) { launchSingleTop = true }

private fun NavHostController.openTab(tab: ListTab) = navigate(tab.name) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Does nothing if [route] is already closing, so that a double tap doesn't close two screens. */
private fun NavHostController.closeScreen(route: String) {
    if (currentDestination?.route == route) popBackStack()
}

/** The sensor only works while the screen is on, so it must also stay on while waiting for the pump. */
@Composable
private fun KeepScreenOn(viewModel: RecorderViewModel) {
    val use by viewModel.sensorUse.collectAsStateWithLifecycle()
    val recorder by viewModel.state.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val keepScreenOn = when (use) {
        SensorUse.NONE -> false
        SensorUse.TIMER -> timer.phase != TimerPhase.STOPPED
        SensorUse.RECORDING -> recorder.isRecording
    }
    val view = LocalView.current
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun BrewScreen(viewModel: RecorderViewModel, onClose: () -> Unit) {
    val recorder by viewModel.state.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val alertTimes by viewModel.alertTimes.collectAsStateWithLifecycle()
    val scale by viewModel.scale.state.collectAsStateWithLifecycle()

    val isRunning = timer.phase == TimerPhase.RUNNING
    var asksToLeave by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = isRunning) { asksToLeave = true }
    if (asksToLeave) {
        LeaveDialog(
            onLeave = {
                asksToLeave = false
                onClose()
            },
            onStay = { asksToLeave = false },
        )
    }

    SubScreen(
        title = R.string.timer_new,
        onBack = { if (isRunning) asksToLeave = true else onClose() },
        icon = R.drawable.ic_close,
        iconLabel = R.string.close,
        bottomBar = { ScaleBar(scale, showWeight = false, viewModel.scale::start, viewModel.scale::tare) },
    ) { insets ->
        TimerScreen(
            timer = timer,
            scale = scale,
            alertTimes = alertTimes,
            error = recorder.error,
            onStart = viewModel::timerStart,
            onStop = viewModel::timerStop,
            onResume = viewModel::timerResume,
            onNew = viewModel::timerNew,
            modifier = Modifier.padding(insets),
        )
    }
}

@Composable
private fun LeaveDialog(onLeave: () -> Unit, onStay: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(R.string.leave_title)) },
        text = { Text(stringResource(R.string.leave_text)) },
        confirmButton = { TextButton(onLeave) { Text(stringResource(R.string.leave_confirm)) } },
        dismissButton = { TextButton(onStay) { Text(stringResource(R.string.leave_cancel)) } },
    )
}

@Composable
private fun RecordingScreen(viewModel: RecorderViewModel, onBack: () -> Unit) {
    val recorder by viewModel.state.collectAsStateWithLifecycle()
    val scale by viewModel.scale.state.collectAsStateWithLifecycle()
    SubScreen(
        title = R.string.title,
        onBack = onBack,
        bottomBar = { ScaleBar(scale, showWeight = true, viewModel.scale::start, viewModel.scale::tare) },
    ) { insets ->
        RecorderScreen(
            state = recorder,
            onStart = viewModel::startRecording,
            onStop = viewModel::stopRecording,
            modifier = Modifier.padding(insets),
        )
    }
}

/** A screen outside the four lists: no bottom menu, but a way back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScreen(
    @StringRes title: Int,
    onBack: () -> Unit,
    @DrawableRes icon: Int = R.drawable.ic_back,
    @StringRes iconLabel: Int = R.string.back,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(title)) },
                navigationIcon = { BarIcon(icon, iconLabel, onBack) },
            )
        },
        bottomBar = bottomBar,
        content = content,
    )
}

@Composable
fun BarIcon(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(icon), stringResource(label)) }
}
