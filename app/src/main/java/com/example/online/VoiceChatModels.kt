package com.example.online

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

enum class TableChatKind {
    VOICE,
    TEXT;

    companion object {
        fun safeValueOf(raw: String?): TableChatKind =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

@IgnoreExtraProperties
data class TableChatMessage(
    @DocumentId val id: String = "",
    val kind: String = TableChatKind.TEXT.name,
    val senderUid: String = "",
    val senderName: String = "Player",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val audioBase64: String = "",
    val durationMs: Int = 0,
    val createdAtMs: Long = 0L
) {
    val kindEnum: TableChatKind get() = TableChatKind.safeValueOf(kind)
    val isVoice: Boolean get() = kindEnum == TableChatKind.VOICE && audioBase64.isNotBlank()

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): TableChatMessage? {
            if (!doc.exists()) return null
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
            val members = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val createdTs = (data["createdAt"] as? com.google.firebase.Timestamp)?.toDate()?.time ?: 0L
            return TableChatMessage(
                id = doc.id,
                kind = data["kind"] as? String ?: TableChatKind.TEXT.name,
                senderUid = data["senderUid"] as? String ?: "",
                senderName = data["senderName"] as? String ?: "Player",
                memberUids = members,
                text = data["text"] as? String ?: "",
                audioBase64 = data["audioBase64"] as? String ?: "",
                durationMs = (data["durationMs"] as? Number)?.toInt() ?: 0,
                createdAtMs = createdTs
            )
        }
    }
}

class TableVoiceRepository(context: Context) {

    private val db: FirebaseFirestore = OnlineDbProvider.get(context)

    private fun clipsCollection(roomCode: String) =
        db.collection("online_rooms")
            .document(roomCode.trim().uppercase())
            .collection("voice_clips")

    fun observeConversation(roomCode: String, myUid: String): Flow<List<TableChatMessage>> = callbackFlow {
        val code = roomCode.trim().uppercase()
        if (myUid.isBlank() || Firebase.auth.currentUser == null || !OnlineCardCodec.isValidRoomCode(code)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = clipsCollection(code)
            .whereArrayContains("memberUids", myUid)
            .limit(30)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "online_rooms/$code/voice_clips")
                return@addSnapshotListener
            }
            val items = snapshot?.documents
                ?.mapNotNull { TableChatMessage.fromSnapshot(it) }
                ?.sortedBy { it.createdAtMs }
                ?: emptyList()
            trySend(items)
        }
        awaitClose { listener.remove() }
    }

    suspend fun sendVoiceClip(
        roomCode: String,
        memberUids: List<String>,
        senderName: String,
        audioBase64: String,
        durationMs: Int
    ): CommitOutcome {
        val uid = Firebase.auth.currentUser?.uid ?: return CommitOutcome.FAILED
        val code = roomCode.trim().uppercase()
        if (memberUids.size != 2 || uid !in memberUids) return CommitOutcome.FAILED
        if (audioBase64.length < 16 || audioBase64.length > MAX_BASE64_LENGTH) return CommitOutcome.FAILED
        val cleanDuration = durationMs.coerceIn(200, MAX_DURATION_MS)
        val cleanName = OnlineCardCodec.sanitizeDisplayName(senderName, "Player")
        val id = "v_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "kind" to TableChatKind.VOICE.name,
            "senderUid" to uid,
            "senderName" to cleanName,
            "memberUids" to memberUids,
            "audioBase64" to audioBase64,
            "durationMs" to cleanDuration,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            val acked = withTimeoutOrNull(10_000L) {
                clipsCollection(code).document(id).set(payload).await()
                true
            }
            if (acked == true) CommitOutcome.SYNCED else CommitOutcome.QUEUED_OFFLINE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "online_rooms/$code/voice_clips")
            CommitOutcome.FAILED
        }
    }

    suspend fun sendTextMessage(
        roomCode: String,
        memberUids: List<String>,
        senderName: String,
        text: String
    ): CommitOutcome {
        val uid = Firebase.auth.currentUser?.uid ?: return CommitOutcome.FAILED
        val code = roomCode.trim().uppercase()
        val cleanText = text.trim().take(200)
        if (cleanText.isEmpty()) return CommitOutcome.SYNCED
        if (memberUids.size != 2 || uid !in memberUids) return CommitOutcome.FAILED
        val cleanName = OnlineCardCodec.sanitizeDisplayName(senderName, "Player")
        val id = "t_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = mapOf(
            "kind" to TableChatKind.TEXT.name,
            "senderUid" to uid,
            "senderName" to cleanName,
            "memberUids" to memberUids,
            "text" to cleanText,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            val acked = withTimeoutOrNull(8_000L) {
                clipsCollection(code).document(id).set(payload).await()
                true
            }
            if (acked == true) CommitOutcome.SYNCED else CommitOutcome.QUEUED_OFFLINE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "online_rooms/$code/voice_clips")
            CommitOutcome.FAILED
        }
    }

    companion object {
        const val MAX_DURATION_MS = 15_000
        const val MAX_BASE64_LENGTH = 60_000
    }
}
