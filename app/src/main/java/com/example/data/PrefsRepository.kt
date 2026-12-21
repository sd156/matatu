package com.example.data

import android.content.Context
import com.example.model.BotDifficulty
import com.example.model.CardSkinOption
import com.example.model.CutThresholdOption
import com.example.model.GameRuleSettings
import com.example.model.HandSortMode
import com.example.model.JokerPower
import com.example.model.PlayerStats
import com.example.model.SoundPack
import com.example.model.StakeOption
import com.example.model.StakeWallet
import com.example.model.TableFeltTheme
import com.example.model.WalletTransaction

class PrefsRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadRules(): GameRuleSettings {
        val cutName = prefs.getString(KEY_CUT_THRESHOLD, CutThresholdOption.CLASSIC.name)
        val diffName = prefs.getString(KEY_DIFFICULTY, BotDifficulty.KAMPALA_PRO.name)
        val sortName = prefs.getString(KEY_SORT_MODE, HandSortMode.SUIT.name)
        val soundPackName = prefs.getString(KEY_SOUND_PACK, SoundPack.KAMPALA_DRUMS.name)
        val skinId = prefs.getString(KEY_SKIN_ID, CardSkinOption.RED_BERET.id)
        val themeId = prefs.getString(KEY_TABLE_THEME, TableFeltTheme.NILE_TEAL.id)
        val frameId = prefs.getString(KEY_TABLE_FRAME, com.example.model.TableFrameOption.MAHOGANY.id)
        val playerName = prefs.getString(KEY_PLAYER_NAME, "Player").orEmpty().ifBlank { "Player" }
        val avatarId = prefs.getInt(KEY_AVATAR_ID, 0).coerceIn(0, 19)
        val jokerPowerName = prefs.getString(KEY_JOKER_POWER, JokerPower.PICK_FIVE.name)
        val stakeName = prefs.getString(KEY_SELECTED_STAKE, StakeOption.BRONZE.name)

