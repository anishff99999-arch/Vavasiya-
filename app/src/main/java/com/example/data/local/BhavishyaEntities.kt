package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val providerLabel: String = "",
    val modelLabel: String = "",
    val codeLanguage: String = "",
    val isError: Boolean = false,
    val hasImageAttachment: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ai_memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val value: String,
    val category: String = "Preference", // Preference, Profile, Project, Contact
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "paytm_transactions")
data class PaytmTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceApp: String,
    val direction: String, // RECEIVED, PAID, UNKNOWN
    val amount: String,
    val counterparty: String,
    val status: String, // SUCCESS, FAILED, PENDING, SUSPICIOUS
    val upiRef: String = "",
    val rawSnippet: String = "",
    val riskScore: Int = 0, // 0..100
    val riskNotes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlist_tracks")
data class PlaylistTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val sourceType: String = "YOUTUBE", // YOUTUBE, SPOTIFY, VOICE_SEARCH
    val queryOrUrl: String,
    val durationLabel: String = "3:30",
    val isFavorite: Boolean = false,
    val orderIndex: Int = 0,
)

@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val summary: String = "",
    val replyDraft: String = "",
    val isImportant: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "security_events")
data class SecurityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String, // AUTH_SUCCESS, AUTH_FAILED, MOVEMENT_ALERT, SETTING_CHANGED
    val severity: String, // INFO, WARNING, CRITICAL
    val description: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "browser_bookmarks")
data class BrowserBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val lastSummary: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)
