package app.scalebration.recording

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvRecordingWriterTest {

    @Test
    fun `writes metadata, column header and samples`() {
        val out = StringBuilder()
        CsvRecordingWriter(out).apply {
            writeHeader(linkedMapOf("activity" to "brewing", "device" to "a\nb"))
            writeSample(123456789012345, 0.5f, -1.25f, 9.81f)
        }
        assertEquals(
            "# activity=brewing\n# device=a b\ntimestamp_ns,x,y,z\n123456789012345,0.5,-1.25,9.81\n",
            out.toString(),
        )
    }

    @Test
    fun `uses decimal points on a German device`() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            val out = StringBuilder()
            CsvRecordingWriter(out).writeSample(1, 1.5f, 2.5f, 3.5f)
            assertEquals("1,1.5,2.5,3.5\n", out.toString())
        } finally {
            Locale.setDefault(previous)
        }
    }
}
