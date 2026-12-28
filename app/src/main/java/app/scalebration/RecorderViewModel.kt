package app.scalebration

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import app.scalebration.recording.AccelerometerRecorder
import app.scalebration.recording.RecordedActivity
import app.scalebration.recording.RecorderState
import kotlinx.coroutines.flow.StateFlow

class RecorderViewModel(application: Application) : AndroidViewModel(application) {

    private val recorder = AccelerometerRecorder(application)

    val state: StateFlow<RecorderState> = recorder.state

    fun start(activity: RecordedActivity) = recorder.start(activity)

    fun stop() = recorder.stop()

    override fun onCleared() = recorder.release()
}
