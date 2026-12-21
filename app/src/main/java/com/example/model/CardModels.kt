package com.example.model

enum class Suit(
    val symbol: String,
    val displayName: String,
    val isRed: Boolean,
    val sortOrder: Int
) {
    SPADES("♠", "Spades", false, 0),
    HEARTS("♥", "Hearts", true, 1),
    CLUBS("♣", "Clubs", false, 2),
    DIAMONDS("♦", "Diamonds", true, 3)
}

enum class Rank(
    val label: String,
    val displayName: String,
    val basePoints: Int,
    val sortOrder: Int
) {
    JOKER("JR", "Joker", 50, 15),
    ACE("A", "Ace", 15, 14),
    KING("K", "King", 13, 13),
    QUEEN("Q", "Queen", 12, 12),
    JACK("J", "Jack", 11, 11),
    TEN("10", "10", 10, 10),
    NINE("9", "9", 9, 9),
    EIGHT("8", "8", 8, 8),
    SEVEN("7", "7", 7, 7),
    SIX("6", "6", 6, 6),
    FIVE("5", "5", 5, 5),
    FOUR("4", "4", 4, 4),
    THREE("3", "3", 3, 3),
    TWO("2", "2", 20, 2)
}

data class PlayingCard(
    val rank: Rank,
    val suit: Suit,
    val id: String = "${rank.label}_${suit.name}"
) {
    val isJoker: Boolean get() = rank == Rank.JOKER
    val shortLabel: String
        get() = if (isJoker) (if (suit.isRed) "Red Joker" else "Blk Joker") else "${rank.label}${suit.symbol}"
    val isAceOfSpades: Boolean get() = rank == Rank.ACE && suit == Suit.SPADES

    val pointValue: Int
        get() = when {
            isAceOfSpades -> 60
            isJoker -> 50
            else -> rank.basePoints
        }

    fun isPenaltyCard(enablePickTwo: Boolean, enablePickThree: Boolean, enableJokers: Boolean, jokerPenalty: Int): Boolean =
        (enablePickTwo && rank == Rank.TWO) ||
            (enablePickThree && rank == Rank.THREE) ||
            (enableJokers && isJoker && jokerPenalty > 0)

    fun isPenaltyCard(enablePickThree: Boolean): Boolean =
        rank == Rank.TWO || (enablePickThree && rank == Rank.THREE)

    fun isSkipCard(enableSkipCards: Boolean): Boolean =
        enableSkipCards && (rank == Rank.EIGHT || rank == Rank.JACK)
}

enum class HandSortMode(val label: String) {
    SUIT("Suit"),
    RANK("Rank")
}

enum class BotDifficulty(val label: String, val subtitle: String) {
    CASUAL("Casual", "Relaxed friendly pace"),
    KAMPALA_PRO("Kampala Pro", "Sharp defense & smart cuts")
}

enum class CutThresholdOption(val maxPoints: Int, val label: String) {
    STRICT(20, "≤ 20 pts"),
    CLASSIC(30, "≤ 30 pts"),
    ANY(999, "Any 7")
}

enum class JokerPower(val cards: Int, val label: String) {
    PICK_FIVE(5, "+5 Penalty"),
    PICK_FOUR(4, "+4 Penalty"),
    WILD_ONLY(0, "Wild Only")
}

enum class RulePreset(val label: String, val subtitle: String) {
    CLASSIC_KAMPALA("Classic", "2, 3, 7 cut, 8/J, A♠"),
    WILD_JOKERS("Wild Jokers", "All rules + +5 Jokers"),
    PURE_DECK("No Powers", "Match suit or rank only")
}

enum class SoundPack(val label: String, val subtitle: String) {
    CLASSIC_FELT("Classic Felt", "Crisp card snaps & warm chimes"),
    KAMPALA_DRUMS("Kampala Drums", "Deep ngoma hits & marimba"),
    ELECTRIC_LOUNGE("Electric Lounge", "Clean synth pings & glass chords"),
    WOODBLOCK_STUDIO("Woodblock Studio", "Sharp deck riffles & acoustic clicks")
}

