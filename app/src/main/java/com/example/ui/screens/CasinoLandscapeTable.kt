package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.MatatuEngine
import com.example.game.StakeCalculator
import com.example.model.BannerTone
import com.example.model.CardSkinOption
import com.example.model.MatatuUiState
import com.example.model.OnlineSyncState
import com.example.model.PlayedCardVisual
import com.example.model.PlayerSeat
import com.example.model.PlayingCard
import com.example.model.TableBanner
import com.example.model.TableFrameOption
import com.example.online.TableChatMessage
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PlayingCardBack
import com.example.ui.components.PlayingCardFace
import com.example.ui.components.SuitBadgePill
import com.example.ui.components.TableThemeColors
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltPrimary
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeWin
import com.example.ui.theme.OnBrass
import com.example.ui.theme.TextPrimary
import kotlin.math.abs

private val PlaqueSurface = Color(0xFF28160B)
private val CoinGoldTop = Color(0xFFFFE07A)
private val CoinGoldSide = Color(0xFFB77B1D)
private val CoinGoldEdge = Color(0xFF7A4E0C)

/**
 * Full-bleed wood-framed casino landscape table matching Screenshots 10 & 13:
 * - Dynamic wood frame from TableFrameOption (Mahogany, Oak, Walnut, Maple, Ebony, Lacquer)
 * - 2P mode: left mahogany scoreboard rail (01 - ALL TIME - 00), opponent cards across top, player hand across bottom
 * - 3P/4P mode: seats around left, top, and right edges with fanned card backs & signal bars
 * - Center ghosted discard fan + right thick stacked Draw pile with angled Cutter card
 * - Rounded wood end-caps on the right rail for Exit (top) & Sound/Chat/Voice Mic (bottom)
 */
