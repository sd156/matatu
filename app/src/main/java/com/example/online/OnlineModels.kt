package com.example.online

import androidx.annotation.Keep
import com.example.model.BannerTone
import com.example.model.CutThresholdOption
import com.example.model.GameRuleSettings
import com.example.model.JokerPower
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.RoundWinReason
import com.example.model.Suit
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties

enum class OnlineRoomStatus {
    WAITING,
    PLAYING,
    FINISHED;

    companion object {
        fun safeValueOf(raw: String?): OnlineRoomStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

enum class OnlineMoveType {
    PLAY,
    DRAW,
    PASS,
    NEXT_ROUND;

    companion object {
        fun safeValueOf(raw: String?): OnlineMoveType? =
            entries.firstOrNull { it.name == raw }
    }
}

object OnlineCardCodec {
    private val validCodeChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generateRoomCode(): String = buildString(6) {
        repeat(6) {
            append(validCodeChars.random())
        }
    }

    fun isValidRoomCode(raw: String): Boolean {
        val code = raw.trim().uppercase()
        return code.length == 6 && code.all { it in 'A'..'Z' || it in '0'..'9' }
    }

    fun sanitizeDisplayName(raw: String?, fallback: String): String {
        val cleaned = raw.orEmpty()
            .replace(Regex("[^a-zA-Z0-9 ._-]"), "")
            .trim()
            .take(24)
        return cleaned.ifEmpty { fallback }
    }

    fun encode(card: PlayingCard): String = "${card.rank.name}:${card.suit.name}:${card.id}"

    fun decode(encoded: String?): PlayingCard? {
        if (encoded.isNullOrBlank()) return null
        val parts = encoded.split(":")
        if (parts.size < 2) return null
        val rank = Rank.entries.firstOrNull { it.name == parts[0] } ?: return null
        val suit = Suit.entries.firstOrNull { it.name == parts[1] } ?: return null
        val id = parts.getOrNull(2)?.takeIf { it.isNotBlank() }
            ?: if (rank == Rank.JOKER) {
                if (suit.isRed) "JOKER_RED" else "JOKER_BLACK"
            } else "${rank.label}_${suit.name}"
        return PlayingCard(rank = rank, suit = suit, id = id)
    }

    fun rulesToMap(rules: GameRuleSettings): Map<String, Any> = mapOf(
        "enablePickTwo" to rules.enablePickTwo,
        "enablePickThree" to rules.enablePickThree,
        "allowStacking" to rules.allowStacking,
        "enableSkipCards" to rules.enableSkipCards,
        "enableWildAce" to rules.enableWildAce,
        "enableAceSpadesShield" to rules.enableAceSpadesShield,
        "enableCutterSeven" to rules.enableCutterSeven,
        "enableJokers" to rules.enableJokers,
        "jokerPower" to rules.jokerPower.name,
        "cutThreshold" to rules.cutThreshold.name,
        "enableTableJokes" to rules.enableTableJokes
    )

    fun rulesFromMap(map: Map<String, Any?>?, base: GameRuleSettings): GameRuleSettings {
        if (map == null) return base
        return base.copy(
            enablePickTwo = (map["enablePickTwo"] as? Boolean) ?: base.enablePickTwo,
            enablePickThree = (map["enablePickThree"] as? Boolean) ?: base.enablePickThree,
            allowStacking = (map["allowStacking"] as? Boolean) ?: base.allowStacking,
            enableSkipCards = (map["enableSkipCards"] as? Boolean) ?: base.enableSkipCards,
            enableWildAce = (map["enableWildAce"] as? Boolean) ?: base.enableWildAce,
            enableAceSpadesShield = (map["enableAceSpadesShield"] as? Boolean) ?: base.enableAceSpadesShield,
            enableCutterSeven = (map["enableCutterSeven"] as? Boolean) ?: base.enableCutterSeven,
            enableJokers = (map["enableJokers"] as? Boolean) ?: base.enableJokers,
            jokerPower = JokerPower.entries.firstOrNull { it.name == (map["jokerPower"] as? String) }
                ?: base.jokerPower,
            cutThreshold = CutThresholdOption.entries.firstOrNull { it.name == (map["cutThreshold"] as? String) }
                ?: base.cutThreshold,
            enableTableJokes = (map["enableTableJokes"] as? Boolean) ?: base.enableTableJokes
        )
    }
}

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "Host",
    val guestUid: String = "",
    val guestName: String = "",
    val memberUids: List<String> = emptyList(),
    val status: String = OnlineRoomStatus.WAITING.name,
    val roundNumber: Int = 1,
    val roundOver: Boolean = false,
    val turnSeat: Int = 0,
    val direction: Int = 1,
    val pendingPenalty: Int = 0,
    val pendingPenaltyRank: String = "",
    val activeSuit: String = Suit.SPADES.name,
    val topCard: String = "",
    val underCard: String = "",
    val cutterCard: String = "",
    val drawPileCount: Int = 0,
    val hostCardCount: Int = 0,
    val guestCardCount: Int = 0,
    val hostLastAction: String = "",
    val guestLastAction: String = "",
    val hostWins: Int = 0,
    val guestWins: Int = 0,
    val hasDrawnThisTurn: Boolean = false,
    val drawnPlayableCardId: String = "",
    val winnerUid: String = "",
    val winnerName: String = "",
    val winReason: String = "",
    val cutByName: String = "",
    val showdownHostCards: List<String> = emptyList(),
    val showdownGuestCards: List<String> = emptyList(),
    val hostPoints: Int = 0,
    val guestPoints: Int = 0,
    val hostCutInitiated: Boolean = false,
    val guestCutInitiated: Boolean = false,
    val bannerMsg: String = "",
    val bannerTone: String = BannerTone.GOLD.name,
    val rules: Map<String, Any?> = emptyMap(),
    val stakeCoins: Int = 0,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val statusEnum: OnlineRoomStatus get() = OnlineRoomStatus.safeValueOf(status)
    val activeSuitEnum: Suit get() = Suit.entries.firstOrNull { it.name == activeSuit } ?: Suit.SPADES
    val bannerToneEnum: BannerTone get() = BannerTone.entries.firstOrNull { it.name == bannerTone } ?: BannerTone.GOLD
    val winReasonEnum: RoundWinReason? get() = RoundWinReason.entries.firstOrNull { it.name == winReason }
    val penaltyRankEnum: Rank? get() = Rank.entries.firstOrNull { it.name == pendingPenaltyRank }
    val hasGuest: Boolean get() = guestUid.isNotBlank()
    val stakePotCoins: Int get() = if (stakeCoins > 0) stakeCoins * 2 else 0

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromSnapshot(doc: DocumentSnapshot): OnlineRoom? {
            if (!doc.exists()) return null
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
            val memberRaw = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val showHost = (data["showdownHostCards"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val showGuest = (data["showdownGuestCards"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val rulesMap = (data["rules"] as? Map<*, *>)?.entries
                ?.mapNotNull { (k, v) -> (k as? String)?.let { it to v } }
                ?.toMap() ?: emptyMap()
            val createdTs = (data["createdAt"] as? com.google.firebase.Timestamp)?.toDate()?.time ?: 0L
            val updatedTs = (data["updatedAt"] as? com.google.firebase.Timestamp)?.toDate()?.time ?: 0L

            return OnlineRoom(
                id = doc.id,
                hostUid = data["hostUid"] as? String ?: "",
                hostName = data["hostName"] as? String ?: "Host",
                guestUid = data["guestUid"] as? String ?: "",
                guestName = data["guestName"] as? String ?: "",
                memberUids = memberRaw,
                status = data["status"] as? String ?: OnlineRoomStatus.WAITING.name,
                roundNumber = (data["roundNumber"] as? Number)?.toInt() ?: 1,
                roundOver = data["roundOver"] as? Boolean ?: false,
                turnSeat = (data["turnSeat"] as? Number)?.toInt() ?: 0,
                direction = (data["direction"] as? Number)?.toInt() ?: 1,
                pendingPenalty = (data["pendingPenalty"] as? Number)?.toInt() ?: 0,
                pendingPenaltyRank = data["pendingPenaltyRank"] as? String ?: "",
                activeSuit = data["activeSuit"] as? String ?: Suit.SPADES.name,
                topCard = data["topCard"] as? String ?: "",
                underCard = data["underCard"] as? String ?: "",
                cutterCard = data["cutterCard"] as? String ?: "",
                drawPileCount = (data["drawPileCount"] as? Number)?.toInt() ?: 0,
                hostCardCount = (data["hostCardCount"] as? Number)?.toInt() ?: 0,
                guestCardCount = (data["guestCardCount"] as? Number)?.toInt() ?: 0,
                hostLastAction = data["hostLastAction"] as? String ?: "",
                guestLastAction = data["guestLastAction"] as? String ?: "",
                hostWins = (data["hostWins"] as? Number)?.toInt() ?: 0,
                guestWins = (data["guestWins"] as? Number)?.toInt() ?: 0,
                hasDrawnThisTurn = data["hasDrawnThisTurn"] as? Boolean ?: false,
                drawnPlayableCardId = data["drawnPlayableCardId"] as? String ?: "",
                winnerUid = data["winnerUid"] as? String ?: "",
                winnerName = data["winnerName"] as? String ?: "",
                winReason = data["winReason"] as? String ?: "",
                cutByName = data["cutByName"] as? String ?: "",
                showdownHostCards = showHost,
                showdownGuestCards = showGuest,
                hostPoints = (data["hostPoints"] as? Number)?.toInt() ?: 0,
                guestPoints = (data["guestPoints"] as? Number)?.toInt() ?: 0,
                hostCutInitiated = data["hostCutInitiated"] as? Boolean ?: false,
                guestCutInitiated = data["guestCutInitiated"] as? Boolean ?: false,
                bannerMsg = data["bannerMsg"] as? String ?: "",
                bannerTone = data["bannerTone"] as? String ?: BannerTone.GOLD.name,
                rules = rulesMap,
                stakeCoins = (data["stakeCoins"] as? Number)?.toInt()?.coerceIn(0, 2500) ?: 0,
                createdAtMs = createdTs,
                updatedAtMs = updatedTs
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class OnlineMove(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val actorUid: String = "",
    val type: String = "",
    val cardId: String = "",
    val suit: String = "",
    val initiateCut: Boolean = false,
    val processed: Boolean = false
) {
    val typeEnum: OnlineMoveType? get() = OnlineMoveType.safeValueOf(type)
    val suitEnum: Suit? get() = Suit.entries.firstOrNull { it.name == suit }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): OnlineMove? {
            if (!doc.exists()) return null
            val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
            return OnlineMove(
                id = doc.id,
                hostUid = data["hostUid"] as? String ?: "",
                actorUid = data["actorUid"] as? String ?: "",
                type = data["type"] as? String ?: "",
                cardId = data["cardId"] as? String ?: "",
                suit = data["suit"] as? String ?: "",
                initiateCut = data["initiateCut"] as? Boolean ?: false,
                processed = data["processed"] as? Boolean ?: false
            )
        }
    }
}

data class OnlineHostDeck(
    val drawPile: List<PlayingCard> = emptyList(),
    val discardHistory: List<PlayingCard> = emptyList()
)

data class OnlineSessionState(
    val activeRoomCode: String? = null,
    val isHost: Boolean = false,
    val statusMessage: String = "",
    val lastError: String? = null
)
