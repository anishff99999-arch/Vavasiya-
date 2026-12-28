package com.example.ui

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AvatarStyle
import com.example.data.local.SecureKeyVault
import com.example.service.BhavishyaForegroundService
import com.example.ui.auth.signOutUser
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.FloatingAssistantBubble
import com.example.ui.screens.BrowserAssistantScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodingStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PaytmPaymentScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.BhavishyaAITheme
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_CHAT = "chat"
const val ROUTE_VOICE = "voice"
const val ROUTE_CODING = "coding"
const val ROUTE_SECURITY = "security"
const val ROUTE_MUSIC = "music"
const val ROUTE_PAYTM = "paytm"
const val ROUTE_BROWSER = "browser"
const val ROUTE_NOTIFICATIONS = "notifications"
const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val primaryTabs = listOf(
    NavTab(ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Rounded.Home),
    NavTab(ROUTE_CHAT, "Chat", Icons.Rounded.ChatBubble, Icons.Rounded.ChatBubbleOutline),
    NavTab(ROUTE_VOICE, "Voice", Icons.Rounded.GraphicEq, Icons.Rounded.AutoAwesome),
    NavTab(ROUTE_CODING, "Studio", Icons.Rounded.Code, Icons.Rounded.Code),
    NavTab(ROUTE_SECURITY, "Shield", Icons.Rounded.Shield, Icons.Rounded.Shield),
)