@Composable
fun CasinoLandscapeTable(
    uiState: MatatuUiState,
    human: PlayerSeat?,
    opponents: List<PlayerSeat>,
    cutterCard: PlayingCard?,
    playableIds: Set<String>,
    humanPoints: Int,
    hasCutReady: Boolean,
    shouldPulseDraw: Boolean,
    drawPulseScale: Float,
    themeColors: TableThemeColors,
    isOnlineRoom: Boolean,
    voiceState: TableVoiceUiState,
    voiceController: TableVoiceController,
    onCardTap: (PlayingCard) -> Unit,
    onDrawTap: () -> Unit,
    onPassTap: () -> Unit,
    onSortToggle: () -> Unit,
    onBackPressed: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSkins: () -> Unit,
    onToggleQuickRules: (Boolean) -> Unit,
    onOpenConversation: () -> Unit,
    onPlayVoice: (TableChatMessage) -> Unit
) {
    val frame = uiState.rules.tableFrame
    val brassColor = Color(frame.brassColorHex)
    val isTwoPlayer = opponents.size == 1

    val topOpponent = when (opponents.size) {
        1 -> opponents[0]
        3 -> opponents[1]
        else -> null
    }
    val leftOpponent = if (opponents.size >= 2) opponents[0] else null
    val rightOpponent = when (opponents.size) {
        2 -> opponents[1]
        3 -> opponents[2]
        else -> null
    }

    val humanWins = human?.roundWins ?: 0
    val topOppWins = opponents.maxOfOrNull { it.roundWins } ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val totalH = maxHeight
        val isShort = totalH < 375.dp

        // Full-bleed selectable wood frame + radial-lit felt
        CasinoWoodTableSurface(
            themeColors = themeColors,
            frame = frame,
            modifier = Modifier.fillMaxSize()
        )

        // Centered subtle embossed MATATU felt watermark
        MatatuFeltWatermark(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-8).dp)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            if (isTwoPlayer && topOpponent != null) {
                // 2-PLAYER EXACT SCREENSHOT 10 LAYOUT:
                // Left wood scoreboard rail + opponent horizontal row across top!
                LeftScoreboardRail(
                    opponent = topOpponent,
                    opponentActive = uiState.currentTurnIndex == topOpponent.index && uiState.roundSummary == null,
                    oppWins = topOppWins,
                    humanWins = humanWins,
                    humanName = uiState.rules.playerName,
                    humanAvatarId = uiState.rules.avatarId,
                    humanActive = uiState.isHumanTurn,
                    coinBalance = uiState.wallet.coinBalance,
                    syncState = uiState.onlineSyncState,
                    isOnline = isOnlineRoom,
                    frame = frame,
                    brassColor = brassColor,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .zIndex(25f)
                )

                // Top horizontal row of opponent card backs (clean flat row like Screenshot 10!)
                val shown = topOpponent.hand.size.coerceAtMost(12)
                if (shown > 0) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp, start = 76.dp, end = 64.dp)
                            .zIndex(15f),
                        horizontalArrangement = Arrangement.spacedBy((-4).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        repeat(shown) {
                            PlayingCardBack(
                                width = if (isShort) 42.dp else 48.dp,
                                height = if (isShort) 58.dp else 66.dp,
                                skin = uiState.rules.selectedSkin
                            )
                        }
                    }
                }
            } else {
                // 3P / 4P LAYOUT (exact Screenshot 13 layout!)
                if (topOpponent != null) {
                    EdgeAvatarSeatWithFan(
                        seat = topOpponent,
                        avatarId = (topOpponent.index * 3 + 2) % 20,
                        isActive = uiState.currentTurnIndex == topOpponent.index && uiState.roundSummary == null,
                        skin = uiState.rules.selectedSkin,
                        orientation = EdgeOrientation.TOP,
                        syncState = uiState.onlineSyncState,
                        isOnline = isOnlineRoom,
                        compact = isShort,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .zIndex(20f)
                    )
                }

                if (leftOpponent != null) {
                    EdgeAvatarSeatWithFan(
                        seat = leftOpponent,
                        avatarId = (leftOpponent.index * 5 + 4) % 20,
                        isActive = uiState.currentTurnIndex == leftOpponent.index && uiState.roundSummary == null,
                        skin = uiState.rules.selectedSkin,
                        orientation = EdgeOrientation.LEFT,
                        syncState = uiState.onlineSyncState,
                        isOnline = isOnlineRoom,
                        compact = isShort,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp, bottom = 36.dp)
                            .zIndex(20f)
                    )
                }

                if (rightOpponent != null) {
                    EdgeAvatarSeatWithFan(
                        seat = rightOpponent,
                        avatarId = (rightOpponent.index * 7 + 6) % 20,
                        isActive = uiState.currentTurnIndex == rightOpponent.index && uiState.roundSummary == null,
                        skin = uiState.rules.selectedSkin,
                        orientation = EdgeOrientation.RIGHT,
                        syncState = uiState.onlineSyncState,
                        isOnline = isOnlineRoom,
                        compact = isShort,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 52.dp, bottom = 36.dp)
                            .zIndex(20f)
                    )
                }
            }

            // TOP-RIGHT: Rounded wood end-cap with brass EXIT button (exact Screenshots 10 & 13!)
            WoodEndCapPod(
                frame = frame,
                brassColor = brassColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(40f)
            ) {
                WoodRoundActionButton(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBackPressed,
                    tint = brassColor,
                    borderColor = brassColor,
                    visualSize = 36.dp,
                    modifier = Modifier.testTag("game_back_button")
                )
            }

            // Staked Pot / Room badge floating neatly near top-right inside frame
            if (isOnlineRoom || uiState.activeRoundPot > 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PlaqueSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.2.dp, brassColor.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 60.dp, end = 4.dp)
                        .zIndex(35f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isOnlineRoom) {
                            Text(
                                text = "#${uiState.onlineRoomCode.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = JadeWin
                            )
                        }
                        if (uiState.activeRoundPot > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.MonetizationOn, null, tint = CoinGoldTop, modifier = Modifier.size(11.dp))
                                Text(
                                    text = StakeCalculator.formatCoins(uiState.activeRoundPot),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    ),
                                    color = CoinGoldTop
                                )
                            }
                        }
                    }
                }
            }

            // BOTTOM-RIGHT: Rounded wood end-cap with Sound + Chat + Tap-to-Voice Mic (Screenshots 10 & 13!)
            WoodEndCapPod(
                frame = frame,
                brassColor = brassColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 2.dp)
                    .zIndex(40f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isOnlineRoom) {
                        val micPulse = rememberInfiniteTransition(label = "cap_mic_pulse")
                        val micScale by micPulse.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.12f,
                            animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
                            label = "cap_mic_scale"
                        )
                        WoodRoundActionButton(
                            icon = if (voiceController.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = stringResource(
                                if (voiceController.isRecording) R.string.cd_voice_stop_send else R.string.cd_voice_record
                            ),
                            onClick = {
                                if (voiceState.canChat && !voiceState.isSending) {
                                    voiceController.onToggleRecord()
                                }
                            },
                            tint = if (voiceController.isRecording) IvoryCream else OnBrass,
                            containerColor = if (voiceController.isRecording) CrimsonAlert else brassColor,
                            borderColor = if (voiceController.isRecording) IvoryCream else BrassGoldBright,
                            visualSize = 36.dp,
                            modifier = Modifier
                                .scale(if (voiceController.isRecording) micScale else 1f)
                                .testTag("table_voice_mic_button")
                        )
                        Box(contentAlignment = Alignment.TopEnd) {
                            WoodRoundActionButton(
                                icon = Icons.Filled.Forum,
                                contentDescription = stringResource(R.string.cd_voice_chat_open),
                                onClick = onOpenConversation,
                                tint = if (voiceState.unreadCount > 0) BrassGoldBright else brassColor,
                                borderColor = brassColor,
                                visualSize = 34.dp,
                                modifier = Modifier.testTag("table_chat_open_button")
                            )
                            if (voiceState.unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = (-3).dp, y = 3.dp)
                                        .size(14.dp)
                                        .background(CrimsonAlert, CircleShape)
                                        .border(1.dp, IvoryCream, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${voiceState.unreadCount.coerceAtMost(9)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                        color = IvoryCream
                                    )
                                }
                            }
                        }
                    }
                    WoodRoundActionButton(
                        icon = if (uiState.rules.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(if (uiState.rules.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
                        onClick = onToggleSound,
                        tint = if (uiState.rules.soundEnabled) brassColor else Color.Gray,
                        borderColor = brassColor,
                        visualSize = 34.dp,
                        modifier = Modifier.testTag("toggle_sound_button")
                    )
                }
            }

            // Live recording pill (top-center when recording)
            if (isOnlineRoom && voiceController.isRecording) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CrimsonAlert.copy(alpha = 0.94f),
                    border = BorderStroke(1.2.dp, IvoryCream.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .zIndex(50f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.GraphicEq, null, tint = IvoryCream, modifier = Modifier.size(15.dp))
                        Text(
                            text = String.format("0:%02d / 0:15", voiceController.recordSeconds),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCream
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.28f))
                                .clickable(onClick = voiceController.onCancelRecord)
                                .testTag("table_voice_cancel_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, stringResource(R.string.cd_voice_cancel), tint = IvoryCream, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Incoming voice/text pop bubble right on table
            if (isOnlineRoom && !voiceController.isRecording) {
                IncomingVoicePopBubble(
                    message = voiceState.latestIncomingPop,
                    isPlaying = voiceState.playingId != null &&
                        voiceState.playingId == voiceState.latestIncomingPop?.id,
                    onPlayTap = onPlayVoice,
                    onOpenConversation = onOpenConversation,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (isTwoPlayer) 70.dp else 54.dp)
                        .zIndex(45f)
                )
            }

            // CENTER: Ghosted scattered Discard Pile (center) + Stacked Draw Pile & peeking Cutter Card (right-of-center)
            val pileCardH = if (isShort) 88.dp else 102.dp
            val pileCardW = (pileCardH.value / 1.42f).dp

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(
                        start = if (isTwoPlayer) 90.dp else 110.dp,
                        end = if (isTwoPlayer) 64.dp else 130.dp,
                        top = if (isTwoPlayer) 18.dp else 22.dp,
                        bottom = if (isShort) 92.dp else 108.dp
                    )
                    .zIndex(12f)
            ) {
                // Penalty alert or brief event banner above discard
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .height(24.dp),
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
                                .border(1.4.dp, CrimsonAlert, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PICK +${uiState.pendingPenalty}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = IvoryCream
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.pendingPenalty == 0 && uiState.banner != null,
                        enter = fadeIn() + slideInVertically { -it / 2 },
                        exit = fadeOut() + slideOutVertically { -it / 2 }
                    ) {
                        uiState.banner?.let { CasinoEventPill(it) }
                    }
                }

                // Scattered ghosted Discard Pile centered
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ScatteredDiscardPile(
                        discardPile = uiState.discardPile,
                        cardW = pileCardW,
                        cardH = pileCardH,
                        rules = uiState.rules,
                        ghostUnderCards = true
                    )
                    SuitBadgePill(
                        suit = uiState.activeSuit,
                        label = stringResource(R.string.active_suit_label),
                        emphasize = uiState.isSuitOverriddenByAce
                    )
                }

                // Thick stacked Draw Pile with angled peeking Cutter card (right of center, matching Screenshots 10 & 13!)
                Column(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(pileCardW + 30.dp)
                            .height(pileCardH + 10.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        if (cutterCard != null && uiState.rules.enableCutterSeven) {
                            PlayingCardFace(
                                card = cutterCard,
                                width = pileCardW - 4.dp,
                                height = pileCardH - 6.dp,
                                isCutCard = true,
                                showPowerTag = false,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset(x = 2.dp, y = 2.dp)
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
                            if (uiState.drawPile.size > 3) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = (-6).dp, y = 6.dp)
                                        .size(pileCardW, pileCardH)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFFDADADA))
                                )
                            }
                            if (uiState.drawPile.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = (-3).dp, y = 3.dp)
                                        .size(pileCardW, pileCardH)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFFEEEEEE))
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
                                    .padding(bottom = 4.dp),
                                shape = RoundedCornerShape(50),
                                color = PlaqueSurface.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, brassColor)
                            ) {
                                Text(
                                    text = "${uiState.drawPile.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                                    color = CoinGoldTop,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    if (cutterCard != null && uiState.rules.enableCutterSeven) {
                        SuitBadgePill(suit = cutterCard.suit, label = stringResource(R.string.cutter_label))
                    }
                }
            }

            // BOTTOM PLAYER HAND + COMPACT ACTION BUTTONS (wide clear row matching Screenshots 10 & 13!)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = if (isTwoPlayer) 86.dp else 10.dp,
                        end = 56.dp,
                        bottom = 2.dp
                    )
                    .zIndex(35f),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // In 3P/4P show player avatar here (in 2P it's already in the left mahogany rail!)
                if (!isTwoPlayer) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(68.dp)
                    ) {
                        if (hasCutReady) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BrassGold.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, BrassGoldBright)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.ContentCut, null, tint = BrassGoldBright, modifier = Modifier.size(9.dp))
                                    Text("CUT", fontSize = 8.sp, fontWeight = FontWeight.Black, color = BrassGoldBright)
                                }
                            }
                        }
                        PlayerAvatarBadge(
                            avatarId = uiState.rules.avatarId,
                            size = if (isShort) 42.dp else 46.dp,
                            borderColor = if (uiState.isHumanTurn) JadeWin else brassColor,
                            showActiveRing = uiState.isHumanTurn,
                            ringColor = JadeWin
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PlaqueSurface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, brassColor.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = uiState.rules.playerName.take(9).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                color = CoinGoldTop,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // Crisp wide horizontal card hand
                val hand = human?.hand.orEmpty()
                val cardH = if (isShort) 86.dp else 98.dp
                val cardW = (cardH.value / 1.41f).dp
                val stripH = cardH + 20.dp

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .height(stripH),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val count = hand.size
                    val availableW = maxWidth
                    val step = if (count <= 1) 0.dp else ((availableW - cardW - 6.dp) / (count - 1)).coerceIn(32.dp, cardW + 4.dp)
                    val needsScroll = count > 1 && (cardW + step * (count - 1) + 6.dp) > availableW

                    Row(
                        modifier = Modifier
                            .then(if (needsScroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                            .padding(horizontal = 3.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(step - cardW),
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
                                    isDrawnHighlight -> (-16).dp
                                    isPlayable -> (-10).dp
                                    else -> 0.dp
                                },
                                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                                label = "lift_${card.id}"
                            )

                            Box(
                                modifier = Modifier
                                    .zIndex(if (isDrawnHighlight) 100f else if (isPlayable) (idx + 20).toFloat() else idx.toFloat())
                                    .offset(y = liftY)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onCardTap(card) }
                                    )
                                    .testTag("hand_card_${card.id}")
                            ) {
                                PlayingCardFace(
                                    card = card,
                                    width = cardW,
                                    height = cardH,
                                    isHighlighted = isPlayable || isDrawnHighlight,
                                    isCutCard = isCutCandidate,
                                    isDimmed = uiState.isHumanTurn && !isPlayable,
                                    rules = uiState.rules
                                )
                            }
                        }
                    }
                }

                // Compact Draw/Play Drawn/Pass + Sort controls
                val drawnCard = uiState.drawnPlayableCardId?.let { id -> human?.hand?.firstOrNull { it.id == id } }
                Column(
                    modifier = Modifier.width(86.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (drawnCard != null && uiState.isHumanTurn) {
                        CompactWoodPillButton(
                            text = drawnCard.shortLabel,
                            icon = Icons.Filled.PlayArrow,
                            containerColor = JadeWin,
                            contentColor = FeltDeep,
                            borderColor = IvoryCream,
                            onClick = { onCardTap(drawnCard) },
                            modifier = Modifier.fillMaxWidth().testTag("play_drawn_button")
                        )
                        CompactWoodPillButton(
                            text = if (uiState.isSendingOnlineMove) "..." else stringResource(R.string.pass_turn),
                            containerColor = PlaqueSurface,
                            contentColor = IvoryCream,
                            borderColor = brassColor,
                            enabled = !uiState.isSendingOnlineMove,
                            onClick = onPassTap,
                            modifier = Modifier.fillMaxWidth().testTag("pass_turn_button")
                        )
                    } else {
                        CompactWoodPillButton(
                            text = when {
                                uiState.isSendingOnlineMove -> "..."
                                uiState.hasDrawnThisTurn -> stringResource(R.string.pass_turn)
                                uiState.pendingPenalty > 0 -> "+${uiState.pendingPenalty}"
                                else -> "Draw"
                            },
                            containerColor = when {
                                uiState.pendingPenalty > 0 -> CrimsonAlert
                                shouldPulseDraw -> brassColor
                                else -> PlaqueSurface
                            },
                            contentColor = if (shouldPulseDraw && uiState.pendingPenalty == 0) OnBrass else IvoryCream,
                            borderColor = if (uiState.pendingPenalty > 0) IvoryCream else brassColor,
                            enabled = uiState.isHumanTurn && !uiState.isProcessingTurn && !uiState.isSendingOnlineMove,
                            onClick = onDrawTap,
                            modifier = Modifier.fillMaxWidth().testTag("draw_action_button")
                        )
                        CompactWoodPillButton(
                            text = uiState.rules.sortMode.label,
                            icon = Icons.Filled.SwapVert,
                            containerColor = PlaqueSurface.copy(alpha = 0.9f),
                            contentColor = CoinGoldTop,
                            borderColor = brassColor.copy(alpha = 0.65f),
                            onClick = onSortToggle,
                            modifier = Modifier.fillMaxWidth().testTag("sort_hand_button")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Vertical mahogany scoreboard rail on the left edge for 2P games (exact match to Screenshot 10!).
 */
@Composable
private fun LeftScoreboardRail(
    opponent: PlayerSeat,
    opponentActive: Boolean,
    oppWins: Int,
    humanWins: Int,
    humanName: String,
    humanAvatarId: Int,
    humanActive: Boolean,
    coinBalance: Int,
    syncState: OnlineSyncState,
    isOnline: Boolean,
    frame: TableFrameOption,
    brassColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(74.dp),
        shape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, bottomStart = 6.dp),
        color = Color(frame.innerColorHex).copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, brassColor.copy(alpha = 0.85f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Opponent name + avatar
            Text(
                text = opponent.name.take(8).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                color = CoinGoldTop,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(contentAlignment = Alignment.BottomEnd) {
                PlayerAvatarBadge(
                    avatarId = (opponent.index * 5 + 3) % 20,
                    size = 44.dp,
                    borderColor = if (opponentActive) JadeWin else brassColor,
                    showActiveRing = opponentActive,
                    ringColor = JadeWin
                )
                if (isOnline) {
                    SignalBarsMini(syncState = syncState)
                }
            }

            // Classic ALL TIME wooden scoreboard digits
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.3f))
                    .border(1.dp, brassColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = String.format("%02d", oppWins),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = CoinGoldTop
                )
                Text(
                    text = "ALL TIME",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, letterSpacing = 0.6.sp),
                    color = brassColor.copy(alpha = 0.78f)
                )
                Text(
                    text = String.format("%02d", humanWins),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = CoinGoldTop
                )
            }

            // Player avatar + coin balance pill
            Box(contentAlignment = Alignment.BottomEnd) {
                PlayerAvatarBadge(
                    avatarId = humanAvatarId,
                    size = 44.dp,
                    borderColor = if (humanActive) JadeWin else brassColor,
                    showActiveRing = humanActive,
                    ringColor = JadeWin
                )
                if (isOnline) {
                    SignalBarsMini(syncState = syncState)
                }
            }
            Text(
                text = "Bal: ${StakeCalculator.formatCoins(coinBalance)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = CoinGoldTop,
                maxLines = 1
            )
        }
    }
}

