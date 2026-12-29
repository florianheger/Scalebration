package app.scalebration.backup

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteConstraintException
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import app.scalebration.data.AppDatabase
import app.scalebration.entries.ImageStore
import app.scalebration.settings.SettingsStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class BackupError { FOLDER, NOT_A_BACKUP, NEWER_VERSION, READ }

data class BackupState(
    /** Null if no folder was chosen; then nothing is exported. */
    val folderName: String? = null,
    val lastExport: Instant? = null,
    val error: BackupError? = null,
    /** A backup that replaces everything once the user agrees. */
    val importToConfirm: BackupData? = null,
    /** A chosen folder that already has a backup, which must not be overwritten without asking. */
    val folderToConfirm: Uri? = null,
    /** The last import has worked. */
    val isImported: Boolean = false,
)

/** Exports to the chosen folder after every change, and imports on request. */
@Singleton
class BackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val settingsStore: SettingsStore,
    private val images: ImageStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val preferences = context.getSharedPreferences("backup", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    private var folder: Uri? = preferences.getString(FOLDER, null)?.toUri()

    private val _state = MutableStateFlow(
        BackupState(lastExport = preferences.getLong(LAST_EXPORT, 0).takeIf { it > 0 }?.let(Instant::ofEpochMilli)),
    )
    val state: StateFlow<BackupState> = _state.asStateFlow()

    /** Called once when the app starts. */
    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            _state.update { it.copy(folderName = folder?.let(::nameOf)) }
            val tables = arrayOf("coffees", "methods", "grinders", "brews", "curves")
            combine(database.invalidationTracker.createFlow(*tables), settingsStore.settings) { _, _ -> }
                .debounce(WAIT_FOR_MORE_CHANGES_MS)
                .collect { export(isForced = false) }
        }
    }

    fun exportNow() {
        scope.launch { export(isForced = true) }
    }

    fun chooseFolder(uri: Uri) {
        scope.launch {
            val hasBackup = DocumentFile.fromTreeUri(context, uri)?.findFile(FILE_NAME) != null
            if (hasBackup && uri != folder) {
                _state.update { it.copy(folderToConfirm = uri) }
            } else {
                useFolder(uri)
                export(isForced = true)
            }
        }
    }

    /** The answer to [BackupState.folderToConfirm]: replaces the backup there with the data of the app. */
    fun overwriteFolder() {
        val uri = _state.value.folderToConfirm ?: return
        dismiss()
        scope.launch {
            useFolder(uri)
            export(isForced = true)
        }
    }

    /** The other answer: replaces the data of the app with the backup in the folder. */
    fun importFromFolder() {
        val uri = _state.value.folderToConfirm ?: return
        dismiss()
        scope.launch {
            val file = DocumentFile.fromTreeUri(context, uri)?.findFile(FILE_NAME)?.uri
            val data = file?.let { read(it) } ?: return@launch
            // The folder is used only afterwards, so that nothing is overwritten if the import fails.
            if (replaceAll(data)) useFolder(uri)
        }
    }

    /** Reads the file and then asks with [BackupState.importToConfirm]. */
    fun chooseImport(uri: Uri) {
        scope.launch {
            val data = read(uri) ?: return@launch
            _state.update { it.copy(importToConfirm = data) }
        }
    }

    fun confirmImport() {
        val data = _state.value.importToConfirm ?: return
        dismiss()
        scope.launch { replaceAll(data) }
    }

    fun hideImported() = _state.update { it.copy(isImported = false) }

    fun dismiss() = _state.update { it.copy(importToConfirm = null, folderToConfirm = null) }

    private fun useFolder(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val resolver = context.contentResolver
        try {
            resolver.takePersistableUriPermission(uri, flags)
        } catch (e: SecurityException) {
            Log.w(TAG, "The folder gives no lasting permission", e)
            _state.update { it.copy(error = BackupError.FOLDER) }
            return
        }
        folder?.takeIf { it != uri }?.let { old ->
            resolver.persistedUriPermissions.find { it.uri == old }?.let { resolver.releasePersistableUriPermission(old, flags) }
        }
        folder = uri
        preferences.edit { putString(FOLDER, uri.toString()).remove(LAST_CONTENT) }
        _state.update { it.copy(folderName = nameOf(uri), error = null) }
    }

    private fun nameOf(folder: Uri): String =
        DocumentFile.fromTreeUri(context, folder)?.name ?: folder.lastPathSegment.orEmpty()

    /** Does nothing if nothing has changed since the last export, unless [isForced]. */
    private suspend fun export(isForced: Boolean) = mutex.withLock {
        val folder = folder ?: return@withLock
        val now = Instant.now()
        val data = database.backupDao().readAll(now, settingsStore.settings.value)
        val content = BackupFormat.toJson(data.copy(exportedAt = Instant.EPOCH)).hashCode()
        if (!isForced && content == preferences.getInt(LAST_CONTENT, 0)) return@withLock
        // Complete the file first, so that an error can't leave half a backup in the folder.
        val complete = File(context.cacheDir, "backup.zip")
        try {
            complete.outputStream().use { out ->
                BackupFormat.write(out, data) { name -> File(images.folder, name).takeIf { it.exists() }?.inputStream() }
            }
            val directory = DocumentFile.fromTreeUri(context, folder)
            val target = directory?.findFile(FILE_NAME)
                ?: directory?.createFile("application/zip", FILE_NAME)
                ?: throw FileNotFoundException("Could not create the file")
            val out = context.contentResolver.openOutputStream(target.uri, "wt")
                ?: throw FileNotFoundException("Could not open the file")
            out.use { complete.inputStream().use { input -> input.copyTo(out) } }
            preferences.edit { putInt(LAST_CONTENT, content).putLong(LAST_EXPORT, now.toEpochMilli()) }
            _state.update { it.copy(lastExport = now, error = null) }
        } catch (e: Exception) {
            // Other apps provide the folder, and they throw all kinds of exceptions.
            Log.w(TAG, "Export failed", e)
            _state.update { it.copy(error = BackupError.FOLDER) }
        } finally {
            complete.delete()
        }
    }

    private fun read(uri: Uri): BackupData? {
        _state.update { it.copy(error = null, isImported = false) }
        val error = try {
            val input = context.contentResolver.openInputStream(uri) ?: throw FileNotFoundException("$uri")
            images.folder.mkdirs()
            return input.use { BackupFormat.read(it) { name, bytes -> File(images.folder, name).writeBytes(bytes) } }
        } catch (e: NewerBackupException) {
            Log.w(TAG, "Import failed", e)
            BackupError.NEWER_VERSION
        } catch (e: NotABackupException) {
            Log.w(TAG, "Import failed", e)
            BackupError.NOT_A_BACKUP
        } catch (e: IOException) {
            Log.w(TAG, "Import failed", e)
            BackupError.READ
        } catch (e: SecurityException) {
            Log.w(TAG, "Import failed", e)
            BackupError.READ
        }
        _state.update { it.copy(error = error) }
        return null
    }

    /** Either everything is replaced or nothing. */
    private suspend fun replaceAll(data: BackupData): Boolean = mutex.withLock {
        try {
            database.backupDao().replaceAll(data)
        } catch (e: SQLiteConstraintException) {
            Log.w(TAG, "The backup contradicts itself", e)
            _state.update { it.copy(error = BackupError.NOT_A_BACKUP) }
            return@withLock false
        }
        settingsStore.update { data.settings }
        _state.update { it.copy(error = null, isImported = true) }
        true
    }

    companion object {
        const val FILE_NAME = "scalebration-backup.zip"

        private const val TAG = "BackupManager"
        private const val WAIT_FOR_MORE_CHANGES_MS = 2_000L
        private const val FOLDER = "folder"
        private const val LAST_EXPORT = "lastExport"
        private const val LAST_CONTENT = "lastContent"
    }
}
