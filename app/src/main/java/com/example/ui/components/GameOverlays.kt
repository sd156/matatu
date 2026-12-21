package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.StakeCalculator
import com.example.model.PlayingCard
import com.example.model.RoundSummary
import com.example.model.RoundWinReason
import com.example.model.Suit
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.CharcoalSuit
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonSuit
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

@Composable
fun SuitPickerDialog(
    playedAce: PlayingCard,
    onSelectSuit: (Suit) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(26.dp),
            color = FeltPrimary,
            border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.7f)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (playedAce.isAceOfSpades || playedAce.isJoker) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BrassGold.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (playedAce.isJoker) "JOKER WILD" else "ACE OF SPADES",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGoldBright
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = stringResource(R.string.choose_suit_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.choose_suit_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SuitTile(
                            suit = Suit.SPADES,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_suit_spades"),
                            onClick = { onSelectSuit(Suit.SPADES) }
                        )
                        SuitTile(
                            suit = Suit.HEARTS,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_suit_hearts"),
                            onClick = { onSelectSuit(Suit.HEARTS) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SuitTile(
                            suit = Suit.CLUBS,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_suit_clubs"),
                            onClick = { onSelectSuit(Suit.CLUBS) }
                        )
                        SuitTile(
                            suit = Suit.DIAMONDS,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_suit_diamonds"),
                            onClick = { onSelectSuit(Suit.DIAMONDS) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuitTile(
    suit: Suit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val suitColor = if (suit.isRed) CrimsonSuit else CharcoalSuit
    Surface(
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = IvoryCream,
        border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.65f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = suit.symbol,
                fontSize = 30.sp,
                color = suitColor
            )
            Text(
                text = suit.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = CharcoalSuit
            )
        }
    }
}

@Composable
fun CutDecisionDialog(
    cutCard: PlayingCard,
    remainingPoints: Int,
    onCutNow: () -> Unit,
    onPlayNormal: () -> Unit
) {
    Dialog(
        onDismissRequest = onPlayNormal,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(26.dp),
            color = FeltPrimary,
            border = BorderStroke(2.dp, BrassGoldBright),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(BrassGold.copy(alpha = 0.18f), CircleShape)
                        .border(1.5.dp, BrassGoldBright, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCut,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.cut_action_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrassGoldBright,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        R.string.cut_action_desc,
                        cutCard.shortLabel,
                        remainingPoints
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onCutNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("cut_game_now_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassGold,
                        contentColor = OnBrass
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCut,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.cut_now),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onPlayNormal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("play_normal_seven_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, FeltBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text(
                        text = stringResource(R.string.play_normal),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun RoundSummaryDialog(
    summary: RoundSummary,
    roundNumber: Int,
    onNextRound: () -> Unit,
    onHome: () -> Unit
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 440.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(28.dp),
            color = FeltPrimary,
            border = BorderStroke(
                width = 2.dp,
                color = if (summary.humanWon) BrassGoldBright else CrimsonAlert.copy(alpha = 0.7f)
            ),
            shadowElevation = 28.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            brush = Brush.radialGradient(
                                listOf(
                                    if (summary.humanWon) BrassGold.copy(alpha = 0.35f)
                                    else CrimsonAlert.copy(alpha = 0.32f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (summary.humanWon) BrassGoldBright else CrimsonAlert,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (summary.reason == RoundWinReason.CUT_SHOWDOWN) {
                            Icons.Filled.ContentCut
                        } else {
                            Icons.Filled.EmojiEvents
                        },
                        contentDescription = null,
                        tint = if (summary.humanWon) BrassGoldBright else Color(0xFFFF8A8A),
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (summary.humanWon) "Victory!" else "${summary.winnerName} Wins",
                    style = MaterialTheme.typography.displayMedium,
                    color = if (summary.humanWon) BrassGoldBright else TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))
                val subtitle = when (summary.reason) {
                    RoundWinReason.EMPTY_HAND -> "Cleared every card first · Round $roundNumber"
                    RoundWinReason.CUT_SHOWDOWN -> "Cut with 7${summary.cutterSuit.symbol} by ${summary.cutByName ?: summary.winnerName} · Lowest hand wins"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                if (summary.activePot > 0) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (summary.humanWon) JadeContainer else FeltSurface,
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (summary.humanWon) BrassGoldBright else CrimsonAlert.copy(alpha = 0.65f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = if (summary.humanWon) BrassGoldBright else CrimsonAlert,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (summary.humanWon) {
                                        "Pot Won (${StakeCalculator.formatCoins(summary.activePot)})"
                                    } else {
                                        "Table Pot (${StakeCalculator.formatCoins(summary.activePot)})"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                            }
                            val sign = if (summary.potDelta >= 0) "+" else ""
                            Text(
                                text = "$sign${StakeCalculator.formatCoins(summary.potDelta)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (summary.humanWon) BrassGoldBright else Color(0xFFFF8A8A)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = FeltBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    summary.playerScores.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (entry.isWinner) JadeContainer else FeltSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (entry.isWinner) JadeWin.copy(alpha = 0.7f) else FeltBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        if (entry.isWinner) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "WINNER",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = JadeWin
                                            )
                                        }
                                        if (entry.initiatedCut) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "CUT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrassGoldBright
                                            )
                                        }
                                    }

                                    Text(
                                        text = "${entry.points} pts",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (entry.isWinner) BrassGoldBright else TextSecondary
                                    )
                                }

                                if (entry.remainingCards.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    MiniCardRow(cards = entry.remainingCards)
                                } else {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "No cards remaining",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JadeWin
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onNextRound,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("next_round_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassGold,
                        contentColor = OnBrass
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.next_round),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("round_over_home_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, FeltBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.back_home),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmLeaveDialog(
    onStay: () -> Unit,
    onLeave: () -> Unit
) {
    Dialog(onDismissRequest = onStay) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = FeltPrimary,
            border = BorderStroke(1.2.dp, FeltBorder)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = stringResource(R.string.leave_game_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.leave_game_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onStay,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, FeltBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Text(stringResource(R.string.stay))
                    }
                    Button(
                        onClick = onLeave,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_leave_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = OnBrass
                        )
                    ) {
                        Text(stringResource(R.string.leave))
                    }
                }
            }
        }
    }
}
