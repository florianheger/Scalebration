package app.scalebration.detection

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Replays every real recording in `recordings/`. A file named `..._brewing.csv` must contain
 * exactly one brew, all others none. New recordings are picked up without changing this test.
 */
@RunWith(Parameterized::class)
class RecordingsTest(private val name: String) {

    @Test
    fun `finds the brew and nothing else`() {
        assumeTrue("No recordings available", name != NONE)
        val tracker = BrewTracker()
        var strongest = 0.0
        File(DIRECTORY, name).forEachLine { line ->
            if (line.first().isDigit()) {
                val (timestamp, x, y, z) = line.split(',')
                tracker.onSample(timestamp.toLong(), x.toFloat(), y.toFloat(), z.toFloat())
                strongest = maxOf(strongest, tracker.strength)
            }
        }
        println("$name: ${tracker.brews}, strongest $strongest")

        if (name.endsWith("_brewing.csv")) {
            assertEquals(1, tracker.brews.size)
            assertTrue("Brew has no end", tracker.brews.single().endNs != null)
        } else {
            assertEquals(emptyList<DetectedBrew>(), tracker.brews)
        }
        knownTimes[name]?.let { (start, end) ->
            assertEquals(start, tracker.brews.single().startNs / 1e9, 0.15)
            assertEquals(end, tracker.brews.single().endNs!! / 1e9, 0.15)
        }
    }

    companion object {
        private val DIRECTORY = File("../recordings")
        private const val NONE = "none"

        /** Pump start and end in seconds, read from the raw vibration. */
        private val knownTimes = mapOf("2026-12-29_07-40-49_brewing.csv" to (3.36 to 31.14))

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun recordings(): List<String> = DIRECTORY.list().orEmpty()
            .filter { it.endsWith(".csv") && !it.endsWith("_audio.csv") }
            .sorted()
            .ifEmpty { listOf(NONE) }
    }
}
