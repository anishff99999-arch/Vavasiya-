package com.example.system

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

data class BiometricAvailability(
    val canAuthenticate: Boolean,
    val statusLabel: String,
)

/**
 * Integrates official Android BiometricPrompt (Face/Fingerprint + Device Credential).
 * Protects sensitive Bhavishya AI features without bypassing Android's lock screen.
 */
object BiometricSecurityManager {
    private const val ALLOWED_AUTH =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(ALLOWED_AUTH)) {
            BiometricManager.BIOMETRIC_SUCCESS ->
                BiometricAvailability(true, "Face / Fingerprint & Device Lock Ready")
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                BiometricAvailability(false, "No biometric sensor detected")
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                BiometricAvailability(false, "Biometric hardware temporarily unavailable")
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                BiometricAvailability(false, "No face/fingerprint or PIN enrolled in Settings")
            else ->
                BiometricAvailability(false, "Authentication status unavailable")
        }
    }

    fun authenticateOwner(
        activity: FragmentActivity,
        title: String = "Bhavishya AI Owner Verification",
        subtitle: String = "Verify face, fingerprint, or device lock to continue",
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onFailure(errString.toString())
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onFailure("Face/biometric did not match. Device stays protected.")
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(ALLOWED_AUTH)
            .build()
        prompt.authenticate(info)
    }
}
