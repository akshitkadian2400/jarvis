package com.jarvis.assistant.tools

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import com.jarvis.assistant.agent.Tool
import com.jarvis.assistant.agent.ToolContext

/**
 * Media transport via AudioManager media-key dispatch — play/pause/next/
 * previous on whatever player is active (YouTube Music included). No
 * permission, fully offline. If nothing is playing, "play" resumes the
 * last active session; if no player is running at all, open one first
 * (e.g. via the open_app tool).
 */
class MusicTool : Tool {

    override val name = "music"
    override val description =
        "Control music playback: play, pause, next track or previous track."
    override val parameters =
        """{"action": "string, one of 'play', 'pause', 'toggle', 'next', 'previous'"}"""

    override suspend fun execute(args: Map<String, String>, context: ToolContext): String {
        val action = (args["action"] ?: args["mode"] ?: "toggle").lowercase()
        val audio = context.appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return "[error] audio service unavailable"

        val keyCode = when (action) {
            "play", "pause", "toggle" -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous", "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> return "[error] music needs an action: 'play', 'pause', 'next' or 'previous'"
        }
        return try {
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            "Music: $action."
        } catch (e: Exception) {
            "[error] couldn't control playback: ${e.message}"
        }
    }
}
