package com.example

import com.example.model.MatatuUiState
import com.example.model.PlayedCardVisual
import com.example.model.PlayerSeat
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.Suit
import com.example.nearby.NearbyProtocol
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NearbyProtocolTest {

    @Test
    fun isPrivateLanIp_allowsOnlyRfc1918Ranges() {
        assertTrue(NearbyProtocol.isPrivateLanIp("192.168.43.1"))
        assertTrue(NearbyProtocol.isPrivateLanIp("10.0.0.14"))
        assertTrue(NearbyProtocol.isPrivateLanIp("172.16.5.20"))
        assertTrue(NearbyProtocol.isPrivateLanIp("172.31.255.254"))

        assertFalse(NearbyProtocol.isPrivateLanIp("127.0.0.1"))
        assertFalse(NearbyProtocol.isPrivateLanIp("169.254.169.254"))
        assertFalse(NearbyProtocol.isPrivateLanIp("8.8.8.8"))
        assertFalse(NearbyProtocol.isPrivateLanIp("172.32.0.1"))
        assertFalse(NearbyProtocol.isPrivateLanIp("192.168.999.1"))
        assertFalse(NearbyProtocol.isPrivateLanIp("not-an-ip"))
    }

    @Test
    fun isValidPin_checksFourDigitRange() {
        assertTrue(NearbyProtocol.isValidPin("1000"))
        assertTrue(NearbyProtocol.isValidPin("4821"))
        assertTrue(NearbyProtocol.isValidPin("9999"))
        assertFalse(NearbyProtocol.isValidPin("0999"))
        assertFalse(NearbyProtocol.isValidPin("482"))
        assertFalse(NearbyProtocol.isValidPin("48ab"))
    }

    @Test
    fun sanitizeName_stripsUnsafeCharsAndTrimsLength() {
        assertEquals("Kato-Jr", NearbyProtocol.sanitizeName("  Kato-Jr!@#\n ", "Friend"))
        assertEquals("Friend", NearbyProtocol.sanitizeName("   !!!  ", "Friend"))
        assertEquals(16, NearbyProtocol.sanitizeName("ABCDEFGHIJKLMNOPQRSTUVWXYZ", "Host").length)
    }

    @Test
    fun encodeStateForSeat_masksOpponentCardsButKeepsCount() {
        val state = MatatuUiState(
            roundNumber = 2,
            players = listOf(
                PlayerSeat(0, "Host", true, listOf(PlayingCard(Rank.ACE, Suit.SPADES), PlayingCard(Rank.SEVEN, Suit.HEARTS))),
                PlayerSeat(1, "Guest", true, listOf(PlayingCard(Rank.KING, Suit.CLUBS)))
            ),
            discardPile = listOf(PlayedCardVisual(PlayingCard(Rank.FIVE, Suit.DIAMONDS), 2f, 1L)),
            activeSuit = Suit.DIAMONDS,
            currentTurnIndex = 1
        )

        val raw = NearbyProtocol.encodeStateForSeat(state, recipientSeat = 1)
        val json = JSONObject(raw)
        val players = json.getJSONArray("players")
        val hostHand = players.getJSONObject(0).getJSONArray("hand")
        val guestHand = players.getJSONObject(1).getJSONArray("hand")

        assertEquals(2, hostHand.length())
        assertTrue(hostHand.getJSONObject(0).optBoolean("h", false))
        assertTrue(hostHand.getJSONObject(0).getString("id").startsWith("HIDDEN_0_"))
        assertEquals(1, guestHand.length())
        assertEquals(Rank.KING.name, guestHand.getJSONObject(0).getString("r"))
    }
}
