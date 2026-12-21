package com.example.online

import android.content.Context
import com.example.R
import com.example.model.BannerTone
import com.example.model.GameRuleSettings
import com.example.model.PlayingCard
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

enum class CommitOutcome {
    SYNCED,
    QUEUED_OFFLINE,
    FAILED
}

data class RoomSnapshotEvent(
    val room: OnlineRoom?,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean
)

class OnlineMatchRepository(context: Context) {

    private val db: FirebaseFirestore = OnlineDbProvider.get(context)

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun roomsCollection() = db.collection("online_rooms")

    private fun roomDoc(roomCode: String) = roomsCollection().document(roomCode.trim().uppercase())

    fun observeWaitingRooms(): Flow<List<OnlineRoom>> = callbackFlow {
        if (Firebase.auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = roomsCollection()
            .whereEqualTo("status", OnlineRoomStatus.WAITING.name)
            .limit(15)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "online_rooms")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val rooms = snapshot?.documents
                ?.mapNotNull { OnlineRoom.fromSnapshot(it) }
                ?.filter { !it.hasGuest }
                ?.sortedByDescending { it.updatedAtMs }
                ?: emptyList()
            trySend(rooms)
        }
        awaitClose { listener.remove() }
    }

    fun observeMyRooms(uid: String): Flow<List<OnlineRoom>> = callbackFlow {
        if (uid.isBlank() || Firebase.auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = roomsCollection()
            .whereArrayContains("memberUids", uid)
            .limit(15)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "online_rooms")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val rooms = snapshot?.documents
                ?.mapNotNull { OnlineRoom.fromSnapshot(it) }
                ?.filter { it.statusEnum != OnlineRoomStatus.FINISHED }
                ?.sortedByDescending { it.updatedAtMs }
                ?: emptyList()
            trySend(rooms)
        }
        awaitClose { listener.remove() }
    }

    fun observeRoomWithMeta(roomCode: String): Flow<RoomSnapshotEvent> = callbackFlow {
        val code = roomCode.trim().uppercase()
        if (Firebase.auth.currentUser == null || !OnlineCardCodec.isValidRoomCode(code)) {
            trySend(RoomSnapshotEvent(null, isFromCache = false, hasPendingWrites = false))
            close()
            return@callbackFlow
        }
        val listener = roomDoc(code).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, "online_rooms/$code")
                return@addSnapshotListener
            }
            val meta = snapshot?.metadata
            trySend(
                RoomSnapshotEvent(
                    room = snapshot?.let { OnlineRoom.fromSnapshot(it) },
                    isFromCache = meta?.isFromCache == true,
                    hasPendingWrites = meta?.hasPendingWrites() == true
                )
            )
        }
        awaitClose { listener.remove() }
    }

    fun observeMyHand(roomCode: String, ownerUid: String): Flow<List<PlayingCard>> = callbackFlow {
        val code = roomCode.trim().uppercase()
        if (Firebase.auth.currentUser == null || ownerUid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = roomDoc(code)
            .collection("private_hands")
            .document(ownerUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val mapped = handleFirestoreError(error, OperationType.GET, "online_rooms/$code/private_hands/$ownerUid")
                    close(mapped)
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val cards = (data?.get("cards") as? List<*>)
                    ?.mapNotNull { OnlineCardCodec.decode(it as? String) }
                    ?: emptyList()
                trySend(cards)
            }
        awaitClose { listener.remove() }
    }

    suspend fun fetchMyHand(roomCode: String, ownerUid: String): List<PlayingCard>? {
        val code = roomCode.trim().uppercase()
        if (Firebase.auth.currentUser == null || ownerUid.isBlank()) return null
        return try {
            val snapshot = withTimeoutOrNull(8_000L) {
                roomDoc(code)
                    .collection("private_hands")
                    .document(ownerUid)
                    .get()
                    .await()
            } ?: return null
            if (!snapshot.exists()) return emptyList()
            val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            (data?.get("cards") as? List<*>)
                ?.mapNotNull { OnlineCardCodec.decode(it as? String) }
                ?: emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "online_rooms/$code/private_hands/$ownerUid")
            null
        }
    }

    fun observePendingMoves(roomCode: String, hostUid: String): Flow<List<OnlineMove>> = callbackFlow {
        val code = roomCode.trim().uppercase()
        if (Firebase.auth.currentUser == null || hostUid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = roomDoc(code)
            .collection("moves")
            .whereEqualTo("hostUid", hostUid)
            .whereEqualTo("processed", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "online_rooms/$code/moves")
                    return@addSnapshotListener
                }
                val moves = snapshot?.documents
                    ?.mapNotNull { OnlineMove.fromSnapshot(it) }
                    ?: emptyList()
                trySend(moves)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createWaitingRoom(
        hostDisplayName: String,
        rules: GameRuleSettings,
        stakeCoins: Int = 0
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanName = OnlineCardCodec.sanitizeDisplayName(hostDisplayName, "Host")
            val code = OnlineCardCodec.generateRoomCode()
            val validStake = stakeCoins.takeIf { it in setOf(0, 100, 250, 500, 1000, 2500) } ?: 0
            val payload = hashMapOf<String, Any>(
                "hostUid" to uid,
                "hostName" to cleanName,
                "memberUids" to listOf(uid),
                "status" to OnlineRoomStatus.WAITING.name,
                "roundNumber" to 1,
                "roundOver" to false,
                "turnSeat" to 0,
                "direction" to 1,
                "pendingPenalty" to 0,
                "activeSuit" to "SPADES",
                "topCard" to "",
                "cutterCard" to "",
                "drawPileCount" to 0,
                "hostCardCount" to 0,
                "guestCardCount" to 0,
                "hostLastAction" to "Waiting for challenger",
                "guestLastAction" to "",
                "hostWins" to 0,
                "guestWins" to 0,
                "hasDrawnThisTurn" to false,
                "rules" to OnlineCardCodec.rulesToMap(rules),
                "stakeCoins" to validStake,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomDoc(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.CREATE, "online_rooms"))
        }
    }

    suspend fun joinRoom(
        rawCode: String,
        guestDisplayName: String,
        currentBalance: Int = Int.MAX_VALUE
    ): Result<OnlineRoom> {
        val code = rawCode.trim().uppercase()
        if (!OnlineCardCodec.isValidRoomCode(code)) {
            return Result.failure(IllegalArgumentException("Enter a 6-character room code."))
        }
        return try {
            val uid = requireUserId()
            val snap = roomDoc(code).get().await()
            val room = OnlineRoom.fromSnapshot(snap)
                ?: return Result.failure(IllegalStateException("Room $code not found."))

            if (uid in room.memberUids) {
                return Result.success(room)
            }
            if (room.statusEnum != OnlineRoomStatus.WAITING || room.hasGuest) {
                return Result.failure(IllegalStateException("Room $code is already full."))
            }
            if (room.stakeCoins > 0 && currentBalance < room.stakeCoins) {
                return Result.failure(
                    IllegalStateException("Need ${room.stakeCoins} practice coins for room $code. Claim free coins in Stake & Coins!")
                )
            }

            val cleanName = OnlineCardCodec.sanitizeDisplayName(guestDisplayName, "Challenger")
            val update = hashMapOf<String, Any>(
                "guestUid" to uid,
                "guestName" to cleanName,
                "memberUids" to listOf(room.hostUid, uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomDoc(code).update(update).await()
            Result.success(room.copy(guestUid = uid, guestName = cleanName, memberUids = listOf(room.hostUid, uid)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, "online_rooms/$code"))
        }
    }

    suspend fun commitHostMatchState(
        roomCode: String,
        room: OnlineRoom,
        hostHand: List<PlayingCard>,
        guestHand: List<PlayingCard>,
        drawPile: List<PlayingCard>,
        discardHistory: List<PlayingCard>,
        processedMoveId: String? = null,
        includeHostHand: Boolean = true,
        includeGuestHand: Boolean = true,
        includeDeck: Boolean = true
    ): CommitOutcome {
        val code = roomCode.trim().uppercase()
        return try {
            val uid = requireUserId()
            if (room.hostUid != uid || room.guestUid.isBlank()) {
                return CommitOutcome.FAILED
            }
            val batch = db.batch()
            val roomRef = roomDoc(code)

            val roomPayload = linkedMapOf<String, Any>(
                "status" to room.status,
                "roundNumber" to room.roundNumber.coerceIn(1, 999),
                "roundOver" to room.roundOver,
                "turnSeat" to room.turnSeat.coerceIn(0, 1),
                "direction" to if (room.direction >= 0) 1 else -1,
                "pendingPenalty" to room.pendingPenalty.coerceIn(0, 60),
                "pendingPenaltyRank" to (room.pendingPenaltyRank.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                "activeSuit" to room.activeSuit,
                "topCard" to room.topCard.take(40),
                "underCard" to (room.underCard.takeIf { it.isNotBlank() }?.take(40) ?: FieldValue.delete()),
                "cutterCard" to room.cutterCard.take(40),
                "drawPileCount" to drawPile.size.coerceIn(0, 54),
                "hostCardCount" to hostHand.size.coerceIn(0, 54),
                "guestCardCount" to guestHand.size.coerceIn(0, 54),
                "hostLastAction" to room.hostLastAction.take(80),
                "guestLastAction" to room.guestLastAction.take(80),
                "hostWins" to room.hostWins.coerceIn(0, 999),
                "guestWins" to room.guestWins.coerceIn(0, 999),
                "hasDrawnThisTurn" to room.hasDrawnThisTurn,
                "drawnPlayableCardId" to (room.drawnPlayableCardId.takeIf { it.isNotBlank() }?.take(40) ?: FieldValue.delete()),
                "winnerUid" to (room.winnerUid.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                "winnerName" to (room.winnerName.takeIf { it.isNotBlank() }?.take(24) ?: FieldValue.delete()),
                "winReason" to (room.winReason.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                "cutByName" to (room.cutByName.takeIf { it.isNotBlank() }?.take(24) ?: FieldValue.delete()),
                "showdownHostCards" to (room.showdownHostCards.takeIf { it.isNotEmpty() }?.take(54) ?: FieldValue.delete()),
                "showdownGuestCards" to (room.showdownGuestCards.takeIf { it.isNotEmpty() }?.take(54) ?: FieldValue.delete()),
                "hostPoints" to room.hostPoints.coerceIn(0, 600),
                "guestPoints" to room.guestPoints.coerceIn(0, 600),
                "hostCutInitiated" to room.hostCutInitiated,
                "guestCutInitiated" to room.guestCutInitiated,
                "bannerMsg" to (room.bannerMsg.takeIf { it.isNotBlank() }?.take(140) ?: FieldValue.delete()),
                "bannerTone" to room.bannerTone,
                "rules" to room.rules,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            batch.update(roomRef, roomPayload)

            // Skip rewriting unchanged hands/deck to cut mobile data usage per turn.
            if (includeHostHand) {
                val hostHandPayload = mapOf(
                    "hostUid" to uid,
                    "ownerUid" to uid,
                    "cards" to hostHand.take(54).map { OnlineCardCodec.encode(it) },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(roomRef.collection("private_hands").document(uid), hostHandPayload)
            }

            if (includeGuestHand) {
                val guestHandPayload = mapOf(
                    "hostUid" to uid,
                    "ownerUid" to room.guestUid,
                    "cards" to guestHand.take(54).map { OnlineCardCodec.encode(it) },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(roomRef.collection("private_hands").document(room.guestUid), guestHandPayload)
            }

            if (includeDeck) {
                val deckPayload = mapOf(
                    "hostUid" to uid,
                    "drawPile" to drawPile.take(54).map { OnlineCardCodec.encode(it) },
                    "discardHistory" to discardHistory.takeLast(54).map { OnlineCardCodec.encode(it) },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(roomRef.collection("host_secret").document("deck"), deckPayload)
            }

            if (!processedMoveId.isNullOrBlank()) {
                val moveRef = roomRef.collection("moves").document(processedMoveId)
                batch.update(moveRef, mapOf("processed" to true))
            }

            val completed = withTimeoutOrNull(8_000L) {
                batch.commit().await()
                true
            }
            if (completed == true) CommitOutcome.SYNCED else CommitOutcome.QUEUED_OFFLINE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "online_rooms/$code")
            CommitOutcome.FAILED
        }
    }

    suspend fun loadHandAndDeckAsHost(roomCode: String, hostUid: String, guestUid: String): Triple<List<PlayingCard>, List<PlayingCard>, OnlineHostDeck>? {
        val code = roomCode.trim().uppercase()
        return try {
            val roomRef = roomDoc(code)
            val hostSnap = roomRef.collection("private_hands").document(hostUid).get().await()
            val guestSnap = roomRef.collection("private_hands").document(guestUid).get().await()
            val deckSnap = roomRef.collection("host_secret").document("deck").get().await()

            val hostCards = (hostSnap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.get("cards") as? List<*>)
                ?.mapNotNull { OnlineCardCodec.decode(it as? String) } ?: emptyList()
            val guestCards = (guestSnap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.get("cards") as? List<*>)
                ?.mapNotNull { OnlineCardCodec.decode(it as? String) } ?: emptyList()
            val deckData = deckSnap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val drawPile = (deckData?.get("drawPile") as? List<*>)
                ?.mapNotNull { OnlineCardCodec.decode(it as? String) } ?: emptyList()
            val discardHistory = (deckData?.get("discardHistory") as? List<*>)
                ?.mapNotNull { OnlineCardCodec.decode(it as? String) } ?: emptyList()

            Triple(hostCards, guestCards, OnlineHostDeck(drawPile, discardHistory))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "online_rooms/$code")
            null
        }
    }

    suspend fun submitGuestMove(
        roomCode: String,
        hostUid: String,
        type: OnlineMoveType,
        cardId: String? = null,
        suit: String? = null,
        initiateCut: Boolean = false
    ): CommitOutcome {
        val code = roomCode.trim().uppercase()
        return try {
            val uid = requireUserId()
            val moveId = "m_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val payload = linkedMapOf<String, Any?>(
                "hostUid" to hostUid,
                "actorUid" to uid,
                "type" to type.name,
                "cardId" to cardId?.take(40),
                "suit" to suit,
                "initiateCut" to if (type == OnlineMoveType.PLAY) initiateCut else null,
                "processed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val acked = withTimeoutOrNull(8_000L) {
                roomDoc(code).collection("moves").document(moveId).set(payload).await()
                true
            }
            if (acked == true) CommitOutcome.SYNCED else CommitOutcome.QUEUED_OFFLINE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "online_rooms/$code/moves")
            CommitOutcome.FAILED
        }
    }

    suspend fun markMoveProcessed(roomCode: String, moveId: String): Result<Unit> {
        val code = roomCode.trim().uppercase()
        return try {
            roomDoc(code).collection("moves").document(moveId)
                .update(mapOf("processed" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, "online_rooms/$code/moves/$moveId"))
        }
    }

    suspend fun closeOrLeaveRoom(roomCode: String, room: OnlineRoom): Result<Unit> {
        val code = roomCode.trim().uppercase()
        return try {
            val uid = requireUserId()
            if (room.hostUid == uid && room.statusEnum == OnlineRoomStatus.WAITING) {
                roomDoc(code).delete().await()
            } else if (room.statusEnum != OnlineRoomStatus.FINISHED) {
                val leaveName = if (room.hostUid == uid) room.hostName else room.guestName.ifBlank { "Player" }
                roomDoc(code).update(
                    mapOf(
                        "status" to OnlineRoomStatus.FINISHED.name,
                        "bannerMsg" to "$leaveName left the table",
                        "bannerTone" to BannerTone.CRIMSON.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, "online_rooms/$code"))
        }
    }
}
