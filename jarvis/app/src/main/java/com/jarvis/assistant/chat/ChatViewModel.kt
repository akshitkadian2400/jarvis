package com.jarvis.assistant.chat

import android.content.Context
import com.jarvis.assistant.agent.ToolContext
import com.jarvis.assistant.core.ServiceLocator
import com.jarvis.assistant.llm.ChatTemplate
import com.jarvis.assistant.speech.SpeechFormatter
import com.jarvis.assistant.wake.JarvisWakeService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * App-scoped UI state + orchestration entry point. Deliberately NOT an
 * Android ViewModel: one instance lives in ServiceLocator so MainActivity
 * and the AssistantActivity overlay share state, engine warmth and the
 * hands-free loop.
 */
class ChatViewModel(private val appContext: Context) {

    enum class ModelState { NONE, LOADING, READY, FAILED }

    data class UiState(
        val engineStatus: String = "no API key — open ⬇ LAB",
        val modelName: String? = null,
        val modelState: ModelState = ModelState.NONE,
        val generating: Boolean = false,
        val partialReply: String = "",
        val toolStatus: String? = null,
        val listening: Boolean = false,
        val partialTranscript: String = "",
        val speaking: Boolean = false,
        val handsFree: Boolean = false,
        val webEnabled: Boolean = false,
        val wakeArmed: Boolean = false,
        val sttName: String = "",
        val ttsName: String = "",
        val overlayVisible: Boolean = false,
    )

    private val _state = MutableStateFlow(
        UiState(
            webEnabled = ServiceLocator.isWebEnabled(appContext),
            handsFree = ServiceLocator.isHandsFree(appContext),
            wakeArmed = ServiceLocator.isWakeArmed(appContext),
            sttName = ServiceLocator.stt.displayName,
            ttsName = ServiceLocator.tts.displayName,
        )
    )
    val state: StateFlow<UiState> = _state

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var generationJob: Job? = null

    /** CAS guard: a second send() while one turn is running is dropped. */
    private val sendGuard = java.util.concurrent.atomic.AtomicBoolean(false)

    init {
        loadModelIfIdle()
    }

    // ---- model lifecycle -----------------------------------------------------

    /**
     * Decode threads — one per core, up to 8. The old hard-coded 4 oversubscribed
     * small cores on big.LITTLE chips and left big cores idle on 8-core phones.
     */
    private val decodeThreads: Int
        get() = Runtime.getRuntime().availableProcessors().coerceIn(1, 8)

    private var loadRetryArmed = true

    /**
     * ULTRON brain check: the brain is Gemini online — "loaded" just means a
     * Gemini API key is saved (paste it in ⬇ LAB). No GGUF download needed.
     * The state is VISIBLE (modelState = FAILED/NONE) and tapping the status
     * line retries the check.
     */
    fun loadModelIfIdle(force: Boolean = false) {
        val engine = ServiceLocator.engine
        if (engine.isLoaded()) {
            _state.update {
                it.copy(
                    engineStatus = "ready · Gemini online",
                    modelName = "Gemini (online)",
                    modelState = ModelState.READY,
                )
            }
            return
        }
        _state.update {
            it.copy(
                engineStatus = "no API key — open ⬇ LAB and paste your free Gemini key",
                modelState = ModelState.NONE,
            )
        }
    }

    /** Tap-to-retry when the brain failed to come up. */
    fun retryModelLoad() {
        loadRetryArmed = true
        loadModelIfIdle(force = true)
    }

    /** Model picker: warm-swap the GGUF (unload → load → re-template). */
    fun switchModel(file: java.io.File) {
        if (_state.value.modelName == file.name && ServiceLocator.engine.isLoaded()) return
        scope.launch(Dispatchers.IO) {
            _state.update {
                it.copy(
                    engineStatus = "switching to ${file.name}…",
                    modelName = file.name,
                    modelState = ModelState.LOADING,
                )
            }
            ServiceLocator.engine.stopGenerate()
            ServiceLocator.engine.unload()
            val ok = ServiceLocator.engine.load(file.absolutePath, CTX_LEN, decodeThreads)
            if (ok) {
                ServiceLocator.modelManager.setActive(file)
                ServiceLocator.orchestrator.template = ChatTemplate.forModelFile(file.name)
                _state.update {
                    it.copy(engineStatus = "ready · ${file.name}", modelState = ModelState.READY)
                }
            } else {
                _state.update {
                    it.copy(engineStatus = "failed to load ${file.name}", modelState = ModelState.FAILED)
                }
            }
        }
    }

