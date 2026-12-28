package com.example.ui

import android.content.Context
import com.example.ai.AiBrainRepository
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.BhavishyaDatabase
import com.example.data.local.SecureKeyVault
import com.example.data.local.SettingsRepository
import com.example.system.AntiTheftMonitor
import com.example.system.BhavishyaFileManager
import com.example.system.PhoneControlManager
import com.example.voice.VoiceEngine

/**
 * Clean manual dependency container for Bhavishya AI (no heavyweight DI needed).
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: BhavishyaDatabase by lazy { BhavishyaDatabase.getInstance(appContext) }
    val cloudSync: CloudSyncRepository by lazy { CloudSyncRepository(appContext) }
    val keyVault: SecureKeyVault by lazy { SecureKeyVault(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val aiBrain: AiBrainRepository by lazy { AiBrainRepository(keyVault) }
    val voiceEngine: VoiceEngine by lazy { VoiceEngine(appContext) }
    val phoneControl: PhoneControlManager by lazy { PhoneControlManager(appContext) }
    val antiTheftMonitor: AntiTheftMonitor by lazy { AntiTheftMonitor(appContext) }
    val fileManager: BhavishyaFileManager by lazy { BhavishyaFileManager(appContext) }
}