private enum class EdgeOrientation { LEFT, TOP, RIGHT }

@Composable
private fun EdgeAvatarSeatWithFan(
    seat: PlayerSeat,
    avatarId: Int,
    isActive: Boolean,
    skin: CardSkinOption,
    orientation: EdgeOrientation,
    syncState: OnlineSyncState,
    isOnline: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val shown = seat.hand.size.coerceAtMost(7)
    val backW = if (compact) 24.dp else 28.dp
    val backH = if (compact) 34.dp else 40.dp

    val avatarPill: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.BottomEnd) {
                PlayerAvatarBadge(
                    avatarId = avatarId,
                    size = if (compact) 40.dp else 44.dp,
                    borderColor = if (isActive) JadeWin else BrassGold,
                    showActiveRing = isActive,
                    ringColor = JadeWin
                )
                if (isOnline) {
                    SignalBarsMini(syncState = syncState)
                }
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = PlaqueSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, if (isActive) JadeWin else BrassGold.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "${seat.name.take(7).uppercase()} · ${seat.hand.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                    color = IvoryCream,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }

    if (orientation == EdgeOrientation.TOP) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                repeat(shown) { idx ->
                    val mid = (shown - 1) / 2f
                    PlayingCardBack(
                        width = backW,
                        height = backH,
                        skin = skin,
                        modifier = Modifier.rotate((idx - mid) * 5f)
                    )
                }
            }
            avatarPill()
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Column(verticalArrangement = Arrangement.spacedBy((-20).dp)) {
                repeat(shown) { idx ->
                    val mid = (shown - 1) / 2f
                    PlayingCardBack(
                        width = backW,
                        height = backH,
                        skin = skin,
                        modifier = Modifier
                            .rotate((if (orientation == EdgeOrientation.LEFT) 88f else -88f) + (idx - mid) * 3f)
                    )
                }
            }
            avatarPill()
        }
    }
}

