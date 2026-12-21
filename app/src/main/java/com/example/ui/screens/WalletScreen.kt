package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.StakeCalculator
import com.example.model.GameRuleSettings
import com.example.model.StakeOption
import com.example.model.StakeWallet
import com.example.ui.theme.ArenaCrimson
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ArenaGoldBright
import com.example.ui.theme.ArenaJade
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonBorderStrong
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated

private val WalletBlue = Color(0xFF2563EB)

@Composable
fun WalletScreen(
    wallet: StakeWallet,
    rules: GameRuleSettings,
    onSelectStake: (StakeOption) -> Unit,
    onClaimDailyBonus: () -> Unit,
    onClaimEmergencyRefill: () -> Unit,
    onDepositToSavings: (Int) -> Boolean,
    onWithdrawFromSavings: (Int) -> Boolean,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = DAILY & STAKE, 1 = SAVE COINS, 2 = HISTORY
    var amountDigits by remember { mutableStateOf("") }
    var savingsMode by remember { mutableIntStateOf(0) } // 0 = Save to Vault, 1 = Release to Balance
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val nowMs = remember(wallet.lastDailyClaimMs) { System.currentTimeMillis() }
    val dailyReady = wallet.canClaimDailyBonus(nowMs)
    val cooldownText = StakeCalculator.formatCooldown(wallet.remainingDailyCooldownMs(nowMs))
    val typedAmount = amountDigits.toIntOrNull() ?: 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonBg),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 760.dp),
            shape = RoundedCornerShape(14.dp),
            color = CarbonCard,
            border = BorderStroke(1.2.dp, CarbonBorderStrong)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header row matching Screenshots 1, 2, 6
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "COIN WALLET",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = ArenaTextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CarbonElevated,
                        border = BorderStroke(1.dp, WalletBlue.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedTab = 2 }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.History, null, tint = Color(0xFF93C5FD), modifier = Modifier.size(14.dp))
                            Text(
                                text = "TRANSACTION HISTORY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ArenaTextPrimary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Bal: ${StakeCalculator.formatCoins(wallet.coinBalance)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = ArenaGoldBright
                        )
                        IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_button")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close wallet", tint = ArenaTextPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tabs matching Screenshot 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    WalletTabButton("DAILY BONUS", selectedTab == 0, Modifier.weight(1f)) {
                        selectedTab = 0; statusMessage = null
                    }
                    WalletTabButton("SAVE COINS", selectedTab == 1, Modifier.weight(1f)) {
                        selectedTab = 1; statusMessage = null
                    }
                    WalletTabButton("HISTORY", selectedTab == 2, Modifier.weight(1f)) {
                        selectedTab = 2; statusMessage = null
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Play & Vault balance cards
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BalanceStatBox(
                                        label = "PLAY BALANCE",
                                        value = StakeCalculator.formatCoins(wallet.coinBalance),
                                        accent = ArenaGoldBright,
                                        modifier = Modifier.weight(1f)
                                    )
                                    BalanceStatBox(
                                        label = "SAVINGS VAULT",
                                        value = StakeCalculator.formatCoins(wallet.savingsBalance),
                                        accent = ArenaJade,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Daily bonus card
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CarbonBg,
                                    border = BorderStroke(1.dp, if (dailyReady) ArenaJade else CarbonBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.CardGiftcard, null, tint = ArenaGoldBright, modifier = Modifier.size(22.dp))
                                            Column {
                                                Text(
                                                    text = "+${StakeWallet.DAILY_BONUS_AMOUNT} FREE COINS",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                    color = ArenaTextPrimary
                                                )
                                                Text(
                                                    text = if (dailyReady) "Ready to claim now" else "Next bonus in $cooldownText",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ArenaTextSecondary
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = onClaimDailyBonus,
                                            enabled = dailyReady,
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ArenaJade,
                                                contentColor = Color.Black
                                            ),
                                            modifier = Modifier.testTag("claim_daily_bonus_button")
                                        ) {
                                            Text("CLAIM", fontWeight = FontWeight.Black)
                                        }
                                    }
                                }

                                if (wallet.canClaimEmergencyRefill) {
                                    Button(
                                        onClick = onClaimEmergencyRefill,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ArenaCrimson,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(42.dp)
                                    ) {
                                        Text("FREE +${StakeWallet.EMERGENCY_REFILL_AMOUNT} PRACTICE REFILL", fontWeight = FontWeight.Black)
                                    }
                                }

                                Text(
                                    text = "Virtual practice coins only · Free to play · No real-money deposits or withdrawals.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaTextMuted
                                )
                            }

                            // Default table stake selector
                            Column(
                                modifier = Modifier.weight(0.9f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "DEFAULT TABLE STAKE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.8.sp),
                                    color = ArenaTextSecondary
                                )
                                StakeOption.entries.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        pair.forEach { option ->
                                            val sel = rules.selectedStake == option
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (sel) ArenaCrimson.copy(alpha = 0.25f) else CarbonBg,
                                                border = BorderStroke(1.dp, if (sel) ArenaGoldBright else CarbonBorder),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp)
                                                    .clickable { onSelectStake(option) }
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                    modifier = Modifier.padding(horizontal = 6.dp)
                                                ) {
                                                    Icon(Icons.Filled.MonetizationOn, null, tint = if (sel) ArenaGoldBright else ArenaTextMuted, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = option.shortLabel,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                        color = if (sel) ArenaGoldBright else ArenaTextPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // SAVE COINS tab with numeric keypad matching Screenshots 1 & 2!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (savingsMode == 0) WalletBlue else CarbonElevated,
                                        modifier = Modifier.weight(1f).height(38.dp).clickable { savingsMode = 0; statusMessage = null }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("SAVE TO VAULT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = Color.White)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (savingsMode == 1) WalletBlue else CarbonElevated,
                                        modifier = Modifier.weight(1f).height(38.dp).clickable { savingsMode = 1; statusMessage = null }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("RELEASE TO PLAY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = Color.White)
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CarbonBg,
                                    border = BorderStroke(1.5.dp, WalletBlue)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                        Text(
                                            text = "AMOUNT (PRACTICE COINS)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ArenaTextSecondary
                                        )
                                        Text(
                                            text = if (amountDigits.isEmpty()) "0" else StakeCalculator.formatCoins(typedAmount),
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = ArenaTextPrimary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Play: ${StakeCalculator.formatCoins(wallet.coinBalance)}", style = MaterialTheme.typography.labelSmall, color = ArenaGold)
                                    Text("Vault: ${StakeCalculator.formatCoins(wallet.savingsBalance)}", style = MaterialTheme.typography.labelSmall, color = ArenaJade)
                                }

                                if (statusMessage != null) {
                                    Text(
                                        text = statusMessage.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ArenaJade
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Savings, null, tint = ArenaGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Protect practice coins from big-stake tables.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArenaTextMuted
                                    )
                                }
                            }

                            // Built-in numeric keypad matching Screenshots 1, 2, 6
                            Column(
                                modifier = Modifier.weight(0.95f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
                                rows.forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        row.forEach { d ->
                                            KeypadKey(
                                                label = d,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    if (amountDigits.length < 7) amountDigits += d
                                                    statusMessage = null
                                                }
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    KeypadKey(
                                        label = "DEL",
                                        containerColor = Color(0xFF3A1E1E),
                                        textColor = Color(0xFFFCA5A5),
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (amountDigits.isNotEmpty()) amountDigits = amountDigits.dropLast(1)
                                            statusMessage = null
                                        }
                                    )
                                    KeypadKey(
                                        label = "0",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (amountDigits.isNotEmpty() && amountDigits.length < 7) amountDigits += "0"
                                            statusMessage = null
                                        }
                                    )
                                    KeypadKey(
                                        label = if (savingsMode == 0) "SAVE" else "MOVE",
                                        containerColor = Color(0xFF143A28),
                                        textColor = ArenaJade,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val ok = if (savingsMode == 0) onDepositToSavings(typedAmount)
                                            else onWithdrawFromSavings(typedAmount)
                                            if (ok) {
                                                statusMessage = if (savingsMode == 0) "Moved $typedAmount to vault!" else "Released $typedAmount to play!"
                                                amountDigits = ""
                                            } else {
                                                statusMessage = "Enter an available coin amount."
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (wallet.transactions.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No coin transactions yet.", color = ArenaTextMuted)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().height(200.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(wallet.transactions, key = { it.id }) { tx ->
                                    val isPos = tx.amountDelta >= 0
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CarbonBg)
                                            .border(1.dp, CarbonBorder, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(tx.label, color = ArenaTextPrimary, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = (if (isPos) "+" else "") + StakeCalculator.formatCoins(tx.amountDelta),
                                            color = if (isPos) ArenaJade else Color(0xFFF87171),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Black,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clickable(onClick = onClick),
        color = if (selected) WalletBlue else CarbonElevated,
        shape = RoundedCornerShape(4.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                ),
                color = if (selected) Color.White else ArenaTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BalanceStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = CarbonBg,
        border = BorderStroke(1.dp, CarbonBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = ArenaTextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                ),
                color = accent
            )
        }
    }
}

@Composable
private fun KeypadKey(
    label: String,
    onClick: () -> Unit,
    containerColor: Color = CarbonBg,
    textColor: Color = ArenaTextPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = BorderStroke(1.dp, CarbonBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}