    // ---- conversation ----------------------------------------------------------

    /**
     * Sends a user turn through the agent. [viaVoice] marks mic-sourced input
     * (reply is guaranteed speech-optimized and spoken). Runs on
     * Dispatchers.Default: prompt building hits SQLite and the token loop is
     * pure CPU — none of that belongs on the main thread.
     */
    fun send(text: String, viaVoice: Boolean = false) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        // "Good morning, ULTRON" → the briefing, no LLM round needed
        if (Briefing.matchesIntent(trimmed)) {
            deliverBriefing(force = true)
            return
        }

        if (_state.value.generating) return
        if (!sendGuard.compareAndSet(false, true)) return
        stopListening()

        ServiceLocator.orchestrator.voiceMode = viaVoice || _state.value.handsFree

        generationJob = scope.launch(Dispatchers.Default) {
            try {
                // Brain guard: never route a turn into an empty engine — it
                // used to look like "nothing works" (silent, no reply).
                if (!ServiceLocator.engine.isLoaded()) {
                    val msg = when (_state.value.modelState) {
                        ModelState.LOADING ->
                            "Still warming up my brain, sir — give it a few seconds."
                        ModelState.FAILED ->
                            "My brain failed to reach Gemini. Check your connection and API key, or open ⬇ LAB."
                        else ->
                            "I need a Gemini API key, sir. Open ⬇ LAB and paste your free key from Google AI Studio — it stays on this phone."
                    }
                    ServiceLocator.chatLog.add(Role.ASSISTANT, msg)
                    return@launch
                }
                _state.update { it.copy(generating = true, partialReply = "", toolStatus = null) }
                val toolContext = ToolContext(
                    appContext = appContext,
                    web = ServiceLocator.web,
                    memory = ServiceLocator.memory,
                    webEnabled = ServiceLocator.isWebEnabled(appContext),
                )
                val reply = ServiceLocator.orchestrator.handleUserInput(
                    text = trimmed,
                    chatLog = ServiceLocator.chatLog,
                    toolContext = toolContext,
                    onToken = { piece -> _state.update { it.copy(partialReply = it.partialReply + piece) } },
                    onStatus = { s -> _state.update { it.copy(toolStatus = s) } },
                )
                _state.update { it.copy(generating = false, partialReply = "", toolStatus = null) }
                speakReply(reply.content)
            } catch (e: CancellationException) {
                _state.update { it.copy(generating = false, partialReply = "", toolStatus = null) }
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(generating = false, partialReply = "", toolStatus = null) }
                ServiceLocator.chatLog.add(Role.ASSISTANT, "[error] ${e.message ?: "generation failed"}")
            } finally {
                sendGuard.set(false)
            }
        }
    }

    /** ■ button: halts the native token loop AND silences speech. */
    fun stopGeneration() {
        ServiceLocator.engine.stopGenerate() // instant, lock-free on the native side
        generationJob?.cancel()
        generationJob = null
        ServiceLocator.tts.stop()
        stopListening()
        _state.update { it.copy(generating = false, partialReply = "", toolStatus = null, speaking = false) }
    }

    private fun speakReply(text: String) {
        val spoken = SpeechFormatter.capForSpeech(SpeechFormatter.forSpeech(text))
        if (spoken.isBlank() || !ServiceLocator.tts.isAvailable) {
            reopenMicIfHandsFree()
            return
        }
        _state.update { it.copy(speaking = true) }
        ServiceLocator.tts.speak(spoken) {
            _state.update { it.copy(speaking = false) }
            reopenMicIfHandsFree()
        }
    }

    // ---- briefing ------------------------------------------------------------------

    /**
     * Delivers the morning briefing by voice. Returns false when suppressed
     * (already delivered today and not forced, or a turn is generating).
     * [force] backs the explicit "good morning" intent.
     */
    private fun deliverBriefing(force: Boolean): Boolean {
        if (!force && !Briefing.shouldDeliver(appContext)) return false
        if (_state.value.generating) return false
        if (!sendGuard.compareAndSet(false, true)) return false
        Briefing.markDelivered(appContext)
        stopListening()

        generationJob = scope.launch(Dispatchers.Default) {
            try {
                _state.update { it.copy(generating = true, toolStatus = "⚙ briefing…") }
                val toolContext = ToolContext(
                    appContext = appContext,
                    web = ServiceLocator.web,
                    memory = ServiceLocator.memory,
                    webEnabled = ServiceLocator.isWebEnabled(appContext),
                )
                val briefing = runCatching { Briefing.build(toolContext) }.getOrElse {
                    "Good morning, sir. I'm afraid the briefing service is " +
                        "unavailable at present."
                }
                _state.update { it.copy(generating = false, toolStatus = null) }
                ServiceLocator.chatLog.add(Role.ASSISTANT, briefing, source = "briefing")
                speakReply(briefing)
            } finally {
                sendGuard.set(false)
            }
        }
        return true
    }

    // ---- voice loop -------------------------------------------------------------

    fun startListening() {
        val s = _state.value
        if (s.listening || s.speaking || s.generating) return
        _state.update { it.copy(listening = true, partialTranscript = "") }
        ServiceLocator.stt.startListening(
            onPartial = { p -> _state.update { it.copy(partialTranscript = p) } },
            onFinal = { t ->
                _state.update { it.copy(listening = false, partialTranscript = "") }
                send(t, viaVoice = true)
            },
            onError = { _state.update { it.copy(listening = false, partialTranscript = "") } },
        )
    }

    fun stopListening() {
        ServiceLocator.stt.stopListening()
        _state.update { it.copy(listening = false, partialTranscript = "") }
    }

    /** Tap = instant barge-in (speak-over-it is parked — needs AEC, see README). */
    fun bargeIn() {
        if (_state.value.speaking) {
            ServiceLocator.tts.stop()
            _state.update { it.copy(speaking = false) }
            reopenMicIfHandsFree()
        }
    }

    /** The hands-free loop hook: reply finished → mic re-opens automatically. */
    private fun reopenMicIfHandsFree() {
        val s = _state.value
        if (s.handsFree && !s.generating && !s.speaking && !s.listening) {
            startListening()
        }
    }

    // ---- toggles ------------------------------------------------------------------

    fun toggleHandsFree() {
        val on = !_state.value.handsFree
        ServiceLocator.setHandsFree(appContext, on)
        _state.update { it.copy(handsFree = on) }
        if (!on) stopListening() else reopenMicIfHandsFree()
    }

    fun toggleWeb() {
        val on = !ServiceLocator.isWebEnabled(appContext)
        ServiceLocator.setWebEnabled(appContext, on)
        _state.update { it.copy(webEnabled = on) }
    }

    /**
     * Arms/disarms the wake service. The UI must have already obtained
     * POST_NOTIFICATIONS on 13+ before arming (see MainActivity).
     */
    fun setWake(enabled: Boolean) {
        ServiceLocator.setWakeArmed(appContext, enabled)
        if (enabled) JarvisWakeService.start(appContext)
        else JarvisWakeService.stop(appContext)
        _state.update { it.copy(wakeArmed = enabled) }
    }

    // ---- overlay lifecycle -----------------------------------------------------------

    fun onOverlayOpened() {
        _state.update { it.copy(overlayVisible = true) }
        // first summon of the morning gets the briefing; otherwise mic-hot
        if (!deliverBriefing(force = false)) startListening()
    }

    fun onOverlayClosed() {
        _state.update { it.copy(overlayVisible = false) }
        if (!_state.value.handsFree) stopListening()
    }

    fun shutdown() {
        scope.cancel()
        ServiceLocator.stt.shutdown()
        ServiceLocator.tts.shutdown()
    }

    companion object {
        /** llama.cpp decode threads — 4 is the sweet spot on big.LITTLE. */
        const val THREADS = 4
        const val CTX_LEN = 2048
    }
}