@Composable
private fun SignalBarsMini(syncState: OnlineSyncState) {
    val activeCount = when (syncState) {
        OnlineSyncState.LIVE, OnlineSyncState.NONE -> 3
        OnlineSyncState.SYNCING -> 2
        OnlineSyncState.OFFLINE -> 1
    }
    val activeColor = when (syncState) {
        OnlineSyncState.LIVE, OnlineSyncState.NONE -> JadeWin
        OnlineSyncState.SYNCING -> BrassGoldBright
        OnlineSyncState.OFFLINE -> CrimsonAlert
    }
    Row(
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
            .padding(horizontal = 2.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(4.dp, 7.dp, 10.dp).forEachIndexed { idx, h ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(h)
                    .background(if (idx < activeCount) activeColor else Color.Gray.copy(alpha = 0.4f))
            )
        }
    }
}

@Composable
private fun WoodEndCapPod(
    frame: TableFrameOption,
    brassColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp),
        color = Color(frame.innerColorHex).copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, brassColor.copy(alpha = 0.8f)),
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)) {
            content()
        }
    }
}

/**
 * Full-bleed selectable wood-framed felt table surface driven live by TableFrameOption!
 */
@Composable
fun CasinoWoodTableSurface(
    themeColors: TableThemeColors,
    frame: TableFrameOption = TableFrameOption.MAHOGANY,
    modifier: Modifier = Modifier
) {
    val outer = Color(frame.outerColorHex)
    val mid = Color(frame.midColorHex)
    val inner = Color(frame.innerColorHex)
    val brass = Color(frame.brassColorHex)

    Canvas(modifier = modifier) {
        val railThickness = 11.dp.toPx()
        drawRect(color = outer)
        drawRect(
            brush = Brush.verticalGradient(listOf(mid, inner, outer)),
            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
            size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx())
        )
        val feltSize = Size(
            (size.width - railThickness * 2).coerceAtLeast(1f),
            (size.height - railThickness * 2).coerceAtLeast(1f)
        )
        val feltRadius = CornerRadius(14.dp.toPx())
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(themeColors.feltInner, themeColors.base),
                center = Offset(size.width * 0.5f, size.height * 0.45f),
                radius = maxOf(size.width, size.height) * 0.68f
            ),
            topLeft = Offset(railThickness, railThickness),
            size = feltSize,
            cornerRadius = feltRadius
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                radius = minOf(size.width, size.height) * 0.6f
            ),
            radius = minOf(size.width, size.height) * 0.6f,
            center = Offset(size.width * 0.5f, size.height * 0.44f)
        )
        drawRoundRect(
            color = brass.copy(alpha = 0.62f),
            topLeft = Offset(railThickness, railThickness),
            size = feltSize,
            cornerRadius = feltRadius,
            style = Stroke(width = 1.6.dp.toPx())
        )
        // Subtle brass corner rivets
        val inset = 6.dp.toPx()
        listOf(
            Offset(inset, inset),
            Offset(size.width - inset, inset),
            Offset(inset, size.height - inset),
            Offset(size.width - inset, size.height - inset)
        ).forEach { pt ->
            drawCircle(color = brass, radius = 2.6.dp.toPx(), center = pt)
        }
    }
}

