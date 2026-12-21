package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.MatatuEngine
import com.example.game.StakeCalculator
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import com.example.online.TableChatMessage
import com.example.model.BannerTone
import com.example.model.MatchMode
import com.example.model.MatatuUiState
import com.example.model.OnlineSyncState
import com.example.model.PlayerSeat
import com.example.model.PlayingCard
import com.example.model.Suit
import com.example.model.TableBanner
import com.example.ui.components.ConfirmLeaveDialog
import com.example.ui.components.CutDecisionDialog
import com.example.ui.components.PlayingCardBack
import com.example.ui.components.PlayingCardFace
import com.example.ui.components.RoundSummaryDialog
import com.example.ui.components.SuitBadgePill
import com.example.ui.components.SuitPickerDialog
import com.example.ui.components.colors
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.FeltBorder
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltPrimary
import com.example.ui.theme.FeltSurface
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeWin
import com.example.ui.theme.OnBrass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    uiState: MatatuUiState,
    voiceState: TableVoiceUiState = TableVoiceUiState(),
    onCardTap: (PlayingCard) -> Unit,
    onDrawTap: () -> Unit,
    onPassTap: () -> Unit,
    onSortToggle: () -> Unit,
    onSuitPicked: (Suit) -> Unit,
    onCancelSuitPicker: () -> Unit,
    onCutDecision: (Boolean) -> Unit,
    onNextRound: () -> Unit,
    onBackPressed: () -> Unit,
    onDismissLeave: () -> Unit,
    onConfirmLeave: () -> Unit,
    onToggleQuickRules: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onOpenSkins: () -> Unit,
    onOpenSettings: () -> Unit,
    onRevealHandoff: () -> Unit,
    onSendVoice: (String, Int) -> Unit = { _, _ -> },
    onSendChatText: (String) -> Unit = {},
    onPlayVoice: (TableChatMessage) -> Unit = {},
    onToggleAutoPlayVoice: () -> Unit = {},
    onConversationOpenChange: (Boolean) -> Unit = {},
    onVoicePermissionDenied: () -> Unit = {}
) {
    BackHandler(onBack = onBackPressed)

    val isOnlineRoom = !uiState.onlineRoomCode.isNullOrBlank()
    var showConversationPopup by remember { mutableStateOf(false) }
    val voiceController = rememberTableVoiceController(
        isSending = voiceState.isSending,
        onSendVoice = onSendVoice,
        onPermissionDenied = onVoicePermissionDenied
    )
    val openConversation = {
        showConversationPopup = true
        onConversationOpenChange(true)
    }
    val closeConversation = {
        showConversationPopup = false
        onConversationOpenChange(false)
    }

    val topCard = uiState.topCard
    val cutterCard = uiState.cutterCard
    val human = uiState.viewerPlayer
    val opponents = remember(uiState.players, uiState.viewerSeatIndex) {
        uiState.players.filter { it.index != uiState.viewerSeatIndex }
    }

    val playableIds = remember(
        human?.hand,
        topCard,
        uiState.activeSuit,
        uiState.pendingPenalty,
        uiState.pendingPenaltyRank,
        uiState.isHumanTurn,
        uiState.hasDrawnThisTurn,
        uiState.drawnPlayableCardId,
        uiState.rules
    ) {
        if (!uiState.isHumanTurn || human == null || topCard == null) {
            emptySet()
        } else if (uiState.hasDrawnThisTurn) {
            setOfNotNull(uiState.drawnPlayableCardId)
        } else {
            MatatuEngine.playableCards(
                hand = human.hand,
                topCard = topCard,
                activeSuit = uiState.activeSuit,
                pendingPenalty = uiState.pendingPenalty,
                pendingPenaltyRank = uiState.pendingPenaltyRank,
                rules = uiState.rules
            ).map { it.id }.toSet()
        }
    }

    val humanPoints = remember(human?.hand) {
        human?.hand?.let { MatatuEngine.handPointValue(it) } ?: 0
    }

    val hasCutReady = remember(
        human?.hand,
        topCard,
        cutterCard,
        uiState.activeSuit,
        uiState.pendingPenalty,
        uiState.pendingPenaltyRank,
        uiState.rules
    ) {
        if (human == null || topCard == null || cutterCard == null) false
        else MatatuEngine.hasCutReadyCard(
            hand = human.hand,
            topCard = topCard,
            activeSuit = uiState.activeSuit,
            pendingPenalty = uiState.pendingPenalty,
            pendingPenaltyRank = uiState.pendingPenaltyRank,
            cutterCard = cutterCard,
            rules = uiState.rules
        )
    }

    val shouldPulseDraw = uiState.isHumanTurn && !uiState.hasDrawnThisTurn &&
        (playableIds.isEmpty() || uiState.pendingPenalty > 0)

    val pulseTransition = rememberInfiniteTransition(label = "draw_pulse")
    val drawPulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val themeColors = uiState.rules.tableTheme.colors()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.base)
    ) {
        val isLandscape = maxHeight < 540.dp && maxWidth > maxHeight

        if (isLandscape) {
            CasinoLandscapeTable(
                uiState = uiState,
                human = human,
                opponents = opponents,
                cutterCard = cutterCard,
                playableIds = playableIds,
                humanPoints = humanPoints,
                hasCutReady = hasCutReady,
                shouldPulseDraw = shouldPulseDraw,
                drawPulseScale = drawPulseScale,
                themeColors = themeColors,
                isOnlineRoom = isOnlineRoom,
                voiceState = voiceState,
                voiceController = voiceController,
                onCardTap = onCardTap,
                onDrawTap = onDrawTap,
                onPassTap = onPassTap,
                onSortToggle = onSortToggle,
                onBackPressed = onBackPressed,
                onToggleSound = onToggleSound,
                onOpenSkins = onOpenSkins,
                onToggleQuickRules = onToggleQuickRules,
                onOpenConversation = openConversation,
                onPlayVoice = onPlayVoice
            )
        } else {
        // Rich woven felt background tinted by selected table theme
        Image(
            painter = painterResource(id = R.drawable.img_table_felt),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = themeColors.feltTintAlpha,
            modifier = Modifier.fillMaxSize()
        )

        // Atmospheric table rail vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            themeColors.edgeVignette,
                            themeColors.centerGlow,
                            themeColors.edgeVignette
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val topOpponent = when (opponents.size) {
                1 -> opponents[0]
                3 -> opponents[1]
                else -> null
            }
            val leftOpponent = when (opponents.size) {
                2 -> opponents[0]
                3 -> opponents[0]
                else -> null
            }
            val rightOpponent = when (opponents.size) {
                2 -> opponents[1]
                3 -> opponents[2]
                else -> null
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(top = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBackPressed,
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }

                    // Round & Score chip
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(FeltDeep.copy(alpha = 0.78f))
                            .border(1.dp, BrassGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.round_label, uiState.roundNumber),
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassGoldBright
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(FeltBorder, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val humanWins = human?.roundWins ?: 0
                        val topBotWins = opponents.maxOfOrNull { it.roundWins } ?: 0
                        Text(
                            text = "$humanWins – $topBotWins",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        if (isOnlineRoom) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .background(FeltBorder, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val syncDotColor = when (uiState.onlineSyncState) {
                                OnlineSyncState.LIVE -> JadeWin
                                OnlineSyncState.SYNCING -> BrassGoldBright
                                OnlineSyncState.OFFLINE -> CrimsonAlert
                                OnlineSyncState.NONE -> JadeWin
                            }
                            val syncCd = stringResource(
                                when (uiState.onlineSyncState) {
                                    OnlineSyncState.LIVE,
                                    OnlineSyncState.NONE -> R.string.cd_sync_live
                                    OnlineSyncState.SYNCING -> R.string.cd_sync_syncing
                                    OnlineSyncState.OFFLINE -> R.string.cd_sync_offline
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(syncDotColor, CircleShape)
                                    .semantics { contentDescription = syncCd }
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = uiState.onlineRoomCode.orEmpty(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = JadeWin
                            )
                        }
                        if (uiState.activeRoundPot > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .background(FeltBorder, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = stringResource(R.string.pot_label),
                                tint = BrassGoldBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = StakeCalculator.formatCoins(uiState.activeRoundPot),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = BrassGoldBright
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("toggle_sound_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.rules.soundEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = stringResource(
                                    if (uiState.rules.soundEnabled) R.string.cd_sound_on
                                    else R.string.cd_sound_off
                                ),
                                tint = if (uiState.rules.soundEnabled) BrassGoldBright else TextTertiary
                            )
                        }
                        IconButton(
                            onClick = onOpenSkins,
                            modifier = Modifier.testTag("game_skins_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = stringResource(R.string.cd_skins),
                                tint = BrassGoldBright
                            )
                        }
                        IconButton(
                            onClick = { onToggleQuickRules(true) },
                            modifier = Modifier.testTag("game_rules_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = stringResource(R.string.cd_rules),
                                tint = TextPrimary
                            )
                        }
                    }
                }

                run {
                    // PORTRAIT LAYOUT: Top opponent -> Oval felt table (with voice controls) -> Hand + Action row
                    if (topOpponent != null) {
                        SingleOpponentArea(
                            opponent = topOpponent,
                            isActive = uiState.currentTurnIndex == topOpponent.index && uiState.roundSummary == null,
                            skin = uiState.rules.selectedSkin,
                            compact = opponents.size >= 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .padding(top = 4.dp)
                        )
                    }

                    // Center Oval Card Table Arena (Brass-rimmed rail + West/East seats + Cutter + Draw + Discard)
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val hasSideSeats = leftOpponent != null && rightOpponent != null
                        val compactHeight = maxHeight < 250.dp
                        val narrowWidth = maxWidth < 400.dp
                        val pileCardW = when {
                            hasSideSeats && narrowWidth -> 62.dp
                            hasSideSeats -> 74.dp
                            compactHeight -> 74.dp
                            else -> 88.dp
                        }
                        val pileCardH = (pileCardW.value * 1.43f).dp

                        TableFeltOval(
                            themeColors = themeColors,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (hasSideSeats) 16.dp else 8.dp, vertical = 6.dp)
                        )

                        // West (Left) Seat for 3P / 4P Table
                        if (leftOpponent != null) {
                            SideOpponentBadge(
                                seat = leftOpponent,
                                isActive = uiState.currentTurnIndex == leftOpponent.index && uiState.roundSummary == null,
                                skin = uiState.rules.selectedSkin,
                                modifier = Modifier
                                    .align(if (opponents.size == 2) Alignment.TopStart else Alignment.CenterStart)
                                    .padding(start = 2.dp, top = if (opponents.size == 2) 10.dp else 0.dp)
                                    .zIndex(10f)
                            )
                        }

                        // East (Right) Seat for 3P / 4P Table
                        if (rightOpponent != null) {
                            SideOpponentBadge(
                                seat = rightOpponent,
                                isActive = uiState.currentTurnIndex == rightOpponent.index && uiState.roundSummary == null,
                                skin = uiState.rules.selectedSkin,
                                modifier = Modifier
                                    .align(if (opponents.size == 2) Alignment.TopEnd else Alignment.CenterEnd)
                                    .padding(end = 2.dp, top = if (opponents.size == 2) 10.dp else 0.dp)
                                    .zIndex(10f)
                            )
                        }

                        TableCenterPiles(
                            uiState = uiState,
                            cutterCard = cutterCard,
                            pileCardW = pileCardW,
                            pileCardH = pileCardH,
                            shouldPulseDraw = shouldPulseDraw,
                            drawPulseScale = drawPulseScale,
                            compact = compactHeight,
                            hasSideSeats = hasSideSeats,
                            narrowWidth = narrowWidth,
                            onDrawTap = onDrawTap,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (hasSideSeats) 72.dp else 18.dp)
                        )

                        if (isOnlineRoom) {
                            IncomingVoicePopBubble(
                                message = voiceState.latestIncomingPop,
                                isPlaying = voiceState.playingId != null &&
                                    voiceState.playingId == voiceState.latestIncomingPop?.id,
                                onPlayTap = onPlayVoice,
                                onOpenConversation = openConversation,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                                    .zIndex(30f)
                            )

                            FloatingTableVoiceControls(
                                voiceState = voiceState,
                                controller = voiceController,
                                onOpenConversation = openConversation,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 14.dp, bottom = 10.dp)
                                    .zIndex(25f)
                            )
                        }
                    }

                    // Human player hand area
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlayerTurnStatusRow(
                            uiState = uiState,
                            human = human,
                            humanPoints = humanPoints,
                            hasCutReady = hasCutReady,
                            compact = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )

                        InteractiveHandStrip(
                            hand = human?.hand.orEmpty(),
                            playableIds = playableIds,
                            cutterCard = cutterCard,
                            uiState = uiState,
                            cardWidth = 76.dp,
                            cardHeight = 112.dp,
                            stripHeight = 136.dp,
                            liftPlayable = (-12).dp,
                            liftDrawn = (-18).dp,
                            onCardTap = onCardTap,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        TableActionButtons(
                            uiState = uiState,
                            human = human,
                            shouldPulseDraw = shouldPulseDraw,
                            onCardTap = onCardTap,
                            onDrawTap = onDrawTap,
                            onPassTap = onPassTap,
                            onSortToggle = onSortToggle,
                            stacked = false,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
        }
    }

    // Overlays
    uiState.awaitingSuitPickerFor?.let { aceCard ->
        SuitPickerDialog(
            playedAce = aceCard,
            onSelectSuit = onSuitPicked,
            onDismiss = onCancelSuitPicker
        )
    }

    uiState.awaitingCutDecisionFor?.let { sevenCard ->
        val remainingPoints = human?.hand?.let { MatatuEngine.handPointValue(it - sevenCard) } ?: 0
        CutDecisionDialog(
            cutCard = sevenCard,
            remainingPoints = remainingPoints,
            onCutNow = { onCutDecision(true) },
            onPlayNormal = { onCutDecision(false) }
        )
    }

    uiState.roundSummary?.let { summary ->
        RoundSummaryDialog(
            summary = summary,
            roundNumber = uiState.roundNumber,
            onNextRound = onNextRound,
            onHome = onConfirmLeave
        )
    }

    if (uiState.showLeaveConfirm) {
        ConfirmLeaveDialog(
            onStay = onDismissLeave,
            onLeave = onConfirmLeave
        )
    }

    if (uiState.showQuickRulesSheet) {
        ModalBottomSheet(
            onDismissRequest = { onToggleQuickRules(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = FeltPrimary,
            contentColor = TextPrimary
        ) {
            RulesReferenceContent(
                rules = uiState.rules,
                cutterSuit = if (uiState.rules.enableCutterSeven) cutterCard?.suit else null,
                onCustomizeRules = {
                    onToggleQuickRules(false)
                    onOpenSettings()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            )
        }
    }

    if (isOnlineRoom && showConversationPopup) {
        TableConversationPopupDialog(
            voiceState = voiceState,
            controller = voiceController,
            onPlayVoice = onPlayVoice,
            onSendText = onSendChatText,
            onToggleAutoPlay = onToggleAutoPlayVoice,
            onDismiss = closeConversation
        )
    }

    // Soft privacy handoff curtain for Pass & Play (hides hands while passing phone)
    val handoffName = uiState.awaitingPassHandoffFor
    AnimatedVisibility(
        visible = handoffName != null && uiState.roundSummary == null,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180))
    ) {
        val nextSeat = uiState.players.getOrNull(uiState.currentTurnIndex)
        PassAndPlayCurtain(
            playerName = handoffName.orEmpty(),
            cardCount = nextSeat?.hand?.size ?: 0,
            onReveal = onRevealHandoff
        )
    }
}

@Composable
private fun TableFeltOval(
    themeColors: com.example.ui.components.TableThemeColors,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val outerRadius = CornerRadius(minOf(size.width, size.height) * 0.44f)
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.4f),
            topLeft = Offset(0f, 6.dp.toPx()),
            size = size,
            cornerRadius = outerRadius
        )
        drawRoundRect(
            color = themeColors.railColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = outerRadius
        )
        val pad = 10.dp.toPx()
        val innerSize = Size(
            (size.width - pad * 2).coerceAtLeast(1f),
            (size.height - pad * 2).coerceAtLeast(1f)
        )
        val innerRadius = CornerRadius(minOf(innerSize.width, innerSize.height) * 0.42f)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(themeColors.feltInner, themeColors.base),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = maxOf(size.width, size.height) * 0.65f
            ),
            topLeft = Offset(pad, pad),
            size = innerSize,
            cornerRadius = innerRadius
        )
        drawRoundRect(
            color = themeColors.railHighlight.copy(alpha = 0.62f),
            topLeft = Offset(pad + 5.dp.toPx(), pad + 5.dp.toPx()),
            size = Size(
                (innerSize.width - 10.dp.toPx()).coerceAtLeast(1f),
                (innerSize.height - 10.dp.toPx()).coerceAtLeast(1f)
            ),
            cornerRadius = innerRadius,
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(
            color = themeColors.railHighlight.copy(alpha = 0.16f),
            radius = minOf(innerSize.width, innerSize.height) * 0.34f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun TableCenterPiles(
    uiState: MatatuUiState,
    cutterCard: PlayingCard?,
    pileCardW: Dp,
    pileCardH: Dp,
    shouldPulseDraw: Boolean,
    drawPulseScale: Float,
    compact: Boolean,
    hasSideSeats: Boolean,
    narrowWidth: Boolean,
    onDrawTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        // Pending penalty alert pill OR Active banner
        Box(
            modifier = Modifier
                .height(if (compact) 26.dp else 34.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.pendingPenalty > 0,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CrimsonContainer)
                        .border(1.5.dp, CrimsonAlert, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = if (compact) 3.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PICK +${uiState.pendingPenalty}",
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryCream
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.pendingPenalty == 0 && uiState.banner != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                uiState.banner?.let { TableEventPill(it) }
            }
        }

        Spacer(modifier = Modifier.height(if (compact || hasSideSeats) 4.dp else 12.dp))

        // Cutter card + Draw Pile + Discard Pile
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                when {
                    hasSideSeats && narrowWidth -> 12.dp
                    hasSideSeats -> 18.dp
                    compact -> 20.dp
                    else -> 32.dp
                }
            )
        ) {
            // Draw Pile with Cutter Card tucked visibly underneath
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .width(pileCardW + if (compact) 20.dp else 26.dp)
                        .height(pileCardH + if (compact) 4.dp else 8.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    if (cutterCard != null && uiState.rules.enableCutterSeven) {
                        PlayingCardFace(
                            card = cutterCard,
                            width = (pileCardW - 8.dp).coerceAtLeast(42.dp),
                            height = (pileCardH - 10.dp).coerceAtLeast(60.dp),
                            isCutCard = true,
                            showPowerTag = false,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = 2.dp, y = 3.dp)
                                .rotate(-14f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .scale(if (shouldPulseDraw) drawPulseScale else 1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                enabled = uiState.isHumanTurn && !uiState.isProcessingTurn,
                                onClick = onDrawTap
                            )
                            .testTag("draw_pile_button")
                    ) {
                        if (uiState.drawPile.size > 1) {
                            PlayingCardBack(
                                width = pileCardW,
                                height = pileCardH,
                                skin = uiState.rules.selectedSkin,
                                modifier = Modifier.offset(x = (-3).dp, y = 3.dp)
                            )
                        }
                        PlayingCardBack(
                            width = pileCardW,
                            height = pileCardH,
                            highlightBorder = shouldPulseDraw,
                            skin = uiState.rules.selectedSkin
                        )

                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = if (compact) 4.dp else 6.dp),
                            shape = RoundedCornerShape(50),
                            color = FeltDeep.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "${uiState.drawPile.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))
                if (cutterCard != null && uiState.rules.enableCutterSeven) {
                    SuitBadgePill(
                        suit = cutterCard.suit,
                        label = stringResource(R.string.cutter_label)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.deck_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright
                    )
                }
            }

            // Scattered Discard Pile (shares organic casino fan look with landscape!)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ScatteredDiscardPile(
                    discardPile = uiState.discardPile,
                    cardW = pileCardW,
                    cardH = pileCardH,
                    rules = uiState.rules
                )

                Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))
                SuitBadgePill(
                    suit = uiState.activeSuit,
                    label = stringResource(R.string.active_suit_label),
                    emphasize = uiState.isSuitOverriddenByAce
                )
            }
        }

        if (uiState.pendingPenalty > 0 && uiState.banner != null && !compact) {
            Spacer(modifier = Modifier.height(6.dp))
            TableEventPill(uiState.banner)
        }
    }
}