enum class CardSkinOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val isPortrait: Boolean = true,
    val isCustomArt: Boolean = false
) {
    RED_BERET("red_beret", "Red Beret", "Studio suit portrait"),
    PEARL_FLAG("pearl_flag", "Pearl Flag", "Blue suit & flag"),
    KANZU_MIC("kanzu_mic", "Kanzu Mic", "Cream tunic & beret"),
    GOLDEN_SMILE("golden_smile", "Golden Smile", "Warm tan blazer"),
    VICTORY("victory", "Victory", "Celebration edition"),
    OFFICIAL("official", "Official", "Red & navy poster"),
    CLASSIC_GOLD("classic_gold", "Heritage Gold", "Classic emerald weave", isPortrait = false),
    UGANDA_CREST("uganda_crest", "Pearl Tricolor", "Black, gold & crimson stripes", isPortrait = false, isCustomArt = true),
    ROYAL_BRASS("royal_brass", "Royal Lattice", "Antique brass diamond deck", isPortrait = false, isCustomArt = true)
}

enum class TableFeltTheme(
    val id: String,
    val label: String
) {
    EMERALD("emerald", "Emerald Felt"),
    CRIMSON("crimson", "Crimson Velvet"),
    MIDNIGHT("midnight", "Midnight Obsidian"),
    ROYAL_BLUE("royal_blue", "Royal Sapphire"),
    SAVANNAH_GOLD("savannah_gold", "Savannah Bronze"),
    KAMPALA_SUNSET("kampala_sunset", "Kampala Sunset"),
    NILE_TEAL("nile_teal", "Nile Teal"),
    MAHOGANY("mahogany", "Mahogany Lounge")
}

enum class TableFrameOption(
    val id: String,
    val label: String,
    val outerColorHex: Long,
    val midColorHex: Long,
    val innerColorHex: Long,
    val brassColorHex: Long
) {
    MAHOGANY("mahogany", "Mahogany", 0xFF2E170A, 0xFF6B3A1E, 0xFF3E2110, 0xFFE6B84C),
    NATURAL_OAK("natural_oak", "Natural Oak", 0xFF5A3F23, 0xFFB88A56, 0xFF7D5832, 0xFFF5D88A),
    SMOKED_WALNUT("smoked_walnut", "Smoked Walnut", 0xFF211A15, 0xFF564438, 0xFF332720, 0xFFD9BE82),
    WHITEWASH_MAPLE("whitewash_maple", "Whitewash Maple", 0xFF7E7568, 0xFFDCD3C5, 0xFFA69B8B, 0xFFF2ECE1),
    EBONY_GOLD("ebony_gold", "Ebony & Gold", 0xFF0E0E0E, 0xFF2A2926, 0xFF171614, 0xFFF6C94C),
    ROYAL_LACQUER("royal_lacquer", "Royal Lacquer", 0xFF3D0A0A, 0xFF9E1B1B, 0xFF5C1111, 0xFFF6D57E)
}

enum class StakeOption(
    val amount: Int,
    val label: String,
    val shortLabel: String,
    val tierLabel: String
) {
    FREE(0, "Free", "Free", "Practice"),
    BRONZE(100, "100", "100", "Casual"),
    SILVER(250, "250", "250", "Lounge"),
    GOLD(500, "500", "500", "Kampala"),
    HIGH(1000, "1,000", "1K", "High Roller"),
    VIP(2500, "2,500", "2.5K", "VIP Table")
}

data class WalletTransaction(
    val id: Long,
    val label: String,
    val amountDelta: Int,
    val timestampMs: Long
)

