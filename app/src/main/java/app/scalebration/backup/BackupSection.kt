package app.scalebration.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.scalebration.R
import app.scalebration.brew.formatTime
import app.scalebration.settings.Section
import app.scalebration.settings.SettingRow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Gives the settings access to the [BackupManager], which works on when they are closed. */
@HiltViewModel
class BackupViewModel @Inject constructor(val manager: BackupManager) : ViewModel()

@Composable
fun BackupSection(manager: BackupManager) {
    val state by manager.state.collectAsStateWithLifecycle()
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(manager::chooseFolder)
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(manager::chooseImport)
    }
    Questions(state, manager)
    DisposableEffect(manager) { onDispose { manager.hideImported() } }

    Section(R.string.backup) {
        // On top, because the end of the section may be below the screen.
        state.error?.let { Message(it.message, isError = true) }
        if (state.isImported) Message(R.string.backup_imported, isError = false)
        SettingRow(
            stringResource(R.string.backup_folder),
            detail = state.folderName ?: stringResource(R.string.backup_no_folder),
        ) {
            ActionButton(if (state.folderName == null) R.string.pick else R.string.change) { folderPicker.launch(null) }
        }
        HorizontalDivider()
        SettingRow(
            stringResource(R.string.backup_export),
            detail = state.lastExport?.let { stringResource(R.string.backup_last, formatTime(it)) }
                ?: stringResource(R.string.backup_export_hint),
        ) { ActionButton(R.string.backup_now, isEnabled = state.folderName != null, manager::exportNow) }
        HorizontalDivider()
        SettingRow(stringResource(R.string.backup_import), detail = stringResource(R.string.backup_import_hint)) {
            // Some file apps don't know that the file is a ZIP file.
            ActionButton(R.string.pick) { filePicker.launch(arrayOf("*/*")) }
        }
    }
}

@Composable
private fun Message(text: Int, isError: Boolean) {
    val colors = MaterialTheme.colorScheme
    Text(
        stringResource(text),
        color = if (isError) colors.error else colors.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun ActionButton(label: Int, isEnabled: Boolean = true, onClick: () -> Unit) {
    FilledTonalButton(onClick, enabled = isEnabled) { Text(stringResource(label)) }
}

@Composable
private fun Questions(state: BackupState, manager: BackupManager) {
    if (state.folderToConfirm != null) {
        AlertDialog(
            onDismissRequest = manager::dismiss,
            title = { Text(stringResource(R.string.backup_exists_title)) },
            text = { Text(stringResource(R.string.backup_exists_text)) },
            confirmButton = {
                TextButton(manager::importFromFolder) { Text(stringResource(R.string.backup_exists_import)) }
                TextButton(manager::overwriteFolder) { Text(stringResource(R.string.backup_exists_overwrite)) }
            },
            dismissButton = { TextButton(manager::dismiss) { Text(stringResource(R.string.cancel)) } },
        )
    }
    state.importToConfirm?.let { data ->
        AlertDialog(
            onDismissRequest = manager::dismiss,
            title = { Text(stringResource(R.string.import_title)) },
            text = { Text(stringResource(R.string.import_text, formatTime(data.exportedAt), "${data.brews.size}")) },
            confirmButton = { TextButton(manager::confirmImport) { Text(stringResource(R.string.import_confirm)) } },
            dismissButton = { TextButton(manager::dismiss) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private val BackupError.message: Int
    get() = when (this) {
        BackupError.FOLDER -> R.string.backup_error_folder
        BackupError.NOT_A_BACKUP -> R.string.backup_error_file
        BackupError.NEWER_VERSION -> R.string.backup_error_newer
        BackupError.READ -> R.string.backup_error_read
    }
