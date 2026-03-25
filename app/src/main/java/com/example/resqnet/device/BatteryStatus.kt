package com.example.resqnet.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

data class BatteryStatus(
    val percent: Int,
    val isCharging: Boolean,
    val estimatedMeshHoursLow: Int,
    val estimatedMeshHoursHigh: Int
)

private fun batteryFromIntent(intent: Intent): BatteryStatus {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    val fraction = (pct / 100f).coerceIn(0f, 1f)
    val baseLow = (fraction * 10f).toInt().coerceAtLeast(1)
    val baseHigh = (fraction * 18f).toInt().coerceAtLeast(2)
    val (low, high) = if (charging) {
        Pair(24, 48)
    } else {
        Pair(baseLow, baseHigh.coerceAtLeast(baseLow + 1))
    }
    return BatteryStatus(
        percent = pct,
        isCharging = charging,
        estimatedMeshHoursLow = low,
        estimatedMeshHoursHigh = high
    )
}

private fun readStickyBattery(context: Context): BatteryStatus {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?: return BatteryStatus(0, false, 1, 2)
    return batteryFromIntent(intent)
}

@Composable
fun rememberBatteryStatus(): BatteryStatus {
    val context = LocalContext.current
    var status by remember { mutableStateOf(readStickyBattery(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent != null) status = batteryFromIntent(intent)
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { context.unregisterReceiver(receiver) }
    }
    return status
}
