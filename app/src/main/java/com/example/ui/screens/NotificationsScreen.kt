package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.NotificationLogEntity
import com.example.system.PermissionManager
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBhavishyaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsScreen(
    settings: AppSettings,
    logs: List<NotificationLogEntity>,
    summary: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSummarize: () -> Unit,
    onSpeakSummary: (String) -> Unit,
    onToggleAnnounce: (Boolean) -> Unit,
    onClearLogs: () -> Unit,
    onPrepareReplyShare: (String) -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalBhavishyaColors.current
    val enabled = remember { PermissionManager.isNotificationListenerEnabled(context) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.desc_back))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notification Assistant", style = MaterialTheme.typography.headlineMedium)
                        StatusPill(if (enabled) "Listener Active" else "Access Off", if (enabled) ext.success else ext.warning)
                    }
                    IconButton(onClick = onClearLogs) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear logs")
                    }
                }
            }

            item {
                GlassCard {
                    if (!enabled) {
                        Text("Grant Notification Access so Bhavishya AI can summarize important alerts and detect Paytm payments.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }) {
                            Text("Grant Notification Access")
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Announce important alerts aloud", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.announceNotifications, onCheckedChange = onToggleAnnounce)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onSummarize, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("AI Summarize Notifications")
                        }
                    }
                }
            }

            if (summary.isNotBlank()) {
                item {
                    GlassCard(borderColor = ext.tealGlow.copy(alpha = 0.45f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Priority Digest", style = MaterialTheme.typography.titleMedium, color = ext.tealGlow)
                            IconButton(onClick = { onSpeakSummary(summary) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak digest", tint = ext.tealGlow)
                            }
                        }
                        Text(summary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            items(logs, key = { it.id }) { n ->
                val sdf = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                Surface(shape = RoundedCornerShape(14.dp), color = ext.glassFill) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(n.appLabel, style = MaterialTheme.typography.labelMedium, color = if (n.isImportant) ext.cyanGlow else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(sdf.format(Date(n.timestamp)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        }
                        OutlinedButton(onClick = { onPrepareReplyShare("Reply to ${n.title}: ") }) {
                            Text("Reply")
                        }
                    }
                }
            }
        }
    }
}
