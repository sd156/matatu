package com.example.game

import com.example.model.BotDifficulty
import com.example.model.GameRuleSettings
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.Suit

data class BotDecision(
    val cardToPlay: PlayingCard?,
    val chosenSuit: Suit? = null,
    val shouldCut: Boolean = false
)

object MatatuAi {

    fun chooseMove(
        hand: List<PlayingCard>,
        topCard: PlayingCard,
        activeSuit: Suit,
        pendingPenalty: Int,
        pendingPenaltyRank: Rank?,
        cutterCard: PlayingCard,
        opponentMinCards: Int,
        rules: GameRuleSettings
    ): BotDecision {
        val playable = MatatuEngine.playableCards(
            hand = hand,
            topCard = topCard,
            activeSuit = activeSuit,
            pendingPenalty = pendingPenalty,
            pendingPenaltyRank = pendingPenaltyRank,
            rules = rules
        )

        if (playable.isEmpty()) return BotDecision(cardToPlay = null)

        val needsSuitChoice: (PlayingCard) -> Boolean = { card ->
            (card.rank == Rank.ACE && rules.enableWildAce) ||
                (card.isJoker && rules.enableJokers)
        }

        // Check for immediate empty-hand win
        if (hand.size == 1) {
            val last = playable.first()
            return BotDecision(
                cardToPlay = last,
                chosenSuit = if (needsSuitChoice(last)) last.suit else null,
                shouldCut = false
            )
        }

        // Handle pending penalty defense
        if (pendingPenalty > 0) {
            val stackRegular = playable.firstOrNull { !it.isAceOfSpades && !it.isJoker }
            val jokerStack = playable.firstOrNull { it.isJoker }
            val chosen = stackRegular ?: jokerStack ?: playable.first()
            return BotDecision(
                cardToPlay = chosen,
                chosenSuit = if (needsSuitChoice(chosen)) {
                    chooseBestSuit(hand - chosen, rules)
                } else null
            )
        }

        if (rules.difficulty == BotDifficulty.CASUAL) {
            val casualCard = playable.firstOrNull { !it.isAceOfSpades && !it.isJoker } ?: playable.first()
            val canCut = MatatuEngine.isCutEligible(casualCard, hand - casualCard, cutterCard, rules)
            val remainingPts = MatatuEngine.handPointValue(hand - casualCard)
            return BotDecision(
                cardToPlay = casualCard,
                chosenSuit = if (needsSuitChoice(casualCard)) chooseBestSuit(hand - casualCard, rules) else null,
                shouldCut = canCut && remainingPts <= 16
            )
        }

        // Kampala Pro heuristic:
        // 1. Cut with Cutter 7 when odds are strong
        val cutterCardMove = playable.firstOrNull { card ->
            MatatuEngine.isCutEligible(card, hand - card, cutterCard, rules)
        }
        if (cutterCardMove != null) {
            val remainingPoints = MatatuEngine.handPointValue(hand - cutterCardMove)
            val aggressiveCutLimit = if (opponentMinCards <= 2) 22 else 14
            if (remainingPoints <= aggressiveCutLimit) {
                return BotDecision(cardToPlay = cutterCardMove, shouldCut = true)
            }
        }

        // 2. Score each playable card
        val suitCounts = hand.filterNot { it.isJoker }.groupingBy { it.suit }.eachCount()
        val bestCard = playable.maxByOrNull { card ->
            var score = card.pointValue * 1.2

            val isPenalty = card.isPenaltyCard(
                rules.enablePickTwo,
                rules.enablePickThree,
                rules.enableJokers,
                rules.jokerPower.cards
            )
            if (isPenalty) {
                score += if (opponentMinCards <= 2) 35.0 else 14.0
            }
            if (card.isSkipCard(rules.enableSkipCards)) {
                score += if (opponentMinCards <= 2) 30.0 else 12.0
            }
            if (card.isJoker && rules.enableJokers) {
                score = when {
                    opponentMinCards <= 2 && rules.jokerPower.cards > 0 -> 48.0
                    hand.size <= 3 -> 28.0
                    playable.size > 1 -> -12.0
                    else -> 8.0
                }
            } else if (card.rank == Rank.ACE && rules.enableWildAce) {
                score = if (card.isAceOfSpades && rules.enableAceSpadesShield) {
                    if (hand.size <= 3) 20.0 else -18.0
                } else {
                    if (playable.size > 1) -6.0 else 5.0
                }
            }
            if (rules.enableCutterSeven && card.rank == Rank.SEVEN && card.suit == cutterCard.suit) {
                val rem = MatatuEngine.handPointValue(hand - card)
                if (rem > 22 && playable.size > 1) {
                    score -= 10.0
                }
            }
            if (!card.isJoker) {
                score += (suitCounts[card.suit] ?: 1) * 2.5
            }
            score
        } ?: playable.first()

        val canCut = MatatuEngine.isCutEligible(bestCard, hand - bestCard, cutterCard, rules)
        val remainingPts = MatatuEngine.handPointValue(hand - bestCard)
        return BotDecision(
            cardToPlay = bestCard,
            chosenSuit = if (needsSuitChoice(bestCard)) chooseBestSuit(hand - bestCard, rules) else null,
            shouldCut = canCut && remainingPts <= 15
        )
    }

    fun chooseBestSuit(remainingHand: List<PlayingCard>, rules: GameRuleSettings): Suit {
        val regular = remainingHand.filterNot { it.isJoker }
        if (regular.isEmpty()) return Suit.SPADES
        return Suit.entries.maxByOrNull { suit ->
            val cards = regular.filter { it.suit == suit }
            val powerBonus = cards.count {
                it.isPenaltyCard(rules.enablePickTwo, rules.enablePickThree, false, 0) ||
                    it.isSkipCard(rules.enableSkipCards)
            } * 2
            cards.size * 10 + powerBonus + cards.sumOf { it.pointValue } / 10
        } ?: Suit.SPADES
    }
}
