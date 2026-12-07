package com.jarvis.assistant.tools

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.provider.Settings
import com.jarvis.assistant.agent.Tool
import com.jarvis.assistant.agent.ToolContext

/**
 * Wi-Fi / Bluetooth on/off. Direct toggling is restricted for regular apps
 * on modern Android (WifiManager.setWifiEnabled is a no-op for non-system
 * apps from API 29; BluetoothAdapter enable/disable needs BLUETOOTH_CONNECT
 * and is deprecated from API 33), so when the direct call can't do it the
 * tool opens the matching settings panel instead — one tap from the user,
 * nothing silent.
 */
class ConnectivityTool : Tool {

    override val name = "connectivity"
    override val description =
        "Turn Wi-Fi or Bluetooth on or off (opens the settings panel when Android blocks a direct toggle)."
    override val parameters =
        """{"radio": "string, 'wifi' or 'bluetooth'", "action": "string, 'on', 'off' or 'toggle'"}"""

    override suspend fun execute(args: Map<String, String>, context: ToolContext): String {
        val radio = (args["radio"] ?: args["what"] ?: "").lowercase()
        val action = (args["action"] ?: args["mode"] ?: "toggle").lowercase()
        val app = context.appContext
        return when (radio) {
            "wifi", "wi-fi" -> toggleWifi(app, action)
            "bluetooth", "bt" -> toggleBluetooth(app, action)
            else -> "[error] connectivity needs a radio: 'wifi' or 'bluetooth'"
        }
    }

    @Suppress("DEPRECATION")
    private fun toggleWifi(app: Context, action: String): String {
        val wifi = app.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return "[error] Wi-Fi service unavailable"
        val current = runCatching { wifi.isWifiEnabled }.getOrNull()
        val target = when (action) {
            "on" -> true
            "off" -> false
            else -> current?.let { !it } ?: true
        }
        val done = runCatching { wifi.setWifiEnabled(target) }.getOrDefault(false)
        val now = runCatching { wifi.isWifiEnabled }.getOrNull()
        if (done && now == target) return "Wi-Fi ${if (target) "on" else "off"}."
        // Android 10+ blocks direct toggling for regular apps — hand the user the panel.
        val panel = Intent(Settings.Panel.ACTION_WIFI).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            app.startActivity(panel)
            "Android blocks apps from toggling Wi-Fi directly — I opened the Wi-Fi panel, one tap to turn it ${if (target) "on" else "off"}."
        } catch (e: Exception) {
            "[error] couldn't toggle Wi-Fi: ${e.message}"
        }
    }

    @Suppress("DEPRECATION")
    private fun toggleBluetooth(app: Context, action: String): String {
        val manager = app.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: return "[error] Bluetooth service unavailable"
        val adapter: BluetoothAdapter = manager.adapter
            ?: return "[error] this phone has no Bluetooth adapter"
        val current = runCatching { adapter.isEnabled }.getOrNull()
        val target = when (action) {
            "on" -> true
            "off" -> false
            else -> current?.let { !it } ?: true
        }
        val done = runCatching {
            if (target) adapter.enable() else adapter.disable()
        }.getOrDefault(false)
        val now = runCatching { adapter.isEnabled }.getOrNull()
        if (done && now == target) return "Bluetooth ${if (target) "on" else "off"}."
        val panel = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            app.startActivity(panel)
            "Android blocks apps from toggling Bluetooth directly — I opened the Bluetooth panel, one tap to turn it ${if (target) "on" else "off"}."
        } catch (e: Exception) {
            "[error] couldn't toggle Bluetooth: ${e.message}"
        }
    }
}
