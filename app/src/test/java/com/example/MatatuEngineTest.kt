package com.example

import com.example.game.MatatuAi
import com.example.game.MatatuEngine
import com.example.model.GameRuleSettings
import com.example.model.JokerPower
import com.example.model.PlayedCardVisual
import com.example.model.PlayerSeat
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.RoundWinReason
import com.example.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MatatuEngineTest {

    private val defaultRules = GameRuleSettings()

    @Test
    fun dealNewRound_withJokersEnabled_dealsFiftyFourCardDeck() {
        val deal = MatatuEngine.dealNewRound(playerCount = 3, rules = defaultRules, random = Random(42))
        assertEquals(3, deal.players.size)
        deal.players.forEach { assertEquals(7, it.hand.size) }
        // 54 total (52 + 2 jokers) = 21 dealt + 1 starter + 1 cutter + 31 draw pile
        assertEquals(31, deal.drawPile.size)
        assertTrue(deal.starterCard.rank != Rank.JOKER && deal.starterCard.rank != Rank.ACE)
        assertFalse(deal.cutterCard.isJoker)
    }

    @Test
    fun dealNewRound_withJokersDisabled_dealsFiftyTwoCardDeck() {
        val noJokers = defaultRules.copy(enableJokers = false)
        val deal = MatatuEngine.dealNewRound(playerCount = 3, rules = noJokers, random = Random(42))
        assertEquals(29, deal.drawPile.size)
    }

    @Test
    fun canPlayCard_underPenalty_allowsStackJokerOrAceOfSpades() {
        val top = PlayingCard(Rank.TWO, Suit.HEARTS)
        val joker = PlayingCard(Rank.JOKER, Suit.HEARTS, id = "JOKER_RED")
        assertTrue(
            MatatuEngine.canPlayCard(
                PlayingCard(Rank.TWO, Suit.CLUBS),
                top, Suit.HEARTS, pendingPenalty = 2, pendingPenaltyRank = Rank.TWO, rules = defaultRules
            )
        )
        assertTrue(
            MatatuEngine.canPlayCard(
                joker,
                top, Suit.HEARTS, pendingPenalty = 2, pendingPenaltyRank = Rank.TWO, rules = defaultRules
            )
        )
        assertTrue(
            MatatuEngine.canPlayCard(
                PlayingCard(Rank.ACE, Suit.SPADES),
                top, Suit.HEARTS, pendingPenalty = 2, pendingPenaltyRank = Rank.TWO, rules = defaultRules
            )
        )
        assertFalse(
            MatatuEngine.canPlayCard(
                PlayingCard(Rank.FIVE, Suit.HEARTS),
                top, Suit.HEARTS, pendingPenalty = 2, pendingPenaltyRank = Rank.TWO, rules = defaultRules
            )
        )
    }

    @Test
    fun disabledRules_turnOffWildAceShieldAndCutter() {
        val pure = defaultRules.copy(
            enablePickTwo = false,
            enablePickThree = false,
            enableWildAce = false,
            enableAceSpadesShield = false,
            enableCutterSeven = false,
            enableJokers = false
        )
        val top = PlayingCard(Rank.FIVE, Suit.CLUBS)
        assertFalse(MatatuEngine.canPlayCard(PlayingCard(Rank.ACE, Suit.HEARTS), top, Suit.CLUBS, 0, null, pure))
        assertEquals(0, MatatuEngine.penaltyValueFor(PlayingCard(Rank.TWO, Suit.HEARTS), pure))
        assertFalse(
            MatatuEngine.isCutEligible(
                PlayingCard(Rank.SEVEN, Suit.DIAMONDS),
                listOf(PlayingCard(Rank.FOUR, Suit.SPADES)),
                PlayingCard(Rank.NINE, Suit.DIAMONDS),
                pure
            )
        )
        assertFalse(
            MatatuEngine.canPlayCard(
                PlayingCard(Rank.ACE, Suit.SPADES),
                PlayingCard(Rank.TWO, Suit.HEARTS),
                Suit.HEARTS,
                pendingPenalty = 2,
                pendingPenaltyRank = Rank.TWO,
                rules = pure
            )
        )
    }

    @Test
    fun jokerPenalty_respectsConfiguredPower() {
        val joker = PlayingCard(Rank.JOKER, Suit.SPADES, id = "JOKER_BLACK")
        assertEquals(5, MatatuEngine.penaltyValueFor(joker, defaultRules))
        assertEquals(4, MatatuEngine.penaltyValueFor(joker, defaultRules.copy(jokerPower = JokerPower.PICK_FOUR)))
        assertEquals(0, MatatuEngine.penaltyValueFor(joker, defaultRules.copy(jokerPower = JokerPower.WILD_ONLY)))
    }

    @Test
    fun isCutEligible_matchesCutterSuitAndRespectsThreshold() {
        val cutter = PlayingCard(Rank.NINE, Suit.DIAMONDS)
        val cutSeven = PlayingCard(Rank.SEVEN, Suit.DIAMONDS)
        val wrongSuitSeven = PlayingCard(Rank.SEVEN, Suit.HEARTS)
        val lowHand = listOf(PlayingCard(Rank.FOUR, Suit.SPADES), PlayingCard(Rank.FIVE, Suit.CLUBS))
        val highHand = listOf(PlayingCard(Rank.ACE, Suit.SPADES))

        assertTrue(MatatuEngine.isCutEligible(cutSeven, lowHand, cutter, defaultRules))
        assertFalse(MatatuEngine.isCutEligible(wrongSuitSeven, lowHand, cutter, defaultRules))
        assertFalse(MatatuEngine.isCutEligible(cutSeven, highHand, cutter, defaultRules))
    }

    @Test
    fun buildRoundSummary_cutTieBreaksInFavorOfCutter() {
        val cutter = PlayingCard(Rank.FOUR, Suit.DIAMONDS)
        val p0 = PlayerSeat(0, "You", true, listOf(PlayingCard(Rank.FIVE, Suit.CLUBS)))
        val p1 = PlayerSeat(1, "Ssebo", false, listOf(PlayingCard(Rank.FIVE, Suit.HEARTS)))

        val summary = MatatuEngine.buildRoundSummary(
            players = listOf(p0, p1),
            cutterCard = cutter,
            reason = RoundWinReason.CUT_SHOWDOWN,
            cutInitiatorIndex = 1
        )
        assertEquals(1, summary.winnerIndex)
        assertEquals("Ssebo", summary.winnerName)
    }

    @Test
    fun drawCardsFromDeck_reshufflesDiscardWhenDrawPileRunsDry() {
        val c1 = PlayingCard(Rank.FOUR, Suit.CLUBS)
        val c2 = PlayingCard(Rank.FIVE, Suit.HEARTS)
        val top = PlayingCard(Rank.KING, Suit.SPADES)
        val discard = listOf(
            PlayedCardVisual(c1, 0f, 1),
            PlayedCardVisual(c2, 0f, 2),
            PlayedCardVisual(top, 0f, 3)
        )

        val outcome = MatatuEngine.drawCardsFromDeck(
            count = 2,
            drawPile = emptyList(),
            discardPile = discard,
            random = Random(7)
        )
        assertTrue(outcome.didReshuffle)
        assertEquals(2, outcome.drawnCards.size)
        assertEquals(listOf(top), outcome.remainingDiscardPile.map { it.card })
    }

    @Test
    fun ai_blocksPenaltyWithAceOfSpadesWhenNoStackCard() {
        val decision = MatatuAi.chooseMove(
            hand = listOf(
                PlayingCard(Rank.FIVE, Suit.HEARTS),
                PlayingCard(Rank.ACE, Suit.SPADES),
                PlayingCard(Rank.NINE, Suit.HEARTS)
            ),
            topCard = PlayingCard(Rank.TWO, Suit.HEARTS),
            activeSuit = Suit.HEARTS,
            pendingPenalty = 4,
            pendingPenaltyRank = Rank.TWO,
            cutterCard = PlayingCard(Rank.SIX, Suit.CLUBS),
            opponentMinCards = 2,
            rules = defaultRules
        )
        assertEquals(PlayingCard(Rank.ACE, Suit.SPADES), decision.cardToPlay)
        assertEquals(Suit.HEARTS, decision.chosenSuit)
    }
}
