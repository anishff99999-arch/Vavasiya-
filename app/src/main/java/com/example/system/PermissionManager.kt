package com.example.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

data class PermissionStatusItem(
    val id: String,
    val title: String,
    val description: String,
    val granted: Boolean,
    val isSpecialSettings: Boolean = false,
)

object PermissionManager {
    fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            .orEmpty()
        return flat.contains(context.packageName)
    }

    fun canDrawOverlays(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun snapshot(context: Context): List<PermissionStatusItem> = buildList {
        add(
            PermissionStatusItem(
                id = "mic",
                title = "Microphone (Voice Input)",
                description = "Required for natural Hindi & English voice conversation.",
                granted = isGranted(context, Manifest.permission.RECORD_AUDIO),
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(
                PermissionStatusItem(
                    id = "notif",
                    title = "Notifications",
                    description = "Shows background assistant, music controls, and alerts.",
                    granted = isGranted(context, Manifest.permission.POST_NOTIFICATIONS),
                )
            )
        }
        add(
            PermissionStatusItem(
                id = "camera",
                title = "Camera (Flashlight / Future Vision)",
                description = "Used only when activating flashlight or camera features.",
                granted = isGranted(context, Manifest.permission.CAMERA),
            )
        )
        add(
            PermissionStatusItem(
                id = "listener",
                title = "Notification Access (Paytm Smart Detection)",
                description = "Reads supported Paytm/UPI notifications to flag payments.",
                granted = isNotificationListenerEnabled(context),
                isSpecialSettings = true,
            )
        )
        add(
            PermissionStatusItem(
                id = "overlay",
                title = "Floating Window Overlay (Optional)",
                description = "Lets the movable orb/avatar float over other apps.",
                granted = canDrawOverlays(context),
                isSpecialSettings = true,
            )
        )
        add(
            PermissionStatusItem(
                id = "battery",
                title = "Battery Optimization Exemption",
                description = "Helps Android 16 / Realme keep background assistant responsive.",
                granted = isIgnoringBatteryOptimizations(context),
                isSpecialSettings = true,
            )
        )
        add(
            PermissionStatusItem(
                id = "biometric",
                title = "Owner Biometric Authentication",
                description = BiometricSecurityManager.checkAvailability(context).statusLabel,
                granted = BiometricSecurityManager.checkAvailability(context).canAuthenticate,
                isSpecialSettings = true,
            )
        )
    }
}
