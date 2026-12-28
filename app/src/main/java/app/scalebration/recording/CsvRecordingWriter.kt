package app.scalebration.recording

/** Writes a `# key=value` line. */
fun Appendable.appendMetadata(key: String, value: String) {
    append("# ").append(key).append('=')
        .append(value.replace('\n', ' ').replace('\r', ' ')).append('\n')
}

/**
 * Writes one recording as CSV: `# key=value` metadata lines, a column header, then one row per sample.
 *
 * Timestamps are the unmodified `SensorEvent.timestamp` in nanoseconds; acceleration is in m/s²
 * including gravity. Numbers always use a decimal point, whatever the device language.
 */
class CsvRecordingWriter(private val out: Appendable) {

    fun writeHeader(metadata: Map<String, String>) {
        metadata.forEach { (key, value) -> out.appendMetadata(key, value) }
        out.append("timestamp_ns,x,y,z\n")
    }

    fun writeSample(timestampNs: Long, x: Float, y: Float, z: Float) {
        out.append(timestampNs.toString()).append(',')
            .append(x.toString()).append(',')
            .append(y.toString()).append(',')
            .append(z.toString()).append('\n')
    }
}
