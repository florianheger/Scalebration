package app.scalebration.backup

import app.scalebration.data.Brew
import app.scalebration.data.Coffee
import app.scalebration.data.Curve
import app.scalebration.data.CurvePoint
import app.scalebration.data.Grinder
import app.scalebration.data.Method
import app.scalebration.data.MethodType
import app.scalebration.data.Symbol
import app.scalebration.settings.Settings
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupFormatTest {

    private val imageName = "525c7e93-88b6-4133-96b2-72ed85064548.webp"
    private val data = BackupData(
        exportedAt = Instant.parse("2026-12-29T10:15:30.123Z"),
        coffees = listOf(
            Coffee(1, "Größe & \"Röstung\"", "Nord", LocalDate.of(2026, 12, 8), "hell", 250.5, Symbol.CUP, "a\nb", true),
            Coffee(id = 2, name = "Neu", previousBagId = 1, image = imageName),
        ),
        methods = listOf(Method(1, "Phin", MethodType.OTHER, 93.5)),
        grinders = listOf(Grinder(1, "Küche")),
        brews = listOf(
            Brew(1, 1, 1, 1, 18.0, "12,5", 93.0, 36.0, Instant.ofEpochMilli(1_798_000_000_123), 28_012, 36.04, -1, "x"),
            Brew(id = 2, coffeeId = 2, methodId = 1, doseGrams = 17.5),
        ),
        curves = listOf(Curve(1, listOf(CurvePoint(400, 0.0, 0.0), CurvePoint(500, 1.25, 2.5)))),
        settings = Settings(usesScale = false, targetOffsetGrams = 3.5, soundVolumePercent = 60, recordsShots = false),
    )

    private fun zip(vararg files: Pair<String, String>): ByteArray = ByteArrayOutputStream().also { out ->
        ZipOutputStream(out).use { zip ->
            files.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
            }
        }
    }.toByteArray()

    private fun read(bytes: ByteArray, saveImage: (String, ByteArray) -> Unit = { _, _ -> }) =
        BackupFormat.read(ByteArrayInputStream(bytes), saveImage)

    @Test
    fun `everything comes back from a backup`() {
        val out = ByteArrayOutputStream()
        val image = byteArrayOf(1, 2, 3)
        BackupFormat.write(out, data) { ByteArrayInputStream(image) }
        val images = mutableMapOf<String, ByteArray>()
        assertEquals(data, read(out.toByteArray(), images::put))
        assertEquals(setOf(imageName), images.keys)
        assertArrayEquals(image, images[imageName])
    }

    @Test
    fun `a missing image does not prevent a backup`() {
        val out = ByteArrayOutputStream()
        BackupFormat.write(out, data) { null }
        assertEquals(data, read(out.toByteArray()))
    }

    @Test
    fun `other files are refused`() {
        assertThrows(NotABackupException::class.java) { read("no zip".toByteArray()) }
        assertThrows(NotABackupException::class.java) { read(zip("other.txt" to "x")) }
        assertThrows(NotABackupException::class.java) { read(zip("backup.json" to "{}")) }
        assertThrows(NotABackupException::class.java) { read(zip("backup.json" to "[broken")) }
    }

    @Test
    fun `a backup from a newer app is refused, whatever it contains`() {
        assertThrows(NewerBackupException::class.java) { read(zip("backup.json" to """{"formatVersion":2,"new":1}""")) }
    }

    @Test
    fun `images can't be written to other folders`() {
        val out = ByteArrayOutputStream()
        BackupFormat.write(out, data.copy(coffees = emptyList(), brews = emptyList(), curves = emptyList())) { null }
        val json = java.util.zip.ZipInputStream(ByteArrayInputStream(out.toByteArray())).let {
            it.nextEntry
            it.readBytes().decodeToString()
        }
        val saved = mutableListOf<String>()
        read(zip("backup.json" to json, "images/../../evil.webp" to "x", "images/a.webp" to "x")) { name, _ -> saved += name }
        assertEquals(emptyList<String>(), saved)
    }

    /** A real file from version 1. It must stay readable, so never change it. */
    @Test
    fun `an old backup without newer fields is still read`() {
        val old = """{"formatVersion":1,"exportedAt":"2026-12-29T10:15:30Z",
            "coffees":[{"id":1,"name":"Morgenrot","roastDate":"2026-12-08"}],
            "methods":[{"id":1,"name":"Siebträger","type":"ESPRESSO"}],"grinders":[],
            "brews":[{"id":1,"coffeeId":1,"methodId":1,"doseGrams":18.0,"startedAt":"2026-12-29T07:40:00Z"}],
            "curves":[{"brewId":1,"points":"400,0,0 500,125,250"}],"settings":{}}"""
        val read = read(zip("backup.json" to old))
        assertEquals(LocalDate.of(2026, 12, 8), read.coffees.single().roastDate)
        assertEquals(Instant.parse("2026-12-29T07:40:00Z"), read.brews.single().startedAt)
        assertEquals(CurvePoint(500, 1.25, 2.5), read.curves.single().points.last())
        assertEquals(Settings(), read.settings)
    }
}
