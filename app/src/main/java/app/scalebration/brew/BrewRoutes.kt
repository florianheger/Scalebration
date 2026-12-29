package app.scalebration.brew

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.scalebration.ListTab
import app.scalebration.SubScreen
import app.scalebration.closeScreen
import app.scalebration.closeToStart
import app.scalebration.data.Brew
import app.scalebration.data.EntryKind
import app.scalebration.data.uses
import app.scalebration.entries.Entries
import app.scalebration.entries.EntriesViewModel
import app.scalebration.entries.addEntry
import app.scalebration.open

private const val PREPARE = "prepare?repeat={id}"
const val BREW_ROUTE = "brew"
private const val RATING = "rating/{id}"
private const val DETAIL = "brews/{id}"
private const val EDIT = "brews/{id}/edit"
private const val BREWS_OF = "brews/of/{kind}/{id}"

/** Starts with the preparation; [repeatedId] is the brew to copy, or 0. */
fun NavHostController.openNewBrew(repeatedId: Long = 0) = open("prepare?repeat=$repeatedId")

fun NavHostController.openBrew(id: Long) = open("brews/$id")

/** The brews with one coffee, method or grinder. */
fun NavHostController.openBrewsOf(kind: EntryKind, id: Long) = open("brews/of/$kind/$id")

private val NavBackStackEntry.brewId get() = arguments!!.getLong("id")

/** The steps of a new brew, and the saved brews. */
fun NavGraphBuilder.brewScreens(
    navController: NavHostController,
    viewModel: BrewViewModel,
    entriesViewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
) {
    val id = navArgument("id") { type = NavType.LongType }
    val repeated = navArgument("id") {
        type = NavType.LongType
        defaultValue = 0L
    }
    val kind = navArgument("kind") { type = NavType.StringType }

    composable(PREPARE, listOf(repeated)) { entry ->
        WithData(entriesViewModel, brewsViewModel) { entries, brews ->
            PrepareScreen(
                entries = entries,
                brews = brews,
                repeated = brews.find { it.id == entry.brewId },
                settings = viewModel.settings.collectAsStateWithLifecycle().value,
                onAddEntry = navController::addEntry,
                onClose = { navController.closeScreen(PREPARE) },
                onNext = {
                    viewModel.prepare(it)
                    navController.open(BREW_ROUTE)
                },
            )
        }
    }
    composable(BREW_ROUTE) { Brewing(viewModel, entriesViewModel, navController) }
    composable(RATING, listOf(id)) { entry ->
        val entries by entriesViewModel.entries.collectAsStateWithLifecycle()
        val brew by produceState<Brew?>(null) { value = brewsViewModel.load(entry.brewId) }
        brew?.let { loaded ->
            RatingScreen(
                brew = loaded,
                coffeeName = entries?.coffee(loaded.coffeeId)?.name.orEmpty(),
                onClose = { navController.closeToStart(RATING) },
                onSave = {
                    brewsViewModel.save(it)
                    navController.closeToStart(RATING)
                },
            )
        }
    }
    composable(DETAIL, listOf(id)) { entry ->
        WithBrew(entry, entriesViewModel, brewsViewModel) { brew, entries ->
            val curve by remember(brew.id) { brewsViewModel.curve(brew.id) }.collectAsStateWithLifecycle(emptyList())
            BrewDetailScreen(
                brew = brew,
                curve = curve,
                entries = entries,
                onBack = { navController.closeScreen(DETAIL) },
                onEdit = { navController.open("brews/${brew.id}/edit") },
                onRepeat = { navController.openNewBrew(brew.id) },
                onDelete = { if (navController.closeScreen(DETAIL)) brewsViewModel.delete(brew) },
            )
        }
    }
    composable(EDIT, listOf(id)) { entry ->
        WithBrew(entry, entriesViewModel, brewsViewModel) { brew, entries ->
            BrewEditScreen(
                brew = brew,
                entries = entries,
                onAddEntry = navController::addEntry,
                onClose = { navController.closeScreen(EDIT) },
                onSave = { if (navController.closeScreen(EDIT)) brewsViewModel.save(it) },
            )
        }
    }
    composable(BREWS_OF, listOf(kind, id)) { stackEntry ->
        WithData(entriesViewModel, brewsViewModel) { entries, brews ->
            val entryKind = EntryKind.valueOf(stackEntry.arguments!!.getString("kind")!!)
            val entry = entries.of(entryKind).find { it.id == stackEntry.brewId } ?: return@WithData
            SubScreen(entry.name, onBack = { navController.closeScreen(BREWS_OF) }) { insets ->
                BrewList(
                    brews = brews.filter { it.uses(entry) },
                    entries = entries,
                    onOpen = { navController.openBrew(it.id) },
                    modifier = Modifier.padding(insets),
                )
            }
        }
    }
}

/** Shows nothing until the database has been read. */
@Composable
fun WithData(
    entriesViewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
    content: @Composable (Entries, List<Brew>) -> Unit,
) {
    val entries by entriesViewModel.entries.collectAsStateWithLifecycle()
    val brews by brewsViewModel.brews.collectAsStateWithLifecycle()
    content(entries ?: return, brews ?: return)
}

@Composable
private fun WithBrew(
    entry: NavBackStackEntry,
    entriesViewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
    content: @Composable (Brew, Entries) -> Unit,
) = WithData(entriesViewModel, brewsViewModel) { entries, brews ->
    brews.find { it.id == entry.brewId }?.let { content(it, entries) }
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
        onNext = { brewId ->
            if (navController.currentDestination?.route == BREW_ROUTE) {
                // There is no way back to the brew screen, which would wait for the next shot.
                navController.navigate("rating/$brewId") { popUpTo(ListTab.BREWS.name) }
            }
        },
    )
}
