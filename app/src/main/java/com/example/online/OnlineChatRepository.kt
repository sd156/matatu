package com.example.online

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class OnlineChatRepository(context: Context) {
    private val db: FirebaseFirestore = OnlineDbProvider.get(context)

    suspend fun updatePresence(uid: String, displayName: String): Result<Unit> {
        if (uid.isBlank() || Firebase.auth.currentUser == null) {
            return Result.failure(IllegalStateException("Not signed in."))
        }
        return try {
            val cleanName = OnlineCardCodec.sanitizeDisplayName(displayName, "Player")
            val ref = db.collection("global_presence").document(uid)
            val payload = mapOf(
                "uid" to uid,
                "displayName" to cleanName,
                "lastSeen" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.WRITE, "global_presence/$uid"))
        }
    }

    suspend fun removePresence(uid: String): Result<Unit> {
        if (uid.isBlank() || Firebase.auth.currentUser == null) return Result.success(Unit)
        return try {
            db.collection("global_presence").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.DELETE, "global_presence/$uid"))
        }
    }

    fun observeOnlinePlayers(currentUid: String): Flow<List<OnlinePresence>> = callbackFlow {
        if (Firebase.auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = db.collection("global_presence")
            .orderBy("lastSeen", Query.Direction.DESCENDING)
            .limit(25)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "global_presence")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val now = System.currentTimeMillis()
            val players = snapshot?.documents
                ?.mapNotNull { OnlinePresence.fromSnapshot(it) }
                ?.filter { p ->
                    p.uid == currentUid || p.lastSeenMs == 0L || (now - p.lastSeenMs) in -60_000L..180_000L
                }
                ?.sortedWith(compareByDescending<OnlinePresence> { it.uid == currentUid }.thenByDescending { it.lastSeenMs })
                ?: emptyList()
            trySend(players)
        }
        awaitClose { listener.remove() }
    }

    fun observeLobbyChat(): Flow<List<LobbyMessage>> = callbackFlow {
        if (Firebase.auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = db.collection("global_lobby_chat")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(35)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "global_lobby_chat")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val messages = snapshot?.documents
                ?.mapNotNull { LobbyMessage.fromSnapshot(it) }
                ?.sortedBy { it.createdAtMs }
                ?: emptyList()
            trySend(messages)
        }
        awaitClose { listener.remove() }
    }

    suspend fun sendLobbyMessage(senderUid: String, senderName: String, text: String): Result<Unit> {
        if (senderUid.isBlank() || Firebase.auth.currentUser == null) {
            return Result.failure(IllegalStateException("Please sign in first."))
        }
        val cleanText = text.trim().take(300)
        if (cleanText.isEmpty()) return Result.success(Unit)
        val cleanName = OnlineCardCodec.sanitizeDisplayName(senderName, "Player")
        return try {
            val msgId = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val payload = mapOf(
                "senderUid" to senderUid,
                "senderName" to cleanName,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("global_lobby_chat").document(msgId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.CREATE, "global_lobby_chat"))
        }
    }
}
