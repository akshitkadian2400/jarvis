package com.jarvis.assistant.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * ULTRON brain: Google Gemini over HTTPS (online). Implements the same
 * [LlmEngine] contract as [LlamaCppEngine], so the agent loop, tool calls
 * and history budgeting work unchanged — only the generation backend swaps.
 *
 *  - Model: gemini-3.5-flash-lite (verified live 2026-12-09 with a real free
 *    key; gemini-2.5-flash is retired for new users → 404, and TTS/preview
 *    models reject TEXT requests → 400).
 *  - Auth: the user's own free API key from Google AI Studio, entered in
 *    ⬇ LAB and stored only in this app's private prefs — NEVER in code.
 *    Sent as the `x-goog-api-key` header.
 *  - Privacy: every chat turn is sent to Google's Gemini API. STT/TTS,
 *    wake word and memory stay on this phone.
 *  - No streaming in v1 (plain generateContent): [onToken] fires once with
 *    the full reply. [grammar] is ignored — Gemini follows the TOOL_CALL
 *    format from the system prompt without GBNF.
 */
class GeminiEngine(
    private val apiKeyProvider: () -> String = { "" },
) : LlmEngine {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var currentCall: Call? = null

    /** "Loaded" = an API key is saved. No model file is needed. */
    override suspend fun load(modelPath: String, contextLen: Int, threads: Int): Boolean =
        apiKeyProvider().isNotBlank()

    override fun isLoaded(): Boolean = apiKeyProvider().isNotBlank()

    override suspend fun generate(
        prompt: String,
        config: GenerationConfig,
        onToken: (String) -> Unit,
        grammar: String?,
    ): String = withContext(Dispatchers.IO) {
        val key = apiKeyProvider()
        if (key.isBlank()) {
            throw IllegalStateException("No Gemini API key — open ⬇ LAB and paste your free key.")
        }
        val body = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt)),
                    ),
                ),
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", config.temp.toDouble())
                    .put("topP", config.topP.toDouble())
                    .put("topK", config.topK)
                    .put("maxOutputTokens", config.nPredict),
            )
        val request = Request.Builder()
            .url(ENDPOINT)
            .header("x-goog-api-key", key)
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        val call = client.newCall(request)
        currentCall = call
        call.execute().use { resp ->
            val text = resp.body?.string() ?: ""
            if (!resp.isSuccessful) {
                val detail = runCatching {
                    JSONObject(text).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw IllegalStateException(
                    "Gemini API error ${resp.code}" +
                        if (detail.isNotBlank()) ": $detail"
                        else " — check your API key in ⬇ LAB.",
                )
            }
            val out = StringBuilder()
            val parts = JSONObject(text)
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    out.append(parts.optJSONObject(i)?.optString("text").orEmpty())
                }
            }
            val result = out.toString().trim()
            if (result.isBlank()) {
                throw IllegalStateException("Gemini returned an empty reply.")
            }
            onToken(result)
            result
        }
    }

    override fun stopGenerate() {
        currentCall?.cancel()
    }

    override suspend fun unload() {
        stopGenerate()
    }

    companion object {
        /** Text-only flash model — verified live with a real key on 2026-12-09. */
        const val MODEL = "gemini-3.5-flash-lite"

        private const val ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

        private val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
