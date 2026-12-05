package com.example.monitortemblores.model

import androidx.compose.ui.graphics.Color
import com.example.monitortemblores.ui.theme.SeverityFuerte
import com.example.monitortemblores.ui.theme.SeverityFuerteBg
import com.example.monitortemblores.ui.theme.SeverityLeve
import com.example.monitortemblores.ui.theme.SeverityLeveBg
import com.example.monitortemblores.ui.theme.SeverityModerado
import com.example.monitortemblores.ui.theme.SeverityModeradoBg
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class TremorIntensity(
    val label: String,
    val color: Color,
    val backgroundColor: Color
) {
    LEVE("Leve", SeverityLeve, SeverityLeveBg),
    MODERADO("Moderado", SeverityModerado, SeverityModeradoBg),
    FUERTE("Fuerte", SeverityFuerte, SeverityFuerteBg);

    companion object {
        fun fromMagnitude(magnitude: Double): TremorIntensity {
            return when {
                magnitude < 0.35 -> LEVE
                magnitude < 0.60 -> MODERADO
                else -> FUERTE
            }
        }
    }
}

enum class TremorFilter(val label: String) {
    TODOS("Todos"),
    LEVE("Leve"),
    MODERADO("Moderado"),
    FUERTE("Fuerte")
}

data class TremorEvent(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String = getCurrentFormattedTime(),
    val timestampEpoch: Long = System.currentTimeMillis(),
    val magnitude: Double,
    val intensity: TremorIntensity = TremorIntensity.fromMagnitude(magnitude),
    val peakAcceleration: Double = magnitude,
    val durationSeconds: Int = 5,
    val sensorId: String = "Estabilizador",
    val notes: String = "Medición de temblor"
) {
    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("id", id)
        json.put("timestampEpoch", timestampEpoch)
        json.put("magnitude", magnitude)
        json.put("intensity", intensity.name)
        json.put("peakAcceleration", peakAcceleration)
        json.put("durationSeconds", durationSeconds)
        json.put("sensorId", sensorId)
        json.put("notes", notes)
        return json
    }

    companion object {
        fun fromJson(json: JSONObject): TremorEvent {
            val epoch = json.optLong("timestampEpoch", System.currentTimeMillis())
            val mag = json.optDouble("magnitude", 0.0)
            val intensityStr = json.optString("intensity", TremorIntensity.LEVE.name)
            val intensityEnum = try { TremorIntensity.valueOf(intensityStr) } catch (e: Exception) { TremorIntensity.fromMagnitude(mag) }

            val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val formattedTime = sdf.format(Date(epoch))

            return TremorEvent(
                id = json.optString("id", UUID.randomUUID().toString()),
                timestamp = formattedTime,
                timestampEpoch = epoch,
                magnitude = mag,
                intensity = intensityEnum,
                peakAcceleration = json.optDouble("peakAcceleration", mag),
                durationSeconds = json.optInt("durationSeconds", 5),
                sensorId = json.optString("sensorId", "Estabilizador"),
                notes = json.optString("notes", "Episodio de temblor")
            )
        }
    }
}

private fun getCurrentFormattedTime(): String {
    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return sdf.format(Date())
}

data class DiscoveredBleDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val isEsp32: Boolean = name.contains("MANU_ESP", ignoreCase = true) || name.lowercase().contains("esp32")
)

sealed class BleConnectionState {
    object Disconnected : BleConnectionState()
    object Connecting : BleConnectionState()
    data class Connected(val deviceName: String, val deviceAddress: String) : BleConnectionState()
    data class Error(val message: String) : BleConnectionState()
}