data class StakeWallet(
    val coinBalance: Int = DEFAULT_STARTING_COINS,
    val savingsBalance: Int = 0,
    val totalCoinsWon: Int = 0,
    val biggestPotWon: Int = 0,
    val lastDailyClaimMs: Long = 0L,
    val transactions: List<WalletTransaction> = emptyList()
) {
    fun canClaimDailyBonus(nowMs: Long = System.currentTimeMillis()): Boolean =
        lastDailyClaimMs <= 0L || (nowMs - lastDailyClaimMs) >= DAILY_COOLDOWN_MS

    fun remainingDailyCooldownMs(nowMs: Long = System.currentTimeMillis()): Long =
        (DAILY_COOLDOWN_MS - (nowMs - lastDailyClaimMs)).coerceAtLeast(0L)

    val canClaimEmergencyRefill: Boolean get() = coinBalance < MIN_PAID_STAKE

    companion object {
        const val DEFAULT_STARTING_COINS = 2500
        const val DAILY_BONUS_AMOUNT = 500
        const val EMERGENCY_REFILL_AMOUNT = 500
        const val MIN_PAID_STAKE = 100
        const val DAILY_COOLDOWN_MS = 24L * 60L * 60L * 1000L
    }
}

data class GameRuleSettings(
    val enablePickTwo: Boolean = true,
    val enablePickThree: Boolean = true,
    val allowStacking: Boolean = true,
    val enableSkipCards: Boolean = true,
    val enableWildAce: Boolean = true,
    val enableAceSpadesShield: Boolean = true,
    val enableCutterSeven: Boolean = true,
    val enableJokers: Boolean = true,
    val jokerPower: JokerPower = JokerPower.PICK_FIVE,
    val enableTableJokes: Boolean = true,
    val cutThreshold: CutThresholdOption = CutThresholdOption.CLASSIC,
    val difficulty: BotDifficulty = BotDifficulty.KAMPALA_PRO,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val soundPack: SoundPack = SoundPack.KAMPALA_DRUMS,
    val selectedSkin: CardSkinOption = CardSkinOption.CLASSIC_GOLD,
    val tableTheme: TableFeltTheme = TableFeltTheme.NILE_TEAL,
    val tableFrame: TableFrameOption = TableFrameOption.MAHOGANY,
    val playerName: String = "Player",
    val avatarId: Int = 0,
    val preferredPlayerCount: Int = 4,
    val selectedStake: StakeOption = StakeOption.BRONZE,
    val sortMode: HandSortMode = HandSortMode.SUIT
)

data class PlayerStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val cutsWon: Int = 0,
    val bestCutScore: Int? = null
)

data class PlayerSeat(
    val index: Int,
    val name: String,
    val isHuman: Boolean,
    val hand: List<PlayingCard> = emptyList(),
    val roundWins: Int = 0,
    val lastAction: String = "",
    val wasSkipped: Boolean = false
)

enum class MatchMode {
    SOLO_AI,
    PASS_AND_PLAY,
    NEARBY_HOST,
    NEARBY_GUEST,
    ONLINE_HOST,
    ONLINE_GUEST
}

enum class AppScreen {
    HOME,
    GAME,
    SKINS,
    RULES,
    SETTINGS,
    WALLET,
    NEARBY,
    ONLINE,
    PROFILE
}

enum class RoundWinReason {
    EMPTY_HAND,
    CUT_SHOWDOWN
}

data class RoundSummary(
    val winnerIndex: Int,
    val winnerName: String,
    val humanWon: Boolean,
    val reason: RoundWinReason,
    val cutterSuit: Suit,
    val cutByName: String? = null,
    val activePot: Int = 0,
    val potDelta: Int = 0,
    val playerScores: List<PlayerScoreEntry>
)

data class PlayerScoreEntry(
    val playerIndex: Int,
    val name: String,
    val isHuman: Boolean,
    val points: Int,
    val remainingCards: List<PlayingCard>,
    val isWinner: Boolean,
    val initiatedCut: Boolean
)

