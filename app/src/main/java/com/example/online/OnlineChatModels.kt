package com.example.online

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class OnlinePresence(
    @DocumentId val uid: String = "",
    val displayName: String = "",
    val lastSeenMs: Long = 0L
) {
    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): OnlinePresence? {
            if (!doc.exists()) return null
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
            val lastSeenTs = (data["lastSeen"] as? Timestamp)?.toDate()?.time ?: 0L
            return OnlinePresence(
                uid = doc.id,
                displayName = data["displayName"] as? String ?: "Player",
                lastSeenMs = lastSeenTs
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class LobbyMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val createdAtMs: Long = 0L
) {
    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): LobbyMessage? {
            if (!doc.exists()) return null
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
            val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
            return LobbyMessage(
                id = doc.id,
                senderUid = data["senderUid"] as? String ?: "",
                senderName = data["senderName"] as? String ?: "Player",
                text = data["text"] as? String ?: "",
                createdAtMs = createdTs
            )
        }
    }
}
