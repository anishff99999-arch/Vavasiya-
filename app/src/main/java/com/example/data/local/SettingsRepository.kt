package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bhavishyaDataStore by preferencesDataStore(name = "bhavishya_prefs")

enum class AiProvider(val displayName: String, val subtitle: String) {
    GEMINI("Gemini (Firebase AI)", "App Check attested • No API key needed"),
    OPENAI("OpenAI API", "GPT-4o / GPT-4.1 compatible"),
    CLAUDE("Claude API", "Anthropic Messages API"),
    NOVA_FLOW("Nova Flow AI", "Custom OpenAI-compatible endpoint"),
}

enum class AvatarStyle(val displayName: String) {
    ANIME("Anime Avatar"),
    ORB("3D Glowing Orb"),
}

enum class AssistantEmotion {
    NEUTRAL, HAPPY, LISTENING, THINKING, SPEAKING, ALERT
}

data class AppSettings(
    val darkTheme: Boolean = true,
    val avatarStyle: AvatarStyle = AvatarStyle.ANIME,
    val floatingOrbEnabled: Boolean = false,
    val systemOverlayEnabled: Boolean = false,
    val activeProvider: AiProvider = AiProvider.GEMINI,
    val geminiModel: String = "gemini-4-hydrogen",
    val autoFallbackEnabled: Boolean = true,
    val openAiModel: String = "gpt-4o-mini",
    val claudeModel: String = "claude-3-5-sonnet-latest",
    val novaFlowEndpoint: String = "",
    val novaFlowModel: String = "nova-flow-1",
    val languageTag: String = "hi-IN",
    val preferredVoiceName: String = "",
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.08f,
    val autoSpeakReplies: Boolean = true,
    val continuousVoiceMode: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val antiTheftArmed: Boolean = false,
    val movementSensitivity: Float = 0.65f,
    val backgroundServiceEnabled: Boolean = false,
    val bootStartupEnabled: Boolean = false,
    val announceNotifications: Boolean = false,
    val wakeWordHintEnabled: Boolean = false,
    val userName: String = "Friend",
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val AVATAR_STYLE = stringPreferencesKey("avatar_style")
        val FLOATING_ORB = booleanPreferencesKey("floating_orb")
        val SYSTEM_OVERLAY = booleanPreferencesKey("system_overlay")
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val AUTO_FALLBACK = booleanPreferencesKey("auto_fallback")
        val OPENAI_MODEL = stringPreferencesKey("openai_model")
        val CLAUDE_MODEL = stringPreferencesKey("claude_model")
        val NOVA_ENDPOINT = stringPreferencesKey("nova_endpoint")
        val NOVA_MODEL = stringPreferencesKey("nova_model")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val VOICE_NAME = stringPreferencesKey("voice_name")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val ANTI_THEFT_ARMED = booleanPreferencesKey("anti_theft_armed")
        val MOVEMENT_SENSITIVITY = floatPreferencesKey("movement_sensitivity")
        val BG_SERVICE = booleanPreferencesKey("bg_service")
        val BOOT_STARTUP = booleanPreferencesKey("boot_startup")
        val ANNOUNCE_NOTIFS = booleanPreferencesKey("announce_notifs")
        val WAKE_WORD_HINT = booleanPreferencesKey("wake_word_hint")
        val USER_NAME = stringPreferencesKey("user_name")
    }

    val settingsFlow: Flow<AppSettings> = context.bhavishyaDataStore.data.map { p ->
        val provider = runCatching {
            AiProvider.valueOf(p[Keys.ACTIVE_PROVIDER] ?: AiProvider.GEMINI.name)
        }.getOrDefault(AiProvider.GEMINI)
        val avatar = runCatching {
            AvatarStyle.valueOf(p[Keys.AVATAR_STYLE] ?: AvatarStyle.ANIME.name)
        }.getOrDefault(AvatarStyle.ANIME)
        AppSettings(
            darkTheme = p[Keys.DARK_THEME] ?: true,
            avatarStyle = avatar,
            floatingOrbEnabled = p[Keys.FLOATING_ORB] ?: false,
            systemOverlayEnabled = p[Keys.SYSTEM_OVERLAY] ?: false,
            activeProvider = provider,
            geminiModel = p[Keys.GEMINI_MODEL] ?: "gemini-4-hydrogen",
            autoFallbackEnabled = p[Keys.AUTO_FALLBACK] ?: true,
            openAiModel = p[Keys.OPENAI_MODEL] ?: "gpt-4o-mini",
            claudeModel = p[Keys.CLAUDE_MODEL] ?: "claude-3-5-sonnet-latest",
            novaFlowEndpoint = p[Keys.NOVA_ENDPOINT] ?: "",
            novaFlowModel = p[Keys.NOVA_MODEL] ?: "nova-flow-1",
            languageTag = p[Keys.LANGUAGE_TAG] ?: "hi-IN",
            preferredVoiceName = p[Keys.VOICE_NAME] ?: "",
            speechRate = p[Keys.SPEECH_RATE] ?: 1.0f,
            speechPitch = p[Keys.SPEECH_PITCH] ?: 1.08f,
            autoSpeakReplies = p[Keys.AUTO_SPEAK] ?: true,
            continuousVoiceMode = p[Keys.CONTINUOUS_VOICE] ?: false,
            biometricLockEnabled = p[Keys.BIOMETRIC_LOCK] ?: false,
            antiTheftArmed = p[Keys.ANTI_THEFT_ARMED] ?: false,
            movementSensitivity = p[Keys.MOVEMENT_SENSITIVITY] ?: 0.65f,
            backgroundServiceEnabled = p[Keys.BG_SERVICE] ?: false,
            bootStartupEnabled = p[Keys.BOOT_STARTUP] ?: false,
            announceNotifications = p[Keys.ANNOUNCE_NOTIFS] ?: false,
            wakeWordHintEnabled = p[Keys.WAKE_WORD_HINT] ?: false,
            userName = p[Keys.USER_NAME] ?: "Friend",
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.DARK_THEME] = enabled }
    suspend fun setAvatarStyle(style: AvatarStyle) = context.bhavishyaDataStore.edit { it[Keys.AVATAR_STYLE] = style.name }
    suspend fun setFloatingOrb(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.FLOATING_ORB] = enabled }
    suspend fun setSystemOverlay(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.SYSTEM_OVERLAY] = enabled }
    suspend fun setActiveProvider(provider: AiProvider) = context.bhavishyaDataStore.edit { it[Keys.ACTIVE_PROVIDER] = provider.name }
    suspend fun setGeminiModel(model: String) = context.bhavishyaDataStore.edit { it[Keys.GEMINI_MODEL] = model }
    suspend fun setAutoFallback(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.AUTO_FALLBACK] = enabled }
    suspend fun setOpenAiModel(model: String) = context.bhavishyaDataStore.edit { it[Keys.OPENAI_MODEL] = model }
    suspend fun setClaudeModel(model: String) = context.bhavishyaDataStore.edit { it[Keys.CLAUDE_MODEL] = model }
    suspend fun setNovaFlowConfig(endpoint: String, model: String) = context.bhavishyaDataStore.edit {
        it[Keys.NOVA_ENDPOINT] = endpoint.trim()
        it[Keys.NOVA_MODEL] = model.trim().ifEmpty { "nova-flow-1" }
    }
    suspend fun setLanguageTag(tag: String) = context.bhavishyaDataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    suspend fun setVoiceName(name: String) = context.bhavishyaDataStore.edit { it[Keys.VOICE_NAME] = name }
    suspend fun setSpeechRate(rate: Float) = context.bhavishyaDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.8f) }
    suspend fun setSpeechPitch(pitch: Float) = context.bhavishyaDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.6f, 1.6f) }
    suspend fun setAutoSpeak(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    suspend fun setContinuousVoice(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.CONTINUOUS_VOICE] = enabled }
    suspend fun setBiometricLock(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    suspend fun setAntiTheftArmed(armed: Boolean) = context.bhavishyaDataStore.edit { it[Keys.ANTI_THEFT_ARMED] = armed }
    suspend fun setMovementSensitivity(value: Float) = context.bhavishyaDataStore.edit { it[Keys.MOVEMENT_SENSITIVITY] = value.coerceIn(0.2f, 1.0f) }
    suspend fun setBackgroundService(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.BG_SERVICE] = enabled }
    suspend fun setBootStartup(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.BOOT_STARTUP] = enabled }
    suspend fun setAnnounceNotifications(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.ANNOUNCE_NOTIFS] = enabled }
    suspend fun setWakeWordHint(enabled: Boolean) = context.bhavishyaDataStore.edit { it[Keys.WAKE_WORD_HINT] = enabled }
    suspend fun setUserName(name: String) = context.bhavishyaDataStore.edit { it[Keys.USER_NAME] = name.trim().ifEmpty { "Friend" } }
}
