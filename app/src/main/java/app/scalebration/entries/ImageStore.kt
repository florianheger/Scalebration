package app.scalebration.entries

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The app's own copies of the picked images. A file is never changed, so it can be cached by its name. */
@Singleton
class ImageStore @Inject constructor(@param:ApplicationContext private val context: Context) {

    val folder = File(context.filesDir, "images")
    private val cache = LruCache<String, ImageBitmap>(50)

    /** Copies the image as a small square; returns the file name, or null if it can't be read. */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val scale = min(1f, SIZE_PX.toFloat() / min(info.size.width, info.size.height))
                val width = (info.size.width * scale).roundToInt().coerceAtLeast(1)
                val height = (info.size.height * scale).roundToInt().coerceAtLeast(1)
                val side = min(width, height)
                decoder.setTargetSize(width, height)
                val left = (width - side) / 2
                val top = (height - side) / 2
                decoder.crop = Rect(left, top, left + side, top + side)
            }
            folder.mkdirs()
            val name = "${UUID.randomUUID()}.webp"
            File(folder, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 85, it) }
            name
        } catch (e: IOException) {
            Log.w("ImageStore", "Could not read the image", e)
            null
        } catch (e: SecurityException) {
            Log.w("ImageStore", "May not read the image", e)
            null
        }
    }

    suspend fun load(name: String): ImageBitmap? = cache[name] ?: withContext(Dispatchers.IO) {
        BitmapFactory.decodeFile(File(folder, name).path)?.asImageBitmap()?.also { cache.put(name, it) }
    }

    /** Recent files stay, because they may belong to a form that has not been saved yet. */
    suspend fun deleteUnused(usedNames: Set<String>) = withContext(Dispatchers.IO) {
        val oldest = System.currentTimeMillis() - KEEP_MS
        folder.listFiles().orEmpty()
            .filter { it.name !in usedNames && it.lastModified() < oldest }
            .forEach { it.delete() }
    }

    private companion object {
        const val SIZE_PX = 512
        const val KEEP_MS = 24 * 60 * 60 * 1000L
    }
}

val LocalImageStore = staticCompositionLocalOf<ImageStore> { error("No ImageStore provided") }
