package app.scalebration.scale

import kotlinx.coroutines.flow.StateFlow

enum class ScaleStatus { NO_PERMISSION, BLUETOOTH_OFF, SEARCHING, CONNECTED }

data class ScaleState(
    val status: ScaleStatus = ScaleStatus.SEARCHING,
    /** Current weight; null until the connected scale has sent one. */
    val weightGrams: Double? = null,
)

/** A Bluetooth scale. All functions must be called on the main thread. */
interface Scale {
    val state: StateFlow<ScaleState>

    /** Looks for the scale and stays connected, also after connection losses, until [stop]. */
    fun start()

    fun stop()

    /** Sets the current weight to zero. Does nothing while no scale is connected. */
    fun tare()
}
