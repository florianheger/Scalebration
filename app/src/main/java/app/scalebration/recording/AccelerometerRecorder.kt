package app.scalebration.recording

import android.content.ContentValues
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import app.scalebration.detection.BrewTracker
import app.scalebration.detection.DetectedBrew
import app.scalebration.detection.PumpEvent
import java.io.BufferedWriter
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class RecorderError { NO_SENSOR, STORAGE }

data class RecorderState(
    val isRecording: Boolean = false,
    val stats: SampleStats = SampleStats(),
    val acceleration: Triple<Float, Float, Float>? = null,
    /** Vibration at the pump frequency in m/s². */
    val pumpStrength: Double? = null,
    val brews: List<DetectedBrew> = emptyList(),
    val savedFile: String? = null,
    val error: RecorderError? = null,
)

/**
 * Records the accelerometer to a CSV file in Download/Scalebration and looks for brews meanwhile.
 *
 * Sensor callbacks and file access all run on one background thread, which owns every private
 * `var` below. The public functions may be called from the main thread.
 */
class AccelerometerRecorder(
    context: Context,
    /** Called on the background thread. */
    private val onPumpEvent: (PumpEvent) -> Unit,
) : SensorEventListener {

    private val resolver = context.contentResolver
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val thread = HandlerThread("accelerometer-recorder").apply { start() }
    private val handler = Handler(thread.looper)

    private val _state = MutableStateFlow(RecorderState())
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    private var output: BufferedWriter? = null
    private var csv: CsvRecordingWriter? = null
    private var fileName = ""
    private var tracker = BrewTracker()
    private var stats = SampleStats()
    private var lastPublishedNs = 0L

    /** Whether the sensor is on even without a recording, see [listen]. */
    private var isListening = false

    /** The latest samples while listening, so that a recording also shows what came before the brew. */
    private val recentSamples = ArrayDeque<Sample>()

    private class Sample(val timestampNs: Long, val x: Float, val y: Float, val z: Float)

    /** Looks for the pump without writing a file. [start] can add one at any time. */
    fun listen() {
        handler.post { listenOnThread() }
    }

    fun start(activity: RecordedActivity) {
        handler.post { startOnThread(activity) }
    }

    /** Ends listening and saves a running recording. */
    fun stop() {
        handler.post { finish(error = null) }
    }

    /** Like [stop], but also forgets the results in [state]. */
    fun clear() {
        handler.post {
            finish(error = null)
            _state.value = RecorderState()
        }
    }

    /** Saves a running recording and ends the background thread. */
    fun release() {
        stop()
        thread.quitSafely()
    }

    private fun listenOnThread() {
        if (isListening || output != null) return
        reset()
        _state.value = RecorderState()
        isListening = turnSensorOn()
    }

    private fun startOnThread(activity: RecordedActivity) {
        if (output != null) return
        if (sensor == null) {
            _state.value = RecorderState(error = RecorderError.NO_SENSOR)
            return
        }
        if (!isListening) reset()
        fileName = "${LocalDateTime.now().format(FILE_TIME)}_${activity.id}.csv"
        try {
            val writer = openFile(fileName)
            output = writer
            csv = CsvRecordingWriter(writer).apply {
                writeHeader(metadata(activity, sensor))
                recentSamples.forEach { writeSample(it.timestampNs, it.x, it.y, it.z) }
            }
        } catch (e: IOException) {
            onStorageError()
            return
        }
        recentSamples.forEach { stats = stats.plus(it.timestampNs) }
        recentSamples.clear()
        _state.value = RecorderState(isRecording = true)
        if (!isListening) turnSensorOn()
    }

    private fun reset() {
        stats = SampleStats()
        tracker = BrewTracker()
        lastPublishedNs = 0
        recentSamples.clear()
    }

    private fun turnSensorOn(): Boolean {
        val isOn = sensor != null &&
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_FASTEST, handler)
        if (!isOn) finish(RecorderError.NO_SENSOR)
        return isOn
    }

    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = event.values
        val pumpEvent = tracker.onSample(event.timestamp, x, y, z)
        pumpEvent?.let(onPumpEvent)

        val csv = csv
        if (csv == null) {
            recentSamples.addLast(Sample(event.timestamp, x, y, z))
            while (event.timestamp - recentSamples.first().timestampNs > LEAD_IN_NS) recentSamples.removeFirst()
            return
        }
        try {
            csv.writeSample(event.timestamp, x, y, z)
        } catch (e: IOException) {
            onStorageError()
            return
        }
        stats = stats.plus(event.timestamp)
        if (pumpEvent != null || event.timestamp - lastPublishedNs >= PUBLISH_INTERVAL_NS) {
            lastPublishedNs = event.timestamp
            _state.update {
                it.copy(
                    stats = stats,
                    acceleration = Triple(x, y, z),
                    pumpStrength = tracker.strength,
                    brews = tracker.brews,
                )
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    /** Gives up the file. While listening, the sensor stays on, so that the timer still stops. */
    private fun onStorageError() {
        if (isListening) {
            closeFile()
            _state.value = RecorderState(error = RecorderError.STORAGE)
        } else {
            finish(RecorderError.STORAGE)
        }
    }

    private fun finish(error: RecorderError?) {
        sensorManager.unregisterListener(this)
        isListening = false
        recentSamples.clear()
        if (output == null && error == null) return

        val hadFile = output != null
        val result = if (closeFile()) error else RecorderError.STORAGE
        _state.value = RecorderState(
            stats = stats,
            brews = tracker.brews,
            savedFile = if (hadFile && result == null) "Download/$FOLDER/$fileName" else null,
            error = result,
        )
    }

    /** Returns false if the last samples could not be written. */
    private fun closeFile(): Boolean {
        val writer = output
        output = null
        csv = null
        return try {
            writer?.close()
            true
        } catch (e: IOException) {
            false
        }
    }

    private fun openFile(name: String): BufferedWriter {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "text/csv")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER")
        }
        val uri = try {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        } catch (e: IllegalStateException) {
            throw IOException("Could not create $name", e)
        } ?: throw IOException("Could not create $name")
        val stream = resolver.openOutputStream(uri) ?: throw IOException("Could not open $uri")
        return stream.bufferedWriter()
    }

    private fun leadInNs(): Long =
        if (recentSamples.isEmpty()) 0 else recentSamples.last().timestampNs - recentSamples.first().timestampNs

    private fun metadata(activity: RecordedActivity, sensor: Sensor) = linkedMapOf(
        "format_version" to "2",
        "activity" to activity.id,
        "started_at" to ZonedDateTime.now().minusNanos(leadInNs()).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        "device" to "${Build.MANUFACTURER} ${Build.MODEL}",
        "android_api" to Build.VERSION.SDK_INT.toString(),
        "sensor" to "${sensor.vendor} ${sensor.name}",
        "sensor_resolution" to sensor.resolution.toString(),
        "sensor_max_range" to sensor.maximumRange.toString(),
        "sensor_min_delay_us" to sensor.minDelay.toString(),
    )

    private companion object {
        const val FOLDER = "Scalebration"
        const val LEAD_IN_NS = 5_000_000_000L
        const val PUBLISH_INTERVAL_NS = 200_000_000L
        val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
    }
}
