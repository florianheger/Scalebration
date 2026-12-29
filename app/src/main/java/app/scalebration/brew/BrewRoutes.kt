package app.scalebration.brew

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.scalebration.closeScreen
import app.scalebration.closeToStart
import app.scalebration.entries.EntriesViewModel
import app.scalebration.entries.addEntry
import app.scalebration.open

private const val PREPARE = "prepare?repeat={repeat}"
const val BREW_ROUTE = "brew"

/** Starts with the preparation; [repeatedId] is the brew to copy, or 0. */
fun NavHostController.openNewBrew(repeatedId: Long = 0) = open("prepare?repeat=$repeatedId")

/** The steps of a new brew. */
fun NavGraphBuilder.brewScreens(
    navController: NavHostController,
    viewModel: BrewViewModel,
    entriesViewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
) {
    val repeat = navArgument("repeat") {
        type = NavType.LongType
        defaultValue = 0L
    }
    composable(PREPARE, listOf(repeat)) {
        Prepare(it.arguments!!.getLong("repeat"), viewModel, entriesViewModel, brewsViewModel, navController)
    }
    composable(BREW_ROUTE) { Brewing(viewModel, entriesViewModel, navController) }
}

@Composable
private fun Prepare(
    repeatedId: Long,
    viewModel: BrewViewModel,
    entriesViewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
    navController: NavHostController,
) {
    val entries by entriesViewModel.entries.collectAsStateWithLifecycle()
    val brews by brewsViewModel.brews.collectAsStateWithLifecycle()
    val loadedBrews = brews ?: return
    PrepareScreen(
        entries = entries ?: return,
        brews = loadedBrews,
        repeated = loadedBrews.find { it.id == repeatedId },
        onAddEntry = navController::addEntry,
        onClose = { navController.closeScreen(PREPARE) },
        onNext = {
            viewModel.prepare(it)
            navController.open(BREW_ROUTE)
        },
    )
}

@Composable
private fun Brewing(viewModel: BrewViewModel, entriesViewModel: EntriesViewModel, navController: NavHostController) {
    val entries by entriesViewModel.entries.collectAsStateWithLifecycle()
    val brew by viewModel.prepared.collectAsStateWithLifecycle()
    val prepared = brew
    if (prepared == null) {
        // Android has ended the app in the background; the preparation still has its values.
        LaunchedEffect(Unit) { navController.closeScreen(BREW_ROUTE) }
        return
    }
    BrewScreen(
        viewModel = viewModel,
        brew = prepared,
        title = entries?.coffee(prepared.coffeeId)?.name.orEmpty(),
        onClose = { navController.closeToStart(BREW_ROUTE) },
        onDiscarded = { navController.closeScreen(BREW_ROUTE) },
        onNext = { navController.closeToStart(BREW_ROUTE) },
    )
}
