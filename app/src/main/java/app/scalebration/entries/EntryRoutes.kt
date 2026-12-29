package app.scalebration.entries

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.scalebration.R
import app.scalebration.SubScreen
import app.scalebration.brew.BrewsViewModel
import app.scalebration.brew.Usage
import app.scalebration.brew.WithData
import app.scalebration.brew.openBrew
import app.scalebration.brew.openBrewsOf
import app.scalebration.closeScreen
import app.scalebration.data.EntryKind
import app.scalebration.data.uses
import app.scalebration.data.withArchived
import app.scalebration.open

private const val ARCHIVE = "archive/{kind}"
private const val DETAIL = "entry/{kind}/{id}"
private const val EDIT = "edit/{kind}/{id}?isNewBag={isNewBag}"

fun NavHostController.openArchive(kind: EntryKind) = open("archive/$kind")

fun NavHostController.openEntry(kind: EntryKind, id: Long) = open("entry/$kind/$id")

fun NavHostController.addEntry(kind: EntryKind) = openForm(kind, id = 0)

/** With [id] 0, the form is for a new entry; with [isNewBag], for a new one like the existing entry. */
private fun NavHostController.openForm(kind: EntryKind, id: Long, isNewBag: Boolean = false) =
    open("edit/$kind/$id?isNewBag=$isNewBag")

/** Details, form and archive of the coffees, methods and grinders. */
fun NavGraphBuilder.entryScreens(
    navController: NavHostController,
    viewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
) {
    val kind = navArgument("kind") { type = NavType.StringType }
    val id = navArgument("id") { type = NavType.LongType }
    val isNewBag = navArgument("isNewBag") {
        type = NavType.BoolType
        defaultValue = false
    }
    composable(ARCHIVE, listOf(kind)) { Archive(it.kind, viewModel, brewsViewModel, navController) }
    composable(DETAIL, listOf(kind, id)) { Detail(it.kind, it.entryId, viewModel, brewsViewModel, navController) }
    composable(EDIT, listOf(kind, id, isNewBag)) {
        Form(it.kind, it.entryId, it.arguments!!.getBoolean("isNewBag"), viewModel, navController)
    }
}

private val NavBackStackEntry.kind get() = EntryKind.valueOf(arguments!!.getString("kind")!!)
private val NavBackStackEntry.entryId get() = arguments!!.getLong("id")

@Composable
private fun Archive(
    kind: EntryKind,
    viewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
    navController: NavHostController,
) {
    SubScreen(stringResource(R.string.archive), onBack = { navController.closeScreen(ARCHIVE) }) { insets ->
        WithData(viewModel, brewsViewModel) { entries, brews ->
            EntryList(
                entries = entries.of(kind).filter { it.isArchived },
                usage = { Usage.of(it, brews, entries) },
                emptyText = stringResource(R.string.archive_empty),
                onOpen = { navController.openEntry(kind, it.id) },
                modifier = Modifier.padding(insets),
            )
        }
    }
}

@Composable
private fun Detail(
    kind: EntryKind,
    id: Long,
    viewModel: EntriesViewModel,
    brewsViewModel: BrewsViewModel,
    navController: NavHostController,
) {
    WithData(viewModel, brewsViewModel) { entries, allBrews ->
        val entry = entries.of(kind).find { it.id == id } ?: return@WithData
        val brews = allBrews.filter { it.uses(entry) }
        EntryDetailScreen(
            entry = entry,
            brews = brews,
            entries = entries,
            onOpenBrew = { navController.openBrew(it.id) },
            onOpenAllBrews = { navController.openBrewsOf(kind, id) },
            onBack = { navController.closeScreen(DETAIL) },
            onEdit = { navController.openForm(kind, id) },
            onNewBag = { navController.openForm(kind, id, isNewBag = true) },
            onArchive = { isArchived ->
                if (navController.closeScreen(DETAIL)) viewModel.save(entry.withArchived(isArchived))
            },
            onDelete = if (brews.isEmpty()) {
                { if (navController.closeScreen(DETAIL)) viewModel.delete(entry) }
            } else {
                null
            },
        )
    }
}

@Composable
private fun Form(
    kind: EntryKind,
    id: Long,
    isNewBag: Boolean,
    viewModel: EntriesViewModel,
    navController: NavHostController,
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val source = (entries ?: return).of(kind).find { it.id == id }
    val initial = source?.let(EntryDraft::of) ?: EntryDraft.empty(kind)
    val isNew = source == null || isNewBag
    EntryEditScreen(
        kind = kind,
        title = stringResource(if (isNew) kind.newTitle else R.string.edit),
        initial = if (isNewBag) initial.copy(roastDate = null) else initial,
        onClose = { navController.closeScreen(EDIT) },
        onSave = { draft ->
            // Only the first of two quick taps closes the screen, and only that one may save.
            if (navController.closeScreen(EDIT)) {
                viewModel.save(draft.toEntry(kind, source.takeIf { !isNew }, previousBagId = source?.id))
                if (isNewBag) navController.closeScreen(DETAIL)
            }
        },
    )
}
