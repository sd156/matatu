package com.example.game

import com.example.model.GameRuleSettings
import com.example.model.HandSortMode
import com.example.model.PlayedCardVisual
import com.example.model.PlayerScoreEntry
import com.example.model.PlayerSeat
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.RoundSummary
import com.example.model.RoundWinReason
import com.example.model.Suit
import kotlin.random.Random

object MatatuEngine {

    private val botNames = listOf("Ssebo", "Namukasa", "Kato")

    fun createShuffledDeck(
        includeJokers: Boolean = false,
        random: Random = Random.Default
    ): MutableList<PlayingCard> {
        val deck = mutableListOf<PlayingCard>()
        for (suit in Suit.entries) {
            for (rank in Rank.entries) {
                if (rank == Rank.JOKER) continue
                deck.add(PlayingCard(rank = rank, suit = suit))
            }
        }
        if (includeJokers) {
            deck.add(PlayingCard(rank = Rank.JOKER, suit = Suit.HEARTS, id = "JOKER_RED"))
            deck.add(PlayingCard(rank = Rank.JOKER, suit = Suit.SPADES, id = "JOKER_BLACK"))
        }
        deck.shuffle(random)
        return deck
    }

    data class InitialDeal(
        val players: List<PlayerSeat>,
        val drawPile: List<PlayingCard>,
        val starterCard: PlayingCard,
        val cutterCard: PlayingCard
    )

    fun dealNewRound(
        playerCount: Int,
        existingPlayers: List<PlayerSeat> = emptyList(),
        rules: GameRuleSettings,
        random: Random = Random.Default
    ): InitialDeal {
        val clampedCount = playerCount.coerceIn(2, 4)
        val deck = createShuffledDeck(includeJokers = rules.enableJokers, random = random)

        val players = (0 until clampedCount).map { index ->
            val name = if (index == 0) "You" else botNames.getOrElse(index - 1) { "Bot $index" }
            val priorWins = existingPlayers.getOrNull(index)?.roundWins ?: 0
            val dealt = (0 until 7).map { deck.removeAt(0) }
            val hand = if (index == 0) sortHand(dealt, rules.sortMode) else dealt
            PlayerSeat(
                index = index,
                name = name,
                isHuman = index == 0,
                hand = hand,
                roundWins = priorWins,
                lastAction = ""
            )
        }

        // Choose a clean non-special starter card so opening turn is fair
        val starterIndex = deck.indexOfFirst { card ->
            card.rank != Rank.JOKER &&
                card.rank != Rank.ACE &&
                card.rank != Rank.TWO &&
                card.rank != Rank.SEVEN &&
                card.rank != Rank.EIGHT &&
                card.rank != Rank.JACK &&
                !(rules.enablePickThree && card.rank == Rank.THREE)
        }.takeIf { it >= 0 } ?: 0
        val starterCard = deck.removeAt(starterIndex)

        // Pick a non-Joker Cutter Card placed underneath/beside the deck
        val cutterIndex = deck.indexOfLast { !it.isJoker }.takeIf { it >= 0 } ?: deck.lastIndex
        val cutterCard = deck.removeAt(cutterIndex)

        return InitialDeal(
            players = players,
            drawPile = deck,
            starterCard = starterCard,
            cutterCard = cutterCard
        )
    }

    fun sortHand(hand: List<PlayingCard>, mode: HandSortMode): List<PlayingCard> {
        return when (mode) {
            HandSortMode.SUIT -> hand.sortedWith(
                compareBy<PlayingCard>({ if (it.isJoker) -1 else it.suit.sortOrder }, { -it.rank.sortOrder })
            )
            HandSortMode.RANK -> hand.sortedWith(
                compareBy<PlayingCard>({ -it.rank.sortOrder }, { it.suit.sortOrder })
            )
        }
    }

    fun canPlayCard(
        card: PlayingCard,
        topCard: PlayingCard,
        activeSuit: Suit,
        pendingPenalty: Int,
        pendingPenaltyRank: Rank?,
        rules: GameRuleSettings
    ): Boolean {
        if (pendingPenalty > 0) {
            // Ace of Spades blocks any Pick 2 / Pick 3 / Joker penalty if enabled
            if (rules.enableAceSpadesShield && card.isAceOfSpades) return true
            if (rules.allowStacking) {
                if (card.isJoker && rules.enableJokers && rules.jokerPower.cards > 0) return true
                if (pendingPenaltyRank != null && card.rank == pendingPenaltyRank) {
                    return true
                }
            }
            return false
        }

        // Jokers can always be played on any card when enabled
        if (card.isJoker && rules.enableJokers) return true

        // Aces are wild on any card when Wild Ace rule is enabled
        if (card.rank == Rank.ACE && rules.enableWildAce) return true

        // Match active suit (handles Ace/Joker suit overrides too) or rank
        return card.suit == activeSuit || card.rank == topCard.rank
    }

    fun playableCards(
        hand: List<PlayingCard>,
        topCard: PlayingCard,
        activeSuit: Suit,
        pendingPenalty: Int,
        pendingPenaltyRank: Rank?,
        rules: GameRuleSettings
    ): List<PlayingCard> {
        return hand.filter {
            canPlayCard(it, topCard, activeSuit, pendingPenalty, pendingPenaltyRank, rules)
        }
    }

