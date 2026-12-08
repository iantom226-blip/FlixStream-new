package com.example.data.repository

import com.example.data.model.MediaItem
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserLibraryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/watchlist"
        emitAll(
            db.collection("users").document(uid).collection("watchlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/watchHistory"
        emitAll(
            db.collection("users").document(uid).collection("watchHistory")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchHistoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleWatchlist(
        userId: String,
        item: MediaItem,
        isCurrentlySaved: Boolean
    ): Result<Boolean> {
        val mediaKey = item.mediaKey
        val path = "users/$userId/watchlist/$mediaKey"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("watchlist").document(mediaKey)
            if (isCurrentlySaved) {
                docRef.delete().await()
                Result.success(false)
            } else {
                docRef.set(WatchlistItem.buildCreatePayload(uid, item)).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isCurrentlySaved) OperationType.DELETE else OperationType.CREATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun recordWatchProgress(
        userId: String,
        item: MediaItem,
        seasonNumber: Int,
        episodeNumber: Int,
        episodeTitle: String?,
        progressPercent: Int
    ): Result<Unit> {
        val mediaKey = item.mediaKey
        val path = "users/$userId/watchHistory/$mediaKey"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("watchHistory").document(mediaKey)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    WatchHistoryItem.buildUpdatePayload(
                        item = item,
                        seasonNumber = seasonNumber,
                        episodeNumber = episodeNumber,
                        episodeTitle = episodeTitle,
                        progressPercent = progressPercent
                    )
                ).await()
            } else {
                docRef.set(
                    WatchHistoryItem.buildCreatePayload(
                        userId = uid,
                        item = item,
                        seasonNumber = seasonNumber,
                        episodeNumber = episodeNumber,
                        episodeTitle = episodeTitle,
                        progressPercent = progressPercent
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromWatchHistory(userId: String, mediaKey: String): Result<Unit> {
        val path = "users/$userId/watchHistory/$mediaKey"
        return try {
            val uid = requireUserId(userId)
            require(mediaKey.isNotBlank())
            db.collection("users").document(uid).collection("watchHistory").document(mediaKey)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
