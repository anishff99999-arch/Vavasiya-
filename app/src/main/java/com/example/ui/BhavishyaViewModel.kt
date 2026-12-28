package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AssistantAction
import com.example.ai.CommandActionParser
import com.example.ai.ConnectionTestResult
import com.example.data.local.AiProvider
import com.example.data.local.AppSettings
import com.example.data.local.AvatarStyle
import com.example.data.local.BrowserBookmarkEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.NotificationLogEntity
import com.example.data.local.PaytmTransactionEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SecureKeyVault
import com.example.data.local.SecurityEventEntity
import com.example.service.BhavishyaForegroundService
import com.example.service.FloatingOverlayService
import com.example.system.WorkspaceFileNode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CloudSyncUiState(
    val isConnected: Boolean = false,
    val isSyncing: Boolean = false,
    val userEmail: String? = null,
    val userDisplayName: String? = null,
    val syncedMemoryCount: Int = 0,
    val lastError: String? = null,
)

data class ChatUiState(
    val activeSessionId: String = "default",
    val isGenerating: Boolean = false,
    val streamingText: String = "",
    val streamingProvider: String = "",
    val streamingModel: String = "",
    val pendingAction: AssistantAction? = null,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
)

class BhavishyaViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer(application)
    private val db = container.database
    val cloudSync = container.cloudSync
    val settingsRepo = container.settingsRepository
    val keyVault = container.keyVault
    val voiceEngine = container.voiceEngine
    val phoneControl = container.phoneControl
    val antiTheftMonitor = container.antiTheftMonitor
    val fileManager = container.fileManager

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _currentSessionId = MutableStateFlow("default")
    val currentSessionId: StateFlow<String> = _currentSessionId.asStateFlow()

    val allMessages: StateFlow<List<ChatMessageEntity>> = db.chatDao().getAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionIds: StateFlow<List<String>> = db.chatDao().getAllSessionIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("default"))

    val memories: StateFlow<List<MemoryEntity>> = db.memoryDao().getAllMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paytmTransactions: StateFlow<List<PaytmTransactionEntity>> = db.paytmDao().getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistTracks: StateFlow<List<PlaylistTrackEntity>> = db.playlistDao().getAllTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationLogs: StateFlow<List<NotificationLogEntity>> = db.notificationDao().getAllNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val securityEvents: StateFlow<List<SecurityEventEntity>> = db.securityEventDao().getAllEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BrowserBookmarkEntity>> = db.browserBookmarkDao().getAllBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _chatState = MutableStateFlow(ChatUiState())
    val chatState: StateFlow<ChatUiState> = _chatState.asStateFlow()

    private val _lastVoiceReply = MutableStateFlow("Namaste! Main Bhavishya AI hoon. Kaise madad karoon?")
    val lastVoiceReply: StateFlow<String> = _lastVoiceReply.asStateFlow()

    private val _isPlayingMusic = MutableStateFlow(false)
    val isPlayingMusic: StateFlow<Boolean> = _isPlayingMusic.asStateFlow()

    private val _activeTrackIndex = MutableStateFlow(0)
    val activeTrackIndex: StateFlow<Int> = _activeTrackIndex.asStateFlow()

    private val _musicRecommendations = MutableStateFlow<String?>(null)
    val musicRecommendations: StateFlow<String?> = _musicRecommendations.asStateFlow()

    private val _codingOutput = MutableStateFlow("")
    val codingOutput: StateFlow<String> = _codingOutput.asStateFlow()

    private val _codingBusy = MutableStateFlow(false)
    val codingBusy: StateFlow<Boolean> = _codingBusy.asStateFlow()

    private val _browserSummary = MutableStateFlow("")
    val browserSummary: StateFlow<String> = _browserSummary.asStateFlow()

    private val _browserBusy = MutableStateFlow(false)
    val browserBusy: StateFlow<Boolean> = _browserBusy.asStateFlow()

    private val _screenshotAnalysis = MutableStateFlow("")
    val screenshotAnalysis: StateFlow<String> = _screenshotAnalysis.asStateFlow()

    private val _screenshotBusy = MutableStateFlow(false)
    val screenshotBusy: StateFlow<Boolean> = _screenshotBusy.asStateFlow()

    private val _connectionTests = MutableStateFlow<Map<AiProvider, ConnectionTestResult>>(emptyMap())
    val connectionTests: StateFlow<Map<AiProvider, ConnectionTestResult>> = _connectionTests.asStateFlow()

    private val _testingProvider = MutableStateFlow<AiProvider?>(null)
    val testingProvider: StateFlow<AiProvider?> = _testingProvider.asStateFlow()

    private val _ownerUnlocked = MutableStateFlow(false)
    val ownerUnlocked: StateFlow<Boolean> = _ownerUnlocked.asStateFlow()

    private val _files = MutableStateFlow<List<WorkspaceFileNode>>(emptyList())
    val files: StateFlow<List<WorkspaceFileNode>> = _files.asStateFlow()

    private val _currentFolder = MutableStateFlow("")
    val currentFolder: StateFlow<String> = _currentFolder.asStateFlow()

    private val _notifSummary = MutableStateFlow("")
    val notifSummary: StateFlow<String> = _notifSummary.asStateFlow()

    private val _notifBusy = MutableStateFlow(false)
    val notifBusy: StateFlow<Boolean> = _notifBusy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _cloudSyncState = MutableStateFlow(CloudSyncUiState())
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    private var cloudSyncJob: Job? = null
    private var activeCloudUid: String? = null
    private val cloudMemoryIdsByKey = ConcurrentHashMap<String, String>()
    private val cloudTrackIdsByTitle = ConcurrentHashMap<String, String>()

    init {
        refreshFiles("")
        viewModelScope.launch {
            seedStarterPlaylistIfEmpty()
        }
    }

    fun startCloudSyncForUser(uid: String) {
        if (uid.isBlank()) return
        if (activeCloudUid == uid && cloudSyncJob?.isActive == true) return
        cloudSyncJob?.cancel()
        activeCloudUid = uid

        val user = Firebase.auth.currentUser
        _cloudSyncState.value = CloudSyncUiState(
            isConnected = false,
            isSyncing = true,
            userEmail = user?.email,
            userDisplayName = user?.displayName ?: settings.value.userName,
        )

        cloudSyncJob = viewModelScope.launch {
            syncProfileNowInternal(uid)
            cloudSync.observeMemories(uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (activeCloudUid == uid) {
                        _cloudSyncState.value = _cloudSyncState.value.copy(
                            isConnected = false,
                            isSyncing = false,
                            lastError = (fsErr ?: error).localizedMessage ?: "Cloud sync unavailable.",
                        )
                    }
                }
                .collect { cloudMemories ->
                    if (activeCloudUid != uid) return@collect
                    cloudMemoryIdsByKey.clear()
                    val existingLocalKeys = memories.value.associateBy { it.key.trim().lowercase() }
                    cloudMemories.forEach { cm ->
                        val normKey = cm.key.trim().lowercase()
                        if (normKey.isNotEmpty() && cm.id.isNotBlank()) {
                            cloudMemoryIdsByKey[normKey] = cm.id
                        }
                        val local = existingLocalKeys[normKey]
                        if (local == null || local.value != cm.value || local.category != cm.category) {
                            db.memoryDao().upsertMemory(
                                MemoryEntity(
                                    id = local?.id ?: 0L,
                                    key = cm.key,
                                    value = cm.value,
                                    category = cm.category,
                                )
                            )
                        }
                    }
                    _cloudSyncState.value = _cloudSyncState.value.copy(
                        isConnected = true,
                        isSyncing = false,
                        syncedMemoryCount = cloudMemories.size,
                        lastError = null,
                    )
                }
        }
    }

    fun stopCloudSync() {
        cloudSyncJob?.cancel()
        cloudSyncJob = null
        activeCloudUid = null
        cloudMemoryIdsByKey.clear()
        cloudTrackIdsByTitle.clear()
        _cloudSyncState.value = CloudSyncUiState()
    }

    fun syncProfileNow() {
        val uid = Firebase.auth.currentUser?.uid ?: run {
            _toastMessage.value = "Sign in with Google to sync your profile."
            return
        }
        viewModelScope.launch {
            _cloudSyncState.value = _cloudSyncState.value.copy(isSyncing = true, lastError = null)
            val result = syncProfileNowInternal(uid)
            _cloudSyncState.value = _cloudSyncState.value.copy(isSyncing = false)
            _toastMessage.value = if (result.isSuccess) {
                "Cloud profile synced!"
            } else {
                "Sync failed: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    private suspend fun syncProfileNowInternal(uid: String): Result<Unit> {
        val user = Firebase.auth.currentUser
        val current = settings.value
        val displayName = current.userName.ifBlank { user?.displayName ?: "User" }
        val result = cloudSync.upsertUserProfile(
            displayName = displayName,
            email = user?.email,
            avatarStyle = current.avatarStyle.name,
            preferredLanguage = current.languageTag,
        )
        if (result.isFailure && activeCloudUid == uid) {
            _cloudSyncState.value = _cloudSyncState.value.copy(
                lastError = result.exceptionOrNull()?.localizedMessage,
            )
        } else if (result.isSuccess && activeCloudUid == uid) {
            _cloudSyncState.value = _cloudSyncState.value.copy(
                isConnected = true,
                userEmail = user?.email,
                userDisplayName = displayName,
                lastError = null,
            )
        }
        return result
    }

    private fun mirrorMessageToCloud(
        sessionId: String,
        role: String,
        content: String,
        providerLabel: String? = null,
        modelLabel: String? = null,
    ) {
        if (Firebase.auth.currentUser == null) return
        viewModelScope.launch {
            cloudSync.syncMessage(sessionId, role, content, providerLabel, modelLabel)
        }
    }

    private suspend fun seedStarterPlaylistIfEmpty() {
        if (db.playlistDao().count() == 0) {
            val defaults = listOf(
                PlaylistTrackEntity(title = "Kesariya", artist = "Arijit Singh", queryOrUrl = "Kesariya Arijit Singh", durationLabel = "4:28", isFavorite = true, orderIndex = 0),
                PlaylistTrackEntity(title = "Apna Bana Le", artist = "Arijit Singh", queryOrUrl = "Apna Bana Le Bhediya", durationLabel = "4:21", isFavorite = true, orderIndex = 1),
                PlaylistTrackEntity(title = "Blinding Lights", artist = "The Weeknd", queryOrUrl = "Blinding Lights Weeknd", durationLabel = "3:20", orderIndex = 2),
                PlaylistTrackEntity(title = "Lo-Fi Coding Beats", artist = "Focus Radio", queryOrUrl = "lofi hip hop coding beats live", durationLabel = "LIVE", orderIndex = 3),
            )
            defaults.forEach { db.playlistDao().insertTrack(it) }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectSession(sessionId: String) {
        _currentSessionId.value = sessionId
        _chatState.value = _chatState.value.copy(activeSessionId = sessionId, errorMessage = null)
    }

    fun startNewSession() {
        val id = "chat_${System.currentTimeMillis() / 1000}"
        selectSession(id)
    }

    fun sendMessage(
        rawText: String,
        attachedBitmap: Bitmap? = null,
        speakOutput: Boolean? = null,
        onVoiceFinished: (() -> Unit)? = null,
    ) {
        val text = rawText.trim()
        if (text.isBlank() && attachedBitmap == null) return
        val effectivePrompt = text.ifBlank { "Please analyze this image and explain it clearly." }
        val sessionId = _currentSessionId.value
        val currentSettings = settings.value

        // Check for bilingual phone control / smart action commands first
        val parsedAction = if (attachedBitmap == null) CommandActionParser.parse(effectivePrompt) else null
        if (parsedAction != null) {
            handleParsedAction(parsedAction, effectivePrompt, sessionId, currentSettings, speakOutput, onVoiceFinished)
            return
        }

        viewModelScope.launch {
            db.chatDao().insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "user",
                    content = effectivePrompt,
                    hasImageAttachment = attachedBitmap != null,
                )
            )
            mirrorMessageToCloud(sessionId, "user", effectivePrompt)
            _chatState.value = _chatState.value.copy(
                isGenerating = true,
                streamingText = "",
                streamingProvider = currentSettings.activeProvider.displayName,
                errorMessage = null,
            )
            voiceEngine.setThinking(true)

            val history = allMessages.value
                .filter { it.sessionId == sessionId }
                .sortedBy { it.timestamp }
            try {
                var finalReply = ""
                var finalProvider = "Gemini AI"
                var finalModel = currentSettings.geminiModel
                container.aiBrain.streamChatReply(
                    prompt = effectivePrompt,
                    history = history,
                    memories = memories.value,
                    settings = currentSettings,
                    imageBitmap = attachedBitmap,
                ).collect { event ->
                    finalReply = event.accumulatedText
                    finalProvider = event.providerLabel
                    finalModel = event.modelLabel
                    _chatState.value = _chatState.value.copy(
                        isGenerating = !event.isDone,
                        streamingText = event.accumulatedText,
                        streamingProvider = event.providerLabel,
                        streamingModel = event.modelLabel,
                    )
                }

                val codeLang = Regex("```(\\w+)").find(finalReply)?.groupValues?.get(1).orEmpty()
                db.chatDao().insertMessage(
                    ChatMessageEntity(
                        sessionId = sessionId,
                        role = "assistant",
                        content = finalReply,
                        providerLabel = finalProvider,
                        modelLabel = finalModel,
                        codeLanguage = codeLang,
                    )
                )
                mirrorMessageToCloud(sessionId, "assistant", finalReply, finalProvider, finalModel)
                _lastVoiceReply.value = finalReply
                _chatState.value = _chatState.value.copy(isGenerating = false, streamingText = "")
                voiceEngine.setThinking(false)

                val shouldSpeak = speakOutput ?: currentSettings.autoSpeakReplies
                if (shouldSpeak) {
                    voiceEngine.speak(
                        rawText = finalReply,
                        languageTag = currentSettings.languageTag,
                        preferredVoiceName = currentSettings.preferredVoiceName,
                        rate = currentSettings.speechRate,
                        pitch = currentSettings.speechPitch,
                        onFinished = onVoiceFinished,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                val msg = "Request timed out. Check internet connection and retry."
                handleChatError(sessionId, msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                handleChatError(sessionId, e.localizedMessage ?: "AI generation failed.")
            }
        }
    }

    private suspend fun handleChatError(sessionId: String, message: String) {
        voiceEngine.setThinking(false)
        _chatState.value = _chatState.value.copy(
            isGenerating = false,
            streamingText = "",
            errorMessage = message,
        )
        db.chatDao().insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                role = "assistant",
                content = message,
                providerLabel = "Error",
                isError = true,
            )
        )
    }

    private fun handleParsedAction(
        action: AssistantAction,
        originalText: String,
        sessionId: String,
        currentSettings: AppSettings,
        speakOutput: Boolean?,
        onVoiceFinished: (() -> Unit)?,
    ) {
        viewModelScope.launch {
            db.chatDao().insertMessage(ChatMessageEntity(sessionId = sessionId, role = "user", content = originalText))
            mirrorMessageToCloud(sessionId, "user", originalText)
            val needsConfirmation = action is AssistantAction.PrepareCall ||
                action is AssistantAction.PrepareSms ||
                action is AssistantAction.OpenPaytm

            val reply = if (needsConfirmation) {
                _chatState.value = _chatState.value.copy(pendingAction = action)
                when (action) {
                    is AssistantAction.PrepareCall -> "Ready to dial ${action.target}. Please tap Confirm below to open the Phone app."
                    is AssistantAction.PrepareSms -> "SMS draft prepared for ${action.target}. Tap Confirm below to review and send."
                    is AssistantAction.OpenPaytm -> "Opening Paytm for payment review${if (action.amount.isNotBlank()) " (₹${action.amount})" else ""}. You will enter your UPI PIN personally."
                    else -> "Action prepared."
                }
            } else {
                executeAssistantAction(action)
            }
            db.chatDao().insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "assistant",
                    content = reply,
                    providerLabel = "Smart Action",
                    modelLabel = "Android API",
                )
            )
            mirrorMessageToCloud(sessionId, "assistant", reply, "Smart Action", "Android API")
            _lastVoiceReply.value = reply
            if (speakOutput ?: currentSettings.autoSpeakReplies) {
                voiceEngine.speak(
                    rawText = reply,
                    languageTag = currentSettings.languageTag,
                    preferredVoiceName = currentSettings.preferredVoiceName,
                    rate = currentSettings.speechRate,
                    pitch = currentSettings.speechPitch,
                    onFinished = onVoiceFinished,
                )
            }
        }
    }

    fun executeAssistantAction(action: AssistantAction): String = when (action) {
        is AssistantAction.OpenApp -> phoneControl.openAppByPackage(action.packageName)
        is AssistantAction.PlayMusic -> {
            val tracks = playlistTracks.value
            val match = tracks.firstOrNull { it.title.contains(action.query, ignoreCase = true) }
            if (match != null) {
                playTrack(match)
            } else {
                phoneControl.searchYouTube(action.query)
            }
        }
        is AssistantAction.WebSearch -> phoneControl.searchWeb(action.query)
        is AssistantAction.OpenUrl -> phoneControl.openUrlInChrome(action.url)
        is AssistantAction.PrepareCall -> phoneControl.prepareDialCall(action.target)
        is AssistantAction.PrepareSms -> phoneControl.prepareSms(action.target, action.body)
        is AssistantAction.ToggleFlashlight -> phoneControl.toggleFlashlight(action.enable)
        is AssistantAction.AdjustVolume -> phoneControl.adjustVolume(action.direction)
        is AssistantAction.OpenPaytm -> phoneControl.openPaytm()
        AssistantAction.OpenSettings -> {
            phoneControl.openDeviceSettings()
            "Opened Android Settings."
        }
    }

    fun confirmPendingAction() {
        val action = _chatState.value.pendingAction ?: return
        _chatState.value = _chatState.value.copy(pendingAction = null)
        val result = executeAssistantAction(action)
        _toastMessage.value = result
    }

    fun dismissPendingAction() {
        _chatState.value = _chatState.value.copy(pendingAction = null)
    }

    fun clearSession(sessionId: String) {
        viewModelScope.launch { db.chatDao().clearSession(sessionId) }
    }

    // Memory CRUD
    fun addMemory(key: String, value: String, category: String) {
        if (key.isBlank() || value.isBlank()) return
        val cleanKey = key.trim()
        val cleanValue = value.trim()
        viewModelScope.launch {
            db.memoryDao().upsertMemory(MemoryEntity(key = cleanKey, value = cleanValue, category = category))
            if (Firebase.auth.currentUser != null) {
                val res = cloudSync.addMemory(cleanKey, cleanValue, category)
                res.onSuccess { docId ->
                    cloudMemoryIdsByKey[cleanKey.lowercase()] = docId
                    _toastMessage.value = "Saved & synced to Firebase Cloud"
                }.onFailure { err ->
                    _toastMessage.value = "Saved locally (cloud sync failed: ${err.localizedMessage ?: "error"})"
                }
            } else {
                _toastMessage.value = "Saved to Bhavishya Memory"
            }
        }
    }

    fun deleteMemory(memory: MemoryEntity) {
        viewModelScope.launch {
            db.memoryDao().deleteMemory(memory)
            val cloudId = cloudMemoryIdsByKey.remove(memory.key.trim().lowercase())
            if (cloudId != null && Firebase.auth.currentUser != null) {
                val res = cloudSync.deleteMemory(cloudId)
                if (res.isFailure) {
                    _toastMessage.value = "Deleted locally (cloud delete failed)."
                }
            }
        }
    }

    // Music Player
    fun playTrack(track: PlaylistTrackEntity): String {
        val tracks = playlistTracks.value
        val idx = tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _activeTrackIndex.value = idx
        _isPlayingMusic.value = true
        BhavishyaForegroundService.updateTrack(getApplication(), "${track.title} — ${track.artist}", true)
        return phoneControl.searchYouTube(track.queryOrUrl)
    }

    fun togglePlayPause() {
        val newPlaying = !_isPlayingMusic.value
        _isPlayingMusic.value = newPlaying
        val current = playlistTracks.value.getOrNull(_activeTrackIndex.value)
        BhavishyaForegroundService.updateTrack(
            getApplication(),
            current?.let { "${it.title} — ${it.artist}" } ?: "Bhavishya Music",
            newPlaying,
        )
        phoneControl.sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun nextTrack() {
        val list = playlistTracks.value
        if (list.isEmpty()) return
        val next = (_activeTrackIndex.value + 1) % list.size
        _activeTrackIndex.value = next
        _isPlayingMusic.value = true
        BhavishyaForegroundService.updateTrack(getApplication(), "${list[next].title} — ${list[next].artist}", true)
        phoneControl.sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun prevTrack() {
        val list = playlistTracks.value
        if (list.isEmpty()) return
        val prev = if (_activeTrackIndex.value - 1 < 0) list.lastIndex else _activeTrackIndex.value - 1
        _activeTrackIndex.value = prev
        _isPlayingMusic.value = true
        BhavishyaForegroundService.updateTrack(getApplication(), "${list[prev].title} — ${list[prev].artist}", true)
        phoneControl.sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun addTrack(title: String, artist: String, query: String) {
        if (title.isBlank()) return
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim().ifBlank { "Unknown Artist" }
        val cleanQuery = query.trim().ifBlank { "$cleanTitle $cleanArtist" }
        viewModelScope.launch {
            db.playlistDao().insertTrack(
                PlaylistTrackEntity(
                    title = cleanTitle,
                    artist = cleanArtist,
                    queryOrUrl = cleanQuery,
                    orderIndex = playlistTracks.value.size,
                )
            )
            if (Firebase.auth.currentUser != null) {
                cloudSync.addTrack(cleanTitle, cleanArtist, cleanQuery, "3:30", false)
                    .onSuccess { docId -> cloudTrackIdsByTitle[cleanTitle.lowercase()] = docId }
            }
            _toastMessage.value = "Added \"$cleanTitle\" to playlist"
        }
    }

    fun toggleFavoriteTrack(track: PlaylistTrackEntity) {
        val newFav = !track.isFavorite
        viewModelScope.launch {
            db.playlistDao().updateTrack(track.copy(isFavorite = newFav))
            val cloudId = cloudTrackIdsByTitle[track.title.trim().lowercase()]
            if (cloudId != null && Firebase.auth.currentUser != null) {
                cloudSync.updateTrackFavorite(cloudId, newFav)
            }
        }
    }

    fun deleteTrack(track: PlaylistTrackEntity) {
        viewModelScope.launch { db.playlistDao().deleteTrack(track) }
    }

    fun recommendSongs(mood: String) {
        viewModelScope.launch {
            _musicRecommendations.value = "Finding songs..."
            try {
                val res = container.aiBrain.generateQuickText(
                    "Recommend 6 great Hindi & English songs for mood: \"$mood\". Format as a concise numbered list with Artist - Title and 1 short line why."
                )
                _musicRecommendations.value = res
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _musicRecommendations.value = "Could not fetch recommendations: ${e.localizedMessage}"
            }
        }
    }

    // Coding Assistant & File Manager
    fun runCodingPrompt(language: String, mode: String, promptText: String) {
        if (promptText.isBlank()) return
        viewModelScope.launch {
            _codingBusy.value = true
            _codingOutput.value = ""
            try {
                val fullPrompt = "Mode: $mode\nLanguage: $language\nTask:\n$promptText\n\nProvide clean, complete, production-ready code with concise explanation."
                val result = container.aiBrain.generateQuickText(fullPrompt)
                _codingOutput.value = result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _codingOutput.value = "Error: ${e.localizedMessage}"
            } finally {
                _codingBusy.value = false
            }
        }
    }

    fun refreshFiles(folder: String = _currentFolder.value) {
        _currentFolder.value = folder
        _files.value = fileManager.listFiles(folder)
    }

    fun searchFiles(query: String) {
        _files.value = if (query.isBlank()) fileManager.listFiles(_currentFolder.value) else fileManager.searchFiles(query)
    }

    fun createFolder(name: String) {
        if (name.isBlank()) return
        val path = if (_currentFolder.value.isBlank()) name.trim() else "${_currentFolder.value}/${name.trim()}"
        fileManager.createFolder(path)
        refreshFiles(_currentFolder.value)
        _toastMessage.value = "Folder created"
    }

    fun saveWorkspaceFile(fileName: String, content: String) {
        if (fileName.isBlank()) return
        val path = if (_currentFolder.value.isBlank()) fileName.trim() else "${_currentFolder.value}/${fileName.trim()}"
        fileManager.writeFile(path, content)
        refreshFiles(_currentFolder.value)
        _toastMessage.value = "Saved $fileName"
    }

    fun deleteWorkspacePath(relativePath: String) {
        fileManager.deletePath(relativePath)
        refreshFiles(_currentFolder.value)
    }

    // Browser Assistant & Webpage Summarization
    fun summarizeWebpage(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _browserBusy.value = true
            _browserSummary.value = ""
            try {
                val readable = phoneControl.fetchWebpageReadableText(url)
                val summary = container.aiBrain.generateQuickText(
                    "Summarize the following webpage clearly in 5-7 concise bullet points (matching Hindi if the page is in Hindi, else English):\n\n$readable"
                )
                _browserSummary.value = summary
                db.browserBookmarkDao().insertBookmark(
                    BrowserBookmarkEntity(
                        title = url.removePrefix("https://").removePrefix("http://").take(42),
                        url = if (url.startsWith("http")) url else "https://$url",
                        lastSummary = summary.take(280),
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _browserSummary.value = "Could not summarize page: ${e.localizedMessage}"
            } finally {
                _browserBusy.value = false
            }
        }
    }

    fun deleteBookmark(bookmark: BrowserBookmarkEntity) {
        viewModelScope.launch { db.browserBookmarkDao().deleteBookmark(bookmark) }
    }

    // Paytm Screenshot Analysis (with explicit non-proof warning)
    fun analyzeScreenshot(bitmap: Bitmap) {
        viewModelScope.launch {
            _screenshotBusy.value = true
            _screenshotAnalysis.value = ""
            try {
                _screenshotAnalysis.value = container.aiBrain.analyzePaymentScreenshot(bitmap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _screenshotAnalysis.value = "Analysis error: ${e.localizedMessage}"
            } finally {
                _screenshotBusy.value = false
            }
        }
    }

    fun deletePaytmTx(id: Long) {
        viewModelScope.launch { db.paytmDao().deleteById(id) }
    }

    // Notification Assistant
    fun summarizeNotifications() {
        val list = notificationLogs.value.take(20)
        if (list.isEmpty()) {
            _notifSummary.value = "No notifications captured yet. Enable Notification Access in Security → Permissions."
            return
        }
        viewModelScope.launch {
            _notifBusy.value = true
            try {
                val digest = list.joinToString("\n") { "- [${it.appLabel}] ${it.title}: ${it.text}" }
                val summary = container.aiBrain.generateQuickText(
                    "Summarize these recent phone notifications by priority (Payments, Important Messages, Other). Keep it crisp and actionable:\n\n$digest"
                )
                _notifSummary.value = summary
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _notifSummary.value = "Error summarizing notifications: ${e.localizedMessage}"
            } finally {
                _notifBusy.value = false
            }
        }
    }

    fun clearNotifications() {
        viewModelScope.launch { db.notificationDao().clearAll() }
    }

    // Security & Anti-Theft
    fun setOwnerUnlocked(unlocked: Boolean, reason: String) {
        _ownerUnlocked.value = unlocked
        logSecurityEvent(
            type = if (unlocked) "AUTH_SUCCESS" else "AUTH_FAILED",
            severity = if (unlocked) "INFO" else "WARNING",
            description = reason,
        )
    }

    fun logSecurityEvent(type: String, severity: String, description: String) {
        viewModelScope.launch {
            db.securityEventDao().insertEvent(
                SecurityEventEntity(eventType = type, severity = severity, description = description)
            )
        }
    }

    fun toggleAntiTheft(arm: Boolean) {
        viewModelScope.launch {
            settingsRepo.setAntiTheftArmed(arm)
            if (arm) {
                antiTheftMonitor.start(settings.value.movementSensitivity) { delta ->
                    logSecurityEvent(
                        "MOVEMENT_ALERT",
                        "WARNING",
                        "Significant movement detected (Δ=${"%.1f".format(delta)} m/s²).",
                    )
                    BhavishyaForegroundService.postAlertNotification(
                        getApplication(),
                        BhavishyaForegroundService.CHANNEL_SECURITY,
                        "Anti-Theft Movement Alert",
                        "Unusual device motion detected (Δ=${"%.1f".format(delta)}). Verify owner access.",
                        id = 4001,
                    )
                }
                logSecurityEvent("SETTING_CHANGED", "INFO", "Anti-Theft movement monitor ARMED.")
            } else {
                antiTheftMonitor.stop()
                logSecurityEvent("SETTING_CHANGED", "INFO", "Anti-Theft movement monitor DISARMED.")
            }
        }
    }

    fun testProvider(provider: AiProvider) {
        viewModelScope.launch {
            _testingProvider.value = provider
            val res = container.aiBrain.testConnection(provider, settings.value)
            _connectionTests.value = _connectionTests.value + (provider to res)
            _testingProvider.value = null
        }
    }

    fun toggleBackgroundService(enable: Boolean) {
        viewModelScope.launch {
            settingsRepo.setBackgroundService(enable)
            if (enable) BhavishyaForegroundService.start(getApplication())
            else BhavishyaForegroundService.stop(getApplication())
        }
    }

    fun toggleSystemOverlay(enable: Boolean) {
        viewModelScope.launch {
            settingsRepo.setSystemOverlay(enable)
            if (enable) FloatingOverlayService.show(getApplication())
            else FloatingOverlayService.hide(getApplication())
        }
    }

    fun switchAvatarStyle(style: AvatarStyle) {
        viewModelScope.launch { settingsRepo.setAvatarStyle(style) }
    }

    fun saveApiKey(slot: String, value: String) {
        keyVault.saveSecret(slot, value)
        _toastMessage.value = "Key saved securely in Android Keystore"
    }

    override fun onCleared() {
        super.onCleared()
        stopCloudSync()
        antiTheftMonitor.stop()
        voiceEngine.release()
    }

    companion object {
        private const val TAG = "BhavishyaViewModel"
    }
}
