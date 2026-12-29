package app.scalebration

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import app.scalebration.recording.AccelerometerRecorder
import app.scalebration.recording.RecordedActivity
import app.scalebration.recording.RecorderState
import app.scalebration.scale.BookooScale
import app.scalebration.scale.Scale
import app.scalebration.timer.EspressoTimer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Drives the scale, the espresso timer and the plain recording; the last two use the same recorder. */
class RecorderViewModel(application: Application) : AndroidViewModel(application) {

    private val _timer = MutableStateFlow(EspressoTimer())
    val timer: StateFlow<EspressoTimer> = _timer.asStateFlow()

    private val recorder = AccelerometerRecorder(application) { event ->
        _timer.update { it.onPumpEvent(event) }
    }
    val state: StateFlow<RecorderState> = recorder.state

    val scale: Scale = BookooScale(application)

    fun startRecording(activity: RecordedActivity) = recorder.start(activity)

    fun stopRecording() = recorder.stop()

    fun timerReady() {
        _timer.update { it.ready() }
        recorder.start(RecordedActivity.BREWING)
    }

    fun timerStart() {
        val now = SystemClock.elapsedRealtimeNanos()
        _timer.update { it.start(now) }
        recorder.start(RecordedActivity.BREWING) // Does nothing if Ready has already started it.
    }

    fun timerStop() {
        val now = SystemClock.elapsedRealtimeNanos()
        _timer.update { it.stop(now) }
    }

    fun timerResume() = _timer.update { it.resume() }

    fun timerFinish() {
        _timer.update { it.finish() }
        recorder.stop()
    }

    fun onAppVisible() = scale.start()

    /** Android withholds sensor data from background apps, so save now instead of leaving a gap. */
    fun onAppHidden() {
        _timer.update { it.detectionLost() }
        recorder.stop()
        scale.stop()
    }

    override fun onCleared() {
        recorder.release()
        scale.stop()
    }
}
