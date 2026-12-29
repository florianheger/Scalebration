package app.scalebration.backup

import app.scalebration.data.Brew
import app.scalebration.data.Coffee
import app.scalebration.data.Curve
import app.scalebration.data.Entry
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.data.TimeSerializer
import app.scalebration.settings.Settings
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Everything the app has stored. The names of all fields in here are part of the file format:
 * a new field needs a default value, and renaming or removing one needs a new [BackupFormat.VERSION].
 */
@Serializable
data class BackupData(
    val formatVersion: Int = BackupFormat.VERSION,
    @Serializable(TimeSerializer::class) val exportedAt: Instant,
    val coffees: List<Coffee>,
    val methods: List<Method>,
    val grinders: List<Grinder>,
    val brews: List<Brew>,
    val curves: List<Curve>,
    val settings: Settings,
) {
    val imageNames: Set<String> get() = (coffees + methods + grinders).mapNotNull(Entry::image).toSet()
}

@Serializable
private data class VersionOnly(val formatVersion: Int)

class NotABackupException(cause: Throwable? = null) : IOException("Not a backup", cause)

class NewerBackupException : IOException("The backup is from a newer version of the app")

/** A ZIP file with the data as JSON and the images as they are. */
object BackupFormat {
    const val VERSION = 1

    private const val DATA = "backup.json"
    private const val IMAGES = "images/"
    private val ImageName = Regex("[0-9a-f-]{36}\\.webp")

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun toJson(data: BackupData): String = json.encodeToString(data)

    /** Images that [openImage] can't open are left out. */
    fun write(out: OutputStream, data: BackupData, openImage: (String) -> InputStream?) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(DATA))
            zip.write(toJson(data).toByteArray())
            zip.closeEntry()
            for (name in data.imageNames) {
                val image = openImage(name) ?: continue
                zip.putNextEntry(ZipEntry(IMAGES + name))
                image.use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** Hands every image to [saveImage]; other files in the ZIP are ignored. */
    fun read(input: InputStream, saveImage: (String, ByteArray) -> Unit): BackupData {
        var data: BackupData? = null
        ZipInputStream(input).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                val imageName = entry.name.removePrefix(IMAGES)
                when {
                    entry.name == DATA -> data = parse(zip.readBytes().decodeToString())
                    entry.name.startsWith(IMAGES) && ImageName.matches(imageName) -> saveImage(imageName, zip.readBytes())
                }
            }
        }
        return data ?: throw NotABackupException()
    }

    private fun parse(text: String): BackupData = try {
        if (json.decodeFromString<VersionOnly>(text).formatVersion > VERSION) throw NewerBackupException()
        json.decodeFromString<BackupData>(text)
    } catch (e: IllegalArgumentException) {
        throw NotABackupException(e)
    } catch (e: java.time.DateTimeException) {
        throw NotABackupException(e)
    }
}
