package app.scalebration.brew

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.scalebration.AlertSounds
import app.scalebration.data.Brew
import app.scalebration.data.BrewDao
import app.scalebration.data.Curve
import app.scalebration.data.CurvePoint
import app.scalebration.detection.PumpEvent
import app.scalebration.recording.AccelerometerRecorder
import app.scalebration.recording.RecordedActivity
import app.scalebration.recording.RecorderState
import app.scalebration.scale.Scale
import app.scalebration.scale.ScaleStatus
import app.scalebration.settings.Settings
import app.scalebration.settings.SettingsStore
import app.scalebration.timer.EspressoTimer
import app.scalebration.timer.ShotAlert
import app.scalebration.timer.ShotAlerts
import app.scalebration.timer.TimerPhase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What the open screen needs the accelerometer for. */
enum class SensorUse { NONE, SHOT, RECORDING }

/** The shot on the brew screen. */
data class ShotState(
    val timer: EspressoTimer = EspressoTimer(),
    val curve: List<CurvePoint> = emptyList(),
    /** The timer has stopped and the weight no longer changes, or there is no weight. */
    val isFinished: Boolean = false,
    /** Null if the scale did not measure one. */
    val finalGrams: Double? = null,
    /** Set as long as the database has the brew as it is here. */
    val savedId: Long? = null,
)

/**
 * Drives the scale, the current shot and the plain recording; the last two use the same recorder.
 * Everything here runs on the main thread.
 */
