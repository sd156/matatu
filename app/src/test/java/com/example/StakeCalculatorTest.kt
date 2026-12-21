package com.example

import com.example.game.StakeCalculator
import com.example.model.StakeOption
import com.example.model.StakeWallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StakeCalculatorTest {

    @Test
    fun potFor_scalesWithPlayerCountAndIgnoresFreeStake() {
        assertEquals(0, StakeCalculator.potFor(0, 4))
        assertEquals(400, StakeCalculator.potFor(100, 4))
        assertEquals(1500, StakeCalculator.potFor(500, 3))
        assertEquals(5000, StakeCalculator.potFor(2500, 2))
    }

    @Test
    fun resolveAffordableStake_fallsBackToHighestAffordableTier() {
        assertEquals(StakeOption.GOLD, StakeCalculator.resolveAffordableStake(StakeOption.GOLD, 500))
        assertEquals(StakeOption.SILVER, StakeCalculator.resolveAffordableStake(StakeOption.GOLD, 400))
        assertEquals(StakeOption.BRONZE, StakeCalculator.resolveAffordableStake(StakeOption.VIP, 150))
        assertEquals(StakeOption.FREE, StakeCalculator.resolveAffordableStake(StakeOption.BRONZE, 50))
    }

    @Test
    fun walletBonusRules_enforceCooldownAndLowBalanceRefill() {
        val fresh = StakeWallet(coinBalance = 2500, lastDailyClaimMs = 0L)
        assertTrue(fresh.canClaimDailyBonus(nowMs = 1_000_000L))
        assertFalse(fresh.canClaimEmergencyRefill)

        val claimed = fresh.copy(lastDailyClaimMs = 1_000_000L)
        assertFalse(claimed.canClaimDailyBonus(nowMs = 1_000_000L + 60_000L))
        assertTrue(claimed.canClaimDailyBonus(nowMs = 1_000_000L + StakeWallet.DAILY_COOLDOWN_MS))

        val broke = StakeWallet(coinBalance = 50)
        assertTrue(broke.canClaimEmergencyRefill)
    }

    @Test
    fun formatHelpers_formatCoinsAndCooldownCleanly() {
        assertEquals("2,500", StakeCalculator.formatCoins(2500))
        assertEquals("1h 1m", StakeCalculator.formatCooldown(61L * 60L * 1000L))
        assertEquals("45m", StakeCalculator.formatCooldown(45L * 60L * 1000L))
    }
}
