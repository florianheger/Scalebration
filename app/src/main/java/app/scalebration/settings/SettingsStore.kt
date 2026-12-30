package app.scalebration.settings

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

@Serializable
data class Settings(
    /** Whether the app looks for the scale. */
    val usesScale: Boolean = true,
    val beepsWhenWeightPassesTime: Boolean = true,
    val beepsBeforeTarget: Boolean = true,
    /** How long before the target weight the beep comes; coffee keeps flowing after the stop. */
    val targetOffsetGrams: Double = 2.0,
    /** Volume of the beeps, independent of the phone's own volume. */
    val soundVolumePercent: Int = 80,
    /** Whether the vibration of every shot is saved as a CSV file. */
    val recordsShots: Boolean = true,
)

@Singleton
class SettingsStore @Inject constructor(@ApplicationContext context: Context) {

    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    fun update(change: (Settings) -> Settings) {
        val settings = change(_settings.value)
        _settings.value = settings
        preferences.edit {
            putBoolean(USES_SCALE, settings.usesScale)
            putBoolean(WEIGHT_PASSES_TIME, settings.beepsWhenWeightPassesTime)
            putBoolean(BEFORE_TARGET, settings.beepsBeforeTarget)
            putString(TARGET_OFFSET, settings.targetOffsetGrams.toString())
            putInt(SOUND_VOLUME, settings.soundVolumePercent)
            putBoolean(RECORDS_SHOTS, settings.recordsShots)
        }
    }

    private fun read(): Settings {
        val default = Settings()
        return Settings(
            usesScale = preferences.getBoolean(USES_SCALE, default.usesScale),
            beepsWhenWeightPassesTime = preferences.getBoolean(WEIGHT_PASSES_TIME, default.beepsWhenWeightPassesTime),
            beepsBeforeTarget = preferences.getBoolean(BEFORE_TARGET, default.beepsBeforeTarget),
            targetOffsetGrams = preferences.getString(TARGET_OFFSET, null)?.toDoubleOrNull() ?: default.targetOffsetGrams,
            soundVolumePercent = preferences.getInt(SOUND_VOLUME, default.soundVolumePercent),
            recordsShots = preferences.getBoolean(RECORDS_SHOTS, default.recordsShots),
        )
    }

    private companion object {
        const val USES_SCALE = "usesScale"
        const val WEIGHT_PASSES_TIME = "beepsWhenWeightPassesTime"
        const val BEFORE_TARGET = "beepsBeforeTarget"
        const val TARGET_OFFSET = "targetOffsetGrams"
        const val SOUND_VOLUME = "soundVolumePercent"
        const val RECORDS_SHOTS = "recordsShots"
    }
}
