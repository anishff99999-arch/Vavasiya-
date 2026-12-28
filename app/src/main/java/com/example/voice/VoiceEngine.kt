package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.local.AssistantEmotion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class DeviceVoiceOption(
    val name: String,
    val label: String,
    val languageTag: String,
    val isFemaleHint: Boolean,
    val quality: Int,
)

enum class VoiceState {
    IDLE, LISTENING, THINKING, SPEAKING
}

/**
 * Natural bilingual Hindi & English voice engine using Android SpeechRecognizer
 * and high-quality local TextToSpeech with live VAD level, voice selection,
 * rate/pitch controls, and instant barge-in interruption.
 */
class VoiceEngine(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val _amplitude = MutableStateFlow(0f) // 0f..1f for live avatar/orb lip-sync & VAD
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<DeviceVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<DeviceVoiceOption>> = _availableVoices.asStateFlow()

    private val _emotion = MutableStateFlow(AssistantEmotion.NEUTRAL)
    val emotion: StateFlow<AssistantEmotion> = _emotion.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onSpeechFinishedCallback: (() -> Unit)? = null
    private var lipSyncRunnable: Runnable? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                _voiceState.value = VoiceState.SPEAKING
                                _emotion.value = AssistantEmotion.SPEAKING
                                startLipSyncPulse()
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                stopLipSyncPulse()
                                _voiceState.value = VoiceState.IDLE
                                _emotion.value = AssistantEmotion.HAPPY
                                onSpeechFinishedCallback?.invoke()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                stopLipSyncPulse()
                                _voiceState.value = VoiceState.IDLE
                                _emotion.value = AssistantEmotion.NEUTRAL
                            }
                        }
                    })
                    loadDeviceVoices()
                } else {
                    Log.w(TAG, "TTS initialization returned status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    private fun loadDeviceVoices() {
        val engine = tts ?: return
        val voices: Set<Voice> = runCatching { engine.voices }.getOrNull().orEmpty()
        val filtered = voices
            .filter { v ->
                val lang = v.locale.language.lowercase()
                lang == "hi" || lang == "en"
            }
            .sortedWith(
                compareByDescending<Voice> { it.locale.language == "hi" }
                    .thenByDescending { isLikelyFemaleVoice(it.name) }
                    .thenByDescending { it.quality }
            )
            .map { v ->
                val femaleHint = isLikelyFemaleVoice(v.name)
                val langLabel = when {
                    v.locale.language == "hi" -> "Hindi (IN)"
                    v.locale.country.equals("IN", ignoreCase = true) -> "English (IN)"
                    else -> "English (${v.locale.country.ifBlank { "Global" }})"
                }
                val prettyName = buildString {
                    append(langLabel)
                    if (femaleHint) append(" • Natural Female")
                    if (v.quality >= Voice.QUALITY_HIGH) append(" ★")
                }
                DeviceVoiceOption(
                    name = v.name,
                    label = prettyName,
                    languageTag = v.locale.toLanguageTag(),
                    isFemaleHint = femaleHint,
                    quality = v.quality,
                )
            }
        _availableVoices.value = filtered
    }

    private fun isLikelyFemaleVoice(name: String): Boolean {
        val n = name.lowercase()
        return n.contains("hia") || n.contains("hid") || n.contains("female") ||
            n.contains("woman") || n.contains("sfg") || n.contains("ene") ||
            n.contains("end") || n.contains("iob") || n.contains("iol") ||
            n.contains("network") && !n.contains("male")
    }

    fun startListening(
        languageTag: String,
        onResult: (String) -> Unit,
    ) {
        stopSpeaking()
        onFinalResultCallback = onResult
        _lastError.value = null
        _partialTranscript.value = ""

        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _lastError.value = "Speech recognition service is unavailable on this device."
                _voiceState.value = VoiceState.IDLE
                _emotion.value = AssistantEmotion.ALERT
                return@post
            }
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _voiceState.value = VoiceState.LISTENING
                            _emotion.value = AssistantEmotion.LISTENING
                        }

                        override fun onBeginningOfSpeech() {
                            _voiceState.value = VoiceState.LISTENING
                            _emotion.value = AssistantEmotion.LISTENING
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                            _amplitude.value = normalized
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            _amplitude.value = 0.1f
                            _voiceState.value = VoiceState.THINKING
                            _emotion.value = AssistantEmotion.THINKING
                        }

                        override fun onError(error: Int) {
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice capture."
                                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap mic to speak again."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard."
                                else -> "Voice input paused (code $error)."
                            }
                            _lastError.value = msg
                            _amplitude.value = 0f
                            _voiceState.value = VoiceState.IDLE
                            _emotion.value = AssistantEmotion.NEUTRAL
                        }

                        override fun onResults(results: Bundle?) {
                            val spoken = results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                .orEmpty()
                                .trim()
                            _partialTranscript.value = spoken
                            _amplitude.value = 0f
                            if (spoken.isNotBlank()) {
                                _voiceState.value = VoiceState.THINKING
                                _emotion.value = AssistantEmotion.THINKING
                                onFinalResultCallback?.invoke(spoken)
                            } else {
                                _voiceState.value = VoiceState.IDLE
                                _emotion.value = AssistantEmotion.NEUTRAL
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                .orEmpty()
                            if (partial.isNotBlank()) {
                                _partialTranscript.value = partial
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "SpeechRecognizer start failed", e)
                _lastError.value = e.localizedMessage ?: "Failed starting microphone."
                _voiceState.value = VoiceState.IDLE
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _amplitude.value = 0f
            if (_voiceState.value == VoiceState.LISTENING) {
                _voiceState.value = VoiceState.IDLE
                _emotion.value = AssistantEmotion.NEUTRAL
            }
        }
    }

    fun setThinking(thinking: Boolean) {
        if (thinking) {
            _voiceState.value = VoiceState.THINKING
            _emotion.value = AssistantEmotion.THINKING
        } else if (_voiceState.value == VoiceState.THINKING) {
            _voiceState.value = VoiceState.IDLE
            _emotion.value = AssistantEmotion.NEUTRAL
        }
    }

    fun speak(
        rawText: String,
        languageTag: String = "hi-IN",
        preferredVoiceName: String = "",
        rate: Float = 1.0f,
        pitch: Float = 1.08f,
        onFinished: (() -> Unit)? = null,
    ) {
        if (!ttsReady) return
        val cleanText = rawText
            .replace(Regex("```[\\s\\S]*?```"), "Code block generated.")
            .replace(Regex("[*_#`>]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(2400)
        if (cleanText.isBlank()) return

        onSpeechFinishedCallback = onFinished
        mainHandler.post {
            val engine = tts ?: return@post
            val hasDevanagari = cleanText.any { it in '\u0900'..'\u097F' }
            val locale = if (hasDevanagari) {
                Locale.forLanguageTag("hi-IN")
            } else {
                Locale.forLanguageTag(languageTag)
            }
            engine.language = locale

            val selectedVoice = if (preferredVoiceName.isNotBlank()) {
                engine.voices?.firstOrNull { it.name == preferredVoiceName }
            } else {
                engine.voices?.firstOrNull {
                    it.locale.language == locale.language && isLikelyFemaleVoice(it.name)
                }
            }
            if (selectedVoice != null) {
                runCatching { engine.voice = selectedVoice }
            }
            engine.setSpeechRate(rate.coerceIn(0.6f, 1.8f))
            engine.setPitch(pitch.coerceIn(0.6f, 1.6f))
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            stopLipSyncPulse()
            runCatching { tts?.stop() }
            if (_voiceState.value == VoiceState.SPEAKING) {
                _voiceState.value = VoiceState.IDLE
                _emotion.value = AssistantEmotion.NEUTRAL
            }
        }
    }

    private fun startLipSyncPulse() {
        stopLipSyncPulse()
        var phase = 0f
        val runnable = object : Runnable {
            override fun run() {
                if (_voiceState.value != VoiceState.SPEAKING) {
                    _amplitude.value = 0f
                    return
                }
                phase += 0.45f
                val wave = (kotlin.math.sin(phase.toDouble()) * 0.35 +
                    kotlin.math.sin((phase * 2.3f).toDouble()) * 0.25 + 0.48)
                    .toFloat()
                    .coerceIn(0.15f, 1f)
                _amplitude.value = wave
                mainHandler.postDelayed(this, 65L)
            }
        }
        lipSyncRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun stopLipSyncPulse() {
        lipSyncRunnable?.let { mainHandler.removeCallbacks(it) }
        lipSyncRunnable = null
        _amplitude.value = 0f
    }

    fun release() {
        stopLipSyncPulse()
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching { tts?.stop(); tts?.shutdown() }
            tts = null
        }
    }

    companion object {
        private const val TAG = "VoiceEngine"
    }
}