data class PlayedCardVisual(
    val card: PlayingCard,
    val rotationDegrees: Float,
    val playSequence: Long
)

data class TableBanner(
    val id: Long,
    val message: String,
    val tone: BannerTone = BannerTone.GOLD
)

enum class BannerTone {
    GOLD,
    CRIMSON,
    JADE,
    NEUTRAL
}

enum class OnlineSyncState {
    NONE,
    LIVE,
    SYNCING,
    OFFLINE
}

data class MatatuUiState(
    val screen: AppScreen = AppScreen.HOME,
    val previousScreen: AppScreen = AppScreen.HOME,
    val rules: GameRuleSettings = GameRuleSettings(),
    val stats: PlayerStats = PlayerStats(),
    val wallet: StakeWallet = StakeWallet(),
    val matchMode: MatchMode = MatchMode.SOLO_AI,
    val localSeatIndex: Int = 0,
    val onlineRoomCode: String? = null,
    val onlineSyncState: OnlineSyncState = OnlineSyncState.NONE,
    val isSendingOnlineMove: Boolean = false,
    val awaitingPassHandoffFor: String? = null,
    val activeRoundStake: Int = 0,
    val activeRoundPot: Int = 0,
    val roundNumber: Int = 1,
    val players: List<PlayerSeat> = emptyList(),
    val drawPile: List<PlayingCard> = emptyList(),
    val discardPile: List<PlayedCardVisual> = emptyList(),
    val cutterCard: PlayingCard? = null,
    val activeSuit: Suit = Suit.SPADES,
    val currentTurnIndex: Int = 0,
    val direction: Int = 1,
    val pendingPenalty: Int = 0,
    val pendingPenaltyRank: Rank? = null,
    val hasDrawnThisTurn: Boolean = false,
    val drawnPlayableCardId: String? = null,
    val awaitingSuitPickerFor: PlayingCard? = null,
    val awaitingCutDecisionFor: PlayingCard? = null,
    val roundSummary: RoundSummary? = null,
    val banner: TableBanner? = null,
    val loungeJoke: String = "Why did the Ace visit Kampala? Too many suit changes!",
    val isProcessingTurn: Boolean = false,
    val matchActive: Boolean = false,
    val showLeaveConfirm: Boolean = false,
    val showQuickRulesSheet: Boolean = false
) {
    val topCard: PlayingCard? get() = discardPile.lastOrNull()?.card
    val viewerSeatIndex: Int
        get() = when (matchMode) {
            MatchMode.PASS_AND_PLAY -> currentTurnIndex.coerceIn(0, (players.size - 1).coerceAtLeast(0))
            MatchMode.NEARBY_GUEST, MatchMode.ONLINE_GUEST -> localSeatIndex
            MatchMode.NEARBY_HOST, MatchMode.ONLINE_HOST, MatchMode.SOLO_AI -> 0
        }
    val viewerPlayer: PlayerSeat? get() = players.getOrNull(viewerSeatIndex)
    val humanPlayer: PlayerSeat? get() = viewerPlayer
    val isHumanTurn: Boolean
        get() = roundSummary == null && when (matchMode) {
            MatchMode.PASS_AND_PLAY -> awaitingPassHandoffFor == null && players.getOrNull(currentTurnIndex)?.isHuman == true
            MatchMode.NEARBY_GUEST, MatchMode.ONLINE_GUEST -> currentTurnIndex == localSeatIndex
            MatchMode.NEARBY_HOST, MatchMode.ONLINE_HOST -> currentTurnIndex == 0
            MatchMode.SOLO_AI -> players.getOrNull(currentTurnIndex)?.isHuman == true
        }
    val isMultiplayer: Boolean get() = matchMode != MatchMode.SOLO_AI
    val isSuitOverriddenByAce: Boolean
        get() = topCard != null && (
            (topCard?.rank == Rank.ACE && rules.enableWildAce) ||
                (topCard?.rank == Rank.JOKER && rules.enableJokers)
            )
}
