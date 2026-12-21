package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameRuleSettings
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.Suit
import com.example.ui.components.PlayingCardFace
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.FeltBorder
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltPrimary
import com.example.ui.theme.FeltSurface
import com.example.ui.theme.JadeWin
import com.example.ui.theme.OnBrass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun RulesScreen(
    rules: GameRuleSettings,
    onCustomizeRules: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FeltDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("rules_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.rules_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                RulesReferenceContent(
                    rules = rules,
                    cutterSuit = null,
                    onCustomizeRules = onCustomizeRules
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun RulesReferenceContent(
    rules: GameRuleSettings,
    cutterSuit: Suit?,
    onCustomizeRules: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onCustomizeRules != null) {
            Button(
                onClick = onCustomizeRules,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("customize_rules_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = OnBrass
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enable / Disable Rules & Jokers", style = MaterialTheme.typography.labelLarge)
            }
        }

        Text(
            text = "Goal of Matatu",
            style = MaterialTheme.typography.titleMedium,
            color = BrassGoldBright
        )
        Text(
            text = if (rules.enableCutterSeven) {
                "Empty your hand first, or play a 7 matching the Cutter suit tucked beneath the deck to Cut the game and win with the lowest point total."
            } else {
                "Cutter 7 is currently disabled. Match suit or rank (or play active wild cards) to be the first to empty your hand!"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Power Cards Status",
            style = MaterialTheme.typography.titleMedium,
            color = BrassGoldBright
        )

        RuleCardItem(
            card = PlayingCard(Rank.JOKER, Suit.HEARTS, id = "RULE_JOKER"),
            title = "Red & Black Jokers",
            description = if (rules.jokerPower.cards > 0) {
                "Wild on any card! Picks the next suit and adds +${rules.jokerPower.cards} penalty. Worth 50 pts if caught on a cut."
            } else {
                "Wild on any card! Lets you choose the next suit without penalty. Worth 50 pts if caught on a cut."
            },
            enabled = rules.enableJokers,
            rules = rules
        )
        RuleCardItem(
            card = PlayingCard(Rank.SEVEN, cutterSuit ?: Suit.DIAMONDS),
            title = "7 of Cutter Suit — Cut Game",
            description = "Matches the card under the deck. When remaining hand is ${rules.cutThreshold.label}, cut to reveal hands — lowest total wins.",
            enabled = rules.enableCutterSeven,
            isCut = rules.enableCutterSeven,
            rules = rules
        )
        RuleCardItem(
            card = PlayingCard(Rank.TWO, Suit.HEARTS),
            title = "2 — Pick Two (+2)",
            description = if (rules.allowStacking) {
                "Next player draws 2 cards unless they stack another 2, a Joker, or block with A♠."
            } else {
                "Next player draws 2 cards unless they block with A♠."
            },
            enabled = rules.enablePickTwo,
            rules = rules
        )
        RuleCardItem(
            card = PlayingCard(Rank.THREE, Suit.CLUBS),
            title = "3 — Pick Three (+3)",
            description = "Forces the next player to draw 3 cards. Stack with another 3 or Joker, or cancel with A♠.",
            enabled = rules.enablePickThree,
            rules = rules
        )
        RuleCardItem(
            card = PlayingCard(Rank.EIGHT, Suit.SPADES),
            title = "8 & Jack — Jump / Skip",
            description = "Skips the next player's turn. In 2-player mode, you immediately play again.",
            enabled = rules.enableSkipCards,
            rules = rules
        )
        RuleCardItem(
            card = PlayingCard(Rank.ACE, Suit.HEARTS),
            title = "Ace — Wild Suit Selector",
            description = "Play on any card during a normal turn and choose the next active suit.",
            enabled = rules.enableWildAce,
            rules = rules
        )
        RuleCardItem(
            card = PlayingCard(Rank.ACE, Suit.SPADES),
            title = "Ace of Spades — Shield",
            description = "Blocks any active +2, +3, or Joker penalty. Worth 60 pts if caught in your hand on a cut!",
            enabled = rules.enableAceSpadesShield,
            rules = rules
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Cut Scoring Table",
            style = MaterialTheme.typography.titleMedium,
            color = BrassGoldBright
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = FeltSurface,
            border = BorderStroke(1.dp, FeltBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScoreRow("Ace of Spades (A♠)", "60 pts")
                HorizontalDivider(color = FeltBorder.copy(alpha = 0.5f))
                ScoreRow("Joker (Red / Black)", "50 pts")
                HorizontalDivider(color = FeltBorder.copy(alpha = 0.5f))
                ScoreRow("Two (2)", "20 pts")
                HorizontalDivider(color = FeltBorder.copy(alpha = 0.5f))
                ScoreRow("Other Aces (A)", "15 pts")
                HorizontalDivider(color = FeltBorder.copy(alpha = 0.5f))
                ScoreRow("King / Queen / Jack", "13 / 12 / 11 pts")
                HorizontalDivider(color = FeltBorder.copy(alpha = 0.5f))
                ScoreRow("3 through 10", "Face value")
            }
        }
    }
}

@Composable
private fun RuleCardItem(
    card: PlayingCard,
    title: String,
    description: String,
    enabled: Boolean,
    rules: GameRuleSettings,
    isCut: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = FeltPrimary,
        border = BorderStroke(1.dp, if (enabled) FeltBorder else FeltBorder.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayingCardFace(
                card = card,
                width = 52.dp,
                height = 74.dp,
                isCutCard = isCut,
                isDimmed = !enabled,
                rules = rules,
                showPowerTag = false
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (enabled) TextPrimary else TextTertiary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (enabled) "ON" else "OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) JadeWin else TextTertiary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) TextSecondary else TextTertiary
                )
            }
        }
    }
}

@Composable
private fun ScoreRow(cardLabel: String, points: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = cardLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
        Text(
            text = points,
            style = MaterialTheme.typography.labelLarge,
            color = BrassGoldBright
        )
    }
}
