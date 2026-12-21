package com.example.nearby

import com.example.model.BannerTone
import com.example.model.CutThresholdOption
import com.example.model.GameRuleSettings
import com.example.model.JokerPower
import com.example.model.MatatuUiState
import com.example.model.PlayedCardVisual
import com.example.model.PlayerScoreEntry
import com.example.model.PlayerSeat
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.RoundSummary
import com.example.model.RoundWinReason
import com.example.model.Suit
import com.example.model.TableBanner
import org.json.JSONArray
import org.json.JSONObject

object NearbyProtocol {

    const val MAX_LINE_BYTES = 65_536
    const val SERVICE_TYPE = "_matatu._tcp."
    const val DEFAULT_PIN_MIN = 1000
    const val DEFAULT_PIN_MAX = 9999

    const val TYPE_HELLO = "HELLO"
    const val TYPE_WELCOME = "WELCOME"
    const val TYPE_STATE = "STATE"
    const val TYPE_PLAY = "PLAY"
    const val TYPE_DRAW = "DRAW"
    const val TYPE_PASS = "PASS"
    const val TYPE_NEXT_ROUND = "NEXT_ROUND"
    const val TYPE_ERROR = "ERROR"

    fun sanitizeName(raw: String, fallback: String): String {
        val cleaned = raw
            .replace(Regex("[^\\p{L}\\p{N} '\\-]"), "")
            .trim()
            .take(16)
        return cleaned.ifEmpty { fallback }
    }

    fun isValidPin(pin: String): Boolean =
        pin.length == 4 && pin.all { it.isDigit() } && pin.toIntOrNull() in DEFAULT_PIN_MIN..DEFAULT_PIN_MAX

