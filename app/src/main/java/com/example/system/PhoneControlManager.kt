package com.example.system

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class PhoneControlManager(private val context: Context) {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    var isTorchOn: Boolean = false
        private set

    fun openAppByPackage(packageName: String, fallbackUrl: String? = null): String {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                "Opened successfully."
            } else if (fallbackUrl != null) {
                openUrlInChrome(fallbackUrl)
            } else {
                "App is not installed on this device."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed opening $packageName", e)
            "Could not launch app: ${e.localizedMessage}"
        }
    }

    fun openWhatsApp(): String = openAppByPackage("com.whatsapp", "https://web.whatsapp.com")
    fun openInstagram(): String = openAppByPackage("com.instagram.android", "https://www.instagram.com")
    fun openYouTube(): String = openAppByPackage("com.google.android.youtube", "https://m.youtube.com")
    fun openPaytm(): String = openAppByPackage("net.one97.paytm", "https://paytm.com")
    fun openSpotify(): String = openAppByPackage("com.spotify.music", "https://open.spotify.com")

    fun searchYouTube(query: String): String {
        val encoded = URLEncoder.encode(query, "UTF-8")
        return try {
            val intent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra("query", query)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                "Searching YouTube for \"$query\"."
            } else {
                openUrlInChrome("https://m.youtube.com/results?search_query=$encoded")
            }
        } catch (e: Exception) {
            openUrlInChrome("https://m.youtube.com/results?search_query=$encoded")
        }
    }

    fun openUrlInChrome(rawUrl: String): String {
        val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                setPackage("com.android.chrome")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
            "Opened $normalized"
        } catch (e: Exception) {
            Log.e(TAG, "Failed opening URL $normalized", e)
            "Unable to open browser: ${e.localizedMessage}"
        }
    }

    fun searchWeb(query: String): String {
        val encoded = URLEncoder.encode(query, "UTF-8")
        return openUrlInChrome("https://www.google.com/search?q=$encoded")
    }

    /**
     * Safe zero-permission dialer preparation. The user confirms and places the call.
     */
    fun prepareDialCall(target: String): String {
        return try {
            val clean = target.filter { it.isDigit() || it == '+' }
            val uri = if (clean.isNotEmpty()) Uri.parse("tel:$clean") else Uri.parse("tel:")
            val intent = Intent(Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened dialer for $target."
        } catch (e: Exception) {
            "Could not open dialer: ${e.localizedMessage}"
        }
    }

    /**
     * Safe zero-permission SMS draft preparation. The user taps send inside their SMS app.
     */
    fun prepareSms(phoneOrName: String, body: String): String {
        return try {
            val clean = phoneOrName.filter { it.isDigit() || it == '+' }
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Prepared SMS draft."
        } catch (e: Exception) {
            "Could not open SMS app: ${e.localizedMessage}"
        }
    }

    /**
     * Prepares a UPI payment intent for explicit user review and personal UPI PIN entry.
     * NEVER authorizes payments autonomously.
     */
    fun openUpiPaymentReview(upiId: String, recipientName: String, amount: String, note: String): String {
        return try {
            val builder = Uri.Builder()
                .scheme("upi")
                .authority("pay")
            if (upiId.isNotBlank()) builder.appendQueryParameter("pa", upiId.trim())
            if (recipientName.isNotBlank()) builder.appendQueryParameter("pn", recipientName.trim())
            if (amount.isNotBlank()) builder.appendQueryParameter("am", amount.trim())
            builder.appendQueryParameter("cu", "INR")
            if (note.isNotBlank()) builder.appendQueryParameter("tn", note.trim())

            val intent = Intent(Intent.ACTION_VIEW, builder.build()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Complete Payment in UPI App").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            "Opened UPI app for your personal review & PIN entry."
        } catch (e: Exception) {
            openPaytm()
            "No UPI intent handler matched; opened Paytm directly."
        }
    }

    fun toggleFlashlight(enable: Boolean): String {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) {
                "No camera flash available on this device."
            } else {
                cm.setTorchMode(cameraId, enable)
                isTorchOn = enable
                if (enable) "Flashlight turned ON." else "Flashlight turned OFF."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Flashlight error", e)
            "Could not toggle flashlight: ${e.localizedMessage}"
        }
    }

    fun adjustVolume(direction: Int): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return try {
            when {
                direction > 0 -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    "Volume raised."
                }
                direction < 0 -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    "Volume lowered."
                }
                else -> {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)
                    "Audio mute toggled."
                }
            }
        } catch (e: Exception) {
            "Volume control restricted: ${e.localizedMessage}"
        }
    }

    fun setMediaVolumePercent(percent: Float) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = (max * percent.coerceIn(0f, 1f)).toInt()
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun getMediaVolumePercent(): Float {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return cur.toFloat() / max.toFloat()
    }

    fun sendMediaKey(keyCode: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    fun openDeviceSettings(action: String = Settings.ACTION_SETTINGS) {
        runCatching {
            context.startActivity(Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    suspend fun fetchWebpageReadableText(rawUrl: String): String = withContext(Dispatchers.IO) {
        val url = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl.trim()
        } else {
            "https://${rawUrl.trim()}"
        }
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 BhavishyaAI/1.0")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} fetching webpage.")
            val html = resp.body?.string().orEmpty()
            html
                .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
                .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("&nbsp;|&amp;|&lt;|&gt;"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(8000)
        }
    }

    companion object {
        private const val TAG = "PhoneControlManager"
    }
}
