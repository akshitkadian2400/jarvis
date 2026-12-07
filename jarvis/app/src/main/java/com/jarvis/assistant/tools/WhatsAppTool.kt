package com.jarvis.assistant.tools

import android.content.Intent
import android.net.Uri
import com.jarvis.assistant.agent.Tool
import com.jarvis.assistant.agent.ToolContext

/**
 * Opens WhatsApp with a message drafted — ACTION_SEND to the WhatsApp
 * package, or a wa.me link when WhatsApp isn't installed. Never sends by
 * itself: the user taps send on the compose screen (same deliberate
 * confirmation as CallTool/SmsTool).
 */
class WhatsAppTool : Tool {

    override val name = "whatsapp"
    override val description =
        "Open WhatsApp with a message drafted to a number — the user taps send."
    override val parameters =
        """{"number": "string, phone number with country code, e.g. '+919812345678'", "message": "string, the message text"}"""

    override suspend fun execute(args: Map<String, String>, context: ToolContext): String {
        val number = normalize(args["number"] ?: args["to"] ?: args["who"])
            ?: return "[error] whatsapp needs a phone number, e.g. {\"number\": \"+919812345678\"}"
        val message = (args["message"] ?: args["text"] ?: "").trim()
        if (message.isEmpty()) return "[error] whatsapp needs a message to send"

        val pm = context.appContext.packageManager
        val waInstalled = runCatching {
            pm.getPackageInfo("com.whatsapp", 0)
        }.isSuccess

        val intent = if (waInstalled) {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_TEXT, message)
                putExtra("jid", "$number@s.whatsapp.net")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/$number?text=${Uri.encode(message)}"),
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        }
        return try {
            context.appContext.startActivity(intent)
            "WhatsApp opened with your message to $number — tap send to confirm."
        } catch (e: Exception) {
            "[error] couldn't open WhatsApp: ${e.message}"
        }
    }

    companion object {
        /** Strips separators; null when no usable digits remain. */
        private fun normalize(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw.replace(Regex("[\\s()\\-.]"), "")
            if (!Regex("^\\+?\\d{6,15}$").matches(cleaned)) return null
            return cleaned
        }
    }
}
