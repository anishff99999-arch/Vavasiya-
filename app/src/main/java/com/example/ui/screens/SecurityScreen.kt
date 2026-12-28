package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.SecurityEventEntity
import com.example.system.BiometricSecurityManager
import com.example.system.PermissionManager
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBhavishyaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecurityScreen(
    settings: AppSettings,
    ownerUnlocked: Boolean,
    motionDelta: Float,
    events: List<SecurityEventEntity>,
    onAuthResult: (Boolean, String) -> Unit,
    onToggleAntiTheft: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onShowToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalBhavishyaColors.current
    var permRefreshTick by remember { mutableIntStateOf(0) }
    val permList = remember(permRefreshTick) { PermissionManager.snapshot(context) }
    val bioAvail = remember { BiometricSecurityManager.checkAvailability(context) }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permRefreshTick++
        onShowToast("Permissions refreshed")
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text("Security Centre", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Owner Biometric Authentication, Anti-Theft & Permission Manager",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Face / Biometric Owner Authentication Card
            item {
                GlassCard(borderColor = if (ownerUnlocked) ext.success.copy(alpha = 0.55f) else ext.cyanGlow.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (ownerUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = "Owner auth status",
                            tint = if (ownerUnlocked) ext.success else ext.cyanGlow,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Owner Face / Biometric Auth", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(bioAvail.statusLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(if (ownerUnlocked) "Verified" else "Protected", if (ownerUnlocked) ext.success else ext.warning)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.disclaimer_lockscreen),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Require auth for sensitive settings", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.biometricLockEnabled, onCheckedChange = onToggleBiometricLock)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val activity = context as? FragmentActivity
                            if (activity != null && bioAvail.canAuthenticate) {
                                BiometricSecurityManager.authenticateOwner(
                                    activity = activity,
                                    onSuccess = {
                                        onAuthResult(true, "Owner verified via BiometricPrompt.")
                                        onShowToast("Owner verified successfully")
                                    },
                                    onFailure = { msg ->
                                        onAuthResult(false, "Auth failed: $msg")
                                        onShowToast(msg)
                                    },
                                )
                            } else {
                                onShowToast("Enroll Face/Fingerprint or Device Lock in Android Settings first.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("verify_owner_button"),
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Verify Owner Now")
                    }
                }
            }

            // Anti-Theft Movement Monitor (NO touch-based alarm)
            item {
                GlassCard(borderColor = if (settings.antiTheftArmed) ext.danger.copy(alpha = 0.55f) else ext.glassBorder) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anti-Theft Movement Mode", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = "Monitors accelerometer motion only — zero false touch alarms.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.antiTheftArmed,
                            onCheckedChange = onToggleAntiTheft,
                            modifier = Modifier.testTag("anti_theft_switch"),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Live Motion Δ: ${"%.2f".format(motionDelta)} m/s²", style = MaterialTheme.typography.labelMedium, color = ext.cyanGlow)
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (motionDelta / 12f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (motionDelta > 6f) ext.danger else ext.cyanGlow,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Sensitivity: ${(settings.movementSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = settings.movementSensitivity, onValueChange = onSensitivityChange, valueRange = 0.2f..1.0f)
                }
            }

            // Advanced Permission Manager
            item {
                SectionHeader(
                    title = "Advanced Permission Manager",
                    subtitle = "Checks granted permissions & requests only missing ones",
                    trailing = {
                        OutlinedButton(onClick = { permRefreshTick++ }) { Text("Refresh") }
                    },
                )
            }

            items(permList, key = { it.id }) { item ->
                Surface(shape = RoundedCornerShape(16.dp), color = ext.glassFill) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (item.granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = item.title,
                            tint = if (item.granted) ext.success else ext.warning,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!item.granted) {
                            OutlinedButton(
                                onClick = {
                                    when (item.id) {
                                        "mic" -> multiPermLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                        "camera" -> multiPermLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                                        "notif" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            multiPermLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                                        }
                                        "listener" -> context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        "overlay" -> context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        "battery" -> context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        "biometric" -> context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                }
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            // Recent Security Events
            item {
                SectionHeader(title = "Security Log", subtitle = "Recent authentication & motion alerts")
            }
            if (events.isEmpty()) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = ext.success)
                            Spacer(Modifier.width(8.dp))
                            Text("All clear — no suspicious events logged.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                items(events.take(15), key = { it.id }) { ev ->
                    val sdf = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                    Surface(shape = RoundedCornerShape(12.dp), color = ext.glassFill) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.eventType, style = MaterialTheme.typography.labelMedium, color = if (ev.severity == "WARNING" || ev.severity == "CRITICAL") ext.danger else ext.cyanGlow)
                                Text(ev.description, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(sdf.format(Date(ev.timestamp)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
