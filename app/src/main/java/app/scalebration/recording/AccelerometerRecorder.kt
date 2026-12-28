package app.scalebration.recording

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import java.io.BufferedWriter
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Whether the current or last recording includes microphone values. */
enum class MicrophoneStatus { RECORDING, NO_PERMISSION, FAILED }

enum class RecorderError { NO_SENSOR, STORAGE }

data class RecorderState(
    val isRecording: Boolean = false,
    val stats: SampleStats = SampleStats(),
    val acceleration: Triple<Float, Float, Float>? = null,
    val microphone: MicrophoneStatus? = null,
    val audioLevelDb: Double? = null,
    val savedFiles: List<String> = emptyList(),
    val error: RecorderError? = null,
)

/**
 * Records the accelerometer to a CSV file in Download/Scalebration, and the microphone's loudness
 * and frequencies to a second one. Without a microphone, only the accelerometer is recorded.
 *
 * Sensor callbacks and file access all run on one background thread, which owns every private
 * `var` below. [start], [stop] and [release] may be called from the main thread.
 */
class AccelerometerRecorder(private val context: Context) : SensorEventListener {

    private val resolver = context.contentResolver
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val audio = AudioSpectrumRecorder(context)

    private val thread = HandlerThread("accelerometer-recorder").apply { start() }
    private val handler = Handler(thread.looper)

    private val _state = MutableStateFlow(RecorderState())
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    private var output: BufferedWriter? = null
    private var csv: CsvRecordingWriter? = null
    private var savedFiles = emptyList<String>()
    private var stats = SampleStats()
    private var lastPublishedNs = 0L

    fun start(activity: RecordedActivity) {
        handler.post { startOnThread(activity) }
    }

    fun stop() {
        handler.post { finish(error = null) }
    }

    /** Saves a running recording and ends the background thread. */
    fun release() {
        stop()
        thread.quitSafely()
    }

    private fun startOnThread(activity: RecordedActivity) {
        if (output != null) return
        if (sensor == null) {
            _state.value = RecorderState(error = RecorderError.NO_SENSOR)
            return
        }
        stats = SampleStats()
        lastPublishedNs = 0
        val baseName = "${LocalDateTime.now().format(FILE_TIME)}_${activity.id}"
        val fileName = "$baseName.csv"
        val metadata = metadata(activity, sensor)
        try {
            val writer = openFile(fileName)
            output = writer
            csv = CsvRecordingWriter(writer).apply { writeHeader(metadata) }
            savedFiles = listOf(fileName)
        } catch (e: IOException) {
            finish(RecorderError.STORAGE)
            return
        }
        _state.value = RecorderState(isRecording = true)
        startAudio(baseName, metadata)
        if (!sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_FASTEST, handler)) {
            finish(RecorderError.NO_SENSOR)
        }
    }

    private fun startAudio(baseName: String, metadata: Map<String, String>) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            setMicrophone(MicrophoneStatus.NO_PERMISSION)
            return
        }
        // Set before starting, so that a failure on the audio thread is not overwritten.
        setMicrophone(MicrophoneStatus.RECORDING)
        val fileName = "${baseName}_audio.csv"
        try {
            audio.start(
                out = openFile(fileName),
                metadata = metadata + audio.metadata,
                onLevel = { level -> _state.update { it.copy(audioLevelDb = level) } },
                onFailure = { setMicrophone(MicrophoneStatus.FAILED) },
            )
            savedFiles = savedFiles + fileName
        } catch (e: IOException) {
            setMicrophone(MicrophoneStatus.FAILED)
        }
    }

    private fun setMicrophone(status: MicrophoneStatus) = _state.update { it.copy(microphone = status) }

    override fun onSensorChanged(event: SensorEvent) {
        val csv = csv ?: return
        val (x, y, z) = event.values
        try {
            csv.writeSample(event.timestamp, x, y, z)
        } catch (e: IOException) {
            finish(RecorderError.STORAGE)
            return
        }
        stats = stats.plus(event.timestamp)
        if (event.timestamp - lastPublishedNs >= PUBLISH_INTERVAL_NS) {
            lastPublishedNs = event.timestamp
            _state.update { it.copy(stats = stats, acceleration = Triple(x, y, z)) }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private fun finish(error: RecorderError?) {
        val writer = output
        if (writer == null && error == null) return
        sensorManager.unregisterListener(this)
        audio.stop()
        output = null
        csv = null
        var result = error
        try {
            writer?.close()
        } catch (e: IOException) {
            result = RecorderError.STORAGE
        }
        _state.value = RecorderState(
            stats = stats,
            microphone = _state.value.microphone,
            savedFiles = if (result == null) savedFiles.map { "Download/$FOLDER/$it" } else emptyList(),
            error = result,
        )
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

    private fun metadata(activity: RecordedActivity, sensor: Sensor) = linkedMapOf(
        "format_version" to "2",
        "activity" to activity.id,
        "started_at" to ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        "device" to "${Build.MANUFACTURER} ${Build.MODEL}",
        "android_api" to Build.VERSION.SDK_INT.toString(),
        "sensor" to "${sensor.vendor} ${sensor.name}",
        "sensor_resolution" to sensor.resolution.toString(),
        "sensor_max_range" to sensor.maximumRange.toString(),
        "sensor_min_delay_us" to sensor.minDelay.toString(),
    )

    private companion object {
        const val FOLDER = "Scalebration"

        const val PUBLISH_INTERVAL_NS = 200_000_000L
        val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
    }
}