@Composable
private fun PlayerTurnStatusRow(
    uiState: MatatuUiState,
    human: PlayerSeat?,
    humanPoints: Int,
    hasCutReady: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val isMyTurn = uiState.isHumanTurn
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isMyTurn) BrassGold else FeltPrimary.copy(alpha = 0.85f))
                    .border(
                        width = 1.dp,
                        color = if (isMyTurn) BrassGoldBright else FeltBorder,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = if (compact) 3.dp else 4.dp)
            ) {
                Text(
                    text = when {
                        isMyTurn && uiState.matchMode == MatchMode.PASS_AND_PLAY ->
                            "${human?.name ?: "Your"}'s Turn"
                        isMyTurn -> stringResource(R.string.your_turn)
                        else -> {
                            val turnName = uiState.players.getOrNull(uiState.currentTurnIndex)?.name ?: "..."
                            if (compact) turnName else if (uiState.isMultiplayer) "Waiting for $turnName…" else "$turnName thinking…"
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isMyTurn) OnBrass else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "$humanPoints pts",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        if (hasCutReady) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BrassGold.copy(alpha = 0.22f))
                    .border(1.dp, BrassGoldBright, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCut,
                    contentDescription = null,
                    tint = BrassGoldBright,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = stringResource(R.string.cut_ready),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGoldBright
                )
            }
        } else if (human != null) {
            Text(
                text = "${human.hand.size}c",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }
    }
}

