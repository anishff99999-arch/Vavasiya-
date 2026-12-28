package com.example.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AssistantAction
import com.example.data.local.AppSettings
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.system.PermissionManager
import com.example.ui.ChatUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBhavishyaColors
import com.example.voice.VoiceState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    settings: AppSettings,
    chatState: ChatUiState,
    messages: List<ChatMessageEntity>,
    sessionIds: List<String>,
    memories: List<MemoryEntity>,
    voiceState: VoiceState,
    onSendMessage: (String, Bitmap?) -> Unit,
    onStartVoice: ((String) -> Unit) -> Unit,
    onStopVoice: () -> Unit,
    onSpeakText: (String) -> Unit,
    onConfirmAction: () -> Unit,
    onDismissAction: () -> Unit,
    onSelectSession: (String) -> Unit,
    onNewSession: () -> Unit,
    onClearSession: (String) -> Unit,
    onAddMemory: (String, String, String) -> Unit,
    onDeleteMemory: (MemoryEntity) -> Unit,
    onSaveCodeSnippet: (String, String) -> Unit,
    onShowToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ext = LocalBhavishyaColors.current
    val listState = rememberLazyListState()

    var input by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showMemorySheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoice { spoken -> input = spoken; onSendMessage(spoken, attachedBitmap); input = ""; attachedBitmap = null }
        else onShowToast("Microphone permission needed for voice input.")
    }

    val photoPicker = rememberLauncherForActivityResult(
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
                attachedBitmap = bmp
                onShowToast("Image attached for Gemini analysis")
            }
        }
    }

    val sessionMessages = remember(messages, chatState.activeSessionId) {
        messages.filter { it.sessionId == chatState.activeSessionId }.sortedBy { it.timestamp }
    }

    LaunchedEffect(sessionMessages.size, chatState.streamingText.length) {
        if (sessionMessages.isNotEmpty() || chatState.isGenerating) {
            listState.animateScrollToItem((sessionMessages.size + if (chatState.isGenerating) 1 else 0).coerceAtLeast(0))
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Brain Chat",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    StatusPill(
                        label = "${settings.activeProvider.displayName.substringBefore(" ")} • ${settings.geminiModel}",
                        dotColor = ext.cyanGlow,
                    )
                }
                Row {
                    IconButton(onClick = { showMemorySheet = true }, modifier = Modifier.testTag("open_memory_button")) {
                        Icon(Icons.Rounded.Psychology, contentDescription = "Smart memory", tint = ext.violetGlow)
                    }
                    IconButton(onClick = { showHistorySheet = true }, modifier = Modifier.testTag("open_history_button")) {
                        Icon(Icons.Rounded.History, contentDescription = "Chat history", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    IconButton(onClick = onNewSession, modifier = Modifier.testTag("new_chat_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = "New chat", tint = ext.cyanGlow)
                    }
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (sessionMessages.isEmpty() && !chatState.isGenerating) {
                    item {
                        GlassCard(borderColor = ext.cyanGlow.copy(alpha = 0.25f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ext.cyanGlow)
                                Spacer(Modifier.width(8.dp))
                                Text("Clean Normal AI Mode", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Ask in Hindi, Hinglish, or English. Generate code, attach photos, trigger apps, or manage smart memory.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "मेरा पसंदीदा गाना चला दो",
                                    "Explain Kotlin Coroutines in Hindi",
                                    "Write Python FastAPI starter",
                                    "Open YouTube",
                                ).forEach { prompt ->
                                    AssistChip(
                                        onClick = { onSendMessage(prompt, null) },
                                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                                    )
                                }
                            }
                        }
                    }
                }

                items(sessionMessages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        onSpeak = { onSpeakText(msg.content) },
                        onCopy = {
                            clipboard.setText(AnnotatedString(msg.content))
                            onShowToast("Copied to clipboard")
                        },
                        onSaveCode = { code ->
                            val extName = when (msg.codeLanguage.lowercase()) {
                                "kotlin", "kt" -> "kt"
                                "python", "py" -> "py"
                                "java" -> "java"
                                "javascript", "js" -> "js"
                                "html" -> "html"
                                "css" -> "css"
                                "xml" -> "xml"
                                "sql" -> "sql"
                                else -> "txt"
                            }
                            onSaveCodeSnippet("snippet_${System.currentTimeMillis() % 10000}.$extName", code)
                        },
                    )
                }

                if (chatState.isGenerating) {
                    item {
                        GlassCard(borderColor = ext.cyanGlow.copy(alpha = 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ext.cyanGlow)
                                Text(
                                    text = "${chatState.streamingProvider} • Thinking...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.cyanGlow,
                                )
                            }
                            if (chatState.streamingText.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = chatState.streamingText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Explicit Action Confirmation Banner (Calls / SMS / Paytm)
            AnimatedVisibility(visible = chatState.pendingAction != null) {
                val pending = chatState.pendingAction
                if (pending != null) {
                    GlassCard(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        borderColor = ext.warning.copy(alpha = 0.7f),
                    ) {
                        val title = when (pending) {
                            is AssistantAction.PrepareCall -> "Confirm Dial Call: ${pending.target}"
                            is AssistantAction.PrepareSms -> "Confirm SMS Draft: ${pending.target}"
                            is AssistantAction.OpenPaytm -> "Confirm Paytm Review"
                            else -> "Confirm Action"
                        }
                        Text(title, style = MaterialTheme.typography.titleSmall, color = ext.warning)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Bhavishya AI always asks confirmation before opening call, SMS, or payment screens.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onConfirmAction, modifier = Modifier.testTag("confirm_action_button")) {
                                Text("Confirm & Open")
                            }
                            OutlinedButton(onClick = onDismissAction) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }

            // Attachment indicator
            AnimatedVisibility(visible = attachedBitmap != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill("Image attached for Gemini Vision", ext.tealGlow)
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { attachedBitmap = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove image", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Input Bar
            Surface(
                color = ext.glassFill,
                border = BorderStroke(1.dp, ext.glassBorder),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("attach_image_button"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = stringResource(R.string.desc_attach_image), tint = ext.tealGlow)
                    }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Ask in Hindi or English...", style = MaterialTheme.typography.bodyMedium) },
                        modifier = Modifier.weight(1f).testTag("chat_input_field"),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                    )

                    IconButton(
                        onClick = {
                            if (voiceState == VoiceState.LISTENING) {
                                onStopVoice()
                            } else if (PermissionManager.isGranted(context, Manifest.permission.RECORD_AUDIO)) {
                                onStartVoice { spoken ->
                                    onSendMessage(spoken, attachedBitmap)
                                    attachedBitmap = null
                                }
                            } else {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.testTag("chat_mic_button"),
                    ) {
                        Icon(
                            imageVector = if (voiceState == VoiceState.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.desc_voice_mic),
                            tint = if (voiceState == VoiceState.LISTENING) ext.danger else ext.violetGlow,
                        )
                    }

                    IconButton(
                        onClick = {
                            val txt = input
                            input = ""
                            val bmp = attachedBitmap
                            attachedBitmap = null
                            onSendMessage(txt, bmp)
                        },
                        enabled = !chatState.isGenerating && (input.isNotBlank() || attachedBitmap != null),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (input.isNotBlank() || attachedBitmap != null) ext.cyanGlow else MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("send_message_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.desc_send_message),
                            tint = if (input.isNotBlank() || attachedBitmap != null) Color(0xFF060913) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    // Smart Memory Bottom Sheet
    if (showMemorySheet) {
        ModalBottomSheet(onDismissRequest = { showMemorySheet = false }) {
            var memKey by remember { mutableStateOf("") }
            var memVal by remember { mutableStateOf("") }
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Smart AI Memory", style = MaterialTheme.typography.headlineMedium)
                Text("Saved facts personalize Gemini, OpenAI, Claude & Nova Flow replies.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = memKey, onValueChange = { memKey = it }, label = { Text("Label (e.g., Favorite Song)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = memVal, onValueChange = { memVal = it }, label = { Text("Value (e.g., Kesariya)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onAddMemory(memKey, memVal, "Preference")
                        memKey = ""; memVal = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save to Memory")
                }
                memories.take(12).forEach { mem ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mem.key, style = MaterialTheme.typography.labelLarge)
                                Text(mem.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteMemory(mem) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = ext.danger)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Chat History Sheet
    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Conversation History", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { onNewSession(); showHistorySheet = false }) { Text("+ New") }
                }
                val list = (sessionIds + "default").distinct()
                list.forEach { sid ->
                    val preview = messages.firstOrNull { it.sessionId == sid && it.role == "user" }?.content ?: "Empty session"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (sid == chatState.activeSessionId) ext.cyanGlow.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        onClick = { onSelectSession(sid); showHistorySheet = false },
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sid, style = MaterialTheme.typography.labelMedium, color = ext.cyanGlow)
                                Text(preview, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                            IconButton(onClick = { onClearSession(sid) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear chat")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onSaveCode: (String) -> Unit,
) {
    val ext = LocalBhavishyaColors.current
    val isUser = message.role == "user"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 330.dp),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp,
            ),
            color = when {
                message.isError -> ext.danger.copy(alpha = 0.18f)
                isUser -> MaterialTheme.colorScheme.primaryContainer
                else -> ext.glassFill
            },
            border = BorderStroke(
                1.dp,
                when {
                    message.isError -> ext.danger.copy(alpha = 0.5f)
                    isUser -> ext.cyanGlow.copy(alpha = 0.45f)
                    else -> ext.glassBorder
                },
            ),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser && message.providerLabel.isNotBlank()) {
                    Text(
                        text = "${message.providerLabel}${if (message.modelLabel.isNotBlank()) " • ${message.modelLabel}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isError) ext.danger else ext.cyanGlow,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = message.content,
                    style = if (message.content.contains("```")) {
                        MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                    color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                if (!isUser && !message.isError) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onSpeak) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = stringResource(R.string.desc_speak_reply), modifier = Modifier.size(18.dp), tint = ext.tealGlow)
                        }
                        IconButton(onClick = onCopy) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.desc_copy_code), modifier = Modifier.size(18.dp))
                        }
                        if (message.content.contains("```")) {
                            IconButton(onClick = { onSaveCode(message.content) }) {
                                Icon(Icons.Rounded.Save, contentDescription = "Save code to project files", modifier = Modifier.size(18.dp), tint = ext.violetGlow)
                            }
                        }
                    }
                }
            }
        }
    }
}
