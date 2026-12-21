package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundCue
import com.example.audio.SoundManager
import com.example.data.PrefsRepository
import com.example.game.MatatuAi
import com.example.game.MatatuEngine
import com.example.game.MatatuJokes
import com.example.game.StakeCalculator
import com.example.model.AppScreen
import com.example.model.BannerTone
import com.example.model.BotDifficulty
import com.example.model.CardSkinOption
import com.example.model.CutThresholdOption
import com.example.model.GameRuleSettings
import com.example.model.HandSortMode
import com.example.model.JokerPower
import com.example.model.MatchMode
import com.example.model.MatatuUiState
import com.example.model.PlayedCardVisual
import com.example.model.PlayerSeat
import com.example.model.PlayingCard
import com.example.nearby.NearbyIncomingEvent
import com.example.nearby.NearbyProtocol
import com.example.nearby.NearbySessionManager
import com.example.nearby.NearbySessionState
import com.example.model.Rank
import com.example.model.RoundWinReason
import com.example.model.RulePreset
import com.example.model.SoundPack
import com.example.model.StakeOption
import com.example.model.Suit
import com.example.model.TableBanner
import com.example.model.TableFeltTheme
import com.example.model.OnlineSyncState
import com.example.model.PlayerScoreEntry
import com.example.online.CommitOutcome
import com.example.online.ConnectivityMonitor
import com.example.online.OnlineCardCodec
import com.example.online.OnlineMatchRepository
import com.example.online.OnlineMove
import com.example.online.OnlineMoveType
import com.example.online.OnlineRoom
import com.example.online.OnlineRoomStatus
import com.example.online.TableChatMessage
import com.example.online.TableVoicePlayer
import com.example.online.TableVoiceRepository
import com.example.ui.screens.TableVoiceUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HapticCue {
    CARD_TAP,
    CARD_PLAY,
    POWER_ACTION,
    PENALTY,
    VICTORY,
    DEFEAT,
    INVALID
}

class MatatuViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PrefsRepository(application)
    private val nearbyManager = NearbySessionManager(application)
    private val onlineRepo by lazy { OnlineMatchRepository(application) }
    private val voiceRepo by lazy { TableVoiceRepository(application) }
    private val voicePlayer = TableVoicePlayer(application)
    private val connectivityMonitor = ConnectivityMonitor(application)

    private val _uiState = MutableStateFlow(
        MatatuUiState(
            rules = repo.loadRules(),
            stats = repo.loadStats(),
            wallet = repo.loadWallet()
        )
    )
    val uiState: StateFlow<MatatuUiState> = _uiState.asStateFlow()

    private val _voiceState = MutableStateFlow(TableVoiceUiState())
    val voiceState: StateFlow<TableVoiceUiState> = _voiceState.asStateFlow()

    val nearbySession: StateFlow<NearbySessionState> = nearbyManager.sessionState

    private val _haptics = MutableSharedFlow<HapticCue>(extraBufferCapacity = 8)
    val haptics: SharedFlow<HapticCue> = _haptics.asSharedFlow()

    private data class PendingHostSync(
        val roomCode: String,
        val room: OnlineRoom,
        val hostHand: List<PlayingCard>,
        val guestHand: List<PlayingCard>,
        val drawPile: List<PlayingCard>,
        val discardHistory: List<PlayingCard>,
        val processedMoveId: String?,
        val forceFull: Boolean = false
    )

    private var botJob: Job? = null
    private var bannerJob: Job? = null
    private var onlineRoomJob: Job? = null
    private var onlineHandJob: Job? = null
    private var onlineHandRecoveryJob: Job? = null
    private var onlineMovesJob: Job? = null
    private var onlineVoiceJob: Job? = null
    private var voicePopJob: Job? = null
    private var isConversationPopupOpen: Boolean = false
    private val seenIncomingVoiceIds = mutableSetOf<String>()
    private var initialVoiceBatchLoaded: Boolean = false
    private var hostSyncJob: Job? = null
    private var pendingHostSync: PendingHostSync? = null
    private var lastSyncedHostHandKeys: List<String>? = null
    private var lastSyncedGuestHandKeys: List<String>? = null
    private var lastSyncedDeckKey: String? = null
    private var activeOnlineRoom: OnlineRoom? = null
    private var latestOnlineGuestHand: List<PlayingCard> = emptyList()
    private var lastHandRecoveryKey: String? = null
    private var lastKnownOnline: Boolean = true
    private var lastGuestMoveUpdatedAtMs: Long = -1L
    private val handledMoveIds = mutableSetOf<String>()
    private val stakedOnlineRoundKeys = mutableSetOf<String>()
    private val settledOnlineRoundKeys = mutableSetOf<String>()
    private var pendingProcessedMoveId: String? = null
    private var seqCounter = 1L
    private var bannerCounter = 1L

    init {
        connectivityMonitor.start()
        lastKnownOnline = connectivityMonitor.isOnline.value
        viewModelScope.launch {
            connectivityMonitor.isOnline.collect { online ->
                val cameBackOnline = !lastKnownOnline && online
                lastKnownOnline = online
                val mode = _uiState.value.matchMode
                if (mode == MatchMode.ONLINE_HOST || mode == MatchMode.ONLINE_GUEST) {
                    _uiState.update {
                        it.copy(
                            onlineSyncState = when {
                                !online -> OnlineSyncState.OFFLINE
                                it.isSendingOnlineMove || pendingHostSync != null -> OnlineSyncState.SYNCING
                                else -> OnlineSyncState.LIVE
                            }
                        )
                    }
                    if (cameBackOnline) {
                        handleOnlineReconnect(mode)
                    }
                }
            }
        }
        viewModelScope.launch {
            voicePlayer.playingId.collect { playingId ->
                _voiceState.update { it.copy(playingId = playingId) }
            }
        }
        viewModelScope.launch {
            nearbyManager.events.collect { event ->
                handleNearbyEvent(event)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        connectivityMonitor.stop()
        voicePlayer.stop()
        nearbyManager.release()
        stopOnlineListeners()
    }

    fun openScreen(screen: AppScreen) {
        _uiState.update { current ->
            current.copy(
                previousScreen = if (current.screen == AppScreen.HOME || current.screen == AppScreen.GAME) {
                    current.screen
                } else current.previousScreen,
                screen = screen
            )
        }
    }

    fun navigateBack() {
        val current = _uiState.value
        when (current.screen) {
            AppScreen.HOME -> Unit
            AppScreen.GAME -> {
                if (current.roundSummary != null) {
                    returnToHome()
                } else {
                    _uiState.update { it.copy(showLeaveConfirm = true) }
                }
            }
            AppScreen.SKINS, AppScreen.RULES, AppScreen.SETTINGS, AppScreen.WALLET, AppScreen.NEARBY, AppScreen.ONLINE, AppScreen.PROFILE -> {
                _uiState.update { it.copy(screen = it.previousScreen) }
            }
        }
    }

    fun dismissLeaveConfirm() {
        _uiState.update { it.copy(showLeaveConfirm = false) }
    }

    fun returnToHome() {
        botJob?.cancel()
        val state = _uiState.value
        val wasNearby = state.matchMode == MatchMode.NEARBY_HOST ||
            state.matchMode == MatchMode.NEARBY_GUEST
        val wasOnline = state.matchMode == MatchMode.ONLINE_HOST ||
            state.matchMode == MatchMode.ONLINE_GUEST
        if (wasNearby) {
            nearbyManager.stop()
        }
        if (wasOnline) {
            val roomSnapshot = activeOnlineRoom
            stopOnlineListeners()
            activeOnlineRoom = null
            if (roomSnapshot != null && roomSnapshot.statusEnum != OnlineRoomStatus.FINISHED && state.onlineRoomCode != null) {
                viewModelScope.launch {
                    onlineRepo.closeOrLeaveRoom(state.onlineRoomCode, roomSnapshot)
                }
            }
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                matchActive = if (wasNearby || wasOnline) false else it.matchActive,
                matchMode = if (wasNearby || wasOnline) MatchMode.SOLO_AI else it.matchMode,
                localSeatIndex = if (wasNearby || wasOnline) 0 else it.localSeatIndex,
                onlineRoomCode = if (wasOnline) null else it.onlineRoomCode,
                onlineSyncState = if (wasOnline) OnlineSyncState.NONE else it.onlineSyncState,
                isSendingOnlineMove = if (wasOnline) false else it.isSendingOnlineMove,
                awaitingPassHandoffFor = null,
                showLeaveConfirm = false,
                awaitingSuitPickerFor = null,
                awaitingCutDecisionFor = null,
                showQuickRulesSheet = false
            )
        }
    }

    fun toggleQuickRulesSheet(show: Boolean) {
        _uiState.update { it.copy(showQuickRulesSheet = show) }
    }

    fun selectPlayerCount(count: Int) {
        updateRules { it.copy(preferredPlayerCount = count.coerceIn(2, 4)) }
        emitHaptic(HapticCue.CARD_TAP)
    }

    fun selectStake(option: StakeOption) {
        val balance = _uiState.value.wallet.coinBalance
        if (option.amount > balance) {
            emitHaptic(HapticCue.INVALID)
            showBanner(
                message = "Need ${StakeCalculator.formatCoins(option.amount)} coins for ${option.tierLabel}",
                tone = BannerTone.NEUTRAL,
                durationMs = 1800L
            )
            return
        }
        updateRules { it.copy(selectedStake = option) }
        emitHaptic(HapticCue.CARD_TAP)
    }

    fun claimDailyBonus() {
        val updated = repo.claimDailyBonus()
        if (updated != null) {
            _uiState.update { it.copy(wallet = updated) }
            emitHaptic(HapticCue.POWER_ACTION)
        } else {
            emitHaptic(HapticCue.INVALID)
        }
    }

    fun claimEmergencyRefill() {
        val updated = repo.claimEmergencyRefill()
        if (updated != null) {
            _uiState.update { it.copy(wallet = updated) }
            emitHaptic(HapticCue.POWER_ACTION)
        } else {
            emitHaptic(HapticCue.INVALID)
        }
    }

    fun depositToSavings(amount: Int): Boolean {
        val updated = repo.moveToSavings(amount) ?: run {
            emitHaptic(HapticCue.INVALID)
            return false
        }
        _uiState.update { it.copy(wallet = updated) }
        emitHaptic(HapticCue.POWER_ACTION)
        return true
    }

    fun withdrawFromSavings(amount: Int): Boolean {
        val updated = repo.moveFromSavings(amount) ?: run {
            emitHaptic(HapticCue.INVALID)
            return false
        }
        _uiState.update { it.copy(wallet = updated) }
        emitHaptic(HapticCue.POWER_ACTION)
        return true
    }

    fun startNewMatch(playerCount: Int = _uiState.value.rules.preferredPlayerCount) {
        botJob?.cancel()
        nearbyManager.stop()
        val rules = _uiState.value.rules.copy(preferredPlayerCount = playerCount.coerceIn(2, 4))
        repo.saveRules(rules)
        dealRound(
            roundNumber = 1,
            keepScores = false,
            rules = rules,
            mode = MatchMode.SOLO_AI,
            customNames = emptyList()
        )
    }

    fun startPassAndPlayMatch(playerNames: List<String>) {
        botJob?.cancel()
        nearbyManager.stop()
        val cleanedNames = playerNames
            .take(4)
            .mapIndexed { idx, raw -> NearbyProtocol.sanitizeName(raw, "Player ${idx + 1}") }
            .ifEmpty { listOf("Player 1", "Player 2") }
        val rules = _uiState.value.rules.copy(preferredPlayerCount = cleanedNames.size.coerceIn(2, 4))
        dealRound(
            roundNumber = 1,
            keepScores = false,
            rules = rules,
            mode = MatchMode.PASS_AND_PLAY,
            customNames = cleanedNames
        )
    }

    fun revealPassHandoff() {
        emitHaptic(HapticCue.CARD_TAP)
        _uiState.update { it.copy(awaitingPassHandoffFor = null) }
    }

    fun hostNearbyTable(hostName: String) {
        botJob?.cancel()
        nearbyManager.startHosting(hostName)
    }

    fun scanNearbyTables() {
        nearbyManager.startDiscovery()
    }

    fun joinNearbyTable(hostIp: String, port: Int, pin: String, guestName: String) {
        botJob?.cancel()
        nearbyManager.joinHost(hostIp, port, pin, guestName)
    }

    fun stopNearby() {
        nearbyManager.stop()
    }

    fun startNearbyMatch() {
        val session = nearbySession.value
        if (!session.isHost || session.guestName.isEmpty()) return
        val rules = _uiState.value.rules.copy(preferredPlayerCount = 2)
        dealRound(
            roundNumber = 1,
            keepScores = false,
            rules = rules,
            mode = MatchMode.NEARBY_HOST,
            customNames = listOf(session.hostName.ifEmpty { "Host" }, session.guestName)
        )
    }

    fun resumeMatch() {
        val current = _uiState.value
        if (current.matchActive && current.players.isNotEmpty()) {
            _uiState.update { it.copy(screen = AppScreen.GAME) }
            if (current.matchMode == MatchMode.SOLO_AI && !current.isHumanTurn && current.roundSummary == null) {
                scheduleBotTurn()
            }
        } else {
            startNewMatch()
        }
    }

    fun startNextRound() {
        botJob?.cancel()
        val current = _uiState.value
        if (current.matchMode == MatchMode.NEARBY_GUEST) {
            nearbyManager.sendJson(NearbyProtocol.encodeSimpleAction(NearbyProtocol.TYPE_NEXT_ROUND))
            showBanner("Requested next round…", BannerTone.NEUTRAL, 1400L)
            return
        }
        if (current.matchMode == MatchMode.ONLINE_GUEST) {
            submitOnlineGuestMove(OnlineMoveType.NEXT_ROUND)
            showBanner("Requested next round…", BannerTone.NEUTRAL, 1400L)
            return
        }
        dealRound(
            roundNumber = current.roundNumber + 1,
            keepScores = true,
            rules = current.rules,
            mode = current.matchMode,
            customNames = current.players.map { it.name }
        )
    }

    fun enterOnlineRoom(roomCode: String, isHost: Boolean, initialRoom: OnlineRoom?) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        botJob?.cancel()
        nearbyManager.stop()
        stopOnlineListeners()
        handledMoveIds.clear()
        pendingProcessedMoveId = null
        latestOnlineGuestHand = emptyList()
        lastHandRecoveryKey = null
        lastSyncedHostHandKeys = null
        lastSyncedGuestHandKeys = null
        lastSyncedDeckKey = null
        pendingHostSync = null
        lastGuestMoveUpdatedAtMs = -1L
        activeOnlineRoom = initialRoom

        val code = roomCode.trim().uppercase()
        val roomRules = OnlineCardCodec.rulesFromMap(initialRoom?.rules, _uiState.value.rules)
        val initialSync = if (connectivityMonitor.isOnline.value) OnlineSyncState.LIVE else OnlineSyncState.OFFLINE

        if (isHost && initialRoom != null) {
            _uiState.update {
                it.copy(
                    onlineRoomCode = code,
                    onlineSyncState = initialSync,
                    isSendingOnlineMove = false,
                    matchMode = MatchMode.ONLINE_HOST,
                    localSeatIndex = 0,
                    rules = roomRules.copy(preferredPlayerCount = 2)
                )
            }
            if (initialRoom.statusEnum == OnlineRoomStatus.WAITING && initialRoom.hasGuest) {
                dealRound(
                    roundNumber = 1,
                    keepScores = false,
                    rules = roomRules.copy(preferredPlayerCount = 2),
                    mode = MatchMode.ONLINE_HOST,
                    customNames = listOf(initialRoom.hostName, initialRoom.guestName)
                )
            } else if (initialRoom.statusEnum == OnlineRoomStatus.PLAYING) {
                viewModelScope.launch {
                    val loaded = onlineRepo.loadHandAndDeckAsHost(code, initialRoom.hostUid, initialRoom.guestUid)
                    if (loaded != null) {
                        restoreOnlineHostState(initialRoom, loaded.first, loaded.second, loaded.third.drawPile, loaded.third.discardHistory)
                    } else {
                        showBanner("Could not load room state", BannerTone.CRIMSON, 2400L)
                    }
                }
            }
            startOnlineHostListeners(code, uid)
            startOnlineVoiceListener(code, uid)
        } else {
            _uiState.update {
                it.copy(
                    screen = AppScreen.GAME,
                    onlineRoomCode = code,
                    onlineSyncState = initialSync,
                    isSendingOnlineMove = false,
                    matchMode = MatchMode.ONLINE_GUEST,
                    localSeatIndex = 1,
                    matchActive = true,
                    rules = roomRules.copy(preferredPlayerCount = 2),
                    awaitingPassHandoffFor = null,
                    roundSummary = null,
                    isProcessingTurn = false
                )
            }
            initialRoom?.let { applyOnlineGuestSnapshot(it, emptyList()) }
            startOnlineGuestListeners(code, uid)
            startOnlineVoiceListener(code, uid)
        }
    }

    private fun stopOnlineListeners() {
        onlineRoomJob?.cancel()
        onlineHandJob?.cancel()
        onlineHandRecoveryJob?.cancel()
        onlineMovesJob?.cancel()
        onlineVoiceJob?.cancel()
        voicePopJob?.cancel()
        hostSyncJob?.cancel()
        onlineRoomJob = null
        onlineHandJob = null
        onlineHandRecoveryJob = null
        onlineMovesJob = null
        onlineVoiceJob = null
        voicePopJob = null
        hostSyncJob = null
        pendingHostSync = null
        lastHandRecoveryKey = null
        seenIncomingVoiceIds.clear()
        initialVoiceBatchLoaded = false
        isConversationPopupOpen = false
        voicePlayer.stop()
        _voiceState.value = TableVoiceUiState()
    }

    private fun startOnlineVoiceListener(roomCode: String, myUid: String) {
        onlineVoiceJob?.cancel()
        seenIncomingVoiceIds.clear()
        initialVoiceBatchLoaded = false
        val hasBoth = activeOnlineRoom?.memberUids?.size == 2
        _voiceState.update {
            it.copy(
                messages = emptyList(),
                unreadCount = 0,
                latestIncomingPop = null,
                canChat = hasBoth,
                currentUid = myUid
            )
        }
        onlineVoiceJob = viewModelScope.launch {
            voiceRepo.observeConversation(roomCode, myUid).collect { messages ->
                val canChatNow = activeOnlineRoom?.memberUids?.size == 2
                if (!initialVoiceBatchLoaded) {
                    initialVoiceBatchLoaded = true
                    messages.forEach { seenIncomingVoiceIds.add(it.id) }
                    _voiceState.update {
                        it.copy(messages = messages, canChat = canChatNow, currentUid = myUid)
                    }
                    return@collect
                }
                val newIncoming = messages.filter { it.senderUid != myUid && seenIncomingVoiceIds.add(it.id) }
                val latestIncoming = newIncoming.lastOrNull()
                _voiceState.update { current ->
                    current.copy(
                        messages = messages,
                        canChat = canChatNow,
                        currentUid = myUid,
                        unreadCount = if (isConversationPopupOpen) 0 else current.unreadCount + newIncoming.size,
                        latestIncomingPop = latestIncoming ?: current.latestIncomingPop
                    )
                }
                if (latestIncoming != null) {
                    voicePopJob?.cancel()
                    voicePopJob = viewModelScope.launch {
                        kotlinx.coroutines.delay(5_500L)
                        _voiceState.update { cur ->
                            if (cur.latestIncomingPop?.id == latestIncoming.id) cur.copy(latestIncomingPop = null) else cur
                        }
                    }
                    if (latestIncoming.isVoice && _voiceState.value.autoPlayEnabled && _uiState.value.rules.soundEnabled) {
                        voicePlayer.play(latestIncoming)
                    }
                }
            }
        }
    }

    fun setConversationPopupOpen(open: Boolean) {
        isConversationPopupOpen = open
        if (open) {
            _voiceState.update { it.copy(unreadCount = 0, latestIncomingPop = null) }
        }
    }

    fun toggleAutoPlayVoice() {
        _voiceState.update { it.copy(autoPlayEnabled = !it.autoPlayEnabled) }
    }

    fun playOrStopVoice(message: TableChatMessage) {
        voicePlayer.play(message)
    }

    fun onVoicePermissionDenied() {
        showBanner("Allow mic permission for voice chat", BannerTone.CRIMSON, 2400L)
    }

    fun sendTableVoiceClip(audioBase64: String, durationMs: Int) {
        val code = _uiState.value.onlineRoomCode ?: return
        val room = activeOnlineRoom ?: return
        val members = room.memberUids
        if (members.size != 2) {
            showBanner("Wait for opponent to join first", BannerTone.GOLD, 1800L)
            return
        }
        val uid = Firebase.auth.currentUser?.uid ?: return
        val myName = if (room.hostUid == uid) room.hostName else room.guestName.ifBlank { "Player" }
        _voiceState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            val outcome = voiceRepo.sendVoiceClip(code, members, myName, audioBase64, durationMs)
            _voiceState.update { it.copy(isSending = false) }
            when (outcome) {
                CommitOutcome.SYNCED -> emitHaptic(HapticCue.CARD_TAP)
                CommitOutcome.QUEUED_OFFLINE -> showBanner("Slow signal — voice note queued", BannerTone.GOLD, 2000L)
                CommitOutcome.FAILED -> showBanner("Could not send voice note", BannerTone.CRIMSON, 2000L)
            }
        }
    }

    fun sendTableTextMessage(text: String) {
        val code = _uiState.value.onlineRoomCode ?: return
        val room = activeOnlineRoom ?: return
        val members = room.memberUids
        if (members.size != 2) return
        val uid = Firebase.auth.currentUser?.uid ?: return
        val myName = if (room.hostUid == uid) room.hostName else room.guestName.ifBlank { "Player" }
        _voiceState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            val outcome = voiceRepo.sendTextMessage(code, members, myName, text)
            _voiceState.update { it.copy(isSending = false) }
            if (outcome == CommitOutcome.FAILED) {
                showBanner("Could not send message", BannerTone.CRIMSON, 1800L)
            }
        }
    }

    private fun handleOnlineReconnect(mode: MatchMode) {
        val code = _uiState.value.onlineRoomCode ?: return
        val uid = Firebase.auth.currentUser?.uid ?: return
        if (mode == MatchMode.ONLINE_HOST) {
            val pending = pendingHostSync
            if (pending != null) {
                enqueueHostSync(pending.copy(forceFull = true))
            }
            showBanner("Back online — syncing table…", BannerTone.JADE, 1600L)
        } else if (mode == MatchMode.ONLINE_GUEST) {
            lastHandRecoveryKey = null
            if (onlineHandJob?.isActive != true) {
                attachOnlineGuestHandListener(code, uid)
            }
            activeOnlineRoom?.let { ensureOnlineGuestHandSynced(it, code, uid) }
            showBanner("Back online — table synced", BannerTone.JADE, 1600L)
        }
    }

    private fun startOnlineHostListeners(roomCode: String, hostUid: String) {
        onlineRoomJob = viewModelScope.launch {
            onlineRepo.observeRoomWithMeta(roomCode).collect { event ->
                val room = event.room ?: return@collect
                activeOnlineRoom = room
                val syncState = when {
                    !connectivityMonitor.isOnline.value -> OnlineSyncState.OFFLINE
                    pendingHostSync != null || event.hasPendingWrites || event.isFromCache -> OnlineSyncState.SYNCING
                    else -> OnlineSyncState.LIVE
                }
                _uiState.update { it.copy(onlineSyncState = syncState) }
                if (room.statusEnum == OnlineRoomStatus.FINISHED && _uiState.value.matchMode == MatchMode.ONLINE_HOST) {
                    showBanner(room.bannerMsg.ifBlank { "Opponent left the table" }, BannerTone.CRIMSON, 3200L)
                    _uiState.update { it.copy(isProcessingTurn = true) }
                }
            }
        }
        onlineMovesJob = viewModelScope.launch {
            onlineRepo.observePendingMoves(roomCode, hostUid).collect { moves ->
                moves.forEach { move ->
                    handleOnlineMove(roomCode, move)
                }
            }
        }
    }

    private fun startOnlineGuestListeners(roomCode: String, guestUid: String) {
        onlineRoomJob = viewModelScope.launch {
            onlineRepo.observeRoomWithMeta(roomCode).collect { event ->
                val room = event.room ?: return@collect
                activeOnlineRoom = room
                val shouldClearSending = _uiState.value.isSendingOnlineMove &&
                    room.updatedAtMs > lastGuestMoveUpdatedAtMs &&
                    !event.hasPendingWrites
                val syncState = when {
                    !connectivityMonitor.isOnline.value -> OnlineSyncState.OFFLINE
                    event.isFromCache || event.hasPendingWrites || (_uiState.value.isSendingOnlineMove && !shouldClearSending) ->
                        OnlineSyncState.SYNCING
                    else -> OnlineSyncState.LIVE
                }
                _uiState.update {
                    it.copy(
                        onlineSyncState = syncState,
                        isSendingOnlineMove = if (shouldClearSending) false else it.isSendingOnlineMove
                    )
                }
                applyOnlineGuestSnapshot(room, latestOnlineGuestHand)
                ensureOnlineGuestHandSynced(room, roomCode, guestUid)
            }
        }
        attachOnlineGuestHandListener(roomCode, guestUid)
    }

    private fun attachOnlineGuestHandListener(roomCode: String, guestUid: String) {
        onlineHandJob?.cancel()
        onlineHandJob = viewModelScope.launch {
            try {
                onlineRepo.observeMyHand(roomCode, guestUid).collect { hand ->
                    latestOnlineGuestHand = hand
                    if (hand.isNotEmpty()) lastHandRecoveryKey = null
                    val room = activeOnlineRoom ?: return@collect
                    applyOnlineGuestSnapshot(room, hand)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Listener ended (e.g., transient permission or network issue); room updates will trigger recovery.
            }
        }
    }

    private fun ensureOnlineGuestHandSynced(room: OnlineRoom, roomCode: String, guestUid: String) {
        if (room.statusEnum != OnlineRoomStatus.PLAYING || room.guestCardCount <= 0 || latestOnlineGuestHand.isNotEmpty()) {
            return
        }
        val key = "${room.id}:${room.roundNumber}:${room.guestCardCount}:${room.updatedAtMs}"
        if (lastHandRecoveryKey == key || onlineHandRecoveryJob?.isActive == true) {
            return
        }
        lastHandRecoveryKey = key
        if (onlineHandJob?.isActive != true) {
            attachOnlineGuestHandListener(roomCode, guestUid)
        }
        onlineHandRecoveryJob = viewModelScope.launch {
            val fetched = onlineRepo.fetchMyHand(roomCode, guestUid)
            if (!fetched.isNullOrEmpty()) {
                latestOnlineGuestHand = fetched
                lastHandRecoveryKey = null
                val latestRoom = activeOnlineRoom ?: room
                applyOnlineGuestSnapshot(latestRoom, fetched)
            }
        }
    }

    private fun restoreOnlineHostState(
        room: OnlineRoom,
        hostHand: List<PlayingCard>,
        guestHand: List<PlayingCard>,
        drawPile: List<PlayingCard>,
        discardHistory: List<PlayingCard>
    ) {
        val rules = OnlineCardCodec.rulesFromMap(room.rules, _uiState.value.rules)
        val sortedHost = MatatuEngine.sortHand(hostHand, rules.sortMode)
        val hostSeat = PlayerSeat(0, room.hostName.ifBlank { "Host" }, true, sortedHost, room.hostWins, room.hostLastAction)
        val guestSeat = PlayerSeat(1, room.guestName.ifBlank { "Opponent" }, true, guestHand, room.guestWins, room.guestLastAction)
        val discardVisuals = discardHistory.map {
            PlayedCardVisual(card = it, rotationDegrees = MatatuEngine.randomTilt(), playSequence = seqCounter++)
        }.ifEmpty {
            listOfNotNull(OnlineCardCodec.decode(room.topCard)?.let {
                PlayedCardVisual(it, 0f, seqCounter++)
            })
        }
        val cutter = OnlineCardCodec.decode(room.cutterCard)
        val summary = if (room.roundOver && cutter != null) {
            buildOnlineRoundSummary(room, isHostViewer = true, cutterSuit = cutter.suit)
        } else null
        val roundKey = "${room.id}:${room.roundNumber}"
        if (room.stakeCoins > 0) {
            stakedOnlineRoundKeys.add(roundKey)
        }
        if (room.roundOver && room.stakeCoins > 0) {
            settledOnlineRoundKeys.add(roundKey)
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                matchMode = MatchMode.ONLINE_HOST,
                onlineRoomCode = room.id,
                localSeatIndex = 0,
                matchActive = true,
                rules = rules,
                activeRoundStake = if (!room.roundOver) room.stakeCoins else 0,
                activeRoundPot = if (!room.roundOver) room.stakePotCoins else 0,
                roundNumber = room.roundNumber,
                players = listOf(hostSeat, guestSeat),
                drawPile = drawPile,
                discardPile = discardVisuals,
                cutterCard = cutter,
                activeSuit = room.activeSuitEnum,
                currentTurnIndex = room.turnSeat.coerceIn(0, 1),
                direction = room.direction,
                pendingPenalty = room.pendingPenalty,
                pendingPenaltyRank = room.penaltyRankEnum,
                hasDrawnThisTurn = room.hasDrawnThisTurn,
                drawnPlayableCardId = room.drawnPlayableCardId.takeIf { id -> id.isNotBlank() },
                roundSummary = summary,
                isProcessingTurn = false,
                awaitingPassHandoffFor = null
            )
        }
    }

    private fun applyOnlineGuestSnapshot(room: OnlineRoom, myHand: List<PlayingCard>) {
        val rules = OnlineCardCodec.rulesFromMap(room.rules, _uiState.value.rules)
        val hostHidden = List(room.hostCardCount.coerceIn(0, 54)) { idx ->
            PlayingCard(Rank.TWO, Suit.SPADES, id = "OPP_H_$idx")
        }
        val sortedMyHand = MatatuEngine.sortHand(myHand, rules.sortMode)
        val hostSeat = PlayerSeat(
            index = 0,
            name = room.hostName.ifBlank { "Host" },
            isHuman = false,
            hand = hostHidden,
            roundWins = room.hostWins,
            lastAction = room.hostLastAction
        )
        val guestSeat = PlayerSeat(
            index = 1,
            name = room.guestName.ifBlank { "You" },
            isHuman = true,
            hand = sortedMyHand,
            roundWins = room.guestWins,
            lastAction = room.guestLastAction
        )
        val topCard = OnlineCardCodec.decode(room.topCard)
        val underCard = OnlineCardCodec.decode(room.underCard)
        val discardVisuals = buildList {
            if (underCard != null) add(PlayedCardVisual(underCard, -4f, 1L))
            if (topCard != null) add(PlayedCardVisual(topCard, 3f, 2L))
        }
        val cutter = OnlineCardCodec.decode(room.cutterCard)
        val deckPlaceholder = List(room.drawPileCount.coerceIn(0, 54)) { idx ->
            PlayingCard(Rank.TWO, Suit.SPADES, id = "DECK_$idx")
        }
        val summary = if (room.roundOver && cutter != null) {
            buildOnlineRoundSummary(room, isHostViewer = false, cutterSuit = cutter.suit)
        } else null
        val banner = room.bannerMsg.takeIf { it.isNotBlank() }?.let {
            TableBanner(id = room.updatedAtMs, message = it, tone = room.bannerToneEnum)
        }
        val isWaitingToStart = room.statusEnum == OnlineRoomStatus.WAITING
        val isFinished = room.statusEnum == OnlineRoomStatus.FINISHED
        val roundKey = "${room.id}:${room.roundNumber}"
        var updatedWallet = _uiState.value.wallet
        var activeStake = 0
        var activePot = 0
        if (room.stakeCoins > 0) {
            if (room.statusEnum == OnlineRoomStatus.PLAYING && !room.roundOver) {
                activeStake = room.stakeCoins
                activePot = room.stakePotCoins
                if (stakedOnlineRoundKeys.add(roundKey)) {
                    val deducted = repo.deductStake(
                        amount = room.stakeCoins,
                        label = "Online ${room.id} · Rd ${room.roundNumber}"
                    )
                    if (deducted != null) updatedWallet = deducted
                }
            } else if (room.roundOver && summary != null && summary.humanWon && settledOnlineRoundKeys.add(roundKey)) {
                val winLabel = if (summary.reason == RoundWinReason.CUT_SHOWDOWN) {
                    "Online Cut Win · ${room.id}"
                } else {
                    "Online Pot Win · ${room.id}"
                }
                updatedWallet = repo.awardPot(potAmount = room.stakePotCoins, label = winLabel)
            }
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                matchMode = MatchMode.ONLINE_GUEST,
                onlineRoomCode = room.id,
                localSeatIndex = 1,
                matchActive = !isFinished,
                rules = rules,
                wallet = updatedWallet,
                activeRoundStake = activeStake,
                activeRoundPot = activePot,
                roundNumber = room.roundNumber,
                players = listOf(hostSeat, guestSeat),
                drawPile = deckPlaceholder,
                discardPile = discardVisuals,
                cutterCard = cutter,
                activeSuit = room.activeSuitEnum,
                currentTurnIndex = room.turnSeat.coerceIn(0, 1),
                direction = room.direction,
                pendingPenalty = room.pendingPenalty,
                pendingPenaltyRank = room.penaltyRankEnum,
                hasDrawnThisTurn = room.hasDrawnThisTurn,
                drawnPlayableCardId = room.drawnPlayableCardId.takeIf { id -> id.isNotBlank() },
                banner = banner ?: if (isWaitingToStart) TableBanner(1L, "Waiting for host to deal…", BannerTone.GOLD) else it.banner,
                roundSummary = summary,
                awaitingPassHandoffFor = null,
                isProcessingTurn = isWaitingToStart || isFinished
            )
        }
    }

    private fun buildOnlineRoundSummary(
        room: OnlineRoom,
        isHostViewer: Boolean,
        cutterSuit: Suit
    ): com.example.model.RoundSummary {
        val winnerIsHost = room.winnerUid == room.hostUid
        val winnerIdx = if (winnerIsHost) 0 else 1
        val localWon = if (isHostViewer) winnerIsHost else !winnerIsHost
        val hostRemaining = room.showdownHostCards.mapNotNull { OnlineCardCodec.decode(it) }
        val guestRemaining = room.showdownGuestCards.mapNotNull { OnlineCardCodec.decode(it) }
        val entries = listOf(
            PlayerScoreEntry(
                playerIndex = 0,
                name = room.hostName.ifBlank { "Host" },
                isHuman = isHostViewer,
                points = room.hostPoints,
                remainingCards = hostRemaining,
                isWinner = winnerIsHost,
                initiatedCut = room.hostCutInitiated
            ),
            PlayerScoreEntry(
                playerIndex = 1,
                name = room.guestName.ifBlank { "Challenger" },
                isHuman = !isHostViewer,
                points = room.guestPoints,
                remainingCards = guestRemaining,
                isWinner = !winnerIsHost,
                initiatedCut = room.guestCutInitiated
            )
        ).sortedWith(compareBy<PlayerScoreEntry>({ !it.isWinner }, { it.points }))

        val pot = room.stakePotCoins
        val potDelta = if (pot > 0) {
            if (localWon) pot - room.stakeCoins else -room.stakeCoins
        } else 0
        return com.example.model.RoundSummary(
            winnerIndex = winnerIdx,
            winnerName = room.winnerName.ifBlank { if (winnerIsHost) room.hostName else room.guestName },
            humanWon = localWon,
            reason = room.winReasonEnum ?: RoundWinReason.EMPTY_HAND,
            cutterSuit = cutterSuit,
            cutByName = room.cutByName.takeIf { it.isNotBlank() },
            activePot = pot,
            potDelta = potDelta,
            playerScores = entries
        )
    }

    private fun submitOnlineGuestMove(
        type: OnlineMoveType,
        cardId: String? = null,
        suit: Suit? = null,
        initiateCut: Boolean = false
    ) {
        val state = _uiState.value
        if (state.isSendingOnlineMove) return
        val room = activeOnlineRoom ?: return
        val code = state.onlineRoomCode ?: return
        lastGuestMoveUpdatedAtMs = room.updatedAtMs
        _uiState.update {
            it.copy(
                isSendingOnlineMove = true,
                onlineSyncState = if (connectivityMonitor.isOnline.value) OnlineSyncState.SYNCING else OnlineSyncState.OFFLINE
            )
        }
        viewModelScope.launch {
            val outcome = onlineRepo.submitGuestMove(
                roomCode = code,
                hostUid = room.hostUid,
                type = type,
                cardId = cardId,
                suit = suit?.name,
                initiateCut = initiateCut
            )
            when (outcome) {
                CommitOutcome.SYNCED -> {
                    _uiState.update {
                        it.copy(
                            isSendingOnlineMove = false,
                            onlineSyncState = if (connectivityMonitor.isOnline.value) OnlineSyncState.LIVE else OnlineSyncState.OFFLINE
                        )
                    }
                }
                CommitOutcome.QUEUED_OFFLINE -> {
                    _uiState.update {
                        it.copy(
                            isSendingOnlineMove = false,
                            onlineSyncState = if (connectivityMonitor.isOnline.value) OnlineSyncState.SYNCING else OnlineSyncState.OFFLINE
                        )
                    }
                    showBanner("Slow internet — move queued, syncing…", BannerTone.GOLD, 2200L)
                }
                CommitOutcome.FAILED -> {
                    _uiState.update {
                        it.copy(
                            isSendingOnlineMove = false,
                            onlineSyncState = if (connectivityMonitor.isOnline.value) OnlineSyncState.LIVE else OnlineSyncState.OFFLINE
                        )
                    }
                    showBanner("Connection hiccup — try again", BannerTone.CRIMSON, 1800L)
                }
            }
        }
    }

    private fun handleOnlineMove(roomCode: String, move: OnlineMove) {
        if (!handledMoveIds.add(move.id)) return
        val state = _uiState.value
        if (state.matchMode != MatchMode.ONLINE_HOST) return
        val type = move.typeEnum ?: run {
            viewModelScope.launch { onlineRepo.markMoveProcessed(roomCode, move.id) }
            return
        }
        when (type) {
            OnlineMoveType.PLAY -> {
                val guest = state.players.getOrNull(1)
                val top = state.topCard
                val card = guest?.hand?.firstOrNull { it.id == move.cardId }
                val valid = state.roundSummary == null &&
                    state.currentTurnIndex == 1 &&
                    guest != null && top != null && card != null &&
                    MatatuEngine.canPlayCard(
                        card = card,
                        topCard = top,
                        activeSuit = state.activeSuit,
                        pendingPenalty = state.pendingPenalty,
                        pendingPenaltyRank = state.pendingPenaltyRank,
                        rules = state.rules
                    )
                if (!valid || card == null || guest == null) {
                    viewModelScope.launch { onlineRepo.markMoveProcessed(roomCode, move.id) }
                    return
                }
                val wantCut = move.initiateCut && state.cutterCard != null &&
                    MatatuEngine.isCutEligible(card, guest.hand - card, state.cutterCard, state.rules)
                pendingProcessedMoveId = move.id
                executePlay(playerIndex = 1, card = card, chosenSuit = move.suitEnum, initiateCut = wantCut)
            }
            OnlineMoveType.DRAW -> {
                if (state.roundSummary != null || state.currentTurnIndex != 1 || state.hasDrawnThisTurn) {
                    viewModelScope.launch { onlineRepo.markMoveProcessed(roomCode, move.id) }
                    return
                }
                pendingProcessedMoveId = move.id
                if (state.pendingPenalty > 0) executePenaltyDraw(playerIndex = 1)
                else executeSingleDraw(playerIndex = 1)
            }
            OnlineMoveType.PASS -> {
                if (state.roundSummary != null || state.currentTurnIndex != 1 || !state.hasDrawnThisTurn) {
                    viewModelScope.launch { onlineRepo.markMoveProcessed(roomCode, move.id) }
                    return
                }
                pendingProcessedMoveId = move.id
                advanceTurn(steps = 1, lastActionPlayerIndex = 1, lastActionText = "Passed")
            }
            OnlineMoveType.NEXT_ROUND -> {
                if (state.roundSummary == null) {
                    viewModelScope.launch { onlineRepo.markMoveProcessed(roomCode, move.id) }
                    return
                }
                pendingProcessedMoveId = move.id
                startNextRound()
            }
        }
    }

    private fun dealRound(
        roundNumber: Int,
        keepScores: Boolean,
        rules: GameRuleSettings,
        mode: MatchMode,
        customNames: List<String>
    ) {
        val dealRaw = MatatuEngine.dealNewRound(
            playerCount = if (customNames.isNotEmpty()) customNames.size else rules.preferredPlayerCount,
            existingPlayers = if (keepScores) _uiState.value.players else emptyList(),
            rules = rules
        )
        val players = if (mode == MatchMode.SOLO_AI) {
            dealRaw.players
        } else {
            dealRaw.players.mapIndexed { idx, seat ->
                seat.copy(
                    name = customNames.getOrNull(idx) ?: seat.name,
                    isHuman = true,
                    hand = MatatuEngine.sortHand(seat.hand, rules.sortMode)
                )
            }
        }

        val starterVisual = PlayedCardVisual(
            card = dealRaw.starterCard,
            rotationDegrees = MatatuEngine.randomTilt(),
            playSequence = seqCounter++
        )

        // Alternate opening seat slightly across rounds so play feels fair
        val startingSeat = if (roundNumber == 1) 0 else (roundNumber - 1) % players.size

        // Deduct practice coins once per round in Solo AI or staked Online Host matches
        val currentWallet = repo.loadWallet()
        val isSolo = mode == MatchMode.SOLO_AI
        val isOnlineHost = mode == MatchMode.ONLINE_HOST
        val onlineRoomStake = if (isOnlineHost) activeOnlineRoom?.stakeCoins ?: 0 else 0
        val onlineRoundKey = if (isOnlineHost) "${_uiState.value.onlineRoomCode.orEmpty()}:$roundNumber" else ""
        val effectiveStake = if (isSolo) {
            StakeCalculator.resolveAffordableStake(rules.selectedStake, currentWallet.coinBalance)
        } else {
            com.example.model.StakeOption.FREE
        }
        val targetStakeAmount = when {
            isSolo -> effectiveStake.amount
            isOnlineHost && onlineRoomStake > 0 -> onlineRoomStake
            else -> 0
        }
        val canDeductOnline = !isOnlineHost || (onlineRoomStake > 0 && stakedOnlineRoundKeys.add(onlineRoundKey))
        val updatedWallet = if (targetStakeAmount > 0 && canDeductOnline) {
            val label = if (isOnlineHost) {
                "Online ${_uiState.value.onlineRoomCode.orEmpty()} · Rd $roundNumber"
            } else {
                "Round $roundNumber Stake (${players.size}P)"
            }
            repo.deductStake(amount = targetStakeAmount, label = label) ?: currentWallet
        } else {
            currentWallet
        }
        val activeStakeAmount = when {
            isSolo && targetStakeAmount > 0 && updatedWallet.coinBalance < currentWallet.coinBalance -> targetStakeAmount
            isOnlineHost && onlineRoomStake > 0 -> onlineRoomStake
            else -> 0
        }
        val activePotAmount = StakeCalculator.potFor(activeStakeAmount, players.size)
        val effectiveRules = if (isSolo && effectiveStake != rules.selectedStake) {
            rules.copy(selectedStake = effectiveStake).also { repo.saveRules(it) }
        } else rules

        val initialHandoff = if (mode == MatchMode.PASS_AND_PLAY) {
            players.getOrNull(startingSeat)?.name
        } else null

        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                matchMode = mode,
                localSeatIndex = 0,
                awaitingPassHandoffFor = initialHandoff,
                rules = effectiveRules,
                wallet = updatedWallet,
                activeRoundStake = activeStakeAmount,
                activeRoundPot = activePotAmount,
                roundNumber = roundNumber,
                players = players,
                drawPile = dealRaw.drawPile,
                discardPile = listOf(starterVisual),
                cutterCard = dealRaw.cutterCard,
                activeSuit = dealRaw.starterCard.suit,
                currentTurnIndex = startingSeat,
                direction = 1,
                pendingPenalty = 0,
                pendingPenaltyRank = null,
                hasDrawnThisTurn = false,
                drawnPlayableCardId = null,
                awaitingSuitPickerFor = null,
                awaitingCutDecisionFor = null,
                roundSummary = null,
                isProcessingTurn = false,
                matchActive = true,
                showLeaveConfirm = false,
                showQuickRulesSheet = false
            )
        }

        val openingMsg = when {
            activePotAmount > 0 && rules.enableCutterSeven ->
                "Pot: ${StakeCalculator.formatCoins(activePotAmount)} · Cutter ${dealRaw.cutterCard.suit.symbol}"
            activePotAmount > 0 ->
                "Table pot: ${StakeCalculator.formatCoins(activePotAmount)} coins!"
            rules.enableCutterSeven ->
                "Cutter is ${dealRaw.cutterCard.suit.displayName} ${dealRaw.cutterCard.suit.symbol} — 7${dealRaw.cutterCard.suit.symbol} cuts!"
            rules.enableJokers ->
                "Jokers live (+${rules.jokerPower.cards})! First empty hand wins."
            else ->
                "Match suit or rank — first empty hand wins!"
        }
        showBanner(
            message = openingMsg,
            tone = BannerTone.GOLD,
            durationMs = 2400L
        )
        if (_uiState.value.rules.hapticsEnabled) {
            _haptics.tryEmit(HapticCue.CARD_PLAY)
        }
        SoundManager.play(SoundCue.DECK_SHUFFLE, rules.soundPack, rules.soundEnabled)
        viewModelScope.launch {
            delay(360L)
            SoundManager.play(SoundCue.DEAL_CASCADE, rules.soundPack, rules.soundEnabled)
        }

        broadcastStateIfHost()

        if (mode == MatchMode.SOLO_AI && startingSeat != 0) {
            scheduleBotTurn()
        }
    }

    fun onHumanCardTap(card: PlayingCard) {
        val state = _uiState.value
        if (!state.isHumanTurn || state.isProcessingTurn) return
        if (state.awaitingSuitPickerFor != null || state.awaitingCutDecisionFor != null) return
        val topCard = state.topCard ?: return
        val cutterCard = state.cutterCard ?: return
        val human = state.humanPlayer ?: return

        // If user already drew a playable card this turn, only let them play that drawn card
        if (state.hasDrawnThisTurn && state.drawnPlayableCardId != null && card.id != state.drawnPlayableCardId) {
            emitHaptic(HapticCue.INVALID)
            showBanner("Play ${human.hand.firstOrNull { it.id == state.drawnPlayableCardId }?.shortLabel ?: "drawn card"} or Pass", BannerTone.NEUTRAL, 1600L)
            return
        }

        val canPlay = MatatuEngine.canPlayCard(
            card = card,
            topCard = topCard,
            activeSuit = state.activeSuit,
            pendingPenalty = state.pendingPenalty,
            pendingPenaltyRank = state.pendingPenaltyRank,
            rules = state.rules
        )

        if (!canPlay) {
            emitHaptic(HapticCue.INVALID)
            val hint = if (state.pendingPenalty > 0) {
                val options = buildList {
                    if (state.rules.allowStacking) add(state.pendingPenaltyRank?.label ?: "2")
                    if (state.rules.enableJokers && state.rules.allowStacking && state.rules.jokerPower.cards > 0) add("Joker")
                    if (state.rules.enableAceSpadesShield) add("A♠")
                }.joinToString(" / ")
                if (options.isNotEmpty()) "Play $options or Draw +${state.pendingPenalty}"
                else "Draw +${state.pendingPenalty} cards"
            } else {
                "Match ${state.activeSuit.displayName} ${state.activeSuit.symbol} or ${topCard.rank.label}"
            }
            showBanner(hint, BannerTone.NEUTRAL, 1800L)
            return
        }

        // Handle Ace / Joker suit selection when wild rules are enabled
        if ((card.rank == Rank.ACE && state.rules.enableWildAce) ||
            (card.isJoker && state.rules.enableJokers)
        ) {
            emitHaptic(HapticCue.CARD_TAP)
            _uiState.update { it.copy(awaitingSuitPickerFor = card) }
            return
        }

        // Handle Cutter 7 decision
        if (MatatuEngine.isCutEligible(card, human.hand - card, cutterCard, state.rules)) {
            emitHaptic(HapticCue.POWER_ACTION)
            _uiState.update { it.copy(awaitingCutDecisionFor = card) }
            return
        }

        val seatIdx = state.viewerSeatIndex
        when (state.matchMode) {
            MatchMode.NEARBY_GUEST -> {
                emitHaptic(HapticCue.CARD_PLAY)
                nearbyManager.sendJson(NearbyProtocol.encodePlayAction(card.id, null, false))
            }
            MatchMode.ONLINE_GUEST -> {
                emitHaptic(HapticCue.CARD_PLAY)
                submitOnlineGuestMove(OnlineMoveType.PLAY, cardId = card.id)
            }
            else -> executePlay(playerIndex = seatIdx, card = card, chosenSuit = null, initiateCut = false)
        }
    }

    fun onSuitPicked(suit: Suit) {
        val state = _uiState.value
        val card = state.awaitingSuitPickerFor ?: return
        _uiState.update { it.copy(awaitingSuitPickerFor = null) }
        when (state.matchMode) {
            MatchMode.NEARBY_GUEST -> {
                emitHaptic(HapticCue.POWER_ACTION)
                nearbyManager.sendJson(NearbyProtocol.encodePlayAction(card.id, suit, false))
            }
            MatchMode.ONLINE_GUEST -> {
                emitHaptic(HapticCue.POWER_ACTION)
                submitOnlineGuestMove(OnlineMoveType.PLAY, cardId = card.id, suit = suit)
            }
            else -> executePlay(playerIndex = state.viewerSeatIndex, card = card, chosenSuit = suit, initiateCut = false)
        }
    }

    fun cancelSuitPicker() {
        _uiState.update { it.copy(awaitingSuitPickerFor = null) }
    }

    fun onCutDecision(shouldCut: Boolean) {
        val state = _uiState.value
        val card = state.awaitingCutDecisionFor ?: return
        _uiState.update { it.copy(awaitingCutDecisionFor = null) }
        when (state.matchMode) {
            MatchMode.NEARBY_GUEST -> {
                emitHaptic(HapticCue.POWER_ACTION)
                nearbyManager.sendJson(NearbyProtocol.encodePlayAction(card.id, null, shouldCut))
            }
            MatchMode.ONLINE_GUEST -> {
                emitHaptic(HapticCue.POWER_ACTION)
                submitOnlineGuestMove(OnlineMoveType.PLAY, cardId = card.id, initiateCut = shouldCut)
            }
            else -> executePlay(playerIndex = state.viewerSeatIndex, card = card, chosenSuit = null, initiateCut = shouldCut)
        }
    }

    fun onHumanDrawTap() {
        val state = _uiState.value
        if (!state.isHumanTurn || state.isProcessingTurn) return
        if (state.awaitingSuitPickerFor != null || state.awaitingCutDecisionFor != null) return

        // If already drew this turn, tapping Draw acts as Pass
        if (state.hasDrawnThisTurn) {
            onHumanPassTurn()
            return
        }

        if (state.matchMode == MatchMode.NEARBY_GUEST) {
            emitHaptic(HapticCue.CARD_TAP)
            nearbyManager.sendJson(NearbyProtocol.encodeSimpleAction(NearbyProtocol.TYPE_DRAW))
            return
        }
        if (state.matchMode == MatchMode.ONLINE_GUEST) {
            emitHaptic(HapticCue.CARD_TAP)
            submitOnlineGuestMove(OnlineMoveType.DRAW)
            return
        }

        val seatIdx = state.viewerSeatIndex
        if (state.pendingPenalty > 0) {
            executePenaltyDraw(playerIndex = seatIdx)
        } else {
            executeSingleDraw(playerIndex = seatIdx)
        }
    }

    fun onHumanPassTurn() {
        val state = _uiState.value
        if (!state.isHumanTurn || !state.hasDrawnThisTurn || state.isProcessingTurn) return
        emitHaptic(HapticCue.CARD_TAP)
        if (state.matchMode == MatchMode.NEARBY_GUEST) {
            nearbyManager.sendJson(NearbyProtocol.encodeSimpleAction(NearbyProtocol.TYPE_PASS))
            return
        }
        if (state.matchMode == MatchMode.ONLINE_GUEST) {
            submitOnlineGuestMove(OnlineMoveType.PASS)
            return
        }
        advanceTurn(steps = 1, lastActionPlayerIndex = state.viewerSeatIndex, lastActionText = "Passed")
    }

    fun toggleSortMode() {
        val next = if (_uiState.value.rules.sortMode == HandSortMode.SUIT) {
            HandSortMode.RANK
        } else {
            HandSortMode.SUIT
        }
        val newRules = _uiState.value.rules.copy(sortMode = next)
        repo.saveRules(newRules)
        _uiState.update { state ->
            val updatedPlayers = state.players.map { seat ->
                if (seat.isHuman) seat.copy(hand = MatatuEngine.sortHand(seat.hand, next))
                else seat
            }
            state.copy(rules = newRules, players = updatedPlayers)
        }
        emitHaptic(HapticCue.CARD_TAP)
        showBanner("Sorted by ${next.label}", BannerTone.NEUTRAL, 1200L)
    }

    private fun executePlay(
        playerIndex: Int,
        card: PlayingCard,
        chosenSuit: Suit?,
        initiateCut: Boolean
    ) {
        val state = _uiState.value
        val rules = state.rules
        val player = state.players.getOrNull(playerIndex) ?: return
        val cutterCard = state.cutterCard ?: return

        val remainingHand = player.hand.filterNot { it.id == card.id }
        val sortedRemaining = if (player.isHuman) {
            MatatuEngine.sortHand(remainingHand, rules.sortMode)
        } else remainingHand

        val newVisual = PlayedCardVisual(
            card = card,
            rotationDegrees = MatatuEngine.randomTilt(),
            playSequence = seqCounter++
        )

        val wasBlockingPenalty = state.pendingPenalty > 0 && rules.enableAceSpadesShield && card.isAceOfSpades
        val penaltyAdded = if (!wasBlockingPenalty) MatatuEngine.penaltyValueFor(card, rules) else 0
        val newPendingPenalty = when {
            wasBlockingPenalty -> 0
            penaltyAdded > 0 -> state.pendingPenalty + penaltyAdded
            else -> 0
        }
        val newPendingRank = when {
            wasBlockingPenalty -> null
            penaltyAdded > 0 -> card.rank
            else -> null
        }

        val changedSuit = ((card.rank == Rank.ACE && rules.enableWildAce) || (card.isJoker && rules.enableJokers)) && chosenSuit != null
        val newActiveSuit = if (changedSuit) chosenSuit!! else card.suit

        val actionText = when {
            initiateCut -> "CUT with ${card.shortLabel}!"
            wasBlockingPenalty -> "Blocked +${state.pendingPenalty} with A♠!"
            card.isJoker && penaltyAdded > 0 -> "JOKER! +$newPendingPenalty → ${newActiveSuit.symbol}"
            card.isJoker -> "Joker → ${newActiveSuit.displayName} ${newActiveSuit.symbol}"
            penaltyAdded > 0 && state.pendingPenalty > 0 -> "Stacked ${card.shortLabel}! (+$newPendingPenalty)"
            penaltyAdded > 0 -> "Played ${card.shortLabel} (+$newPendingPenalty)"
            changedSuit -> "Ace → ${newActiveSuit.displayName} ${newActiveSuit.symbol}"
            card.isSkipCard(rules.enableSkipCards) -> "Played ${card.shortLabel} · Skip!"
            else -> "Played ${card.shortLabel}"
        }

        val updatedPlayers = state.players.map { seat ->
            when (seat.index) {
                playerIndex -> seat.copy(
                    hand = sortedRemaining,
                    lastAction = actionText,
                    wasSkipped = false
                )
                else -> seat.copy(wasSkipped = false)
            }
        }

        _uiState.update {
            it.copy(
                players = updatedPlayers,
                discardPile = it.discardPile + newVisual,
                activeSuit = newActiveSuit,
                pendingPenalty = newPendingPenalty,
                pendingPenaltyRank = newPendingRank,
                hasDrawnThisTurn = false,
                drawnPlayableCardId = null
            )
        }

        val jokesOn = rules.enableTableJokes
        when {
            initiateCut -> {
                if (_uiState.value.rules.hapticsEnabled) {
                    _haptics.tryEmit(HapticCue.POWER_ACTION)
                }
                SoundManager.play(SoundCue.CUT_CALL, _uiState.value.rules.soundPack, _uiState.value.rules.soundEnabled)
                val msg = if (jokesOn) MatatuJokes.cutJoke() else "${player.name} cut with ${card.shortLabel}!"
                showBanner(msg, BannerTone.GOLD, 2400L)
            }
            wasBlockingPenalty -> {
                emitHaptic(HapticCue.POWER_ACTION)
                val msg = if (jokesOn) MatatuJokes.shieldJoke() else "A♠ Shield! +${state.pendingPenalty} cancelled"
                showBanner(msg, BannerTone.JADE, 2200L)
            }
            penaltyAdded > 0 -> {
                emitHaptic(HapticCue.PENALTY)
                val msg = if (jokesOn) "Pick +$newPendingPenalty! ${MatatuJokes.penaltyJoke(card)}"
                else "Pick +$newPendingPenalty!"
                showBanner(msg, BannerTone.CRIMSON, 2300L)
            }
            changedSuit -> {
                emitHaptic(HapticCue.POWER_ACTION)
                val label = if (card.isJoker) "Joker" else "Ace"
                showBanner("${player.name} $label → ${newActiveSuit.displayName} ${newActiveSuit.symbol}", BannerTone.GOLD, 1900L)
            }
            card.isSkipCard(rules.enableSkipCards) -> {
                emitHaptic(HapticCue.POWER_ACTION)
                val skippedIndex = MatatuEngine.nextSeatIndex(playerIndex, updatedPlayers.size, 1, state.direction)
                val skippedName = updatedPlayers[skippedIndex].name
                val msg = if (jokesOn) "$skippedName skipped! ${MatatuJokes.skipJoke()}" else "$skippedName skipped!"
                showBanner(msg, BannerTone.GOLD, 2000L)
            }
            else -> emitHaptic(HapticCue.CARD_PLAY)
        }

        // Check Empty Hand win
        if (sortedRemaining.isEmpty()) {
            finishRound(
                reason = RoundWinReason.EMPTY_HAND,
                emptyHandWinnerIndex = playerIndex,
                cutInitiatorIndex = null
            )
            return
        }

        // Check Cut win showdown
        if (initiateCut) {
            finishRound(
                reason = RoundWinReason.CUT_SHOWDOWN,
                emptyHandWinnerIndex = null,
                cutInitiatorIndex = playerIndex
            )
            return
        }

        // Advance turn (Skip cards jump 2 seats!)
        val steps = if (card.isSkipCard(rules.enableSkipCards)) 2 else 1
        val skippedIndex = if (steps == 2) {
            MatatuEngine.nextSeatIndex(playerIndex, updatedPlayers.size, 1, state.direction)
        } else null

        if (skippedIndex != null) {
            _uiState.update { current ->
                current.copy(
                    players = current.players.map { seat ->
                        if (seat.index == skippedIndex) seat.copy(wasSkipped = true, lastAction = "Skipped!")
                        else seat
                    }
                )
            }
        }

        advanceTurn(steps = steps, lastActionPlayerIndex = playerIndex, lastActionText = actionText)
    }

    private fun executePenaltyDraw(playerIndex: Int) {
        val state = _uiState.value
        val penaltyCount = state.pendingPenalty
        val player = state.players.getOrNull(playerIndex) ?: return

        val outcome = MatatuEngine.drawCardsFromDeck(
            count = penaltyCount,
            drawPile = state.drawPile,
            discardPile = state.discardPile
        )

        val newHand = (player.hand + outcome.drawnCards).let {
            if (player.isHuman) MatatuEngine.sortHand(it, state.rules.sortMode) else it
        }

        val actionText = "Picked +${outcome.drawnCards.size} cards"
        _uiState.update { current ->
            current.copy(
                players = current.players.map { seat ->
                    if (seat.index == playerIndex) seat.copy(hand = newHand, lastAction = actionText)
                    else seat
                },
                drawPile = outcome.remainingDrawPile,
                discardPile = outcome.remainingDiscardPile,
                pendingPenalty = 0,
                pendingPenaltyRank = null,
                hasDrawnThisTurn = false,
                drawnPlayableCardId = null
            )
        }

        emitHaptic(HapticCue.PENALTY)
        val reshuffleNote = if (outcome.didReshuffle) " (deck reshuffled)" else ""
        showBanner("${player.name} drew +${outcome.drawnCards.size}$reshuffleNote", BannerTone.CRIMSON, 1800L)

        advanceTurn(steps = 1, lastActionPlayerIndex = playerIndex, lastActionText = actionText)
    }

    private fun executeSingleDraw(playerIndex: Int) {
        val state = _uiState.value
        val player = state.players.getOrNull(playerIndex) ?: return
        val topCard = state.topCard ?: return

        val outcome = MatatuEngine.drawCardsFromDeck(
            count = 1,
            drawPile = state.drawPile,
            discardPile = state.discardPile
        )

        val drawn = outcome.drawnCards.firstOrNull()
        if (drawn == null) {
            showBanner("Deck empty — passing turn", BannerTone.NEUTRAL, 1400L)
            advanceTurn(steps = 1, lastActionPlayerIndex = playerIndex, lastActionText = "Passed")
            return
        }

        val newHand = (player.hand + drawn).let {
            if (player.isHuman) MatatuEngine.sortHand(it, state.rules.sortMode) else it
        }

        val isDrawnPlayable = MatatuEngine.canPlayCard(
            card = drawn,
            topCard = topCard,
            activeSuit = state.activeSuit,
            pendingPenalty = 0,
            pendingPenaltyRank = null,
            rules = state.rules
        )

        if (state.rules.hapticsEnabled) {
            _haptics.tryEmit(HapticCue.CARD_TAP)
        }
        SoundManager.play(
            if (player.isHuman) SoundCue.DECK_TAP else SoundCue.CARD_DRAW,
            state.rules.soundPack,
            state.rules.soundEnabled
        )

        if (player.isHuman) {
            _uiState.update { current ->
                current.copy(
                    players = current.players.map { seat ->
                        if (seat.index == playerIndex) seat.copy(hand = newHand, lastAction = "Drew ${drawn.shortLabel}")
                        else seat
                    },
                    drawPile = outcome.remainingDrawPile,
                    discardPile = outcome.remainingDiscardPile,
                    hasDrawnThisTurn = true,
                    drawnPlayableCardId = if (isDrawnPlayable) drawn.id else null
                )
            }

            if (outcome.didReshuffle) {
                SoundManager.play(SoundCue.DECK_SHUFFLE, state.rules.soundPack, state.rules.soundEnabled)
                showBanner("Discard pile reshuffled into deck!", BannerTone.GOLD, 1600L)
            }

            broadcastStateIfHost()

            if (isDrawnPlayable) {
                showBanner("${if (playerIndex == state.viewerSeatIndex) "You" else player.name} drew ${drawn.shortLabel} — play or pass!", BannerTone.JADE, 2000L)
            } else {
                // Smooth auto-pass after short pause so player sees what they drew
                botJob?.cancel()
                _uiState.update { it.copy(isProcessingTurn = true) }
                botJob = viewModelScope.launch {
                    delay(750L)
                    val stillSame = _uiState.value
                    if (stillSame.roundSummary == null && stillSame.currentTurnIndex == playerIndex && stillSame.hasDrawnThisTurn && stillSame.drawnPlayableCardId == null) {
                        _uiState.update { it.copy(isProcessingTurn = false) }
                        advanceTurn(steps = 1, lastActionPlayerIndex = playerIndex, lastActionText = "Drew 1 card")
                    } else {
                        _uiState.update { it.copy(isProcessingTurn = false) }
                    }
                }
            }
        } else {
            // Bot drew 1 card; if playable, play it after brief beat!
            _uiState.update { current ->
                current.copy(
                    players = current.players.map { seat ->
                        if (seat.index == playerIndex) seat.copy(hand = newHand, lastAction = "Drew 1 card")
                        else seat
                    },
                    drawPile = outcome.remainingDrawPile,
                    discardPile = outcome.remainingDiscardPile
                )
            }

            if (isDrawnPlayable) {
                botJob = viewModelScope.launch {
                    delay(550L)
                    val current = _uiState.value
                    if (current.roundSummary != null || current.currentTurnIndex != playerIndex) return@launch
                    val cutter = current.cutterCard ?: return@launch
                    val chosenSuit = if (drawn.rank == Rank.ACE) {
                        MatatuAi.chooseBestSuit(newHand - drawn, current.rules)
                    } else null
                    val shouldCut = MatatuEngine.isCutEligible(drawn, newHand - drawn, cutter, current.rules) &&
                        MatatuEngine.handPointValue(newHand - drawn) <= 18
                    executePlay(playerIndex = playerIndex, card = drawn, chosenSuit = chosenSuit, initiateCut = shouldCut)
                }
            } else {
                advanceTurn(steps = 1, lastActionPlayerIndex = playerIndex, lastActionText = "Drew 1 card")
            }
        }
    }

    private fun advanceTurn(steps: Int, lastActionPlayerIndex: Int, lastActionText: String) {
        val state = _uiState.value
        val nextIndex = MatatuEngine.nextSeatIndex(
            currentIndex = state.currentTurnIndex,
            playerCount = state.players.size,
            steps = steps,
            direction = state.direction
        )

        val nextHandoff = if (state.matchMode == MatchMode.PASS_AND_PLAY) {
            state.players.getOrNull(nextIndex)?.name
        } else null

        _uiState.update { current ->
            current.copy(
                currentTurnIndex = nextIndex,
                awaitingPassHandoffFor = nextHandoff,
                hasDrawnThisTurn = false,
                drawnPlayableCardId = null,
                isProcessingTurn = false,
                players = current.players.map { seat ->
                    if (seat.index == lastActionPlayerIndex) seat.copy(lastAction = lastActionText)
                    else seat
                }
            )
        }

        broadcastStateIfHost()

        val nextPlayer = _uiState.value.players.getOrNull(nextIndex)
        if (_uiState.value.matchMode == MatchMode.SOLO_AI && nextPlayer != null && !nextPlayer.isHuman && _uiState.value.roundSummary == null) {
            scheduleBotTurn()
        }
    }

    private fun scheduleBotTurn() {
        botJob?.cancel()
        botJob = viewModelScope.launch {
            val stateBefore = _uiState.value
            val botIndex = stateBefore.currentTurnIndex
            val bot = stateBefore.players.getOrNull(botIndex) ?: return@launch
            if (bot.isHuman || stateBefore.roundSummary != null) return@launch

            _uiState.update { it.copy(isProcessingTurn = true) }
            delay(850L)

            val state = _uiState.value
            if (state.screen != AppScreen.GAME || state.roundSummary != null || state.currentTurnIndex != botIndex) {
                _uiState.update { it.copy(isProcessingTurn = false) }
                return@launch
            }

            val topCard = state.topCard ?: return@launch
            val cutterCard = state.cutterCard ?: return@launch
            val opponentMinCards = state.players
                .filter { it.index != botIndex }
                .minOfOrNull { it.hand.size } ?: 7

            val decision = MatatuAi.chooseMove(
                hand = bot.hand,
                topCard = topCard,
                activeSuit = state.activeSuit,
                pendingPenalty = state.pendingPenalty,
                pendingPenaltyRank = state.pendingPenaltyRank,
                cutterCard = cutterCard,
                opponentMinCards = opponentMinCards,
                rules = state.rules
            )

            _uiState.update { it.copy(isProcessingTurn = false) }

            val card = decision.cardToPlay
            if (card != null) {
                executePlay(
                    playerIndex = botIndex,
                    card = card,
                    chosenSuit = decision.chosenSuit,
                    initiateCut = decision.shouldCut
                )
            } else if (state.pendingPenalty > 0) {
                executePenaltyDraw(playerIndex = botIndex)
            } else {
                executeSingleDraw(playerIndex = botIndex)
            }
        }
    }

    private fun finishRound(
        reason: RoundWinReason,
        emptyHandWinnerIndex: Int?,
        cutInitiatorIndex: Int?
    ) {
        botJob?.cancel()
        val state = _uiState.value
        val cutterCard = state.cutterCard ?: return
        val summaryBase = MatatuEngine.buildRoundSummary(
            players = state.players,
            cutterCard = cutterCard,
            reason = reason,
            emptyHandWinnerIndex = emptyHandWinnerIndex,
            cutInitiatorIndex = cutInitiatorIndex
        )

        val pot = state.activeRoundPot
        val stake = state.activeRoundStake
        val isOnlineHost = state.matchMode == MatchMode.ONLINE_HOST
        val settleKey = if (isOnlineHost) "${state.onlineRoomCode.orEmpty()}:${state.roundNumber}" else ""
        val shouldAward = pot > 0 && summaryBase.humanWon && (!isOnlineHost || settledOnlineRoundKeys.add(settleKey))
        val updatedWallet = if (shouldAward) {
            val winLabel = when {
                isOnlineHost && reason == RoundWinReason.CUT_SHOWDOWN -> "Online Cut Win · ${state.onlineRoomCode.orEmpty()}"
                isOnlineHost -> "Online Pot Win · ${state.onlineRoomCode.orEmpty()}"
                reason == RoundWinReason.CUT_SHOWDOWN -> "Cut Win · Round ${state.roundNumber}"
                else -> "Round ${state.roundNumber} Pot Win"
            }
            repo.awardPot(potAmount = pot, label = winLabel)
        } else {
            state.wallet
        }
        val potDelta = if (pot > 0) {
            if (summaryBase.humanWon) pot - stake else -stake
        } else 0
        val summary = summaryBase.copy(
            activePot = pot,
            potDelta = potDelta
        )

        val updatedPlayers = state.players.map { seat ->
            if (seat.index == summary.winnerIndex) seat.copy(roundWins = seat.roundWins + 1)
            else seat
        }

        val isSolo = state.matchMode == MatchMode.SOLO_AI
        val humanScore = summary.playerScores.firstOrNull { it.isHuman }?.points ?: 0
        val updatedStats = if (isSolo) {
            repo.recordMatchResult(
                won = summary.humanWon,
                wonByCut = reason == RoundWinReason.CUT_SHOWDOWN,
                humanScore = humanScore
            )
        } else state.stats

        _uiState.update {
            it.copy(
                players = updatedPlayers,
                stats = updatedStats,
                wallet = updatedWallet,
                activeRoundStake = 0,
                activeRoundPot = 0,
                awaitingPassHandoffFor = null,
                roundSummary = summary,
                isProcessingTurn = false,
                hasDrawnThisTurn = false,
                drawnPlayableCardId = null,
                awaitingSuitPickerFor = null,
                awaitingCutDecisionFor = null
            )
        }

        broadcastStateIfHost()
        emitHaptic(if (summary.humanWon) HapticCue.VICTORY else HapticCue.DEFEAT)
    }

    private fun broadcastStateIfHost() {
        val state = _uiState.value
        if (state.matchMode == MatchMode.NEARBY_HOST) {
            val payload = NearbyProtocol.encodeStateForSeat(state, recipientSeat = 1)
            nearbyManager.sendJson(payload)
            return
        }
        if (state.matchMode != MatchMode.ONLINE_HOST) return
        val code = state.onlineRoomCode ?: return
        val baseRoom = activeOnlineRoom ?: return
        val hostSeat = state.players.getOrNull(0) ?: return
        val guestSeat = state.players.getOrNull(1) ?: return
        val topCard = state.topCard ?: return
        val cutterCard = state.cutterCard ?: return
        val underCard = state.discardPile.dropLast(1).lastOrNull()?.card
        val summary = state.roundSummary
        val processedId = pendingProcessedMoveId
        pendingProcessedMoveId = null

        val hostPoints = MatatuEngine.handPointValue(hostSeat.hand)
        val guestPoints = MatatuEngine.handPointValue(guestSeat.hand)
        val winnerUid = if (summary != null) {
            if (summary.winnerIndex == 0) baseRoom.hostUid else baseRoom.guestUid
        } else ""

        val updatedRoom = baseRoom.copy(
            status = OnlineRoomStatus.PLAYING.name,
            roundNumber = state.roundNumber,
            roundOver = summary != null,
            turnSeat = state.currentTurnIndex.coerceIn(0, 1),
            direction = state.direction,
            pendingPenalty = state.pendingPenalty,
            pendingPenaltyRank = state.pendingPenaltyRank?.name ?: "",
            activeSuit = state.activeSuit.name,
            topCard = OnlineCardCodec.encode(topCard),
            underCard = underCard?.let { OnlineCardCodec.encode(it) } ?: "",
            cutterCard = OnlineCardCodec.encode(cutterCard),
            drawPileCount = state.drawPile.size,
            hostCardCount = hostSeat.hand.size,
            guestCardCount = guestSeat.hand.size,
            hostLastAction = hostSeat.lastAction,
            guestLastAction = guestSeat.lastAction,
            hostWins = hostSeat.roundWins,
            guestWins = guestSeat.roundWins,
            hasDrawnThisTurn = state.hasDrawnThisTurn,
            drawnPlayableCardId = state.drawnPlayableCardId ?: "",
            winnerUid = winnerUid,
            winnerName = summary?.winnerName ?: "",
            winReason = summary?.reason?.name ?: "",
            cutByName = summary?.cutByName ?: "",
            showdownHostCards = if (summary != null) hostSeat.hand.map { OnlineCardCodec.encode(it) } else emptyList(),
            showdownGuestCards = if (summary != null) guestSeat.hand.map { OnlineCardCodec.encode(it) } else emptyList(),
            hostPoints = hostPoints,
            guestPoints = guestPoints,
            hostCutInitiated = summary?.playerScores?.firstOrNull { it.playerIndex == 0 }?.initiatedCut ?: false,
            guestCutInitiated = summary?.playerScores?.firstOrNull { it.playerIndex == 1 }?.initiatedCut ?: false,
            bannerMsg = state.banner?.message ?: "",
            bannerTone = (state.banner?.tone ?: BannerTone.GOLD).name,
            rules = OnlineCardCodec.rulesToMap(state.rules)
        )
        activeOnlineRoom = updatedRoom

        val discardHistory = state.discardPile.map { it.card }
        enqueueHostSync(
            PendingHostSync(
                roomCode = code,
                room = updatedRoom,
                hostHand = hostSeat.hand,
                guestHand = guestSeat.hand,
                drawPile = state.drawPile,
                discardHistory = discardHistory,
                processedMoveId = processedId,
                forceFull = lastSyncedHostHandKeys == null || lastSyncedGuestHandKeys == null || lastSyncedDeckKey == null
            )
        )
    }

    private fun enqueueHostSync(sync: PendingHostSync) {
        val existingMoveId = pendingHostSync?.processedMoveId
        val mergedMoveId = sync.processedMoveId ?: existingMoveId
        val mergedForce = sync.forceFull || (pendingHostSync?.forceFull == true)
        pendingHostSync = sync.copy(processedMoveId = mergedMoveId, forceFull = mergedForce)
        _uiState.update {
            it.copy(onlineSyncState = if (connectivityMonitor.isOnline.value) OnlineSyncState.SYNCING else OnlineSyncState.OFFLINE)
        }
        if (hostSyncJob?.isActive == true) return

        hostSyncJob = viewModelScope.launch {
            var backoffMs = 1_000L
            var attempts = 0
            while (true) {
                val next = pendingHostSync ?: break
                pendingHostSync = null

                val hostKeys = next.hostHand.map { OnlineCardCodec.encode(it) }
                val guestKeys = next.guestHand.map { OnlineCardCodec.encode(it) }
                val deckKey = next.drawPile.joinToString(",") { it.id } + "|" + next.discardHistory.lastOrNull()?.id.orEmpty() + ":" + next.discardHistory.size

                val sendHostHand = next.forceFull || hostKeys != lastSyncedHostHandKeys
                val sendGuestHand = next.forceFull || guestKeys != lastSyncedGuestHandKeys
                val sendDeck = next.forceFull || deckKey != lastSyncedDeckKey

                val outcome = onlineRepo.commitHostMatchState(
                    roomCode = next.roomCode,
                    room = next.room,
                    hostHand = next.hostHand,
                    guestHand = next.guestHand,
                    drawPile = next.drawPile,
                    discardHistory = next.discardHistory,
                    processedMoveId = next.processedMoveId,
                    includeHostHand = sendHostHand,
                    includeGuestHand = sendGuestHand,
                    includeDeck = sendDeck
                )

                when (outcome) {
                    CommitOutcome.SYNCED -> {
                        lastSyncedHostHandKeys = hostKeys
                        lastSyncedGuestHandKeys = guestKeys
                        lastSyncedDeckKey = deckKey
                        backoffMs = 1_000L
                        attempts = 0
                        if (pendingHostSync == null) {
                            _uiState.update {
                                it.copy(onlineSyncState = if (connectivityMonitor.isOnline.value) OnlineSyncState.LIVE else OnlineSyncState.OFFLINE)
                            }
                        }
                    }
                    CommitOutcome.QUEUED_OFFLINE -> {
                        // Firestore offline persistence will keep delivering this batch when signal returns.
                        lastSyncedHostHandKeys = hostKeys
                        lastSyncedGuestHandKeys = guestKeys
                        lastSyncedDeckKey = deckKey
                        _uiState.update {
                            it.copy(onlineSyncState = if (connectivityMonitor.isOnline.value) OnlineSyncState.SYNCING else OnlineSyncState.OFFLINE)
                        }
                        showBanner("Slow signal — table update queued…", BannerTone.GOLD, 2000L)
                        backoffMs = 1_000L
                        attempts = 0
                    }
                    CommitOutcome.FAILED -> {
                        attempts++
                        // Keep latest state so reconnect or backoff retry flushes everything cleanly.
                        if (pendingHostSync == null) {
                            pendingHostSync = next.copy(forceFull = true)
                        }
                        if (!connectivityMonitor.isOnline.value || attempts >= 3) {
                            _uiState.update {
                                it.copy(onlineSyncState = if (connectivityMonitor.isOnline.value) OnlineSyncState.SYNCING else OnlineSyncState.OFFLINE)
                            }
                            showBanner("Waiting for signal — will auto-sync", BannerTone.CRIMSON, 2200L)
                            break
                        }
                        delay(backoffMs)
                        backoffMs = (backoffMs * 2L).coerceAtMost(4_000L)
                    }
                }
            }
        }
    }

    private fun handleNearbyEvent(event: NearbyIncomingEvent) {
        when (event) {
            is NearbyIncomingEvent.PeerJoined -> {
                SoundManager.play(SoundCue.POWER_ACTION, _uiState.value.rules.soundPack, _uiState.value.rules.soundEnabled)
            }
            is NearbyIncomingEvent.Welcome -> {
                _uiState.update {
                    it.copy(
                        matchMode = MatchMode.NEARBY_GUEST,
                        localSeatIndex = event.seatIndex
                    )
                }
                SoundManager.play(SoundCue.POWER_ACTION, _uiState.value.rules.soundPack, _uiState.value.rules.soundEnabled)
            }
            is NearbyIncomingEvent.PeerDisconnected -> {
                showBanner(event.reason, BannerTone.CRIMSON, 2600L)
                if (_uiState.value.screen == AppScreen.GAME && _uiState.value.roundSummary == null) {
                    _uiState.update { it.copy(isProcessingTurn = true) }
                }
            }
            is NearbyIncomingEvent.RawMessage -> {
                val obj = event.json
                when (obj.optString("t")) {
                    NearbyProtocol.TYPE_STATE -> {
                        val state = _uiState.value
                        val decoded = NearbyProtocol.decodeStateSnapshot(
                            obj = obj,
                            localSeatIndex = state.localSeatIndex,
                            baseRules = state.rules
                        ) ?: return
                        val placeholderDeck = List(decoded.drawPileCount) {
                            PlayingCard(Rank.TWO, Suit.SPADES, id = "DECK_$it")
                        }
                        val sortedPlayers = decoded.players.map { seat ->
                            if (seat.index == state.localSeatIndex) {
                                seat.copy(hand = MatatuEngine.sortHand(seat.hand, state.rules.sortMode))
                            } else seat
                        }
                        _uiState.update { current ->
                            current.copy(
                                screen = AppScreen.GAME,
                                matchMode = MatchMode.NEARBY_GUEST,
                                matchActive = true,
                                roundNumber = decoded.roundNumber,
                                players = sortedPlayers,
                                drawPile = placeholderDeck,
                                discardPile = decoded.discardPile,
                                cutterCard = decoded.cutterCard,
                                activeSuit = decoded.activeSuit,
                                currentTurnIndex = decoded.currentTurnIndex,
                                direction = decoded.direction,
                                pendingPenalty = decoded.pendingPenalty,
                                pendingPenaltyRank = decoded.pendingPenaltyRank,
                                hasDrawnThisTurn = decoded.hasDrawnThisTurn,
                                drawnPlayableCardId = decoded.drawnPlayableCardId,
                                rules = decoded.rulesPatch,
                                banner = decoded.banner,
                                roundSummary = decoded.roundSummary,
                                awaitingPassHandoffFor = null,
                                isProcessingTurn = false
                            )
                        }
                    }
                    NearbyProtocol.TYPE_PLAY -> {
                        val state = _uiState.value
                        if (state.matchMode != MatchMode.NEARBY_HOST || state.currentTurnIndex != 1) return
                        val guest = state.players.getOrNull(1) ?: return
                        val top = state.topCard ?: return
                        val cardId = obj.optString("cardId", "")
                        val card = guest.hand.firstOrNull { it.id == cardId } ?: return
                        val canPlay = MatatuEngine.canPlayCard(
                            card = card,
                            topCard = top,
                            activeSuit = state.activeSuit,
                            pendingPenalty = state.pendingPenalty,
                            pendingPenaltyRank = state.pendingPenaltyRank,
                            rules = state.rules
                        )
                        if (!canPlay) return
                        val chosenSuit = obj.optString("suit", "").takeIf { it.isNotEmpty() }?.let {
                            runCatching { Suit.valueOf(it) }.getOrNull()
                        }
                        val wantCut = obj.optBoolean("cut", false) && state.cutterCard != null &&
                            MatatuEngine.isCutEligible(card, guest.hand - card, state.cutterCard, state.rules)
                        executePlay(playerIndex = 1, card = card, chosenSuit = chosenSuit, initiateCut = wantCut)
                    }
                    NearbyProtocol.TYPE_DRAW -> {
                        val state = _uiState.value
                        if (state.matchMode != MatchMode.NEARBY_HOST || state.currentTurnIndex != 1 || state.hasDrawnThisTurn) return
                        if (state.pendingPenalty > 0) executePenaltyDraw(playerIndex = 1)
                        else executeSingleDraw(playerIndex = 1)
                    }
                    NearbyProtocol.TYPE_PASS -> {
                        val state = _uiState.value
                        if (state.matchMode != MatchMode.NEARBY_HOST || state.currentTurnIndex != 1 || !state.hasDrawnThisTurn) return
                        advanceTurn(steps = 1, lastActionPlayerIndex = 1, lastActionText = "Passed")
                    }
                    NearbyProtocol.TYPE_NEXT_ROUND -> {
                        val state = _uiState.value
                        if (state.matchMode == MatchMode.NEARBY_HOST && state.roundSummary != null) {
                            startNextRound()
                        }
                    }
                }
            }
        }
    }

    private fun showBanner(message: String, tone: BannerTone, durationMs: Long = 1800L) {
        bannerJob?.cancel()
        val id = bannerCounter++
        _uiState.update { it.copy(banner = TableBanner(id = id, message = message, tone = tone)) }
        bannerJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { current ->
                if (current.banner?.id == id) current.copy(banner = null) else current
            }
        }
    }

    private fun emitHaptic(cue: HapticCue) {
        val rules = _uiState.value.rules
        if (rules.hapticsEnabled) {
            _haptics.tryEmit(cue)
        }
        val soundCue = when (cue) {
            HapticCue.CARD_TAP -> SoundCue.CARD_TAP
            HapticCue.CARD_PLAY -> SoundCue.CARD_PLAY
            HapticCue.POWER_ACTION -> SoundCue.POWER_ACTION
            HapticCue.PENALTY -> SoundCue.PENALTY
            HapticCue.VICTORY -> SoundCue.VICTORY
            HapticCue.DEFEAT -> SoundCue.DEFEAT
            HapticCue.INVALID -> SoundCue.INVALID
        }
        SoundManager.play(soundCue, rules.soundPack, rules.soundEnabled)
    }

    // Rule toggles & presets
    fun togglePickTwo() = updateRules { it.copy(enablePickTwo = !it.enablePickTwo) }
    fun togglePickThree() = updateRules { it.copy(enablePickThree = !it.enablePickThree) }
    fun toggleStacking() = updateRules { it.copy(allowStacking = !it.allowStacking) }
    fun toggleSkipCards() = updateRules { it.copy(enableSkipCards = !it.enableSkipCards) }
    fun toggleWildAce() = updateRules { it.copy(enableWildAce = !it.enableWildAce) }
    fun toggleAceSpadesShield() = updateRules { it.copy(enableAceSpadesShield = !it.enableAceSpadesShield) }
    fun toggleCutterSeven() = updateRules { it.copy(enableCutterSeven = !it.enableCutterSeven) }
    fun toggleJokers() = updateRules { it.copy(enableJokers = !it.enableJokers) }
    fun setJokerPower(power: JokerPower) = updateRules { it.copy(jokerPower = power, enableJokers = true) }
    fun toggleTableJokes() = updateRules { it.copy(enableTableJokes = !it.enableTableJokes) }

    fun applyPreset(preset: RulePreset) {
        updateRules { current ->
            when (preset) {
                RulePreset.CLASSIC_KAMPALA -> current.copy(
                    enablePickTwo = true,
                    enablePickThree = true,
                    allowStacking = true,
                    enableSkipCards = true,
                    enableWildAce = true,
                    enableAceSpadesShield = true,
                    enableCutterSeven = true,
                    enableJokers = false
                )
                RulePreset.WILD_JOKERS -> current.copy(
                    enablePickTwo = true,
                    enablePickThree = true,
                    allowStacking = true,
                    enableSkipCards = true,
                    enableWildAce = true,
                    enableAceSpadesShield = true,
                    enableCutterSeven = true,
                    enableJokers = true,
                    jokerPower = JokerPower.PICK_FIVE,
                    enableTableJokes = true
                )
                RulePreset.PURE_DECK -> current.copy(
                    enablePickTwo = false,
                    enablePickThree = false,
                    allowStacking = false,
                    enableSkipCards = false,
                    enableWildAce = false,
                    enableAceSpadesShield = false,
                    enableCutterSeven = false,
                    enableJokers = false
                )
            }
        }
        emitHaptic(HapticCue.CARD_TAP)
    }

    fun tellRandomJoke() {
        val next = MatatuJokes.randomJoke()
        _uiState.update { it.copy(loungeJoke = next) }
        emitHaptic(HapticCue.CARD_TAP)
    }

    fun toggleHaptics() = updateRules { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    fun toggleSound() {
        updateRules { it.copy(soundEnabled = !it.soundEnabled) }
        val rules = _uiState.value.rules
        if (rules.soundEnabled) {
            SoundManager.play(SoundCue.CARD_TAP, rules.soundPack, true)
        }
    }
    fun selectSoundPack(pack: SoundPack) {
        updateRules { it.copy(soundPack = pack, soundEnabled = true) }
        SoundManager.play(SoundCue.POWER_ACTION, pack, true)
    }
    fun previewSoundPack(pack: SoundPack) {
        SoundManager.play(SoundCue.CUT_CALL, pack, true)
    }
    fun previewDeckShuffle(pack: SoundPack) {
        SoundManager.play(SoundCue.DECK_SHUFFLE, pack, true)
    }
    fun selectSkin(skin: CardSkinOption) {
        updateRules { it.copy(selectedSkin = skin) }
        SoundManager.play(SoundCue.CARD_PLAY, _uiState.value.rules.soundPack, _uiState.value.rules.soundEnabled)
    }
    fun selectTableTheme(theme: TableFeltTheme) {
        updateRules { it.copy(tableTheme = theme) }
        SoundManager.play(SoundCue.CARD_TAP, _uiState.value.rules.soundPack, _uiState.value.rules.soundEnabled)
    }
    fun selectTableFrame(frame: com.example.model.TableFrameOption) {
        updateRules { it.copy(tableFrame = frame) }
        SoundManager.play(SoundCue.CARD_TAP, _uiState.value.rules.soundPack, _uiState.value.rules.soundEnabled)
    }
    fun saveProfile(name: String, avatarId: Int) {
        val cleaned = name.trim().replace(Regex("\\s+"), " ").take(18).ifBlank { "Player" }
        updateRules { it.copy(playerName = cleaned, avatarId = avatarId.coerceIn(0, 19)) }
        SoundManager.play(SoundCue.CARD_PLAY, _uiState.value.rules.soundPack, _uiState.value.rules.soundEnabled)
        emitHaptic(HapticCue.POWER_ACTION)
    }
    fun setCutThreshold(option: CutThresholdOption) = updateRules { it.copy(cutThreshold = option) }
    fun setDifficulty(difficulty: BotDifficulty) = updateRules { it.copy(difficulty = difficulty) }

    fun resetStats() {
        val cleared = repo.resetStats()
        _uiState.update { it.copy(stats = cleared) }
    }

    private fun updateRules(transform: (GameRuleSettings) -> GameRuleSettings) {
        _uiState.update { current ->
            val updated = transform(current.rules)
            repo.saveRules(updated)
            current.copy(rules = updated)
        }
    }
}