@Composable
private fun InteractiveHandStrip(
    hand: List<PlayingCard>,
    playableIds: Set<String>,
    cutterCard: PlayingCard?,
    uiState: MatatuUiState,
    cardWidth: Dp,
    cardHeight: Dp,
    stripHeight: Dp,
    liftPlayable: Dp,
    liftDrawn: Dp,
    onCardTap: (PlayingCard) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.height(stripHeight),
        contentAlignment = Alignment.BottomCenter
    ) {
        val count = hand.size
        val availablePx = maxWidth
        val overlapSpacing = if (count <= 1) {
            0.dp
        } else {
            val idealStep = (availablePx - cardWidth - 16.dp) / (count - 1)
            idealStep.coerceIn(if (cardWidth < 68.dp) 30.dp else 34.dp, if (cardWidth < 68.dp) 58.dp else 62.dp)
        }
        val needsScroll = count > 1 && (cardWidth + overlapSpacing * (count - 1) + 16.dp) > availablePx

        Row(
            modifier = Modifier
                .then(
                    if (needsScroll) Modifier.horizontalScroll(rememberScrollState())
                    else Modifier
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(overlapSpacing - cardWidth),
            verticalAlignment = Alignment.Bottom
        ) {
            hand.forEachIndexed { idx, card ->
                val isPlayable = card.id in playableIds
                val isCutCandidate = cutterCard != null &&
                    isPlayable &&
                    MatatuEngine.isCutEligible(card, hand - card, cutterCard, uiState.rules)
                val isDrawnHighlight = card.id == uiState.drawnPlayableCardId

                val liftY by animateDpAsState(
                    targetValue = when {
                        isDrawnHighlight -> liftDrawn
                        isPlayable -> liftPlayable
                        else -> 0.dp
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "card_lift_${card.id}"
                )

                val rotDeg by animateFloatAsState(
                    targetValue = if (count > 3) {
                        val mid = (count - 1) / 2f
                        ((idx - mid) * 1.1f).coerceIn(-6f, 6f)
                    } else 0f,
                    label = "card_rot_${card.id}"
                )

                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .zIndex(if (isDrawnHighlight) 100f else if (isPlayable) (idx + 20).toFloat() else idx.toFloat())
                        .offset(y = liftY)
                        .graphicsLayer { rotationZ = rotDeg }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onCardTap(card) }
                        )
                        .testTag("hand_card_${card.id}")
                ) {
                    PlayingCardFace(
                        card = card,
                        width = cardWidth,
                        height = cardHeight,
                        isHighlighted = isPlayable || isDrawnHighlight,
                        isCutCard = isCutCandidate,
                        isDimmed = uiState.isHumanTurn && !isPlayable,
                        rules = uiState.rules
                    )
                }
            }
        }
    }
}

