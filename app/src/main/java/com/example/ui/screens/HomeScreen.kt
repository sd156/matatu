package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.StakeCalculator
import com.example.model.MatatuUiState
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.StakeOption
import com.example.model.Suit
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PlayingCardBack
import com.example.ui.components.PlayingCardFace
import com.example.ui.theme.ArenaCrimson
import com.example.ui.theme.ArenaCrimsonBright
import com.example.ui.theme.ArenaCrimsonDark
import com.example.ui.theme.ArenaGold
import com.example.ui.theme.ArenaGoldBright
import com.example.ui.theme.ArenaJade
import com.example.ui.theme.ArenaTeal
import com.example.ui.theme.ArenaTealDark
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonBorderStrong
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.OnBrass

@Composable
fun HomeScreen(
    uiState: MatatuUiState,
    onSelectPlayerCount: (Int) -> Unit,
    onSelectStake: (StakeOption) -> Unit,
    onStartNewMatch: () -> Unit,
    onResumeMatch: () -> Unit,
    onOpenNearby: () -> Unit,
    onOpenOnline: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenSkins: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onTellJoke: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonBg)
    ) {
        // Subtle carbon weave dot-grid backdrop matching the uploaded lobby screenshots
        CarbonGridBackdrop(modifier = Modifier.fillMaxSize())

        val isLandscape = maxWidth > maxHeight && maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand & Player Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(28.dp)
                            .background(ArenaCrimsonBright)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "MATATU",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                lineHeight = 24.sp
                            ),
                            color = ArenaTextPrimary
                        )
                        Text(
                            text = "ONLINE CARD GAME",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            ),
                            color = ArenaTextSecondary
                        )
                    }
                }

                // Right: Coins pill + tappable Profile badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CarbonElevated,
                        border = BorderStroke(1.dp, ArenaGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenWallet)
                            .testTag("home_coins_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "Coins",
                                tint = ArenaGoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = StakeCalculator.formatCoins(uiState.wallet.coinBalance),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = ArenaGoldBright
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenProfile)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("home_profile_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = uiState.rules.playerName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Black
                                ),
                                color = ArenaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${uiState.stats.wins} WINS · PROFILE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = ArenaGold
                            )
                        }
                        PlayerAvatarBadge(
                            avatarId = uiState.rules.avatarId,
                            size = 38.dp,
                            borderColor = ArenaGoldBright
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 12.dp))

            if (isLandscape) {
                // LANDSCAPE ARENA HUB (exact layout matching Screenshot 4!)
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top 2 Hero Cards: PLAY ONLINE + NEARBY PLAY
                    Row(
                        modifier = Modifier.weight(1.22f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroPlayOnlineCard(
                            uiState = uiState,
                            onClick = onOpenOnline,
                            modifier = Modifier.weight(1.1f).fillMaxHeight()
                        )
                        HeroNearbyPlayCard(
                            onClick = onOpenNearby,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }

                    // Bottom 3 Feature Cards: TEAM/PARTY + FEATURED CUP + OFFLINE MODES
                    Row(
                        modifier = Modifier.weight(0.95f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TeamPartyTileCard(
                            onHostClick = onOpenOnline,
                            onJoinClick = onOpenNearby,
                            modifier = Modifier.weight(0.95f).fillMaxHeight()
                        )
                        WeeklyCupBannerCard(
                            totalCoinsWon = uiState.wallet.totalCoinsWon,
                            onOpenClick = onOpenOnline,
                            modifier = Modifier.weight(1.3f).fillMaxHeight()
                        )
                        OfflineModesTileCard(
                            hasActiveMatch = uiState.matchActive && uiState.roundSummary == null,
                            onPlayClick = onStartNewMatch,
                            onResumeClick = onResumeMatch,
                            modifier = Modifier.weight(0.95f).fillMaxHeight()
                        )
                    }
                }
            } else {
                // PORTRAIT ARENA HUB (scrollable, same bold carbon-crimson-brass identity!)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroPlayOnlineCard(
                        uiState = uiState,
                        onClick = onOpenOnline,
                        modifier = Modifier.fillMaxWidth().height(168.dp)
                    )
                    HeroNearbyPlayCard(
                        onClick = onOpenNearby,
                        modifier = Modifier.fillMaxWidth().height(132.dp)
                    )
                    WeeklyCupBannerCard(
                        totalCoinsWon = uiState.wallet.totalCoinsWon,
                        onOpenClick = onOpenOnline,
                        modifier = Modifier.fillMaxWidth().height(126.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().height(136.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TeamPartyTileCard(
                            onHostClick = onOpenOnline,
                            onJoinClick = onOpenNearby,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        OfflineModesTileCard(
                            hasActiveMatch = uiState.matchActive && uiState.roundSummary == null,
                            onPlayClick = onStartNewMatch,
                            onResumeClick = onResumeMatch,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom 5-button navigation bar matching Screenshot 4
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isLandscape) Modifier else Modifier.horizontalScroll(rememberScrollState())),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val mod = if (isLandscape) Modifier.weight(1f) else Modifier.width(104.dp)
                BottomArenaNavPill("RULES", mod.testTag("home_rules_button"), onOpenRules)
                BottomArenaNavPill("COIN WALLET", mod.testTag("home_wallet_button"), onOpenWallet)
                BottomArenaNavPill("SETTINGS", mod.testTag("home_settings_button"), onOpenSettings)
                BottomArenaNavPill("THEMES", mod.testTag("home_skins_button"), onOpenSkins)
                BottomArenaNavPill("PROFILE", mod.testTag("home_profile_bar_button"), onOpenProfile)
            }
        }
    }
}

@Composable
private fun CarbonGridBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF141311), Color(0xFF0E0D0C), Color(0xFF12100E))
            )
        )
        val step = 12.dp.toPx()
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.024f),
                    radius = 1.dp.toPx(),
                    center = Offset(x, y)
                )
                x += step
            }
            y += step
        }
    }
}