    fun handPointValue(hand: List<PlayingCard>): Int {
        return hand.sumOf { it.pointValue }
    }

    fun isCutEligible(
        card: PlayingCard,
        handAfterRemovingCard: List<PlayingCard>,
        cutterCard: PlayingCard,
        rules: GameRuleSettings
    ): Boolean {
        if (!rules.enableCutterSeven) return false
        if (card.rank != Rank.SEVEN || card.suit != cutterCard.suit) return false
        if (handAfterRemovingCard.isEmpty()) return false // empty hand already wins directly
        val remainingPoints = handPointValue(handAfterRemovingCard)
        return remainingPoints <= rules.cutThreshold.maxPoints
    }

    fun hasCutReadyCard(
        hand: List<PlayingCard>,
        topCard: PlayingCard,
        activeSuit: Suit,
        pendingPenalty: Int,
        pendingPenaltyRank: Rank?,
        cutterCard: PlayingCard,
        rules: GameRuleSettings
    ): Boolean {
        if (!rules.enableCutterSeven) return false
        return hand.any { card ->
            canPlayCard(card, topCard, activeSuit, pendingPenalty, pendingPenaltyRank, rules) &&
                isCutEligible(card, hand - card, cutterCard, rules)
        }
    }

    fun nextSeatIndex(
        currentIndex: Int,
        playerCount: Int,
        steps: Int = 1,
        direction: Int = 1
    ): Int {
        val raw = (currentIndex + steps * direction) % playerCount
        return if (raw < 0) raw + playerCount else raw
    }

    data class DrawOutcome(
        val drawnCards: List<PlayingCard>,
        val remainingDrawPile: List<PlayingCard>,
        val remainingDiscardPile: List<PlayedCardVisual>,
        val didReshuffle: Boolean
    )

    fun drawCardsFromDeck(
        count: Int,
        drawPile: List<PlayingCard>,
        discardPile: List<PlayedCardVisual>,
        random: Random = Random.Default
    ): DrawOutcome {
        val currentDraw = drawPile.toMutableList()
        var currentDiscard = discardPile
        val drawn = mutableListOf<PlayingCard>()
        var reshuffled = false

        repeat(count) {
            if (currentDraw.isEmpty() && currentDiscard.size > 1) {
                val top = currentDiscard.last()
                val recycled = currentDiscard.dropLast(1).map { it.card }.shuffled(random)
                currentDraw.addAll(recycled)
                currentDiscard = listOf(top)
                reshuffled = true
            }
            if (currentDraw.isNotEmpty()) {
                drawn.add(currentDraw.removeAt(0))
            }
        }

        return DrawOutcome(
            drawnCards = drawn,
            remainingDrawPile = currentDraw,
            remainingDiscardPile = currentDiscard,
            didReshuffle = reshuffled
        )
    }

    fun buildRoundSummary(
        players: List<PlayerSeat>,
        cutterCard: PlayingCard,
        reason: RoundWinReason,
        emptyHandWinnerIndex: Int? = null,
        cutInitiatorIndex: Int? = null
    ): RoundSummary {
        val winnerIndex = when (reason) {
            RoundWinReason.EMPTY_HAND -> emptyHandWinnerIndex ?: 0
            RoundWinReason.CUT_SHOWDOWN -> {
                val minScore = players.minOf { handPointValue(it.hand) }
                val tiedPlayers = players.filter { handPointValue(it.hand) == minScore }
                tiedPlayers.firstOrNull { it.index == cutInitiatorIndex }?.index
                    ?: tiedPlayers.first().index
            }
        }

        val scores = players.map { seat ->
            PlayerScoreEntry(
                playerIndex = seat.index,
                name = seat.name,
                isHuman = seat.isHuman,
                points = handPointValue(seat.hand),
                remainingCards = seat.hand,
                isWinner = seat.index == winnerIndex,
                initiatedCut = seat.index == cutInitiatorIndex
            )
        }.sortedWith(compareBy<PlayerScoreEntry>({ !it.isWinner }, { it.points }))

        val winner = players.first { it.index == winnerIndex }
        val cutterName = cutInitiatorIndex?.let { idx -> players.firstOrNull { it.index == idx }?.name }

        return RoundSummary(
            winnerIndex = winnerIndex,
            winnerName = winner.name,
            humanWon = winner.isHuman,
            reason = reason,
            cutterSuit = cutterCard.suit,
            cutByName = cutterName,
            playerScores = scores
        )
    }

    fun penaltyValueFor(card: PlayingCard, rules: GameRuleSettings): Int {
        return when (card.rank) {
            Rank.TWO -> if (rules.enablePickTwo) 2 else 0
            Rank.THREE -> if (rules.enablePickThree) 3 else 0
            Rank.JOKER -> if (rules.enableJokers) rules.jokerPower.cards else 0
            else -> 0
        }
    }

    fun randomTilt(random: Random = Random.Default): Float {
        return (random.nextFloat() * 14f) - 7f
    }
}
