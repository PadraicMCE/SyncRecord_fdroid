package app.mcevoy.syncrecordapp

import android.content.SharedPreferences
import org.json.JSONObject

internal data class AcousticSettings(val separationMm: Double, val temperatureC: Double) {
    fun toJson(target: JSONObject = JSONObject()): JSONObject = target
        .put("separationMm", separationMm)
        .put("temperatureC", temperatureC)

    companion object {
        const val DEFAULT_SEPARATION_MM = "32"
        const val DEFAULT_TEMPERATURE_C = "20"

        fun read(preferences: SharedPreferences) = AcousticSettings(
            preferences.getString("separationMm", null)?.toDoubleOrNull() ?: DEFAULT_SEPARATION_MM.toDouble(),
            preferences.getString("temperatureC", null)?.toDoubleOrNull() ?: DEFAULT_TEMPERATURE_C.toDouble()
        )
    }
}
