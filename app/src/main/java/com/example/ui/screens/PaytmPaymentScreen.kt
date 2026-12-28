package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PaytmTransactionEntity
import com.example.system.PermissionManager
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBhavishyaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PaytmPaymentScreen(
    transactions: List<PaytmTransactionEntity>,
    screenshotAnalysis: String,
    screenshotBusy: Boolean,
    onBack: () -> Unit,
    onAnalyzeScreenshot: (Bitmap) -> Unit,
    onPrepareUpiPayment: (String, String, String, String) -> Unit,
    onDeleteTx: (Long) -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalBhavishyaColors.current
    val listenerEnabled = remember { PermissionManager.isNotificationListenerEnabled(context) }

    var upiId by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onAnalyzeScreenshot(bmp)
            }
        }
    }

    val receivedCount = transactions.count { it.direction == "RECEIVED" }
    val flaggedCount = transactions.count { it.status == "SUSPICIOUS" || it.status == "FAILED" }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.desc_back))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Paytm Smart Detection", style = MaterialTheme.typography.headlineMedium)
                        StatusPill(
                            label = if (listenerEnabled) "Notification Listener Active" else "Enable Notification Access",
                            dotColor = if (listenerEnabled) ext.success else ext.warning,
                        )
                    }
                }
            }

            // Safety Warning Card
            item {
                GlassCard(borderColor = ext.warning.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.warning)
                        Spacer(Modifier.width(8.dp))
                        Text("Verification Policy", style = MaterialTheme.typography.titleSmall, color = ext.warning)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.disclaimer_payment), style = MaterialTheme.typography.bodySmall)
                    if (!listenerEnabled) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }) {
                            Text("Enable Notification Access")
                        }
                    }
                }
            }

            // KPI Summary
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(modifier = Modifier.weight(1f), borderColor = ext.cyanGlow.copy(alpha = 0.3f)) {
                        Text("Logged", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${transactions.size}", style = MaterialTheme.typography.headlineMedium, color = ext.cyanGlow)
                    }
                    GlassCard(modifier = Modifier.weight(1f), borderColor = ext.success.copy(alpha = 0.3f)) {
                        Text("Received", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$receivedCount", style = MaterialTheme.typography.headlineMedium, color = ext.success)
                    }
                    GlassCard(modifier = Modifier.weight(1f), borderColor = ext.danger.copy(alpha = 0.3f)) {
                        Text("Flagged", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$flaggedCount", style = MaterialTheme.typography.headlineMedium, color = ext.danger)
                    }
                }
            }

            // Screenshot Fraud Risk Analyzer (Zero-permission Photo Picker)
            item {
                GlassCard(borderColor = ext.violetGlow.copy(alpha = 0.4f)) {
                    Text("Screenshot Consistency Check (AI)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Pick a payment screenshot to scan for editing/UTR red flags with Gemini Vision.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !screenshotBusy,
                        modifier = Modifier.fillMaxWidth().testTag("analyze_screenshot_button"),
                    ) {
                        if (screenshotBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Select Screenshot to Analyze")
                        }
                    }
                    if (screenshotAnalysis.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(screenshotAnalysis, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Smart Payment Preparation Helper (Explicit user review & UPI PIN)
            item {
                GlassCard {
                    Text("Smart Payment Assistant", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Prepares payment details and opens Paytm/UPI app. You personally verify and enter your UPI PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient Name") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID (optional)") }, modifier = Modifier.weight(1.3f))
                        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("₹ Amount") }, modifier = Modifier.weight(0.7f))
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onPrepareUpiPayment(upiId, recipient, amount, note) },
                        modifier = Modifier.fillMaxWidth().testTag("prepare_upi_button"),
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Review in Paytm / UPI App")
                    }
                }
            }

            item {
                SectionHeader(title = "Detected Payment Logs", subtitle = "Parsed locally from official Paytm/UPI notifications")
            }

            if (transactions.isEmpty()) {
                item {
                    GlassCard {
                        Text(
                            text = "No payment notifications logged yet. Once Notification Access is enabled, incoming Paytm, PhonePe, GPay, and BHIM alerts appear here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    val sdf = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                    val statusColor = when (tx.status) {
                        "SUSPICIOUS", "FAILED" -> ext.danger
                        "PENDING" -> ext.warning
                        else -> ext.success
                    }
                    GlassCard(borderColor = statusColor.copy(alpha = 0.35f)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tx.amount, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = statusColor)
                                    StatusPill("${tx.direction} • ${tx.status}", statusColor)
                                }
                                Text("${tx.sourceApp} • ${tx.counterparty}", style = MaterialTheme.typography.bodyMedium)
                                if (tx.upiRef.isNotBlank()) {
                                    Text("UTR: ${tx.upiRef}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = ext.cyanGlow)
                                }
                                Text(tx.riskNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(sdf.format(Date(tx.timestamp)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteTx(tx.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete log")
                            }
                        }
                    }
                }
            }
        }
    }
}
