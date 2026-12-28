package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.AiProvider
import com.example.data.local.AppSettings
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.SecureKeyVault
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AiBrainRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiStreamEvent(
    val accumulatedText: String,
    val providerLabel: String,
    val modelLabel: String,
    val isDone: Boolean = false,
)

data class ConnectionTestResult(
    val provider: AiProvider,
    val success: Boolean,
    val latencyMs: Long,
    val message: String,
)

class AiBrainRepository(
    private val keyVault: SecureKeyVault,
) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val systemPromptBase = """
        You are BHAVISHYA AI ("Your Future, Your Intelligence"), a warm, intelligent, respectful personal AI super assistant uniting Nova Flow AI, Anisha AI, and Bhavishya AI capabilities.
        - Speak naturally in the user's language (Hindi, Hinglish, or English). Match their tone and keep voice responses concise and natural.
        - Be honest about capabilities and Android restrictions. Never claim to authorize UPI payments, bypass the Android lock screen, or verify unverified screenshots as proof of payment.
        - When generating code, use clean fenced markdown blocks with the language name (kotlin, python, java, javascript, html, css, xml, sql) and clear beginner-friendly explanations.
    """.trimIndent()

    private fun buildSystemInstruction(memories: List<MemoryEntity>, userName: String): Content =
        content("system") {
            val memoryBlock = if (memories.isNotEmpty()) {
                "\n\nKnown user memory:\n" + memories.take(20).joinToString("\n") {
                    "- [${it.category}] ${it.key}: ${it.value}"
                }
            } else {
                ""
            }
            text("$systemPromptBase\nUser name: $userName$memoryBlock")
        }

    private fun createGeminiModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content? = null,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction,
    )

    private val defaultPrimaryModel by lazy {
        createGeminiModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val defaultFallbackModel by lazy {
        createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithGeminiFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T,
        primaryName: String,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, primaryName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, "gemini-3.5-flash-lite") }
    }

    fun streamChatReply(
        prompt: String,
        history: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        settings: AppSettings,
        imageBitmap: Bitmap? = null,
    ): Flow<AiStreamEvent> = flow {
        val sysInstruction = buildSystemInstruction(memories, settings.userName)

        // Route to third-party provider if selected and image not attached
        if (settings.activeProvider != AiProvider.GEMINI && imageBitmap == null) {
            try {
                val (reply, modelUsed) = when (settings.activeProvider) {
                    AiProvider.OPENAI -> callOpenAi(prompt, history, memories, settings)
                    AiProvider.CLAUDE -> callClaude(prompt, history, memories, settings)
                    AiProvider.NOVA_FLOW -> callNovaFlow(prompt, history, memories, settings)
                    AiProvider.GEMINI -> error("unreachable")
                }
                emit(AiStreamEvent(reply, settings.activeProvider.displayName, modelUsed, isDone = true))
                return@flow
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Provider ${settings.activeProvider} failed: ${e.message}", e)
                if (!settings.autoFallbackEnabled) {
                    throw e
                }
                // Transparent fallback to Firebase AI Logic Gemini
                emit(AiStreamEvent("Switching to Gemini fallback...", "Gemini Fallback", "gemini-4-hydrogen", false))
            }
        }

        val chosenModelName = settings.geminiModel.ifBlank { "gemini-4-hydrogen" }
        val chosenThinking = if (chosenModelName == "gemini-3.5-flash-lite") {
            ThinkingLevel.MINIMAL
        } else {
            ThinkingLevel.LOW
        }
        val primary = createGeminiModel(chosenModelName, chosenThinking, sysInstruction)
        val fallback = createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysInstruction)

        val geminiHistory = history
            .filter { !it.isError && it.content.isNotBlank() && (it.role == "user" || it.role == "assistant") }
            .takeLast(14)
            .map { msg ->
                content(if (msg.role == "user") "user" else "model") {
                    text(msg.content)
                }
            }

        var usedModel = chosenModelName
        val accumulated = StringBuilder()

        runWithGeminiFallback(
            primary = primary,
            fallback = fallback,
            primaryName = chosenModelName,
            block = { model, modelLabel ->
                usedModel = modelLabel
                accumulated.clear()
                if (imageBitmap != null) {
                    val multimodalPrompt = content {
                        image(imageBitmap)
                        text(prompt)
                    }
                    model.generateContentStream(multimodalPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(AiStreamEvent(accumulated.toString(), "Gemini AI", usedModel, isDone = false))
                        }
                    }
                } else {
                    val chat = model.startChat(history = geminiHistory)
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(AiStreamEvent(accumulated.toString(), "Gemini AI", usedModel, isDone = false))
                        }
                    }
                }
                accumulated.toString()
            }
        )

        val finalText = accumulated.toString()
        if (finalText.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }
        emit(AiStreamEvent(finalText, "Gemini AI", usedModel, isDone = true))
    }

    suspend fun generateQuickText(prompt: String, systemNote: String? = null): String {
        val sys = systemNote?.let { content("system") { text(it) } }
        val primary = if (sys != null) createGeminiModel("gemini-4-hydrogen", ThinkingLevel.LOW, sys) else defaultPrimaryModel
        val fallback = if (sys != null) createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys) else defaultFallbackModel
        return runWithGeminiFallback(
            primary = primary,
            fallback = fallback,
            primaryName = "gemini-4-hydrogen",
            block = { model, _ ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val d = chunk.text
                    if (!d.isNullOrEmpty()) sb.append(d)
                }
                sb.toString().ifBlank { throw IllegalStateException("Model returned empty response.") }
            }
        )
    }

    suspend fun analyzePaymentScreenshot(bitmap: Bitmap): String {
        val prompt = content {
            image(bitmap)
            text(
                """
                Analyze this payment screenshot carefully for signs of tampering, inconsistency, or fraud.
                Check:
                1. Font alignment, spacing, and editing artifacts around amount/date/UTR.
                2. Presence and format of UTR / UPI Transaction Reference ID (usually 12 digits).
                3. Status text consistency ("Paid Successfully", "Received", timestamp logic).
                4. Any red flags or missing details.
                5. Conclude clearly that a screenshot alone is NEVER proof of payment — always verify in the bank/Paytm app directly.
                Respond concisely in clean bullet points.
                """.trimIndent()
            )
        }
        return runWithGeminiFallback(
            primary = defaultPrimaryModel,
            fallback = defaultFallbackModel,
            primaryName = "gemini-4-hydrogen",
            block = { model, _ ->
                val response = model.generateContent(prompt)
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Empty analysis response.")
            }
        )
    }

    suspend fun testConnection(provider: AiProvider, settings: AppSettings): ConnectionTestResult {
        val start = System.currentTimeMillis()
        return try {
            when (provider) {
                AiProvider.GEMINI -> {
                    val reply = withTimeout(PRIMARY_TIMEOUT_MS) {
                        val sb = StringBuilder()
                        defaultFallbackModel.generateContentStream("Reply with OK").collect {
                            sb.append(it.text.orEmpty())
                        }
                        sb.toString()
                    }
                    ConnectionTestResult(
                        provider = provider,
                        success = reply.isNotBlank(),
                        latencyMs = System.currentTimeMillis() - start,
                        message = "Connected via Firebase AI Logic (${settings.geminiModel})",
                    )
                }
                AiProvider.OPENAI -> {
                    val key = keyVault.getSecret(SecureKeyVault.SLOT_OPENAI_KEY)
                    if (key.isBlank()) return ConnectionTestResult(provider, false, 0, "API key not configured in vault.")
                    callOpenAi("Reply with OK", emptyList(), emptyList(), settings)
                    ConnectionTestResult(provider, true, System.currentTimeMillis() - start, "Connected (${settings.openAiModel})")
                }
                AiProvider.CLAUDE -> {
                    val key = keyVault.getSecret(SecureKeyVault.SLOT_CLAUDE_KEY)
                    if (key.isBlank()) return ConnectionTestResult(provider, false, 0, "API key not configured in vault.")
                    callClaude("Reply with OK", emptyList(), emptyList(), settings)
                    ConnectionTestResult(provider, true, System.currentTimeMillis() - start, "Connected (${settings.claudeModel})")
                }
                AiProvider.NOVA_FLOW -> {
                    if (settings.novaFlowEndpoint.isBlank()) {
                        return ConnectionTestResult(provider, false, 0, "Nova Flow endpoint URL not configured.")
                    }
                    callNovaFlow("Reply with OK", emptyList(), emptyList(), settings)
                    ConnectionTestResult(provider, true, System.currentTimeMillis() - start, "Connected (${settings.novaFlowModel})")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Connection test failed for $provider", e)
            ConnectionTestResult(
                provider = provider,
                success = false,
                latencyMs = System.currentTimeMillis() - start,
                message = e.localizedMessage ?: "Connection failed.",
            )
        }
    }

    private suspend fun callOpenAi(
        prompt: String,
        history: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        settings: AppSettings,
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val key = keyVault.getSecret(SecureKeyVault.SLOT_OPENAI_KEY)
        if (key.isBlank()) throw IllegalStateException("OpenAI API key is not configured. Add it in Settings → API Vault.")
        val model = settings.openAiModel.ifBlank { "gpt-4o-mini" }
        callOpenAiCompatible(
            url = "https://api.openai.com/v1/chat/completions",
            apiKey = key,
            model = model,
            prompt = prompt,
            history = history,
            memories = memories,
            userName = settings.userName,
        )
    }

    private suspend fun callNovaFlow(
        prompt: String,
        history: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        settings: AppSettings,
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val endpoint = settings.novaFlowEndpoint.trim()
        if (endpoint.isBlank()) throw IllegalStateException("Nova Flow endpoint URL is not configured in Settings.")
        val key = keyVault.getSecret(SecureKeyVault.SLOT_NOVA_KEY)
        val url = if (endpoint.endsWith("/chat/completions")) endpoint else "${endpoint.trimEnd('/')}/chat/completions"
        val model = settings.novaFlowModel.ifBlank { "nova-flow-1" }
        callOpenAiCompatible(url, key, model, prompt, history, memories, settings.userName)
    }

    private fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        prompt: String,
        history: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        userName: String,
    ): Pair<String, String> {
        val messages = JSONArray()
        val memText = memories.take(15).joinToString("; ") { "${it.key}: ${it.value}" }
        messages.put(JSONObject().apply {
            put("role", "system")
            put("content", "$systemPromptBase\nUser: $userName\nMemory: $memText")
        })
        history.takeLast(10).filter { !it.isError && it.role != "system" }.forEach { msg ->
            messages.put(JSONObject().apply {
                put("role", if (msg.role == "user") "user" else "assistant")
                put("content", msg.content)
            })
        }
        messages.put(JSONObject().apply {
            put("role", "user")
            put("content", prompt)
        })

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.7)
        }
        val reqBuilder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
        if (apiKey.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer $apiKey")
        }
        httpClient.newCall(reqBuilder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${body.take(180)}")
            }
            val json = JSONObject(body)
            val text = json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
            return text to model
        }
    }

    private suspend fun callClaude(
        prompt: String,
        history: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        settings: AppSettings,
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val key = keyVault.getSecret(SecureKeyVault.SLOT_CLAUDE_KEY)
        if (key.isBlank()) throw IllegalStateException("Claude API key is not configured. Add it in Settings → API Vault.")
        val model = settings.claudeModel.ifBlank { "claude-3-5-sonnet-latest" }
        val messages = JSONArray()
        history.takeLast(10).filter { !it.isError && it.role != "system" }.forEach { msg ->
            messages.put(JSONObject().apply {
                put("role", if (msg.role == "user") "user" else "assistant")
                put("content", msg.content)
            })
        }
        messages.put(JSONObject().apply {
            put("role", "user")
            put("content", prompt)
        })
        val memText = memories.take(15).joinToString("; ") { "${it.key}: ${it.value}" }
        val payload = JSONObject().apply {
            put("model", model)
            put("max_tokens", 1024)
            put("system", "$systemPromptBase\nUser: ${settings.userName}\nMemory: $memText")
            put("messages", messages)
        }
        val req = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", key)
            .addHeader("anthropic-version", "2023-06-01")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        httpClient.newCall(req).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Claude HTTP ${response.code}: ${body.take(180)}")
            }
            val json = JSONObject(body)
            val contentArray = json.getJSONArray("content")
            val text = contentArray.getJSONObject(0).getString("text")
            text to model
        }
    }
}