@Composable
fun MatatuFeltWatermark(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "♠ ♥ ♦ ♣", fontSize = 13.sp, color = Color.White.copy(alpha = 0.12f), letterSpacing = 6.sp)
        Text(
            text = "MATATU",
            fontSize = 30.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Serif,
            letterSpacing = 5.sp,
            color = Color.White.copy(alpha = 0.1f)
        )
    }
}

@Composable
fun ScatteredDiscardPile(
    discardPile: List<PlayedCardVisual>,
    cardW: Dp,
    cardH: Dp,
    rules: com.example.model.GameRuleSettings,
    ghostUnderCards: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visible = remember(discardPile) { discardPile.takeLast(5) }
    Box(
        modifier = modifier
            .width(cardW + 46.dp)
            .height(cardH + 18.dp),
        contentAlignment = Alignment.Center
    ) {
        visible.dropLast(1).forEachIndexed { idx, visual ->
            val seed = abs(visual.playSequence * 31L + visual.card.id.hashCode()).toInt()
            val offsetX = ((seed % 31) - 15).dp
            val offsetY = (((seed / 7) % 15) - 7).dp
            val cardAlpha = if (ghostUnderCards) (0.28f + idx * 0.08f) else 1f
            Box(
                modifier = Modifier
                    .offset(x = offsetX, y = offsetY)
                    .rotate(visual.rotationDegrees.coerceIn(-22f, 22f))
                    .alpha(cardAlpha)
                    .zIndex(idx.toFloat())
            ) {
                PlayingCardFace(
                    card = visual.card,
                    width = cardW,
                    height = cardH,
                    rules = rules,
                    showPowerTag = false
                )
            }
        }

        val topVisual = visible.lastOrNull()
        AnimatedContent(
            targetState = topVisual,
            transitionSpec = {
                (fadeIn(tween(170)) + scaleIn(
                    initialScale = 1.2f,
                    animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)
                )) togetherWith fadeOut(tween(100))
            },
            label = "casino_discard_top",
            modifier = Modifier.zIndex(20f)
        ) { visual ->
            if (visual != null) {
                PlayingCardFace(
                    card = visual.card,
                    width = cardW,
                    height = cardH,
                    rules = rules,
                    modifier = Modifier.rotate(visual.rotationDegrees.coerceIn(-16f, 16f))
                )
            }
        }
    }
}

