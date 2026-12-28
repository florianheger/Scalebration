package app.scalebration.recording

/** Running figures that show whether a recording is usable (rate, gaps). */
data class SampleStats(
    val count: Long = 0,
    val firstTimestampNs: Long = 0,
    val lastTimestampNs: Long = 0,
    val maxGapNs: Long = 0,
) {
    val durationNs: Long get() = lastTimestampNs - firstTimestampNs

    val rateHz: Double
        get() = if (durationNs > 0) (count - 1) * 1e9 / durationNs else 0.0

    fun plus(timestampNs: Long): SampleStats =
        if (count == 0L) {
            SampleStats(1, timestampNs, timestampNs, 0)
        } else {
            copy(
                count = count + 1,
                lastTimestampNs = timestampNs,
                maxGapNs = maxOf(maxGapNs, timestampNs - lastTimestampNs),
            )
        }
}
