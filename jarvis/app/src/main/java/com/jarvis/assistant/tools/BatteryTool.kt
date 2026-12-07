package com.jarvis.assistant.tools

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.jarvis.assistant.agent.Tool
import com.jarvis.assistant.agent.ToolContext

/**
 * Battery level + charging state from the sticky ACTION_BATTERY_CHANGED
 * broadcast — no permission, fully offline.
 */
class BatteryTool : Tool {

    override val name = "battery"
    override val description =
        "Battery level and charging status of the phone (offline)."
    override val parameters =
        """{}"""

    override suspend fun execute(args: Map<String, String>, context: ToolContext): String {
        val battery = context.appContext.registerReceiver(
            null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ) ?: return "[error] battery status unavailable"

        val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val how = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "on AC charger"
            BatteryManager.BATTERY_PLUGGED_USB -> "on USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "on a wireless charger"
            else -> "not plugged in"
        }
        if (pct < 0) return "Battery status unavailable."
        return if (charging) {
            "Battery is $pct% and charging ($how)."
        } else {
            "Battery is $pct% ($how)."
        }
    }
}
