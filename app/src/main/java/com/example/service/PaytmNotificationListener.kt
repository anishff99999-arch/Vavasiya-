package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.local.BhavishyaDatabase
import com.example.data.local.NotificationLogEntity
import com.example.data.local.PaytmTransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * NotificationListenerService for Paytm Smart Detection & Notification Assistant.
 * Parses incoming payment notifications from official UPI/Paytm packages and flags
 * suspicious phishing/spoof indicators without ever trusting unverified screenshots.
 */
class PaytmNotificationListener : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        val pkg = posted.packageName ?: return
        if (pkg == packageName) return

        val extras = posted.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        if (title.isBlank() && text.isBlank()) return

        val db = BhavishyaDatabase.getInstance(applicationContext)
        val combined = "$title $text"
        val isPaymentPkg = pkg in PAYMENT_PACKAGES
        val hasPaymentKeyword = PAYMENT_KEYWORD_REGEX.containsMatchIn(combined)

        serviceScope.launch {
            try {
                // Save supported notifications for Notification Assistant
                val appLabel = resolveFriendlyAppLabel(pkg)
                val isImportant = isPaymentPkg || hasPaymentKeyword ||
                    pkg in MESSAGING_PACKAGES ||
                    combined.contains("urgent", ignoreCase = true) ||
                    combined.contains("otp", ignoreCase = true)
                db.notificationDao().insertNotification(
                    NotificationLogEntity(
                        packageName = pkg,
                        appLabel = appLabel,
                        title = title.take(120),
                        text = text.take(400),
                        isImportant = isImportant,
                    )
                )

                // Smart Paytm / UPI Detection
                if (isPaymentPkg || (hasPaymentKeyword && AMOUNT_REGEX.containsMatchIn(combined))) {
                    val tx = parseTransaction(pkg, appLabel, title, text, isPaymentPkg)
                    db.paytmDao().insertTransaction(tx)
                    if (tx.status == "SUSPICIOUS") {
                        BhavishyaForegroundService.postAlertNotification(
                            applicationContext,
                            BhavishyaForegroundService.CHANNEL_PAYMENTS,
                            "Suspicious Payment Alert",
                            "${tx.amount} from ${tx.counterparty}: ${tx.riskNotes}",
                            id = 3000 + (System.currentTimeMillis() % 500).toInt(),
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling posted notification", e)
            }
        }
    }

    private fun parseTransaction(
        pkg: String,
        appLabel: String,
        title: String,
        text: String,
        isOfficialPkg: Boolean,
    ): PaytmTransactionEntity {
        val full = "$title $text"
        val lower = full.lowercase()
        val amountMatch = AMOUNT_REGEX.find(full)
        val amount = amountMatch?.let { "₹${it.groupValues[1]}" } ?: "Amount N/A"
        val refMatch = UTR_REGEX.find(full)
        val upiRef = refMatch?.groupValues?.get(1).orEmpty()

        val direction = when {
            lower.contains("received") || lower.contains("credited") || lower.contains("sent you") -> "RECEIVED"
            lower.contains("paid") || lower.contains("debited") || lower.contains("sent to") -> "PAID"
            else -> "UNKNOWN"
        }

        val risks = mutableListOf<String>()
        var riskScore = 0
        if (!isOfficialPkg && (lower.contains("paytm") || lower.contains("upi") || lower.contains("gpay"))) {
            riskScore += 55
            risks += "Source package ($pkg) is not an official payment app."
        }
        if (lower.contains("http://") || lower.contains("https://") || lower.contains("bit.ly") || lower.contains("click")) {
            riskScore += 35
            risks += "Contains external link; verify manually inside Paytm."
        }
        if (lower.contains("kyc") || lower.contains("claim") || lower.contains("refund") || lower.contains("pin")) {
            riskScore += 30
            risks += "Suspicious phishing keyword detected."
        }
        if (direction == "RECEIVED" && upiRef.isBlank()) {
            riskScore += 15
            risks += "No UPI/UTR ref visible in notification."
        }

        val status = when {
            riskScore >= 40 -> "SUSPICIOUS"
            lower.contains("fail") || lower.contains("declined") -> "FAILED"
            lower.contains("pending") || lower.contains("processing") -> "PENDING"
            else -> "SUCCESS"
        }

        return PaytmTransactionEntity(
            sourceApp = appLabel,
            direction = direction,
            amount = amount,
            counterparty = title.ifBlank { appLabel }.take(60),
            status = status,
            upiRef = upiRef,
            rawSnippet = text.take(260),
            riskScore = riskScore.coerceAtMost(100),
            riskNotes = if (risks.isEmpty()) "Matched official notification format. Always verify bank statement." else risks.joinToString(" "),
        )
    }

    private fun resolveFriendlyAppLabel(pkg: String): String = when (pkg) {
        "net.one97.paytm" -> "Paytm"
        "com.phonepe.app" -> "PhonePe"
        "com.google.android.apps.nbu.paisa.user" -> "Google Pay"
        "in.org.npci.upiapp" -> "BHIM UPI"
        "com.whatsapp" -> "WhatsApp"
        "com.instagram.android" -> "Instagram"
        "com.google.android.gm" -> "Gmail"
        else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }

    companion object {
        private const val TAG = "PaytmNotifListener"
        private val PAYMENT_PACKAGES = setOf(
            "net.one97.paytm",
            "com.phonepe.app",
            "com.google.android.apps.nbu.paisa.user",
            "in.org.npci.upiapp",
        )
        private val MESSAGING_PACKAGES = setOf(
            "com.whatsapp",
            "com.instagram.android",
            "com.google.android.apps.messaging",
            "com.google.android.gm",
        )
        private val PAYMENT_KEYWORD_REGEX = Regex("(?i)(paytm|upi|credited|debited|received rs|paid rs|₹|inr\\s*\\d)")
        private val AMOUNT_REGEX = Regex("(?i)(?:₹|rs\\.?|inr)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)")
        private val UTR_REGEX = Regex("(?i)(?:utr|ref|txn|id)[:\\s#-]*([0-9]{9,18})")
    }
}
