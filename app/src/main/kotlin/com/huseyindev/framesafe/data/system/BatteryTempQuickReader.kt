package com.huseyindev.framesafe.data.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.huseyindev.framesafe.data.hardware.ThermalMapper
import com.huseyindev.framesafe.data.hardware.ThermalSeverity

data class QuickThermalReading(
    val temperatureCelsius: Float?,
    val severity: ThermalSeverity,
    val isCharging: Boolean
)

/**
 * Fast (<1 ms) synchronous thermal & battery temperature reader for widgets and notifications.
 */
object BatteryTempQuickReader {

    fun read(context: Context): QuickThermalReading {
        val batteryIntent = runCatching {
            context.applicationContext.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
        }.getOrNull()

        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?: Int.MIN_VALUE
        val tempC = ThermalMapper.deciCelsiusToCelsius(rawTemp)

        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = plugged != 0 ||
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val severity = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null) {
                ThermalMapper.fromPowerManagerStatus(pm.currentThermalStatus)
            } else {
                ThermalSeverity.UNSUPPORTED
            }
        } else {
            ThermalSeverity.UNSUPPORTED
        }

        return QuickThermalReading(
            temperatureCelsius = tempC,
            severity = severity,
            isCharging = isCharging
        )
    }
}