        return GameRuleSettings(
            enablePickTwo = prefs.getBoolean(KEY_PICK_TWO, true),
            enablePickThree = prefs.getBoolean(KEY_PICK_THREE, true),
            allowStacking = prefs.getBoolean(KEY_STACKING, true),
            enableSkipCards = prefs.getBoolean(KEY_SKIP_CARDS, true),
            enableWildAce = prefs.getBoolean(KEY_WILD_ACE, true),
            enableAceSpadesShield = prefs.getBoolean(KEY_AS_SHIELD, true),
            enableCutterSeven = prefs.getBoolean(KEY_CUTTER_SEVEN, true),
            enableJokers = prefs.getBoolean(KEY_JOKERS, true),
            jokerPower = runCatching {
                JokerPower.valueOf(jokerPowerName ?: JokerPower.PICK_FIVE.name)
            }.getOrDefault(JokerPower.PICK_FIVE),
            enableTableJokes = prefs.getBoolean(KEY_TABLE_JOKES, true),
            cutThreshold = runCatching {
                CutThresholdOption.valueOf(cutName ?: CutThresholdOption.CLASSIC.name)
            }.getOrDefault(CutThresholdOption.CLASSIC),
            difficulty = runCatching {
                BotDifficulty.valueOf(diffName ?: BotDifficulty.KAMPALA_PRO.name)
            }.getOrDefault(BotDifficulty.KAMPALA_PRO),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            soundPack = runCatching {
                SoundPack.valueOf(soundPackName ?: SoundPack.KAMPALA_DRUMS.name)
            }.getOrDefault(SoundPack.KAMPALA_DRUMS),
            selectedSkin = CardSkinOption.entries.firstOrNull { it.id == skinId }
                ?: CardSkinOption.CLASSIC_GOLD,
            tableTheme = TableFeltTheme.entries.firstOrNull { it.id == themeId }
                ?: TableFeltTheme.NILE_TEAL,
            tableFrame = com.example.model.TableFrameOption.entries.firstOrNull { it.id == frameId }
                ?: com.example.model.TableFrameOption.MAHOGANY,
            playerName = playerName,
            avatarId = avatarId,
            preferredPlayerCount = prefs.getInt(KEY_PLAYER_COUNT, 4).coerceIn(2, 4),
            selectedStake = runCatching {
                StakeOption.valueOf(stakeName ?: StakeOption.BRONZE.name)
            }.getOrDefault(StakeOption.BRONZE),
            sortMode = runCatching {
                HandSortMode.valueOf(sortName ?: HandSortMode.SUIT.name)
            }.getOrDefault(HandSortMode.SUIT)
        )
    }

    fun saveRules(rules: GameRuleSettings) {
        prefs.edit()
            .putBoolean(KEY_PICK_TWO, rules.enablePickTwo)
            .putBoolean(KEY_PICK_THREE, rules.enablePickThree)
            .putBoolean(KEY_STACKING, rules.allowStacking)
            .putBoolean(KEY_SKIP_CARDS, rules.enableSkipCards)
            .putBoolean(KEY_WILD_ACE, rules.enableWildAce)
            .putBoolean(KEY_AS_SHIELD, rules.enableAceSpadesShield)
            .putBoolean(KEY_CUTTER_SEVEN, rules.enableCutterSeven)
            .putBoolean(KEY_JOKERS, rules.enableJokers)
            .putString(KEY_JOKER_POWER, rules.jokerPower.name)
            .putBoolean(KEY_TABLE_JOKES, rules.enableTableJokes)
            .putString(KEY_CUT_THRESHOLD, rules.cutThreshold.name)
            .putString(KEY_DIFFICULTY, rules.difficulty.name)
            .putBoolean(KEY_HAPTICS, rules.hapticsEnabled)
            .putBoolean(KEY_SOUND_ENABLED, rules.soundEnabled)
            .putString(KEY_SOUND_PACK, rules.soundPack.name)
            .putString(KEY_SKIN_ID, rules.selectedSkin.id)
            .putString(KEY_TABLE_THEME, rules.tableTheme.id)
            .putString(KEY_TABLE_FRAME, rules.tableFrame.id)
            .putString(KEY_PLAYER_NAME, rules.playerName.trim().ifBlank { "Player" }.take(18))
            .putInt(KEY_AVATAR_ID, rules.avatarId.coerceIn(0, 19))
            .putInt(KEY_PLAYER_COUNT, rules.preferredPlayerCount)
            .putString(KEY_SELECTED_STAKE, rules.selectedStake.name)
            .putString(KEY_SORT_MODE, rules.sortMode.name)
            .apply()
    }

    fun loadStats(): PlayerStats {
        val bestCut = if (prefs.contains(KEY_BEST_CUT_SCORE)) {
            prefs.getInt(KEY_BEST_CUT_SCORE, 0)
        } else null

        return PlayerStats(
            matchesPlayed = prefs.getInt(KEY_MATCHES, 0),
            wins = prefs.getInt(KEY_WINS, 0),
            currentStreak = prefs.getInt(KEY_STREAK, 0),
            bestStreak = prefs.getInt(KEY_BEST_STREAK, 0),
            cutsWon = prefs.getInt(KEY_CUTS_WON, 0),
            bestCutScore = bestCut
        )
    }

    fun recordMatchResult(won: Boolean, wonByCut: Boolean, humanScore: Int): PlayerStats {
        val current = loadStats()
        val newStreak = if (won) current.currentStreak + 1 else 0
        val newBestStreak = maxOf(current.bestStreak, newStreak)
        val newBestCut = if (won && wonByCut) {
            current.bestCutScore?.let { minOf(it, humanScore) } ?: humanScore
        } else {
            current.bestCutScore
        }

        val updated = PlayerStats(
            matchesPlayed = current.matchesPlayed + 1,
            wins = current.wins + if (won) 1 else 0,
            currentStreak = newStreak,
            bestStreak = newBestStreak,
            cutsWon = current.cutsWon + if (won && wonByCut) 1 else 0,
            bestCutScore = newBestCut
        )

        prefs.edit()
            .putInt(KEY_MATCHES, updated.matchesPlayed)
            .putInt(KEY_WINS, updated.wins)
            .putInt(KEY_STREAK, updated.currentStreak)
            .putInt(KEY_BEST_STREAK, updated.bestStreak)
            .putInt(KEY_CUTS_WON, updated.cutsWon)
            .apply {
                if (updated.bestCutScore != null) {
                    putInt(KEY_BEST_CUT_SCORE, updated.bestCutScore)
                }
            }
            .apply()

        return updated
    }

    fun resetStats(): PlayerStats {
        prefs.edit()
            .remove(KEY_MATCHES)
            .remove(KEY_WINS)
            .remove(KEY_STREAK)
            .remove(KEY_BEST_STREAK)
            .remove(KEY_CUTS_WON)
            .remove(KEY_BEST_CUT_SCORE)
            .apply()
        return PlayerStats()
    }

    fun loadWallet(): StakeWallet {
        val balance = prefs.getInt(KEY_COIN_BALANCE, StakeWallet.DEFAULT_STARTING_COINS).coerceAtLeast(0)
        val totalWon = prefs.getInt(KEY_TOTAL_COINS_WON, 0).coerceAtLeast(0)
        val biggestPot = prefs.getInt(KEY_BIGGEST_POT_WON, 0).coerceAtLeast(0)
        val lastDaily = prefs.getLong(KEY_LAST_DAILY_CLAIM_MS, 0L).coerceAtLeast(0L)
        val rawHistory = prefs.getString(KEY_WALLET_HISTORY, "").orEmpty()
        val txs = rawHistory
            .split(TX_SEPARATOR)
            .mapNotNull { entry ->
                if (entry.isBlank()) return@mapNotNull null
                val parts = entry.split(FIELD_SEPARATOR)
                if (parts.size != 4) return@mapNotNull null
                val id = parts[0].toLongOrNull() ?: return@mapNotNull null
                val label = parts[1].take(48)
                val delta = parts[2].toIntOrNull() ?: return@mapNotNull null
                val ts = parts[3].toLongOrNull() ?: return@mapNotNull null
                WalletTransaction(id = id, label = label, amountDelta = delta, timestampMs = ts)
            }
            .take(MAX_HISTORY_ITEMS)

        return StakeWallet(
            coinBalance = balance,
            savingsBalance = prefs.getInt(KEY_SAVINGS_BALANCE, 0).coerceAtLeast(0),
            totalCoinsWon = totalWon,
            biggestPotWon = biggestPot,
            lastDailyClaimMs = lastDaily,
            transactions = txs
        )
    }

    fun saveWallet(wallet: StakeWallet) {
        val trimmed = wallet.transactions.take(MAX_HISTORY_ITEMS)
        val serialized = trimmed.joinToString(TX_SEPARATOR) { tx ->
            val cleanLabel = tx.label
                .replace(TX_SEPARATOR, " ")
                .replace(FIELD_SEPARATOR, " ")
                .take(48)
            "${tx.id}$FIELD_SEPARATOR$cleanLabel$FIELD_SEPARATOR${tx.amountDelta}$FIELD_SEPARATOR${tx.timestampMs}"
        }

        prefs.edit()
            .putInt(KEY_COIN_BALANCE, wallet.coinBalance.coerceAtLeast(0))
            .putInt(KEY_SAVINGS_BALANCE, wallet.savingsBalance.coerceAtLeast(0))
            .putInt(KEY_TOTAL_COINS_WON, wallet.totalCoinsWon.coerceAtLeast(0))
            .putInt(KEY_BIGGEST_POT_WON, wallet.biggestPotWon.coerceAtLeast(0))
            .putLong(KEY_LAST_DAILY_CLAIM_MS, wallet.lastDailyClaimMs.coerceAtLeast(0L))
            .putString(KEY_WALLET_HISTORY, serialized)
            .apply()
    }

    fun deductStake(amount: Int, label: String, nowMs: Long = System.currentTimeMillis()): StakeWallet? {
        if (amount <= 0) return loadWallet()
        val current = loadWallet()
        if (current.coinBalance < amount) return null
        val tx = WalletTransaction(
            id = nowMs,
            label = label,
            amountDelta = -amount,
            timestampMs = nowMs
        )
        val updated = current.copy(
            coinBalance = (current.coinBalance - amount).coerceAtLeast(0),
            transactions = (listOf(tx) + current.transactions).take(MAX_HISTORY_ITEMS)
        )
        saveWallet(updated)
        return updated
    }

    fun awardPot(potAmount: Int, label: String, nowMs: Long = System.currentTimeMillis()): StakeWallet {
        if (potAmount <= 0) return loadWallet()
        val current = loadWallet()
        val tx = WalletTransaction(
            id = nowMs,
            label = label,
            amountDelta = potAmount,
            timestampMs = nowMs
        )
        val updated = current.copy(
            coinBalance = current.coinBalance + potAmount,
            totalCoinsWon = current.totalCoinsWon + potAmount,
            biggestPotWon = maxOf(current.biggestPotWon, potAmount),
            transactions = (listOf(tx) + current.transactions).take(MAX_HISTORY_ITEMS)
        )
        saveWallet(updated)
        return updated
    }

    fun claimDailyBonus(nowMs: Long = System.currentTimeMillis()): StakeWallet? {
        val current = loadWallet()
        if (!current.canClaimDailyBonus(nowMs)) return null
        val tx = WalletTransaction(
            id = nowMs,
            label = "Daily Bonus",
            amountDelta = StakeWallet.DAILY_BONUS_AMOUNT,
            timestampMs = nowMs
        )
        val updated = current.copy(
            coinBalance = current.coinBalance + StakeWallet.DAILY_BONUS_AMOUNT,
            lastDailyClaimMs = nowMs,
            transactions = (listOf(tx) + current.transactions).take(MAX_HISTORY_ITEMS)
        )
        saveWallet(updated)
        return updated
    }

    fun claimEmergencyRefill(nowMs: Long = System.currentTimeMillis()): StakeWallet? {
        val current = loadWallet()
        if (!current.canClaimEmergencyRefill) return null
        val tx = WalletTransaction(
            id = nowMs,
            label = "Practice Refill",
            amountDelta = StakeWallet.EMERGENCY_REFILL_AMOUNT,
            timestampMs = nowMs
        )
        val updated = current.copy(
            coinBalance = current.coinBalance + StakeWallet.EMERGENCY_REFILL_AMOUNT,
            transactions = (listOf(tx) + current.transactions).take(MAX_HISTORY_ITEMS)
        )
        saveWallet(updated)
        return updated
    }

    fun moveToSavings(amount: Int, nowMs: Long = System.currentTimeMillis()): StakeWallet? {
        if (amount <= 0) return null
        val current = loadWallet()
        if (current.coinBalance < amount) return null
        val tx = WalletTransaction(
            id = nowMs,
            label = "Saved to Vault",
            amountDelta = -amount,
            timestampMs = nowMs
        )
        val updated = current.copy(
            coinBalance = current.coinBalance - amount,
            savingsBalance = current.savingsBalance + amount,
            transactions = (listOf(tx) + current.transactions).take(MAX_HISTORY_ITEMS)
        )
        saveWallet(updated)
        return updated
    }

    fun moveFromSavings(amount: Int, nowMs: Long = System.currentTimeMillis()): StakeWallet? {
        if (amount <= 0) return null
        val current = loadWallet()
        if (current.savingsBalance < amount) return null
        val tx = WalletTransaction(
            id = nowMs,
            label = "Released from Vault",
            amountDelta = amount,
            timestampMs = nowMs
        )
        val updated = current.copy(
            coinBalance = current.coinBalance + amount,
            savingsBalance = current.savingsBalance - amount,
            transactions = (listOf(tx) + current.transactions).take(MAX_HISTORY_ITEMS)
        )
        saveWallet(updated)
        return updated
    }

    companion object {
        private const val PREFS_NAME = "matatu_prefs"
        private const val KEY_PICK_TWO = "enable_pick_two"
        private const val KEY_PICK_THREE = "enable_pick_three"
        private const val KEY_STACKING = "allow_stacking"
        private const val KEY_SKIP_CARDS = "enable_skip_cards"
        private const val KEY_WILD_ACE = "enable_wild_ace"
        private const val KEY_AS_SHIELD = "enable_as_shield"
        private const val KEY_CUTTER_SEVEN = "enable_cutter_seven"
        private const val KEY_JOKERS = "enable_jokers"
        private const val KEY_JOKER_POWER = "joker_power"
        private const val KEY_TABLE_JOKES = "enable_table_jokes"
        private const val KEY_CUT_THRESHOLD = "cut_threshold"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_SOUND_PACK = "sound_pack"
        private const val KEY_SKIN_ID = "selected_skin_id"
        private const val KEY_TABLE_THEME = "table_theme_id"
        private const val KEY_TABLE_FRAME = "table_frame_id"
        private const val KEY_PLAYER_NAME = "player_name"
        private const val KEY_AVATAR_ID = "avatar_id"
        private const val KEY_PLAYER_COUNT = "player_count"
        private const val KEY_SELECTED_STAKE = "selected_stake"
        private const val KEY_SORT_MODE = "sort_mode"

        private const val KEY_MATCHES = "matches_played"
        private const val KEY_WINS = "wins"
        private const val KEY_STREAK = "current_streak"
        private const val KEY_BEST_STREAK = "best_streak"
        private const val KEY_CUTS_WON = "cuts_won"
        private const val KEY_BEST_CUT_SCORE = "best_cut_score"

        private const val KEY_COIN_BALANCE = "coin_balance"
        private const val KEY_SAVINGS_BALANCE = "savings_balance"
        private const val KEY_TOTAL_COINS_WON = "total_coins_won"
        private const val KEY_BIGGEST_POT_WON = "biggest_pot_won"
        private const val KEY_LAST_DAILY_CLAIM_MS = "last_daily_claim_ms"
        private const val KEY_WALLET_HISTORY = "wallet_history"
        private const val TX_SEPARATOR = "||"
        private const val FIELD_SEPARATOR = "::"
        private const val MAX_HISTORY_ITEMS = 15
    }
}