@HiltViewModel
class BrewViewModel @Inject constructor(
    application: Application,
    val scale: Scale,
    private val brewDao: BrewDao,
    private val settingsStore: SettingsStore,
) : AndroidViewModel(application) {

    private val _sensorUse = MutableStateFlow(SensorUse.NONE)
    val sensorUse: StateFlow<SensorUse> = _sensorUse.asStateFlow()

    /** The prepared brew; null if nothing was prepared, also after Android has ended the app. */
    private val _prepared = MutableStateFlow<Brew?>(null)
    val prepared: StateFlow<Brew?> = _prepared.asStateFlow()

    private val _shot = MutableStateFlow(ShotState())
    val shot: StateFlow<ShotState> = _shot.asStateFlow()

    private val recorder = AccelerometerRecorder(application) { event ->
        viewModelScope.launch { onPumpEvent(event) }
    }
    val recording: StateFlow<RecorderState> = recorder.state

    val settings: StateFlow<Settings> = settingsStore.settings

    private val sounds = AlertSounds(application)
    private var alerts = ShotAlerts(alertGrams = null)
    private var weight = ShotWeight()
    private var isVisible = false
    private var weighing: Job? = null
    private var endOfRecording: Job? = null

    /** Keeps saving and deleting in the order they were asked for. */
    private val database = Mutex()

    fun prepare(brew: Brew) {
        _prepared.value = brew
    }

    /** Called whenever another screen opens. Saves a running recording and forgets the shot. */
    fun useSensorFor(use: SensorUse) {
        if (use == _sensorUse.value) return
        finishShot()
        _sensorUse.value = use
        reset()
    }

    fun changeSettings(change: (Settings) -> Settings) = settingsStore.update(change)

    /** Lets the user hear the volume that was just set. */
    fun playSample() = play(ShotAlert.WEIGHT_PASSED_TIME)

    fun connectScale() {
        settingsStore.update { it.copy(usesScale = true) }
        scale.start()
    }

    fun disconnectScale() {
        settingsStore.update { it.copy(usesScale = false) }
        scale.stop()
    }

    fun startRecording(activity: RecordedActivity) = recorder.start(activity)

    fun stopRecording() = recorder.stop()

    fun start() {
        val now = SystemClock.elapsedRealtimeNanos()
        updateTimer { it.start(now) }
    }

    fun stop() {
        val now = SystemClock.elapsedRealtimeNanos()
        updateTimer { it.stop(now) }
    }

    fun resume() = updateTimer { it.resume() }

    /** Doesn't wait any longer for the weight to settle. */
    fun takeWeight() = finishShot()

    /** The weight typed in when there was no scale. */
    fun enterWeight(grams: Double?) {
        if (!_shot.value.isFinished) return
        _shot.update { it.copy(finalGrams = grams) }
        save()
    }

    /** Deletes the shot and waits for the next one. */
    fun discard() {
        val shot = _shot.value
        reset()
        viewModelScope.launch {
            database.withLock { savedIds.remove(shot.timer.startNs)?.let { brewDao.delete(it) } }
        }
    }

    fun onAppVisible() {
        isVisible = true
        if (settings.value.usesScale) scale.start()
        listenForPump()
    }

    /** Android withholds sensor data from background apps, so save now instead of leaving a gap. */
    fun onAppHidden() {
        isVisible = false
        _shot.update { it.copy(timer = it.timer.detectionLost()) }
        finishShot()
        endOfRecording?.cancel()
        recorder.stop()
        scale.stop()
    }

    private fun reset() {
        weighing?.cancel()
        endOfRecording?.cancel()
        recorder.clear()
        _shot.value = ShotState()
        listenForPump()
    }

    private fun listenForPump() {
        val isWaiting = _sensorUse.value == SensorUse.SHOT && _shot.value.timer.phase == TimerPhase.LISTENING
        if (isVisible && isWaiting) recorder.listen()
    }

    private fun onPumpEvent(event: PumpEvent) {
        if (isVisible && _sensorUse.value == SensorUse.SHOT) updateTimer { it.onPumpEvent(event) }
    }

    private fun updateTimer(change: (EspressoTimer) -> EspressoTimer) {
        val before = _shot.value.timer.phase
        val timer = change(_shot.value.timer)
        _shot.update { it.copy(timer = timer) }
        if (before == timer.phase) return
        endOfRecording?.cancel()
        when {
            before == TimerPhase.LISTENING -> onShotStarted()
            timer.phase == TimerPhase.RUNNING -> {
                weight.onTimerResumed()
                _shot.update { it.copy(isFinished = false, finalGrams = null) }
                weigh()
            }
            timer.phase == TimerPhase.STOPPED -> onShotStopped(timer)
        }
    }

    private fun onShotStarted() {
        alerts = ShotAlerts(_prepared.value?.let(::alertGrams))
        weight = ShotWeight()
        scale.tare()
        if (settings.value.recordsShots) recorder.start(RecordedActivity.BREWING)
        weigh()
    }

    private fun onShotStopped(timer: EspressoTimer) {
        weight.onTimerStopped((timer.endNs - timer.startNs) / NS_PER_MS)
        save()
        // Keeps what follows a wrong stop, but not the minutes until the next shot.
        endOfRecording = viewModelScope.launch {
            delay(RECORDING_AFTER_STOP_MS)
            recorder.stop()
        }
    }

    /** Reads the scale regularly, because it reports nothing new while the weight stays the same. */
    private fun weigh() {
        weighing?.cancel()
        weighing = viewModelScope.launch {
            while (true) {
                readScale()
                delay(WEIGHING_INTERVAL_MS)
            }
        }
    }

    private fun readScale() {
        val timer = _shot.value.timer
        val isRunning = timer.phase == TimerPhase.RUNNING
        val state = scale.state.value
        val grams = state.weightGrams.takeIf { state.status == ScaleStatus.CONNECTED }
        if (grams != null) {
            val now = SystemClock.elapsedRealtimeNanos()
            val point = CurvePoint((now - timer.startNs) / NS_PER_MS, grams, state.flowGramsPerSecond ?: 0.0)
            if (weight.add(point)) {
                alerts.onWeight(timer.elapsedNs(now) / 1e9, grams, isRunning).filter(::isWanted).forEach(::play)
            }
            _shot.update { it.copy(curve = weight.curve) }
        }
        // Without a weight there is nothing to wait for.
        val isDone = weight.finalGrams != null || grams == null || weight.curve.isEmpty()
        if (!isRunning && isDone) finishShot()
    }

    private fun play(alert: ShotAlert) = sounds.play(alert, settings.value.soundVolumePercent)

    private fun isWanted(alert: ShotAlert) = when (alert) {
        ShotAlert.WEIGHT_PASSED_TIME -> settings.value.beepsWhenWeightPassesTime
        ShotAlert.TARGET_CLOSE -> settings.value.beepsBeforeTarget
    }

    /** The weight at which the beep before the target comes, or null if there is none. */
    fun alertGrams(brew: Brew): Double? =
        brew.targetGrams?.takeIf { settings.value.beepsBeforeTarget }?.let { it - settings.value.targetOffsetGrams }

    /** Fixes the final weight of a stopped shot. */
    private fun finishShot() {
        val shot = _shot.value
        if (shot.timer.phase != TimerPhase.STOPPED || shot.isFinished) return
        weighing?.cancel()
        weight.takeLast()
        _shot.update { it.copy(curve = weight.curve, isFinished = true, finalGrams = weight.finalGrams) }
        save()
    }

    /** Saves the stopped shot, or updates it if it has been saved before. */
    private fun save() {
        val shot = _shot.value
        val brew = (_prepared.value ?: return).copy(
            startedAt = Instant.now().minusNanos(SystemClock.elapsedRealtimeNanos() - shot.timer.startNs),
            durationMs = (shot.timer.endNs - shot.timer.startNs) / NS_PER_MS,
            finalGrams = if (shot.isFinished) shot.finalGrams else weight.lastGrams,
        )
        val points = weight.curve
        _shot.update { it.copy(savedId = null) }
        val saveNumber = ++lastSave
        viewModelScope.launch {
            database.withLock {
                val savedId = savedIds[shot.timer.startNs]
                if (savedId != null) brewDao.update(brew.copy(id = savedId))
                val id = savedId ?: brewDao.insert(brew)
                savedIds[shot.timer.startNs] = id
                if (points.isNotEmpty()) brewDao.saveCurve(Curve(id, points))
                if (saveNumber == lastSave && _shot.value.timer.startNs == shot.timer.startNs) {
                    _shot.update { it.copy(savedId = id) }
                }
            }
        }
    }

    /** The database ids of the shots, by their start time. */
    private val savedIds = mutableMapOf<Long, Long>()
    private var lastSave = 0

    override fun onCleared() {
        recorder.release()
        scale.stop()
        sounds.release()
    }

    private companion object {
        const val NS_PER_MS = 1_000_000L
        const val RECORDING_AFTER_STOP_MS = 10_000L
        const val WEIGHING_INTERVAL_MS = 100L
    }
}