@Composable
fun BhavishyaApp(vm: BhavishyaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    val settings by vm.settings.collectAsStateWithLifecycle()
    val chatState by vm.chatState.collectAsStateWithLifecycle()
    val allMessages by vm.allMessages.collectAsStateWithLifecycle()
    val sessionIds by vm.sessionIds.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val paytmTxs by vm.paytmTransactions.collectAsStateWithLifecycle()
    val tracks by vm.playlistTracks.collectAsStateWithLifecycle()
    val notifLogs by vm.notificationLogs.collectAsStateWithLifecycle()
    val securityEvents by vm.securityEvents.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val voiceState by vm.voiceEngine.voiceState.collectAsStateWithLifecycle()
    val emotion by vm.voiceEngine.emotion.collectAsStateWithLifecycle()
    val amplitude by vm.voiceEngine.amplitude.collectAsStateWithLifecycle()
    val partialTranscript by vm.voiceEngine.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by vm.voiceEngine.lastError.collectAsStateWithLifecycle()
    val voices by vm.voiceEngine.availableVoices.collectAsStateWithLifecycle()
    val lastVoiceReply by vm.lastVoiceReply.collectAsStateWithLifecycle()
    val isPlayingMusic by vm.isPlayingMusic.collectAsStateWithLifecycle()
    val activeTrackIndex by vm.activeTrackIndex.collectAsStateWithLifecycle()
    val musicRecommendations by vm.musicRecommendations.collectAsStateWithLifecycle()
    val codingOutput by vm.codingOutput.collectAsStateWithLifecycle()
    val codingBusy by vm.codingBusy.collectAsStateWithLifecycle()
    val browserSummary by vm.browserSummary.collectAsStateWithLifecycle()
    val browserBusy by vm.browserBusy.collectAsStateWithLifecycle()
    val screenshotAnalysis by vm.screenshotAnalysis.collectAsStateWithLifecycle()
    val screenshotBusy by vm.screenshotBusy.collectAsStateWithLifecycle()
    val connectionTests by vm.connectionTests.collectAsStateWithLifecycle()
    val testingProvider by vm.testingProvider.collectAsStateWithLifecycle()
    val ownerUnlocked by vm.ownerUnlocked.collectAsStateWithLifecycle()
    val motionDelta by vm.antiTheftMonitor.motionDelta.collectAsStateWithLifecycle()
    val files by vm.files.collectAsStateWithLifecycle()
    val currentFolder by vm.currentFolder.collectAsStateWithLifecycle()
    val notifSummary by vm.notifSummary.collectAsStateWithLifecycle()
    val notifBusy by vm.notifBusy.collectAsStateWithLifecycle()
    val isServiceRunning by BhavishyaForegroundService.isRunning.collectAsStateWithLifecycle()
    val cloudSyncState by vm.cloudSyncState.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        if (!toastMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toastMessage!!)
            vm.clearToast()
        }
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            if (route in primaryTabs.map { it.route }) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            } else {
                launchSingleTop = true
            }
        }
    }

    BhavishyaAITheme(darkTheme = settings.darkTheme) {
        CosmicBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail && currentRoute in primaryTabs.map { it.route }) {
                            NavigationBar(
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            ) {
                                primaryTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTop(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)) {
                                    primaryTabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTop(tab.route) },
                                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                            label = { Text(tab.label) },
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_HOME,
                                modifier = Modifier.weight(1f).fillMaxSize(),
                            ) {
                                composable(ROUTE_HOME) {
                                    DashboardScreen(
                                        settings = settings,
                                        voiceState = voiceState,
                                        emotion = emotion,
                                        amplitude = amplitude,
                                        memoryCount = memories.size,
                                        paytmCount = paytmTxs.size,
                                        notificationCount = notifLogs.size,
                                        onNavigate = ::navigateTop,
                                        onToggleTheme = { scope.launch { vm.settingsRepo.setDarkTheme(!settings.darkTheme) } },
                                        onToggleAvatarStyle = {
                                            vm.switchAvatarStyle(
                                                if (settings.avatarStyle == AvatarStyle.ANIME) AvatarStyle.ORB else AvatarStyle.ANIME
                                            )
                                        },
                                        onQuickAction = { action ->
                                            val res = when (action) {
                                                "whatsapp" -> vm.phoneControl.openWhatsApp()
                                                "youtube" -> vm.phoneControl.openYouTube()
                                                "instagram" -> vm.phoneControl.openInstagram()
                                                "paytm" -> vm.phoneControl.openPaytm()
                                                "dial" -> vm.phoneControl.prepareDialCall("")
                                                "sms" -> vm.phoneControl.prepareSms("", "")
                                                else -> ""
                                            }
                                            if (res.isNotBlank()) vm.showToast(res)
                                        },
                                        onQuickFlashlight = { on -> vm.showToast(vm.phoneControl.toggleFlashlight(on)) },
                                        onQuickVolumeUp = { vm.showToast(vm.phoneControl.adjustVolume(+1)) },
                                    )
                                }

                                composable(ROUTE_CHAT) {
                                    ChatScreen(
                                        settings = settings,
                                        chatState = chatState,
                                        messages = allMessages,
                                        sessionIds = sessionIds,
                                        memories = memories,
                                        voiceState = voiceState,
                                        onSendMessage = { text, bmp -> vm.sendMessage(text, bmp) },
                                        onStartVoice = { cb -> vm.voiceEngine.startListening(settings.languageTag, cb) },
                                        onStopVoice = { vm.voiceEngine.stopListening() },
                                        onSpeakText = { txt ->
                                            vm.voiceEngine.speak(txt, settings.languageTag, settings.preferredVoiceName, settings.speechRate, settings.speechPitch)
                                        },
                                        onConfirmAction = vm::confirmPendingAction,
                                        onDismissAction = vm::dismissPendingAction,
                                        onSelectSession = vm::selectSession,
                                        onNewSession = vm::startNewSession,
                                        onClearSession = vm::clearSession,
                                        onAddMemory = vm::addMemory,
                                        onDeleteMemory = vm::deleteMemory,
                                        onSaveCodeSnippet = vm::saveWorkspaceFile,
                                        onShowToast = vm::showToast,
                                    )
                                }

                                composable(ROUTE_VOICE) {
                                    fun startVoiceLoop() {
                                        vm.voiceEngine.startListening(settings.languageTag) { spoken ->
                                            vm.sendMessage(
                                                rawText = spoken,
                                                speakOutput = true,
                                                onVoiceFinished = {
                                                    if (settings.continuousVoiceMode) startVoiceLoop()
                                                },
                                            )
                                        }
                                    }
                                    VoiceScreen(
                                        settings = settings,
                                        voiceState = voiceState,
                                        emotion = emotion,
                                        amplitude = amplitude,
                                        partialTranscript = partialTranscript,
                                        lastReply = lastVoiceReply,
                                        voiceError = voiceError,
                                        onStartListening = ::startVoiceLoop,
                                        onStopAll = {
                                            vm.voiceEngine.stopListening()
                                            vm.voiceEngine.stopSpeaking()
                                        },
                                        onReplayVoice = {
                                            vm.voiceEngine.speak(lastVoiceReply, settings.languageTag, settings.preferredVoiceName, settings.speechRate, settings.speechPitch)
                                        },
                                        onSwitchAvatarStyle = vm::switchAvatarStyle,
                                        onSetLanguage = { tag -> scope.launch { vm.settingsRepo.setLanguageTag(tag) } },
                                        onSetRate = { r -> scope.launch { vm.settingsRepo.setSpeechRate(r) } },
                                        onSetPitch = { p -> scope.launch { vm.settingsRepo.setSpeechPitch(p) } },
                                        onSetContinuous = { c -> scope.launch { vm.settingsRepo.setContinuousVoice(c) } },
                                        onPermissionDenied = { vm.showToast("Microphone permission is required for voice chat.") },
                                    )
                                }

                                composable(ROUTE_MUSIC) {
                                    MusicPlayerScreen(
                                        tracks = tracks,
                                        activeIndex = activeTrackIndex,
                                        isPlaying = isPlayingMusic,
                                        recommendations = musicRecommendations,
                                        initialVolume = vm.phoneControl.getMediaVolumePercent(),
                                        onBack = { navController.popBackStack() },
                                        onPlayTrack = { t -> vm.showToast(vm.playTrack(t)) },
                                        onTogglePlayPause = vm::togglePlayPause,
                                        onNext = vm::nextTrack,
                                        onPrev = vm::prevTrack,
                                        onVolumeChange = vm.phoneControl::setMediaVolumePercent,
                                        onToggleFavorite = vm::toggleFavoriteTrack,
                                        onAddTrack = vm::addTrack,
                                        onDeleteTrack = vm::deleteTrack,
                                        onOpenYouTube = { vm.showToast(vm.phoneControl.openYouTube()) },
                                        onOpenSpotify = { vm.showToast(vm.phoneControl.openSpotify()) },
                                        onSearchYouTube = { q -> vm.showToast(vm.phoneControl.searchYouTube(q)) },
                                        onRecommend = vm::recommendSongs,
                                    )
                                }

                                composable(ROUTE_SECURITY) {
                                    SecurityScreen(
                                        settings = settings,
                                        ownerUnlocked = ownerUnlocked,
                                        motionDelta = motionDelta,
                                        events = securityEvents,
                                        onAuthResult = vm::setOwnerUnlocked,
                                        onToggleAntiTheft = vm::toggleAntiTheft,
                                        onSensitivityChange = { v ->
                                            vm.antiTheftMonitor.updateSensitivity(v)
                                            scope.launch { vm.settingsRepo.setMovementSensitivity(v) }
                                        },
                                        onToggleBiometricLock = { e -> scope.launch { vm.settingsRepo.setBiometricLock(e) } },
                                        onShowToast = vm::showToast,
                                    )
                                }

                                composable(ROUTE_PAYTM) {
                                    PaytmPaymentScreen(
                                        transactions = paytmTxs,
                                        screenshotAnalysis = screenshotAnalysis,
                                        screenshotBusy = screenshotBusy,
                                        onBack = { navController.popBackStack() },
                                        onAnalyzeScreenshot = vm::analyzeScreenshot,
                                        onPrepareUpiPayment = { upi, rec, amt, note ->
                                            vm.showToast(vm.phoneControl.openUpiPaymentReview(upi, rec, amt, note))
                                        },
                                        onDeleteTx = vm::deletePaytmTx,
                                    )
                                }

                                composable(ROUTE_BROWSER) {
                                    BrowserAssistantScreen(
                                        summaryOutput = browserSummary,
                                        isBusy = browserBusy,
                                        bookmarks = bookmarks,
                                        onBack = { navController.popBackStack() },
                                        onOpenUrl = { u -> vm.showToast(vm.phoneControl.openUrlInChrome(u)) },
                                        onSearchWeb = { q -> vm.showToast(vm.phoneControl.searchWeb(q)) },
                                        onSearchYouTube = { q -> vm.showToast(vm.phoneControl.searchYouTube(q)) },
                                        onSummarizeUrl = vm::summarizeWebpage,
                                        onDeleteBookmark = vm::deleteBookmark,
                                    )
                                }

                                composable(ROUTE_CODING) {
                                    CodingStudioScreen(
                                        codingOutput = codingOutput,
                                        codingBusy = codingBusy,
                                        files = files,
                                        currentFolder = currentFolder,
                                        onBack = { navController.popBackStack() },
                                        onRunPrompt = vm::runCodingPrompt,
                                        onRefreshFiles = vm::refreshFiles,
                                        onSearchFiles = vm::searchFiles,
                                        onCreateFolder = vm::createFolder,
                                        onSaveFile = vm::saveWorkspaceFile,
                                        onReadFile = vm.fileManager::readFile,
                                        onDeletePath = vm::deleteWorkspacePath,
                                        onShareFile = vm.fileManager::shareFile,
                                        onShowToast = vm::showToast,
                                    )
                                }

                                composable(ROUTE_NOTIFICATIONS) {
                                    NotificationsScreen(
                                        settings = settings,
                                        logs = notifLogs,
                                        summary = notifSummary,
                                        isBusy = notifBusy,
                                        onBack = { navController.popBackStack() },
                                        onSummarize = vm::summarizeNotifications,
                                        onSpeakSummary = { s ->
                                            vm.voiceEngine.speak(s, settings.languageTag, settings.preferredVoiceName, settings.speechRate, settings.speechPitch)
                                        },
                                        onToggleAnnounce = { e -> scope.launch { vm.settingsRepo.setAnnounceNotifications(e) } },
                                        onClearLogs = vm::clearNotifications,
                                        onPrepareReplyShare = { draft ->
                                            context.startActivity(
                                                Intent.createChooser(
                                                    Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, draft)
                                                    },
                                                    "Send Reply",
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        },
                                    )
                                }

                                composable(ROUTE_SETTINGS) {
                                    SettingsScreen(
                                        settings = settings,
                                        cloudSyncState = cloudSyncState,
                                        voices = voices,
                                        connectionTests = connectionTests,
                                        testingProvider = testingProvider,
                                        isServiceRunning = isServiceRunning,
                                        openAiMasked = vm.keyVault.maskedPreview(SecureKeyVault.SLOT_OPENAI_KEY),
                                        claudeMasked = vm.keyVault.maskedPreview(SecureKeyVault.SLOT_CLAUDE_KEY),
                                        novaMasked = vm.keyVault.maskedPreview(SecureKeyVault.SLOT_NOVA_KEY),
                                        onBack = { navController.popBackStack() },
                                        onSyncProfileNow = vm::syncProfileNow,
                                        onSignOut = {
                                            vm.stopCloudSync()
                                            signOutUser(context, scope)
                                        },
                                        onSaveUserName = { n -> scope.launch { vm.settingsRepo.setUserName(n); vm.syncProfileNow() } },
                                        onSetDarkTheme = { d -> scope.launch { vm.settingsRepo.setDarkTheme(d) } },
                                        onSetAvatarStyle = vm::switchAvatarStyle,
                                        onSetFloatingOrb = { f -> scope.launch { vm.settingsRepo.setFloatingOrb(f) } },
                                        onToggleSystemOverlay = vm::toggleSystemOverlay,
                                        onSetProvider = { p -> scope.launch { vm.settingsRepo.setActiveProvider(p) } },
                                        onSetGeminiModel = { m -> scope.launch { vm.settingsRepo.setGeminiModel(m) } },
                                        onSetAutoFallback = { f -> scope.launch { vm.settingsRepo.setAutoFallback(f) } },
                                        onSaveApiKey = vm::saveApiKey,
                                        onSaveNovaConfig = { url, model -> scope.launch { vm.settingsRepo.setNovaFlowConfig(url, model); vm.showToast("Nova Flow saved") } },
                                        onTestProvider = vm::testProvider,
                                        onSetVoiceName = { v -> scope.launch { vm.settingsRepo.setVoiceName(v) } },
                                        onSetAutoSpeak = { a -> scope.launch { vm.settingsRepo.setAutoSpeak(a) } },
                                        onToggleBackgroundService = vm::toggleBackgroundService,
                                        onSetBootStartup = { b -> scope.launch { vm.settingsRepo.setBootStartup(b) } },
                                        onPreviewVoice = {
                                            vm.voiceEngine.speak(
                                                "Namaste! Main Bhavishya AI hoon. Aapki awaaz aur settings taiyaar hain.",
                                                settings.languageTag,
                                                settings.preferredVoiceName,
                                                settings.speechRate,
                                                settings.speechPitch,
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        // Optional Movable Floating Assistant (works inside app with zero extra permission)
                        if (settings.floatingOrbEnabled) {
                            FloatingAssistantBubble(
                                style = settings.avatarStyle,
                                voiceState = voiceState,
                                emotion = emotion,
                                amplitude = amplitude,
                                onOpenVoice = { navigateTop(ROUTE_VOICE) },
                                onOpenChat = { navigateTop(ROUTE_CHAT) },
                                onToggleStyle = {
                                    vm.switchAvatarStyle(
                                        if (settings.avatarStyle == AvatarStyle.ANIME) AvatarStyle.ORB else AvatarStyle.ANIME
                                    )
                                },
                                onDismiss = { scope.launch { vm.settingsRepo.setFloatingOrb(false) } },
                            )
                        }
                    }
                }
            }
        }
    }
}
