package app.scalebration.recording

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTimestamp
import android.media.MediaRecorder
import android.os.SystemClock
import java.io.BufferedWriter
import java.io.IOException
import kotlin.math.roundToInt

/**
 * Listens to the microphone and writes loudness and frequencies as CSV, ten rows per second.
 * No audio is stored.
 *
 * Timestamps mark the middle of each analysed window and use the same clock as `SensorEvent.timestamp`.
 */
class AudioSpectrumRecorder(context: Context) {

    // Android's unprocessed source has no noise suppression or gain control; not every phone has it.
    private val source =
        if (context.getSystemService(AudioManager::class.java)
                .getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"
        ) {
            MediaRecorder.AudioSource.UNPROCESSED
        } else {
            MediaRecorder.AudioSource.VOICE_RECOGNITION
        }

    val metadata: Map<String, String> = linkedMapOf(
        "audio_source" to if (source == MediaRecorder.AudioSource.UNPROCESSED) "unprocessed" else "voice_recognition",
        "audio_sample_rate" to SAMPLE_RATE.toString(),
        "audio_window" to SpectrumAnalyzer.WINDOW_SIZE.toString(),
        "audio_hop" to HOP.toString(),
    )

    @Volatile
    private var running = false
    private var thread: Thread? = null

    /**
     * Starts listening; needs the RECORD_AUDIO permission. Takes over [out] and closes it.
     * [onLevel] and [onFailure] are called on the audio thread.
     *
     * @throws IOException if the microphone cannot be used; [out] is closed then, too.
     */
    fun start(
        out: BufferedWriter,
        metadata: Map<String, String>,
        onLevel: (Double) -> Unit,
        onFailure: () -> Unit,
    ) {
        val record = try {
            openMicrophone()
        } catch (e: IOException) {
            out.close()
            throw e
        }
        running = true
        thread = Thread({
            try {
                out.use { capture(record, it, metadata, onLevel) }
            } catch (e: IOException) {
                onFailure()
            } finally {
                record.release()
            }
        }, "audio-spectrum-recorder").apply { start() }
    }

    /** Stops listening and waits until the file is closed. */
    fun stop() {
        running = false
        thread?.join()
        thread = null
    }

    @SuppressLint("MissingPermission") // Checked by the caller.
    private fun openMicrophone(): AudioRecord {
        val minBytes = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL, ENCODING)
        val record = try {
            AudioRecord(source, SAMPLE_RATE, CHANNEL, ENCODING, maxOf(minBytes, SAMPLE_RATE * 2))
        } catch (e: IllegalArgumentException) {
            throw IOException("Microphone settings not supported", e)
        }
        if (record.state == AudioRecord.STATE_INITIALIZED) {
            record.startRecording()
            if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) return record
        }
        record.release()
        throw IOException("Microphone not available")
    }

    private fun capture(
        record: AudioRecord,
        out: BufferedWriter,
        metadata: Map<String, String>,
        onLevel: (Double) -> Unit,
    ) {
        val analyzer = SpectrumAnalyzer(SAMPLE_RATE)
        metadata.forEach { (key, value) -> out.appendMetadata(key, value) }
        out.append("timestamp_ns,level_db,").append(analyzer.columns.joinToString(",")).append('\n')

        val window = ShortArray(SpectrumAnalyzer.WINDOW_SIZE)
        val keep = window.size - HOP
        val timestamp = AudioTimestamp()
        var framesRead = 0L
        while (running) {
            window.copyInto(window, 0, HOP, window.size)
            var filled = 0
            while (filled < HOP) {
                val count = record.read(window, keep + filled, HOP - filled)
                if (count <= 0) throw IOException("Microphone read failed: $count")
                filled += count
            }
            framesRead += HOP
            if (framesRead < window.size) continue

            val endNs =
                if (record.getTimestamp(timestamp, AudioTimestamp.TIMEBASE_BOOTTIME) == AudioRecord.SUCCESS) {
                    timestamp.nanoTime + framesToNs(framesRead - timestamp.framePosition)
                } else {
                    SystemClock.elapsedRealtimeNanos()
                }
            val result = analyzer.analyze(window)
            out.append((endNs - framesToNs(window.size / 2L)).toString())
            out.append(',').append(oneDecimal(result.levelDb))
            for (value in result.valuesDb) out.append(',').append(oneDecimal(value))
            out.append('\n')
            onLevel(result.levelDb)
        }
    }

    private fun framesToNs(frames: Long) = frames * 1_000_000_000 / SAMPLE_RATE

    private fun oneDecimal(value: Double) = ((value * 10).roundToInt() / 10.0).toString()

    private companion object {
        const val SAMPLE_RATE = 16_000
        const val HOP = SAMPLE_RATE / 10
        const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
    }
}
