package app.scalebration

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.scalebration.detection.PumpEvent
import app.scalebration.recording.AccelerometerRecorder
import app.scalebration.recording.RecordedActivity
import app.scalebration.recording.RecorderState
import app.scalebration.scale.BookooScale
import app.scalebration.scale.Scale
import app.scalebration.timer.EspressoTimer
import app.scalebration.timer.ShotAlert
import app.scalebration.timer.ShotAlerts
import app.scalebration.timer.TimerPhase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the open screen needs the accelerometer for. */
enum class SensorUse { NONE, TIMER, RECORDING }

/**
 * Drives the scale, the espresso timer and the plain recording; the last two use the same recorder.
 * Everything here runs on the main thread.
 */
@HiltViewModel
class RecorderViewModel @Inject constructor(application: Application) : AndroidViewModel(application) {

    private val _sensorUse = MutableStateFlow(SensorUse.NONE)
    val sensorUse: StateFlow<SensorUse> = _sensorUse.asStateFlow()

    private val _timer = MutableStateFlow(EspressoTimer())
    val timer: StateFlow<EspressoTimer> = _timer.asStateFlow()

    /** When the alerts of the current shot came, in seconds since its start. */
    private val _alertTimes = MutableStateFlow(emptyMap<ShotAlert, Double>())
    val alertTimes: StateFlow<Map<ShotAlert, Double>> = _alertTimes.asStateFlow()

    private val recorder = AccelerometerRecorder(application) { event ->
        viewModelScope.launch { onPumpEvent(event) }
    }
    val state: StateFlow<RecorderState> = recorder.state

    val scale: Scale = BookooScale(application)

    private val sounds = AlertSounds()
    private var alerts = ShotAlerts()
    private var isVisible = false
    private var endOfRecording: Job? = null

    init {
        viewModelScope.launch {
            scale.state.collect { state -> state.weightGrams?.let(::onWeight) }
        }
    }

    /** Called whenever another screen opens. Saves a running recording and starts with a new timer. */
    fun useSensorFor(use: SensorUse) {
        if (use == _sensorUse.value) return
        _sensorUse.value = use
        timerNew()
    }

    fun startRecording(activity: RecordedActivity) = recorder.start(activity)

    fun stopRecording() = recorder.stop()

    fun timerStart() {
        val now = SystemClock.elapsedRealtimeNanos()
        updateTimer { it.start(now) }
    }

    fun timerStop() {
        val now = SystemClock.elapsedRealtimeNanos()
        updateTimer { it.stop(now) }
    }

    fun timerResume() = updateTimer { it.resume() }

    /** Forgets the last shot and waits for the next one. */
    fun timerNew() {
        endOfRecording?.cancel()
        recorder.clear()
        _timer.value = EspressoTimer()
        _alertTimes.value = emptyMap()
        listenForPump()
    }

    fun onAppVisible() {
        isVisible = true
        scale.start()
        listenForPump()
    }

    /** Android withholds sensor data from background apps, so save now instead of leaving a gap. */
    fun onAppHidden() {
        isVisible = false
        _timer.update { it.detectionLost() }
        endOfRecording?.cancel()
        recorder.stop()
        scale.stop()
    }

    private fun listenForPump() {
        val isWaiting = _sensorUse.value == SensorUse.TIMER && _timer.value.phase == TimerPhase.LISTENING
        if (isVisible && isWaiting) recorder.listen()
    }

    private fun onPumpEvent(event: PumpEvent) {
        if (isVisible && _sensorUse.value == SensorUse.TIMER) updateTimer { it.onPumpEvent(event) }
    }

    private fun updateTimer(change: (EspressoTimer) -> EspressoTimer) {
        val before = _timer.value.phase
        _timer.update(change)
        val after = _timer.value.phase
        if (before == after) return
        endOfRecording?.cancel()
        if (before == TimerPhase.LISTENING) {
            alerts = ShotAlerts()
            scale.tare()
            recorder.start(RecordedActivity.BREWING)
        }
        if (after == TimerPhase.STOPPED) {
            // Keeps what follows a wrong stop, but not the minutes until the next shot.
            endOfRecording = viewModelScope.launch {
                delay(RECORDING_AFTER_STOP_MS)
                recorder.stop()
            }
        }
    }

    private fun onWeight(grams: Double) {
        val timer = _timer.value
        if (timer.phase == TimerPhase.LISTENING) return
        val seconds = timer.elapsedNs(SystemClock.elapsedRealtimeNanos()) / 1e9
        for (alert in alerts.onWeight(seconds, grams, timer.phase == TimerPhase.RUNNING)) {
            Log.i("ShotAlerts", "$alert at $seconds s, $grams g")
            sounds.play(alert)
            _alertTimes.update { it + (alert to seconds) }
        }
    }

    override fun onCleared() {
        recorder.release()
        scale.stop()
        sounds.release()
    }

    private companion object {
        const val RECORDING_AFTER_STOP_MS = 10_000L
    }
}
