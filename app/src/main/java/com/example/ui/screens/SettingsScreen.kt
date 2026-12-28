package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ConnectionTestResult
import com.example.data.local.AiProvider
import com.example.data.local.AppSettings
import com.example.data.local.AvatarStyle
import com.example.data.local.SecureKeyVault
import com.example.service.BhavishyaForegroundService
import com.example.system.PermissionManager
import com.example.ui.CloudSyncUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBhavishyaColors
import com.example.voice.DeviceVoiceOption

@Composable
fun SettingsScreen(
    settings: AppSettings,
    cloudSyncState: CloudSyncUiState,
    voices: List<DeviceVoiceOption>,
    connectionTests: Map<AiProvider, ConnectionTestResult>,
    testingProvider: AiProvider?,
    isServiceRunning: Boolean,
    openAiMasked: String,
    claudeMasked: String,
    novaMasked: String,
    onBack: () -> Unit,
    onSyncProfileNow: () -> Unit,
    onSignOut: () -> Unit,
    onSaveUserName: (String) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetAvatarStyle: (AvatarStyle) -> Unit,
    onSetFloatingOrb: (Boolean) -> Unit,
    onToggleSystemOverlay: (Boolean) -> Unit,
    onSetProvider: (AiProvider) -> Unit,
    onSetGeminiModel: (String) -> Unit,
    onSetAutoFallback: (Boolean) -> Unit,
    onSaveApiKey: (String, String) -> Unit,
    onSaveNovaConfig: (String, String) -> Unit,
    onTestProvider: (AiProvider) -> Unit,
    onSetVoiceName: (String) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onSetBootStartup: (Boolean) -> Unit,
    onPreviewVoice: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalBhavishyaColors.current

    var userNameInput by remember(settings.userName) { mutableStateOf(settings.userName) }
    var openAiInput by remember { mutableStateOf("") }
    var claudeInput by remember { mutableStateOf("") }
    var novaUrl by remember(settings.novaFlowEndpoint) { mutableStateOf(settings.novaFlowEndpoint) }
    var novaModel by remember(settings.novaFlowModel) { mutableStateOf(settings.novaFlowModel) }
    var novaKeyInput by remember { mutableStateOf("") }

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
                    Column {
                        Text("API Brain & App Settings", style = MaterialTheme.typography.headlineMedium)
                        Text("Firebase AI Logic, Keystore Vault, Orb/Avatar & Voice", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Google Account & Firebase Cloud Sync
            item {
                GlassCard(borderColor = ext.tealGlow.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = ext.tealGlow)
                            Text("Google Account & Cloud Sync", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        StatusPill(
                            label = if (cloudSyncState.isSyncing) "Syncing" else if (cloudSyncState.isConnected) "Connected" else "Ready",
                            dotColor = if (cloudSyncState.isConnected) ext.success else ext.warning,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = cloudSyncState.userEmail?.let { "Signed in as $it" }
                            ?: "Signed in with Google • Synced memories: ${cloudSyncState.syncedMemoryCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!cloudSyncState.lastError.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = cloudSyncState.lastError,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.danger,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onSyncProfileNow,
                            enabled = !cloudSyncState.isSyncing,
                            modifier = Modifier.testTag("sync_profile_button"),
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Profile Now")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }

            // Profile & Theme
            item {
                GlassCard {
                    Text("Profile & Appearance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = userNameInput, onValueChange = { userNameInput = it }, label = { Text("Your Name") }, modifier = Modifier.weight(1f), singleLine = true)
                        Button(onClick = { onSaveUserName(userNameInput) }) { Text("Save") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dark Quantum Obsidian Theme", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.darkTheme, onCheckedChange = onSetDarkTheme)
                    }
                }
            }

            // Avatar / Nova Flow 3D Glowing Orb & Floating Settings
            item {
                GlassCard(borderColor = ext.violetGlow.copy(alpha = 0.4f)) {
                    Text("Presence & Floating Assistant", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Choose Anime Avatar or Nova Flow 3D Glowing Orb. Keep main chat clean & normal.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.avatarStyle == style,
                                onClick = { onSetAvatarStyle(style) },
                                label = { Text(style.displayName) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("In-App Movable Floating Orb/Avatar", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.floatingOrbEnabled, onCheckedChange = onSetFloatingOrb, modifier = Modifier.testTag("floating_orb_toggle"))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("System Overlay Over Other Apps", style = MaterialTheme.typography.bodyMedium)
                            Text("Requires Display Over Other Apps permission", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.systemOverlayEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !PermissionManager.canDrawOverlays(context)) {
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } else {
                                    onToggleSystemOverlay(enable)
                                }
                            },
                        )
                    }
                }
            }

            // AI Brain & Provider Switching
            item {
                GlassCard(borderColor = ext.cyanGlow.copy(alpha = 0.45f)) {
                    Text("AI Brain & Provider Dashboard", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = settings.activeProvider == provider,
                                onClick = { onSetProvider(provider) },
                                label = { Text(provider.displayName.substringBefore(" ")) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Gemini Model (Firebase AI Logic — App Check Active)", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.5-flash-lite").forEach { m ->
                            FilterChip(selected = settings.geminiModel == m, onClick = { onSetGeminiModel(m) }, label = { Text(m) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-fallback to Gemini if provider fails", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.autoFallbackEnabled, onCheckedChange = onSetAutoFallback)
                    }
                    Spacer(Modifier.height(8.dp))
                    // Status test button for each provider
                    AiProvider.entries.forEach { provider ->
                        val res = connectionTests[provider]
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.displayName, style = MaterialTheme.typography.labelLarge)
                                if (res != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(
                                            if (res.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (res.success) ext.success else ext.danger,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text("${res.message} (${res.latencyMs}ms)", style = MaterialTheme.typography.bodySmall, color = if (res.success) ext.success else ext.danger)
                                    }
                                } else {
                                    Text(provider.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            OutlinedButton(
                                onClick = { onTestProvider(provider) },
                                enabled = testingProvider == null,
                            ) {
                                if (testingProvider == provider) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test")
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            // Hardware-Backed Android Keystore API Vault
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = ext.warning)
                        Spacer(Modifier.width(8.dp))
                        Text("Optional Third-Party API Vault", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Text("Encrypted with Android Keystore AES-256-GCM. Gemini needs NO key here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = openAiInput,
                        onValueChange = { openAiInput = it },
                        label = { Text("OpenAI Key ($openAiMasked)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(onClick = { onSaveApiKey(SecureKeyVault.SLOT_OPENAI_KEY, openAiInput); openAiInput = "" }, enabled = openAiInput.isNotBlank()) { Text("Save OpenAI Key") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = claudeInput,
                        onValueChange = { claudeInput = it },
                        label = { Text("Claude Key ($claudeMasked)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(onClick = { onSaveApiKey(SecureKeyVault.SLOT_CLAUDE_KEY, claudeInput); claudeInput = "" }, enabled = claudeInput.isNotBlank()) { Text("Save Claude Key") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = novaUrl, onValueChange = { novaUrl = it }, label = { Text("Nova Flow Endpoint URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = novaModel, onValueChange = { novaModel = it }, label = { Text("Nova Flow Model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = novaKeyInput,
                        onValueChange = { novaKeyInput = it },
                        label = { Text("Nova Flow Key ($novaMasked)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(onClick = {
                        onSaveNovaConfig(novaUrl, novaModel)
                        if (novaKeyInput.isNotBlank()) {
                            onSaveApiKey(SecureKeyVault.SLOT_NOVA_KEY, novaKeyInput)
                            novaKeyInput = ""
                        }
                    }) { Text("Save Nova Flow Config") }
                }
            }

            // Natural Voice Settings
            item {
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Natural Hindi & English Voice", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        OutlinedButton(onClick = onPreviewVoice) { Text("Test Voice") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-speak AI replies", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.autoSpeakReplies, onCheckedChange = onSetAutoSpeak)
                    }
                    Spacer(Modifier.height(6.dp))
                    if (voices.isEmpty()) {
                        Text("Device TTS voices will appear once the speech engine initializes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        voices.take(8).forEach { v ->
                            FilterChip(
                                selected = settings.preferredVoiceName == v.name,
                                onClick = { onSetVoiceName(v.name) },
                                label = { Text(v.label) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Background Service & Android 16 / RMX5056
            item {
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Background Foreground Service", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            StatusPill(if (isServiceRunning) "Running" else "Stopped", if (isServiceRunning) ext.success else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = isServiceRunning, onCheckedChange = onToggleBackgroundService)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Boot-time startup reminder", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.bootStartupEnabled, onCheckedChange = onSetBootStartup)
                    }
                }
            }

            // Beginner Hindi APK & Android 16 Guide
            item {
                GlassCard(borderColor = ext.tealGlow.copy(alpha = 0.4f)) {
                    Text("सरल हिंदी गाइड (Android 16 & Realme RMX5056)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ext.tealGlow)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = """
                        1. Gemini AI बिना किसी API Key के Firebase AI Logic से जुड़ा है।
                        2. OpenAI या Claude इस्तेमाल करने के लिए ऊपर API Vault में अपनी Key सेव करें।
                        3. Floating Orb को ON/OFF करने के लिए ऊपर 'Presence' सेक्शन का इस्तेमाल करें।
                        4. Realme RMX5056 / Android 16 में बेहतर बैकग्राउंड काम के लिए Battery Settings में 'Unrestricted' चुनें।
                        5. Paytm Smart Detection के लिए Notification Access चालू करें — किसी भी स्क्रीनशॉट को सीधे पेमेंट प्रूफ न मानें।
                        6. APK बनाने के लिए: Export ZIP / GitHub → Android Studio या `./gradlew assembleDebug`।
                        """.trimIndent(),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
