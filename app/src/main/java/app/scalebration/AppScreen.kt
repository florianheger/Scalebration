package app.scalebration

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.scalebration.data.EntryKind
import app.scalebration.entries.EntriesViewModel
import app.scalebration.entries.EntryList
import app.scalebration.entries.addEntry
import app.scalebration.entries.emptyText
import app.scalebration.entries.entryScreens
import app.scalebration.entries.openArchive
import app.scalebration.entries.openEntry
import app.scalebration.timer.TimerPhase

/** Routes of the screens outside the bottom menu. The lists use the names of [ListTab]. */
private object Route {
    const val BREW = "brew"
    const val SETTINGS = "settings"
    const val RECORDING = "recording"
}

@Composable
fun AppScreen(viewModel: RecorderViewModel, entriesViewModel: EntriesViewModel) {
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
                    onAdd = {
                        if (tab.kind == null) navController.open(Route.BREW) else navController.addEntry(tab.kind)
                    },
                ) {
                    if (tab.kind == null) {
                        EntryList(emptyList(), stringResource(R.string.no_brews), onOpen = {})
                    } else {
                        ActiveEntries(tab.kind, entriesViewModel, navController)
                    }
                }
            }
        }
        entryScreens(navController, entriesViewModel)
        composable(Route.BREW) { BrewScreen(viewModel, onClose = { navController.closeScreen(Route.BREW) }) }
        composable(Route.SETTINGS) {
            SubScreen(stringResource(R.string.settings), onBack = { navController.closeScreen(Route.SETTINGS) }) { insets ->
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

@Composable
private fun ActiveEntries(kind: EntryKind, viewModel: EntriesViewModel, navController: NavHostController) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val (archived, active) = (entries ?: return).getValue(kind).partition { it.isArchived }
    EntryList(
        entries = active,
        emptyText = stringResource(kind.emptyText),
        onOpen = { navController.openEntry(kind, it.id) },
        archivedCount = archived.size,
        onOpenArchive = { navController.openArchive(kind) },
    )
}

private fun sensorUse(route: String): SensorUse = when (route) {
    Route.BREW -> SensorUse.TIMER
    Route.RECORDING -> SensorUse.RECORDING
    else -> SensorUse.NONE
}

fun NavHostController.open(route: String) = navigate(route) { launchSingleTop = true }

private fun NavHostController.openTab(tab: ListTab) = navigate(tab.name) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Returns false if [route] is already closing, so that a double tap doesn't close two screens. */
fun NavHostController.closeScreen(route: String): Boolean =
    currentDestination?.route == route && popBackStack()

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
        title = stringResource(R.string.timer_new),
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
        title = stringResource(R.string.title),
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
