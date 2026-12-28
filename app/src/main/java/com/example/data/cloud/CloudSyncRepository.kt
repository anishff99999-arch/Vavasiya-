package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Authenticated Cloud Firestore repository scoped strictly to the signed-in Google user
 * using the provisioned named database ID (NEVER default database).
 */
class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun upsertUserProfile(
        displayName: String,
        email: String?,
        avatarStyle: String,
        preferredLanguage: String,
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val safeStyle = if (avatarStyle == "ORB") "ORB" else "ANIME"
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "displayName" to displayName.trim().ifEmpty { "User" }.take(80),
                    "email" to email?.take(120),
                    "avatarStyle" to safeStyle,
                    "preferredLanguage" to preferredLanguage.ifEmpty { "hi-IN" }.take(16),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifEmpty { "User" }.take(80),
                    "email" to email?.take(120),
                    "avatarStyle" to safeStyle,
                    "preferredLanguage" to preferredLanguage.ifEmpty { "hi-IN" }.take(16),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMemories(uid: String): Flow<List<CloudMemory>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/memories"
        emitAll(
            db.collection("users").document(uid).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMemory(key: String, value: String, category: String): Result<String> {
        var docPath = "users/unauthenticated/memories"
        return try {
            val uid = requireUserId()
            val cleanKey = key.trim().take(80)
            val cleanVal = value.trim().take(500)
            val cleanCat = category.trim().ifEmpty { "Preference" }.take(40)
            require(cleanKey.isNotEmpty() && cleanVal.isNotEmpty()) { "Memory key and value are required." }

            val ref = db.collection("users").document(uid).collection("memories").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "key" to cleanKey,
                    "value" to cleanVal,
                    "category" to cleanCat,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var docPath = "users/unauthenticated/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("memories").document(memoryId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMessage(
        sessionId: String,
        role: String,
        content: String,
        providerLabel: String? = null,
        modelLabel: String? = null,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/messages"
        return try {
            val uid = requireUserId()
            val validRole = if (role in setOf("user", "assistant", "system")) role else "user"
            val cleanContent = content.trim().take(12000)
            if (cleanContent.isEmpty()) return Result.success(Unit)
            val ref = db.collection("users").document(uid).collection("messages").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "sessionId" to sessionId.trim().ifEmpty { "default" }.take(80),
                "role" to validRole,
                "content" to cleanContent,
                "providerLabel" to providerLabel?.takeIf { it.isNotBlank() }?.take(60),
                "modelLabel" to modelLabel?.takeIf { it.isNotBlank() }?.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTrack(
        title: String,
        artist: String,
        queryOrUrl: String,
        durationLabel: String? = "3:30",
        favorite: Boolean = false,
    ): Result<String> {
        var docPath = "users/unauthenticated/tracks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Track title is required." }
            val ref = db.collection("users").document(uid).collection("tracks").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "artist" to artist.trim().ifEmpty { "Unknown Artist" }.take(100),
                "queryOrUrl" to queryOrUrl.trim().ifEmpty { cleanTitle }.take(250),
                "durationLabel" to durationLabel?.takeIf { it.isNotBlank() }?.take(20),
                "favorite" to favorite,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTrackFavorite(trackId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/tracks/$trackId"
        return try {
            val uid = requireUserId()
            require(trackId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("tracks").document(trackId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