@Composable
private fun HeroPlayOnlineCard(
    uiState: MatatuUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("home_online_button"),
        shape = RoundedCornerShape(12.dp),
        color = CarbonCard,
        border = BorderStroke(1.2.dp, CarbonBorderStrong)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(CarbonCard, Color(0xFF281313), Color(0xFF1B1917))
                    )
                )
        ) {
            // Subtle crimson corner accent bar
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(ArenaCrimsonBright)
            )

            // Decorative fanned playing cards on right side
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayingCardBack(
                    width = 56.dp,
                    height = 80.dp,
                    skin = uiState.rules.selectedSkin,
                    modifier = Modifier.rotate(-16f).offset(x = 18.dp, y = 4.dp)
                )
                PlayingCardFace(
                    card = PlayingCard(Rank.KING, Suit.HEARTS),
                    width = 58.dp,
                    height = 84.dp,
                    showPowerTag = false,
                    rules = uiState.rules,
                    modifier = Modifier.rotate(-5f).offset(x = 8.dp)
                )
                PlayingCardFace(
                    card = PlayingCard(Rank.ACE, Suit.SPADES),
                    width = 64.dp,
                    height = 92.dp,
                    showPowerTag = false,
                    rules = uiState.rules,
                    modifier = Modifier.rotate(8f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = ArenaCrimsonBright
                        )
                        Text(
                            text = "MULTIPLAYER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = ArenaTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "PLAY ONLINE",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = ArenaTextPrimary
                    )
                    Text(
                        text = "Real players · Live coin stakes · Voice chat",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "BEST STREAK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = ArenaTextMuted
                        )
                        Text(
                            text = "${uiState.stats.bestStreak}W · ${uiState.stats.cutsWon} CUTS",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = ArenaGold
                        )
                    }

                    CrimsonActionButton(
                        label = "PLAY NOW",
                        onClick = onClick
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroNearbyPlayCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("home_nearby_button"),
        shape = RoundedCornerShape(12.dp),
        color = CarbonCard,
        border = BorderStroke(1.2.dp, CarbonBorderStrong)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(CarbonCard, Color(0xFF132624), Color(0xFF1D1A18))
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
                    .size(92.dp)
                    .background(ArenaTeal.copy(alpha = 0.22f), androidx.compose.foundation.shape.CircleShape)
                    .border(1.5.dp, ArenaTeal.copy(alpha = 0.55f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Wifi,
                    contentDescription = null,
                    tint = ArenaJade,
                    modifier = Modifier.size(44.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "LOCAL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = ArenaJade
                        )
                        Text(
                            text = "FAST LINK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = ArenaTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "NEARBY PLAY",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = ArenaTextPrimary
                    )
                    Text(
                        text = "Friends near you · Pass & Play",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    CrimsonActionButton(
                        label = "PLAY NOW",
                        onClick = onClick
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamPartyTileCard(
    onHostClick: () -> Unit,
    onJoinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CarbonCard,
        border = BorderStroke(1.dp, CarbonBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ONLINE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = Color(0xFFA78BFA)
                    )
                    Text(
                        text = "TABLE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = ArenaTextMuted
                    )
                }
                Text(
                    text = "TEAM & PARTY",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = ArenaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Play with friends · 2–4 seats",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = ArenaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onHostClick,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArenaCrimsonDark,
                        contentColor = ArenaTextPrimary
                    ),
                    border = BorderStroke(1.dp, ArenaCrimsonBright.copy(alpha = 0.6f)),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Text(
                        text = "HOST",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onJoinClick,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArenaTealDark,
                        contentColor = ArenaTextPrimary
                    ),
                    border = BorderStroke(1.dp, ArenaTeal),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Text(
                        text = "JOIN",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyCupBannerCard(
    totalCoinsWon: Int,
    onOpenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenClick),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.6.dp, ArenaGold)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF0E4D2B), Color(0xFF8B1414), Color(0xFFB71C1C))
                    )
                )
                .padding(14.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = ArenaGoldBright,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp, bottom = 14.dp)
                    .size(58.dp)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = ArenaJade
                    ) {
                        Text(
                            text = "LIVE ARENA",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "MATATU CUP",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "Total won: ${StakeCalculator.formatCoins(totalCoinsWon)} practice coins",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ArenaGoldBright
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FREE VIRTUAL STAKES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ArenaGoldBright
                    ) {
                        Text(
                            text = "OPEN",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = OnBrass,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineModesTileCard(
    hasActiveMatch: Boolean,
    onPlayClick: () -> Unit,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CarbonCard,
        border = BorderStroke(1.dp, CarbonBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "OFFLINE",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = ArenaGold
                )
                Text(
                    text = "OFFLINE MODES",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = ArenaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Quick Play · Battle AI",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = ArenaTextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (hasActiveMatch) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CarbonElevated,
                        border = BorderStroke(1.dp, ArenaGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onResumeClick)
                            .testTag("home_resume_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Filled.Refresh, null, tint = ArenaGoldBright, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("RESUME", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = ArenaGoldBright)
                        }
                    }
                }
                CrimsonActionButton(
                    label = "PLAY",
                    onClick = onPlayClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_play_button")
                )
            }
        }
    }
}

@Composable
private fun CrimsonActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ArenaCrimson,
            contentColor = Color.White
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        modifier = modifier.height(40.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun BottomArenaNavPill(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = CarbonCard,
        border = BorderStroke(1.dp, CarbonBorderStrong)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    fontSize = 11.sp
                ),
                color = ArenaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
