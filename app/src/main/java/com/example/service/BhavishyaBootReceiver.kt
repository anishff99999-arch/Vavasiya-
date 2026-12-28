package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit

class BhavishyaBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = runCatching {
            runBlocking {
                SettingsRepository(context).settingsFlow.first().bootStartupEnabled
            }
        }.getOrDefault(false)

        if (enabled) {
            val work = PeriodicWorkRequestBuilder<AssistantHealthWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                AssistantHealthWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                work,
            )
            // Note: Android 15/16 restricts starting certain foreground services directly from boot.
            // Schedule a clean notification reminder so the user can tap to reactivate.
            BhavishyaForegroundService.postAlertNotification(
                context,
                BhavishyaForegroundService.CHANNEL_ASSISTANT,
                "Bhavishya AI Ready",
                "Tap to resume your background assistant and voice services.",
                id = 2010,
            )
        }
    }
}