    /**
     * Restrict manual LAN joins to RFC1918 private IPv4 ranges so user-entered
     * addresses cannot target public hosts or link-local metadata endpoints.
     */
    fun isPrivateLanIp(ip: String): Boolean {
        val parts = ip.trim().split(".")
        if (parts.size != 4) return false
        val octets = parts.map { part ->
            if (part.isEmpty() || part.length > 3 || !part.all(Char::isDigit)) return false
            part.toIntOrNull() ?: return false
        }
        if (octets.any { it !in 0..255 }) return false
        val (a, b) = octets[0] to octets[1]
        return a == 10 ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168)
    }

    fun encodeHello(playerName: String, pin: String): String = JSONObject()
        .put("t", TYPE_HELLO)
        .put("name", sanitizeName(playerName, "Friend"))
        .put("pin", pin.filter(Char::isDigit).take(4))
        .toString()

    fun encodeWelcome(hostName: String, guestName: String, seatIndex: Int): String = JSONObject()
        .put("t", TYPE_WELCOME)
        .put("hostName", sanitizeName(hostName, "Host"))
        .put("guestName", sanitizeName(guestName, "Friend"))
        .put("seat", seatIndex)
        .toString()

    fun encodeError(message: String): String = JSONObject()
        .put("t", TYPE_ERROR)
        .put("msg", message.take(120))
        .toString()

    fun encodePlayAction(cardId: String, chosenSuit: Suit?, initiateCut: Boolean): String = JSONObject()
        .put("t", TYPE_PLAY)
        .put("cardId", cardId.take(32))
        .apply { if (chosenSuit != null) put("suit", chosenSuit.name) }
        .put("cut", initiateCut)
        .toString()

    fun encodeSimpleAction(type: String): String = JSONObject()
        .put("t", type)
        .toString()

    /**
     * Builds a sanitized state snapshot strictly for the guest seat.
     * Hidden opponent cards are replaced with opaque count-only placeholders
     * unless the round is over (showdown).
     */
    fun encodeStateForSeat(state: MatatuUiState, recipientSeat: Int): String {
        val revealAll = state.roundSummary != null
        val playersJson = JSONArray()
        state.players.forEach { seat ->
            val hideCards = !revealAll && seat.index != recipientSeat
            val handJson = JSONArray()
            if (hideCards) {
                // Only transmit the count for hidden opponent hands
                repeat(seat.hand.size) { idx ->
                    handJson.put(
                        JSONObject()
                            .put("r", Rank.TWO.name)
                            .put("s", Suit.SPADES.name)
                            .put("id", "HIDDEN_${seat.index}_$idx")
                            .put("h", true)
                    )
                }
            } else {
                seat.hand.forEach { handJson.put(encodeCard(it)) }
            }
            playersJson.put(
                JSONObject()
                    .put("idx", seat.index)
                    .put("name", seat.name)
                    .put("wins", seat.roundWins)
                    .put("act", seat.lastAction)
                    .put("skip", seat.wasSkipped)
                    .put("hand", handJson)
            )
        }

        val discardJson = JSONArray()
        state.discardPile.takeLast(3).forEach { vis ->
            discardJson.put(
                JSONObject()
                    .put("c", encodeCard(vis.card))
                    .put("rot", vis.rotationDegrees.toDouble())
                    .put("seq", vis.playSequence)
            )
        }

        val rulesJson = JSONObject()
            .put("p2", state.rules.enablePickTwo)
            .put("p3", state.rules.enablePickThree)
            .put("stk", state.rules.allowStacking)
            .put("skp", state.rules.enableSkipCards)
            .put("wa", state.rules.enableWildAce)
            .put("as", state.rules.enableAceSpadesShield)
            .put("c7", state.rules.enableCutterSeven)
            .put("jk", state.rules.enableJokers)
            .put("jp", state.rules.jokerPower.name)
            .put("tj", state.rules.enableTableJokes)
            .put("ct", state.rules.cutThreshold.name)

        val root = JSONObject()
            .put("t", TYPE_STATE)
            .put("rn", state.roundNumber)
            .put("turn", state.currentTurnIndex)
            .put("dir", state.direction)
            .put("pen", state.pendingPenalty)
            .put("asuit", state.activeSuit.name)
            .put("dcount", state.drawPile.size)
            .put("drawn", state.hasDrawnThisTurn && state.currentTurnIndex == recipientSeat)
            .put("players", playersJson)
            .put("discard", discardJson)
            .put("rules", rulesJson)

        if (state.pendingPenaltyRank != null) root.put("prank", state.pendingPenaltyRank.name)
        if (state.cutterCard != null) root.put("cut", encodeCard(state.cutterCard))
        if (state.drawnPlayableCardId != null && state.currentTurnIndex == recipientSeat) {
            root.put("dpid", state.drawnPlayableCardId)
        }
        state.banner?.let { b ->
            root.put("banner", JSONObject().put("id", b.id).put("msg", b.message).put("tone", b.tone.name))
        }
        state.roundSummary?.let { sum ->
            val scoreArr = JSONArray()
            sum.playerScores.forEach { entry ->
                val remArr = JSONArray()
                entry.remainingCards.forEach { remArr.put(encodeCard(it)) }
                scoreArr.put(
                    JSONObject()
                        .put("idx", entry.playerIndex)
                        .put("name", entry.name)
                        .put("pts", entry.points)
                        .put("win", entry.isWinner)
                        .put("cut", entry.initiatedCut)
                        .put("rem", remArr)
                )
            }
            root.put(
                "summary",
                JSONObject()
                    .put("wIdx", sum.winnerIndex)
                    .put("wName", sum.winnerName)
                    .put("reason", sum.reason.name)
                    .put("cSuit", sum.cutterSuit.name)
                    .apply { if (sum.cutByName != null) put("cBy", sum.cutByName) }
                    .put("scores", scoreArr)
            )
        }

        return root.toString()
    }

    data class DecodedStateSnapshot(
        val roundNumber: Int,
        val players: List<PlayerSeat>,
        val drawPileCount: Int,
        val discardPile: List<PlayedCardVisual>,
        val cutterCard: PlayingCard?,
        val activeSuit: Suit,
        val currentTurnIndex: Int,
        val direction: Int,
        val pendingPenalty: Int,
        val pendingPenaltyRank: Rank?,
        val hasDrawnThisTurn: Boolean,
        val drawnPlayableCardId: String?,
        val rulesPatch: GameRuleSettings,
        val banner: TableBanner?,
        val roundSummary: RoundSummary?
    )

    fun decodeStateSnapshot(obj: JSONObject, localSeatIndex: Int, baseRules: GameRuleSettings): DecodedStateSnapshot? {
        return runCatching {
            val playersArr = obj.getJSONArray("players")
            val players = (0 until playersArr.length()).map { i ->
                val p = playersArr.getJSONObject(i)
                val seatIdx = p.getInt("idx")
                val handArr = p.getJSONArray("hand")
                val hand = (0 until handArr.length()).map { j ->
                    decodeCard(handArr.getJSONObject(j))
                }
                PlayerSeat(
                    index = seatIdx,
                    name = sanitizeName(p.getString("name"), "Player ${seatIdx + 1}"),
                    isHuman = seatIdx == localSeatIndex,
                    hand = hand,
                    roundWins = p.optInt("wins", 0).coerceAtLeast(0),
                    lastAction = p.optString("act", "").take(64),
                    wasSkipped = p.optBoolean("skip", false)
                )
            }

            val discardArr = obj.getJSONArray("discard")
            val discard = (0 until discardArr.length()).map { i ->
                val d = discardArr.getJSONObject(i)
                PlayedCardVisual(
                    card = decodeCard(d.getJSONObject("c")),
                    rotationDegrees = d.optDouble("rot", 0.0).toFloat(),
                    playSequence = d.optLong("seq", i.toLong())
                )
            }

            val rulesObj = obj.optJSONObject("rules")
            val mergedRules = if (rulesObj != null) {
                baseRules.copy(
                    enablePickTwo = rulesObj.optBoolean("p2", baseRules.enablePickTwo),
                    enablePickThree = rulesObj.optBoolean("p3", baseRules.enablePickThree),
                    allowStacking = rulesObj.optBoolean("stk", baseRules.allowStacking),
                    enableSkipCards = rulesObj.optBoolean("skp", baseRules.enableSkipCards),
                    enableWildAce = rulesObj.optBoolean("wa", baseRules.enableWildAce),
                    enableAceSpadesShield = rulesObj.optBoolean("as", baseRules.enableAceSpadesShield),
                    enableCutterSeven = rulesObj.optBoolean("c7", baseRules.enableCutterSeven),
                    enableJokers = rulesObj.optBoolean("jk", baseRules.enableJokers),
                    jokerPower = runCatching {
                        JokerPower.valueOf(rulesObj.optString("jp", baseRules.jokerPower.name))
                    }.getOrDefault(baseRules.jokerPower),
                    enableTableJokes = rulesObj.optBoolean("tj", baseRules.enableTableJokes),
                    cutThreshold = runCatching {
                        CutThresholdOption.valueOf(rulesObj.optString("ct", baseRules.cutThreshold.name))
                    }.getOrDefault(baseRules.cutThreshold)
                )
            } else baseRules

            val banner = obj.optJSONObject("banner")?.let { b ->
                TableBanner(
                    id = b.optLong("id", System.currentTimeMillis()),
                    message = b.optString("msg", "").take(120),
                    tone = runCatching {
                        BannerTone.valueOf(b.optString("tone", BannerTone.GOLD.name))
                    }.getOrDefault(BannerTone.GOLD)
                )
            }

            val summary = obj.optJSONObject("summary")?.let { s ->
                val wIdx = s.getInt("wIdx")
                val scoreArr = s.getJSONArray("scores")
                val scores = (0 until scoreArr.length()).map { i ->
                    val se = scoreArr.getJSONObject(i)
                    val remArr = se.getJSONArray("rem")
                    val rem = (0 until remArr.length()).map { j -> decodeCard(remArr.getJSONObject(j)) }
                    val idx = se.getInt("idx")
                    PlayerScoreEntry(
                        playerIndex = idx,
                        name = sanitizeName(se.getString("name"), "Player ${idx + 1}"),
                        isHuman = idx == localSeatIndex,
                        points = se.optInt("pts", 0).coerceAtLeast(0),
                        remainingCards = rem,
                        isWinner = se.optBoolean("win", false),
                        initiatedCut = se.optBoolean("cut", false)
                    )
                }
                RoundSummary(
                    winnerIndex = wIdx,
                    winnerName = sanitizeName(s.getString("wName"), "Player"),
                    humanWon = wIdx == localSeatIndex,
                    reason = runCatching {
                        RoundWinReason.valueOf(s.optString("reason", RoundWinReason.EMPTY_HAND.name))
                    }.getOrDefault(RoundWinReason.EMPTY_HAND),
                    cutterSuit = runCatching {
                        Suit.valueOf(s.optString("cSuit", Suit.SPADES.name))
                    }.getOrDefault(Suit.SPADES),
                    cutByName = s.optString("cBy", "").takeIf { it.isNotEmpty() },
                    playerScores = scores
                )
            }

            DecodedStateSnapshot(
                roundNumber = obj.optInt("rn", 1).coerceAtLeast(1),
                players = players,
                drawPileCount = obj.optInt("dcount", 0).coerceIn(0, 60),
                discardPile = discard,
                cutterCard = obj.optJSONObject("cut")?.let { decodeCard(it) },
                activeSuit = runCatching { Suit.valueOf(obj.getString("asuit")) }.getOrDefault(Suit.SPADES),
                currentTurnIndex = obj.optInt("turn", 0).coerceIn(0, (players.size - 1).coerceAtLeast(0)),
                direction = if (obj.optInt("dir", 1) < 0) -1 else 1,
                pendingPenalty = obj.optInt("pen", 0).coerceIn(0, 60),
                pendingPenaltyRank = obj.optString("prank", "").takeIf { it.isNotEmpty() }?.let {
                    runCatching { Rank.valueOf(it) }.getOrNull()
                },
                hasDrawnThisTurn = obj.optBoolean("drawn", false),
                drawnPlayableCardId = obj.optString("dpid", "").takeIf { it.isNotEmpty() },
                rulesPatch = mergedRules,
                banner = banner,
                roundSummary = summary
            )
        }.getOrNull()
    }

    private fun encodeCard(card: PlayingCard): JSONObject = JSONObject()
        .put("r", card.rank.name)
        .put("s", card.suit.name)
        .put("id", card.id)

    private fun decodeCard(obj: JSONObject): PlayingCard {
        val rank = Rank.valueOf(obj.getString("r"))
        val suit = Suit.valueOf(obj.getString("s"))
        val id = obj.optString("id", "${rank.label}_${suit.name}").take(32)
        return PlayingCard(rank = rank, suit = suit, id = id)
    }
}
