package com.example.ai

sealed interface AssistantAction {
    data class OpenApp(val appName: String, val packageName: String) : AssistantAction
    data class PlayMusic(val query: String) : AssistantAction
    data class WebSearch(val query: String) : AssistantAction
    data class OpenUrl(val url: String) : AssistantAction
    data class PrepareCall(val target: String) : AssistantAction
    data class PrepareSms(val target: String, val body: String) : AssistantAction
    data class ToggleFlashlight(val enable: Boolean) : AssistantAction
    data class AdjustVolume(val direction: Int) : AssistantAction // +1 up, -1 down, 0 mute
    data class OpenPaytm(val recipient: String = "", val amount: String = "") : AssistantAction
    data object OpenSettings : AssistantAction
}

/**
 * Parses bilingual Hindi & English voice/chat commands into safe, explicit
 * Android actions that either execute harmless controls or require confirmation.
 */
object CommandActionParser {
    fun parse(rawInput: String): AssistantAction? {
        val text = rawInput.trim()
        val lower = text.lowercase()

        // Music commands (Hindi + English)
        if (lower.contains("गाना चला") || lower.contains("music chal") ||
            lower.contains("play song") || lower.contains("play music") ||
            lower.contains("पसंदीदा गाना") || lower.contains("favorite song")
        ) {
            val cleaned = text
                .replace(Regex("(?i)(bhavishya|nova|please|play song|play music|गाना चला दो|मेरा पसंदीदा गाना चला दो|चला दो|बजाओ)"), "")
                .trim()
            return AssistantAction.PlayMusic(cleaned.ifEmpty { "trending hindi songs" })
        }

        // App launching
        when {
            lower.contains("open whatsapp") || lower.contains("व्हाट्सएप खोल") ->
                return AssistantAction.OpenApp("WhatsApp", "com.whatsapp")
            lower.contains("open instagram") || lower.contains("इंस्टाग्राम खोल") ->
                return AssistantAction.OpenApp("Instagram", "com.instagram.android")
            lower.contains("open youtube") || lower.contains("यूट्यूब खोल") ->
                return AssistantAction.OpenApp("YouTube", "com.google.android.youtube")
            lower.contains("open paytm") || lower.contains("पेटीएम खोल") -> {
                val amount = Regex("\\d+(?:\\.\\d{1,2})?").find(text)?.value.orEmpty()
                return AssistantAction.OpenPaytm(amount = amount)
            }
            lower.contains("open chrome") || lower.contains("क्रोम खोल") ->
                return AssistantAction.OpenApp("Chrome", "com.android.chrome")
            lower.contains("open spotify") || lower.contains("स्पॉटिफ़ाई खोल") ->
                return AssistantAction.OpenApp("Spotify", "com.spotify.music")
            lower.contains("open settings") || lower.contains("सेटिंग्स खोल") ->
                return AssistantAction.OpenSettings
        }

        // Flashlight
        if (lower.contains("flashlight on") || lower.contains("torch on") || lower.contains("टॉर्च चालू") || lower.contains("फ्लैशलाइट चालू")) {
            return AssistantAction.ToggleFlashlight(true)
        }
        if (lower.contains("flashlight off") || lower.contains("torch off") || lower.contains("टॉर्च बंद") || lower.contains("फ्लैशलाइट बंद")) {
            return AssistantAction.ToggleFlashlight(false)
        }

        // Volume
        if (lower.contains("volume up") || lower.contains("आवाज बढ़ा") || lower.contains("आवाज़ बढ़ा")) {
            return AssistantAction.AdjustVolume(+1)
        }
        if (lower.contains("volume down") || lower.contains("आवाज कम") || lower.contains("आवाज़ कम")) {
            return AssistantAction.AdjustVolume(-1)
        }
        if (lower.contains("mute") || lower.contains("साइलेंट") || lower.contains("म्यूट")) {
            return AssistantAction.AdjustVolume(0)
        }

        // Call preparation (requires explicit confirmation UI)
        val callMatch = Regex("(?i)(?:call|कॉल करो|फ़ोन लगाओ|फोन लगाओ)\\s+(.+)").find(text)
        if (callMatch != null) {
            return AssistantAction.PrepareCall(callMatch.groupValues[1].trim())
        }

        // SMS preparation (requires explicit confirmation UI)
        val smsMatch = Regex("(?i)(?:send sms to|sms|message)\\s+([^:]+)(?::\\s*(.+))?").find(text)
        if (smsMatch != null && (lower.contains("sms") || lower.contains("send message"))) {
            return AssistantAction.PrepareSms(
                target = smsMatch.groupValues[1].trim(),
                body = smsMatch.groupValues.getOrNull(2)?.trim().orEmpty()
            )
        }

        // URL or Chrome search
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return AssistantAction.OpenUrl(text)
        }
        val searchMatch = Regex("(?i)(?:search google for|search for|google|खोजो|सर्च करो)\\s+(.+)").find(text)
        if (searchMatch != null) {
            return AssistantAction.WebSearch(searchMatch.groupValues[1].trim())
        }

        return null
    }
}