@Composable
private fun WoodRoundActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color,
    containerColor: Color = PlaqueSurface.copy(alpha = 0.92f),
    borderColor: Color = BrassGold.copy(alpha = 0.85f),
    visualSize: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(visualSize),
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(1.4.dp, borderColor),
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(visualSize * 0.54f)
                )
            }
        }
    }
}

@Composable
private fun CompactWoodPillButton(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) containerColor else FeltPrimary.copy(alpha = 0.55f),
        border = BorderStroke(1.2.dp, if (enabled) borderColor else Color.White.copy(alpha = 0.18f)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, null, tint = if (enabled) contentColor else Color.Gray, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black, fontSize = 11.sp),
                color = if (enabled) contentColor else Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CasinoEventPill(banner: TableBanner) {
    val bgColor = when (banner.tone) {
        BannerTone.GOLD -> PlaqueSurface.copy(alpha = 0.92f)
        BannerTone.CRIMSON -> CrimsonContainer
        BannerTone.JADE -> JadeContainer
        BannerTone.NEUTRAL -> FeltPrimary.copy(alpha = 0.92f)
    }
    val borderColor = when (banner.tone) {
        BannerTone.GOLD -> BrassGold
        BannerTone.CRIMSON -> CrimsonAlert
        BannerTone.JADE -> JadeWin
        BannerTone.NEUTRAL -> BrassGold.copy(alpha = 0.5f)
    }
    val textColor = when (banner.tone) {
        BannerTone.GOLD -> CoinGoldTop
        BannerTone.CRIMSON -> IvoryCream
        BannerTone.JADE -> JadeWin
        BannerTone.NEUTRAL -> TextPrimary
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = banner.message,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