@Composable
private fun TableActionButtons(
    uiState: MatatuUiState,
    human: PlayerSeat?,
    shouldPulseDraw: Boolean,
    onCardTap: (PlayingCard) -> Unit,
    onDrawTap: () -> Unit,
    onPassTap: () -> Unit,
    onSortToggle: () -> Unit,
    stacked: Boolean,
    modifier: Modifier = Modifier
) {
    val drawnCard = uiState.drawnPlayableCardId?.let { id ->
        human?.hand?.firstOrNull { it.id == id }
    }

    val primaryButton: @Composable (Modifier) -> Unit = { btnMod ->
        if (drawnCard != null && uiState.isHumanTurn) {
            Button(
                onClick = { onCardTap(drawnCard) },
                modifier = btnMod
                    .height(48.dp)
                    .testTag("play_drawn_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JadeWin,
                    contentColor = FeltDeep
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.play_drawn, drawnCard.shortLabel),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Button(
                onClick = onDrawTap,
                enabled = uiState.isHumanTurn && !uiState.isProcessingTurn && !uiState.isSendingOnlineMove,
                modifier = btnMod
                    .height(48.dp)
                    .testTag("draw_action_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        uiState.pendingPenalty > 0 -> CrimsonAlert
                        shouldPulseDraw -> BrassGold
                        else -> FeltSurface
                    },
                    contentColor = when {
                        uiState.pendingPenalty > 0 -> IvoryCream
                        shouldPulseDraw -> OnBrass
                        else -> TextPrimary
                    },
                    disabledContainerColor = FeltPrimary.copy(alpha = 0.5f),
                    disabledContentColor = TextTertiary
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (uiState.pendingPenalty > 0) CrimsonAlert else FeltBorder
                )
            ) {
                Text(
                    text = when {
                        uiState.isSendingOnlineMove -> stringResource(R.string.sending_move)
                        uiState.hasDrawnThisTurn -> stringResource(R.string.pass_turn)
                        uiState.pendingPenalty > 0 -> stringResource(
                            R.string.draw_penalty,
                            uiState.pendingPenalty
                        )
                        else -> stringResource(R.string.draw_card)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    val sortButton: @Composable (Modifier) -> Unit = { btnMod ->
        OutlinedButton(
            onClick = onSortToggle,
            modifier = btnMod
                .height(48.dp)
                .testTag("sort_hand_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, FeltBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = FeltDeep.copy(alpha = 0.65f),
                contentColor = BrassGoldBright
            )
        ) {
            Icon(
                imageVector = Icons.Filled.SwapVert,
                contentDescription = stringResource(R.string.cd_sort_hand),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = uiState.rules.sortMode.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }

    if (stacked) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            primaryButton(Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (drawnCard != null && uiState.isHumanTurn) {
                    OutlinedButton(
                        onClick = onPassTap,
                        enabled = !uiState.isSendingOnlineMove,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pass_turn_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, FeltBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Text(
                            text = if (uiState.isSendingOnlineMove) {
                                stringResource(R.string.sending_move)
                            } else {
                                stringResource(R.string.pass_turn)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    sortButton(Modifier.weight(1f))
                } else {
                    sortButton(Modifier.fillMaxWidth())
                }
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            primaryButton(Modifier.weight(1f))
            if (drawnCard != null && uiState.isHumanTurn) {
                OutlinedButton(
                    onClick = onPassTap,
                    enabled = !uiState.isSendingOnlineMove,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pass_turn_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, FeltBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text(
                        text = if (uiState.isSendingOnlineMove) {
                            stringResource(R.string.sending_move)
                        } else {
                            stringResource(R.string.pass_turn)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            sortButton(Modifier)
        }
    }
}

@Composable
private fun LandscapeOpponentsPanel(
    opponents: List<PlayerSeat>,
    currentTurnIndex: Int,
    isRoundActive: Boolean,
    skin: com.example.model.CardSkinOption,
    modifier: Modifier = Modifier
) {
    if (opponents.size == 1) {
        val opp = opponents[0]
        val isActive = currentTurnIndex == opp.index && isRoundActive
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            color = if (isActive) FeltSurface else FeltDeep.copy(alpha = 0.82f),
            border = BorderStroke(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) BrassGoldBright else FeltBorder
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(if (isActive) BrassGoldBright else TextTertiary, CircleShape)
                    )
                    Text(
                        text = opp.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${opp.hand.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = BrassGoldBright
                    )
                }

                val shownCards = opp.hand.size.coerceAtMost(7)
                if (shownCards > 0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-18).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(shownCards) { index ->
                            val mid = (shownCards - 1) / 2f
                            val angle = ((index - mid) * 2.2f).coerceIn(-10f, 10f)
                            PlayingCardBack(
                                width = 28.dp,
                                height = 40.dp,
                                skin = skin,
                                modifier = Modifier.rotate(angle)
                            )
                        }
                    }
                }

                if (opp.lastAction.isNotEmpty()) {
                    Text(
                        text = opp.lastAction,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            opponents.forEach { opp ->
                val isActive = currentTurnIndex == opp.index && isRoundActive
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isActive) FeltSurface else FeltDeep.copy(alpha = 0.82f),
                    border = BorderStroke(
                        width = if (isActive) 1.4.dp else 1.dp,
                        color = if (isActive) BrassGoldBright else FeltBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(if (isActive) BrassGoldBright else TextTertiary, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = opp.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${opp.hand.size}c",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BrassGoldBright
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PassAndPlayCurtain(
    playerName: String,
    cardCount: Int,
    onReveal: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061E17), FeltDeep, Color(0xFF041510))
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onReveal
            )
            .zIndex(200f),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .widthIn(max = 380.dp),
            shape = RoundedCornerShape(28.dp),
            color = FeltPrimary,
            border = BorderStroke(1.8.dp, BrassGoldBright.copy(alpha = 0.8f)),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(BrassGold.copy(alpha = 0.2f), CircleShape)
                        .border(1.5.dp, BrassGoldBright, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.handoff_pass_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGoldBright,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Cards hidden so nobody peeks · $cardCount cards ready",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onReveal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("reveal_hand_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassGold,
                        contentColor = OnBrass
                    )
                ) {
                    Text(
                        text = stringResource(R.string.handoff_reveal_button),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleOpponentArea(
    opponent: PlayerSeat,
    isActive: Boolean,
    skin: com.example.model.CardSkinOption,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isActive) FeltSurface else FeltDeep.copy(alpha = 0.76f),
            border = BorderStroke(
                width = if (isActive) 1.6.dp else 1.dp,
                color = if (isActive) BrassGoldBright else FeltBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(if (isActive) BrassGoldBright else TextTertiary, CircleShape)
                )
                Text(
                    text = opponent.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = "${opponent.hand.size} cards",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrassGoldBright
                )
                if (opponent.lastAction.isNotEmpty()) {
                    Text(
                        text = "· ${opponent.lastAction}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 5.dp else 8.dp))

        val shownCards = opponent.hand.size.coerceAtMost(if (compact) 7 else 10)
        val backW = if (compact) 34.dp else 42.dp
        val backH = if (compact) 48.dp else 60.dp
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compact) (-20).dp else (-22).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(shownCards) { index ->
                val mid = (shownCards - 1) / 2f
                val angle = ((index - mid) * 2.2f).coerceIn(-12f, 12f)
                PlayingCardBack(
                    width = backW,
                    height = backH,
                    skin = skin,
                    modifier = Modifier.rotate(angle)
                )
            }
        }
    }
}

@Composable
private fun SideOpponentBadge(
    seat: PlayerSeat,
    isActive: Boolean,
    skin: com.example.model.CardSkinOption,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(74.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) FeltSurface else FeltDeep.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isActive) 1.8.dp else 1.dp,
            color = if (isActive) BrassGoldBright else FeltBorder
        ),
        shadowElevation = if (isActive) 10.dp else 4.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(if (isActive) BrassGoldBright else TextTertiary, CircleShape)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = seat.name,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(contentAlignment = Alignment.Center) {
                if (seat.hand.size > 1) {
                    PlayingCardBack(
                        width = 32.dp,
                        height = 46.dp,
                        skin = skin,
                        modifier = Modifier.offset(x = (-3).dp, y = 2.dp)
                    )
                }
                PlayingCardBack(
                    width = 32.dp,
                    height = 46.dp,
                    highlightBorder = isActive,
                    skin = skin
                )
                Surface(
                    shape = CircleShape,
                    color = FeltDeep.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BrassGold)
                ) {
                    Text(
                        text = "${seat.hand.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (seat.lastAction.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = seat.lastAction,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TableEventPill(banner: TableBanner) {
    val bgColor = when (banner.tone) {
        BannerTone.GOLD -> FeltDeep.copy(alpha = 0.9f)
        BannerTone.CRIMSON -> CrimsonContainer
        BannerTone.JADE -> JadeContainer
        BannerTone.NEUTRAL -> FeltPrimary.copy(alpha = 0.92f)
    }
    val borderColor = when (banner.tone) {
        BannerTone.GOLD -> BrassGold
        BannerTone.CRIMSON -> CrimsonAlert
        BannerTone.JADE -> JadeWin
        BannerTone.NEUTRAL -> FeltBorder
    }
    val textColor = when (banner.tone) {
        BannerTone.GOLD -> BrassGoldBright
        BannerTone.CRIMSON -> IvoryCream
        BannerTone.JADE -> JadeWin
        BannerTone.NEUTRAL -> TextPrimary
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = banner.message,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
