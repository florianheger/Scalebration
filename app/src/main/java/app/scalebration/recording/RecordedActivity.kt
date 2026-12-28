package app.scalebration.recording

/** What the machine is doing during a recording. [id] is used in file names and CSV metadata. */
enum class RecordedActivity(val id: String) {
    IDLE("idle"),
    BREWING("brewing"),
    GRINDING("grinding"),
    STEAMING("steaming"),
}
