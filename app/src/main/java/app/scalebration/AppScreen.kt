package app.scalebration

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.scalebration.backup.BackupSection
import app.scalebration.backup.BackupViewModel
import app.scalebration.brew.BREW_ROUTE
import app.scalebration.brew.BrewList
import app.scalebration.brew.BrewViewModel
import app.scalebration.brew.BrewsViewModel
import app.scalebration.brew.SensorUse
import app.scalebration.brew.Usage
import app.scalebration.brew.WithData
import app.scalebration.brew.brewScreens
import app.scalebration.brew.openBrew
import app.scalebration.brew.openNewBrew
import app.scalebration.data.EntryKind
import app.scalebration.entries.EntriesViewModel
import app.scalebration.entries.EntryList
import app.scalebration.entries.addEntry
import app.scalebration.entries.emptyText
import app.scalebration.entries.entryScreens
import app.scalebration.entries.openArchive
import app.scalebration.entries.openEntry
import app.scalebration.settings.SettingsScreen

/** Routes of the screens outside the bottom menu. The lists use the names of [ListTab]. */
private object Route {
    const val SETTINGS = "settings"
    const val RECORDING = "recording"
}

@Composable
fun AppScreen(viewModel: BrewViewModel, entriesViewModel: EntriesViewModel, brewsViewModel: BrewsViewModel) {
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
                        if (tab.kind == null) navController.openNewBrew() else navController.addEntry(tab.kind)
                    },
                ) { padding ->
                    if (tab.kind == null) {
                        WithData(entriesViewModel, brewsViewModel) { entries, brews ->
                            BrewList(brews, entries, onOpen = { navController.openBrew(it.id) }, contentPadding = padding)
                        }
                    } else {
                        ActiveEntries(tab.kind, entriesViewModel, brewsViewModel, navController, padding)
                    }
                }
            }
        }
        entryScreens(navController, entriesViewModel, brewsViewModel)
        brewScreens(navController, viewModel, entriesViewModel, brewsViewModel)
        composable(Route.SETTINGS) {
            SubScreen(stringResource(R.string.settings), onBack = { navController.closeScreen(Route.SETTINGS) }) { insets ->
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val scale by viewModel.scale.state.collectAsStateWithLifecycle()
                SettingsScreen(
                    settings = settings,
                    onChange = viewModel::changeSettings,
                    scale = scale,
                    onConnectScale = viewModel::connectScale,
                    onDisconnectScale = viewModel::disconnectScale,
                    onRecordVibration = { navController.open(Route.RECORDING) },
                    backup = { BackupSection(hiltViewModel<BackupViewModel>().manager) },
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
private fun ActiveEntries(
    kind: EntryKind,
    viewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
    navController: NavHostController,
    contentPadding: PaddingValues,
) = WithData(viewModel, brewsViewModel) { entries, brews ->
    val (archived, active) = entries.of(kind).partition { it.isArchived }
    EntryList(
        entries = active,
        usage = { Usage.of(it, brews, entries) },
        emptyText = stringResource(kind.emptyText),
        onOpen = { navController.openEntry(kind, it.id) },
        contentPadding = contentPadding,
        archivedCount = archived.size,
        onOpenArchive = { navController.openArchive(kind) },
    )
}

private fun sensorUse(route: String): SensorUse = when (route) {
    BREW_ROUTE -> SensorUse.SHOT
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

/** Goes back to the list of brews; does nothing if [route] is already closing. */
fun NavHostController.closeToStart(route: String) {
    if (currentDestination?.route == route) popBackStack(ListTab.BREWS.name, inclusive = false)
}

/** The sensor only works while the screen is on, so it must also stay on while waiting for the pump. */
@Composable
private fun KeepScreenOn(viewModel: BrewViewModel) {
    val use by viewModel.sensorUse.collectAsStateWithLifecycle()
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val shot by viewModel.shot.collectAsStateWithLifecycle()
    val keepScreenOn = when (use) {
        SensorUse.NONE -> false
        SensorUse.SHOT -> !shot.isFinished
        SensorUse.RECORDING -> recording.isRecording
    }
    val view = LocalView.current
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun RecordingScreen(viewModel: BrewViewModel, onBack: () -> Unit) {
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val scale by viewModel.scale.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SubScreen(
        title = stringResource(R.string.title),
        onBack = onBack,
        bottomBar = { ScaleBar(scale, settings.usesScale, showWeight = true, viewModel::connectScale, viewModel.scale::tare) },
    ) { insets ->
        RecorderScreen(
            state = recording,
            onStart = viewModel::startRecording,
            onStop = viewModel::stopRecording,
            modifier = Modifier.padding(insets),
        )
    }
}
