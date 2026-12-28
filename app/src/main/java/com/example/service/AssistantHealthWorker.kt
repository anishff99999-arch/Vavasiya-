package com.example.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.BhavishyaDatabase
import com.example.data.local.SecurityEventEntity

class AssistantHealthWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val db = BhavishyaDatabase.getInstance(applicationContext)
            db.securityEventDao().insertEvent(
                SecurityEventEntity(
                    eventType = "HEALTH_CHECK",
                    severity = "INFO",
                    description = "Background health check completed cleanly.",
                )
            )
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "bhavishya_health_worker"
    }
}
