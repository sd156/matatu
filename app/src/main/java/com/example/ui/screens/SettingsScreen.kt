package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.BotDifficulty
import com.example.model.CutThresholdOption
import com.example.model.GameRuleSettings
import com.example.model.JokerPower
import com.example.model.RulePreset
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.FeltBorder
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltPrimary
import com.example.ui.theme.FeltSurface
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.JadeWin
import com.example.ui.theme.OnBrass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    rules: GameRuleSettings,
    loungeJoke: String,
    onApplyPreset: (RulePreset) -> Unit,
    onTogglePickTwo: () -> Unit,
    onTogglePickThree: () -> Unit,
    onToggleStacking: () -> Unit,
    onToggleSkipCards: () -> Unit,
    onToggleWildAce: () -> Unit,
    onToggleAceSpadesShield: () -> Unit,
    onToggleCutterSeven: () -> Unit,
    onToggleJokers: () -> Unit,
    onSelectJokerPower: (JokerPower) -> Unit,
    onToggleTableJokes: () -> Unit,
    onTellRandomJoke: () -> Unit,
    onToggleHaptics: () -> Unit,
    onSelectCutThreshold: (CutThresholdOption) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onResetStats: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showResetConfirm by remember { mutableStateOf(false) }

    val activeRulesCount = listOf(
        rules.enablePickTwo,
        rules.enablePickThree,
        rules.allowStacking,
        rules.enableSkipCards,
        rules.enableWildAce,
        rules.enableAceSpadesShield,
        rules.enableCutterSeven,
        rules.enableJokers
    ).count { it }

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
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FeltSurface,
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "$activeRulesCount / 8 ON",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quick Rule Presets
                SectionLabel("QUICK PRESETS")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RulePreset.entries.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onApplyPreset(preset) }
                                .testTag("preset_${preset.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = FeltPrimary,
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrassGoldBright,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Jokers card section
                SectionLabel("JOKER CARDS & POWER")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = FeltPrimary,
                    border = BorderStroke(1.dp, if (rules.enableJokers) BrassGold.copy(alpha = 0.6f) else FeltBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        RuleToggleRow(
                            title = "Include 2 Jokers (Red & Black)",
                            subtitle = "Play on any card; overrides suit & hits next player",
                            checked = rules.enableJokers,
                            onCheckedChange = { onToggleJokers() },
                            testTag = "toggle_jokers"
                        )
                        if (rules.enableJokers) {
                            HorizontalDivider(color = FeltBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                JokerPower.entries.forEach { power ->
                                    val selected = rules.jokerPower == power
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectJokerPower(power) }
                                            .testTag("joker_power_${power.name.lowercase()}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) BrassGold else FeltSurface,
                                        border = BorderStroke(
                                            width = if (selected) 0.dp else 1.dp,
                                            color = if (selected) Color.Transparent else FeltBorder
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = power.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) OnBrass else TextPrimary,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Enable / Disable every special card rule
                SectionLabel("ENABLE OR DISABLE RULES")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = FeltPrimary,
                    border = BorderStroke(1.dp, FeltBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        RuleToggleRow(
                            title = "Pick-Two (2)",
                            subtitle = "Forces next player to draw 2 cards",
                            checked = rules.enablePickTwo,
                            onCheckedChange = { onTogglePickTwo() },
                            testTag = "toggle_pick_two"
                        )
                        RuleDivider()
                        RuleToggleRow(
                            title = "Pick-Three (3)",
                            subtitle = "Forces next player to draw 3 cards",
                            checked = rules.enablePickThree,
                            onCheckedChange = { onTogglePickThree() },
                            testTag = "toggle_pick_three"
                        )
                        RuleDivider()
                        RuleToggleRow(
                            title = "Stacking Penalties",
                            subtitle = "Chain 2s, 3s, or Jokers onto the next player",
                            checked = rules.allowStacking,
                            onCheckedChange = { onToggleStacking() },
                            testTag = "toggle_stacking"
                        )
                        RuleDivider()
                        RuleToggleRow(
                            title = "8 & Jack Jump",
                            subtitle = "Skips the next player's turn",
                            checked = rules.enableSkipCards,
                            onCheckedChange = { onToggleSkipCards() },
                            testTag = "toggle_skip_cards"
                        )
                        RuleDivider()
                        RuleToggleRow(
                            title = "Ace Wild Suit Change",
                            subtitle = "Play any Ace to pick the active suit",
                            checked = rules.enableWildAce,
                            onCheckedChange = { onToggleWildAce() },
                            testTag = "toggle_wild_ace"
                        )
                        RuleDivider()
                        RuleToggleRow(
                            title = "Ace of Spades Shield (A♠)",
                            subtitle = "Blocks +2, +3, or Joker penalties completely",
                            checked = rules.enableAceSpadesShield,
                            onCheckedChange = { onToggleAceSpadesShield() },
                            testTag = "toggle_as_shield"
                        )
                        RuleDivider()
                        RuleToggleRow(
                            title = "Cutter 7 Showdown",
                            subtitle = "7 matching the Cutter suit ends round & counts points",
                            checked = rules.enableCutterSeven,
                            onCheckedChange = { onToggleCutterSeven() },
                            testTag = "toggle_cutter_seven"
                        )
                        RuleDivider()
                        RuleToggleRow(
                            title = "Tactile Haptics",
                            subtitle = "Vibration feedback on card plays & cuts",
                            checked = rules.hapticsEnabled,
                            onCheckedChange = { onToggleHaptics() },
                            testTag = "toggle_haptics_setting"
                        )
                    }
                }

                // Table Jokes & Banter
                SectionLabel("TABLE JOKES & BANTER")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = FeltPrimary,
                    border = BorderStroke(1.dp, FeltBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        RuleToggleRow(
                            title = "Funny Table Jokes",
                            subtitle = "Show witty banter on penalties, skips, shields & cuts",
                            checked = rules.enableTableJokes,
                            onCheckedChange = { onToggleTableJokes() },
                            testTag = "toggle_table_jokes"
                        )
                        RuleDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEmotions,
                                    contentDescription = null,
                                    tint = BrassGoldBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "\"$loungeJoke\"",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onTellRandomJoke,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("tell_joke_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassGoldBright)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tell Another Joke", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                if (rules.enableCutterSeven) {
                    SectionLabel("CUTTER 7 THRESHOLD")
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = FeltPrimary,
                        border = BorderStroke(1.dp, FeltBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Max points allowed left in hand when cutting with the Cutter 7",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CutThresholdOption.entries.forEach { option ->
                                    val selected = rules.cutThreshold == option
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectCutThreshold(option) }
                                            .testTag("cut_threshold_${option.name.lowercase()}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) BrassGold else FeltSurface,
                                        border = BorderStroke(
                                            width = if (selected) 0.dp else 1.dp,
                                            color = if (selected) Color.Transparent else FeltBorder
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) OnBrass else TextPrimary,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SectionLabel("AI OPPONENT")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BotDifficulty.entries.forEach { diff ->
                        val selected = rules.difficulty == diff
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectDifficulty(diff) }
                                .testTag("difficulty_${diff.name.lowercase()}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) FeltSurface else FeltPrimary,
                            border = BorderStroke(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = if (selected) BrassGold else FeltBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = diff.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) BrassGoldBright else TextPrimary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = diff.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Rule changes apply immediately to the next round you start.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JadeWin,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("reset_stats_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8E8E))
                ) {
                    Text(
                        text = stringResource(R.string.reset_stats),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showResetConfirm) {
        Dialog(onDismissRequest = { showResetConfirm = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = FeltPrimary,
                border = BorderStroke(1.2.dp, FeltBorder)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = stringResource(R.string.reset_stats),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.reset_stats_confirm),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showResetConfirm = false },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, FeltBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        Button(
                            onClick = {
                                onResetStats()
                                showResetConfirm = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("confirm_reset_stats_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonAlert,
                                contentColor = IvoryCream
                            )
                        ) {
                            Text(stringResource(R.string.reset))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = BrassGoldBright,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun RuleDivider() {
    HorizontalDivider(
        color = FeltBorder.copy(alpha = 0.5f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnBrass,
                checkedTrackColor = BrassGold,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = FeltDeep,
                uncheckedBorderColor = FeltBorder
            )
        )
    }
}
