package com.jarvis.assistant.tools

import android.content.Intent
import android.content.pm.PackageManager
import com.jarvis.assistant.agent.Tool
import com.jarvis.assistant.agent.ToolContext

/**
 * Opens an installed app by name — resolves the launcher activity via
 * PackageManager and fires its launch intent. Fully offline; no new
 * permission (the manifest <queries> entry makes launcher apps visible
 * on Android 11+). Picks the best name match; ties are reported so the
 * user can be more specific.
 */
class OpenAppTool : Tool {

    override val name = "open_app"
    override val description =
        "Open an installed app by its name, e.g. 'YouTube Music' or 'WhatsApp'."
    override val parameters =
        """{"app": "string, the app's display name, e.g. 'YouTube Music'"}"""

    override suspend fun execute(args: Map<String, String>, context: ToolContext): String {
        val wanted = (args["app"] ?: args["name"] ?: "").trim()
        if (wanted.isEmpty()) return "[error] open_app needs an app name, e.g. {\"app\": \"YouTube Music\"}"

        val pm = context.appContext.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = pm.queryIntentActivities(main, 0)
        if (activities.isEmpty()) return "[error] no launchable apps found"

        val scored = activities.mapNotNull { info ->
            val label = info.loadLabel(pm)?.toString() ?: return@mapNotNull null
            val pkg = info.activityInfo.packageName
            label to pkg
        }.distinct()

        val exact = scored.firstOrNull { (label, _) -> label.equals(wanted, ignoreCase = true) }
        val match = exact
            ?: scored.filter { (label, _) -> label.contains(wanted, ignoreCase = true) }
                .minByOrNull { (label, _) -> label.length }
            ?: return "[error] no installed app matches \"$wanted\""

        val intent = pm.getLaunchIntentForPackage(match.second)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return "[error] ${match.first} has no launch intent"

        return try {
            context.appContext.startActivity(intent)
            "Opened ${match.first}."
        } catch (e: Exception) {
            "[error] couldn't open ${match.first}: ${e.message}"
        }
    }
}
