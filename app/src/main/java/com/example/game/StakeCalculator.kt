package com.example.game

import com.example.model.StakeOption
import java.text.NumberFormat
import java.util.Locale

object StakeCalculator {

    fun potFor(stakeAmount: Int, playerCount: Int): Int {
        if (stakeAmount <= 0 || playerCount <= 0) return 0
        return stakeAmount * playerCount
    }

    fun resolveAffordableStake(desired: StakeOption, balance: Int): StakeOption {
        if (desired.amount <= balance) return desired
        return StakeOption.entries
            .filter { it.amount <= balance }
            .maxByOrNull { it.amount }
            ?: StakeOption.FREE
    }

    fun formatCoins(amount: Int): String =
        NumberFormat.getIntegerInstance(Locale.US).format(amount)

    fun formatCooldown(remainingMs: Long): String {
        val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
    }
}
