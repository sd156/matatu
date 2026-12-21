package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardSkinOption
import com.example.model.GameRuleSettings
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.SoundPack
import com.example.model.Suit
import com.example.model.TableFeltTheme
import com.example.model.TableFrameOption
import com.example.ui.components.PlayingCardBack
import com.example.ui.components.PlayingCardFace
import com.example.ui.components.colors
import com.example.ui.theme.ArenaCrimson
import com.example.ui.theme.ArenaCrimsonDark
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

@Composable
fun SkinsScreen(
    rules: GameRuleSettings,
    onSelectSkin: (CardSkinOption) -> Unit,
    onSelectTableTheme: (TableFeltTheme) -> Unit,
    onSelectTableFrame: (TableFrameOption) -> Unit,
    onToggleSound: () -> Unit,
    onSelectSoundPack: (SoundPack) -> Unit,
    onPreviewSound: (SoundPack) -> Unit,
    onPreviewShuffle: (SoundPack) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Card Themes, 1 = Table Frames

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header: THEMES | X
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "THEMES",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp
                    ),
                    color = ArenaGold,
                    modifier = Modifier.align(Alignment.Center)
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("skins_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close themes",
                        tint = ArenaTextPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CarbonBorderStrong)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Tab bar: CARD THEMES | TABLE FRAMES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemeStoreTab(
                    label = "CARD THEMES",
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    modifier = Modifier.width(180.dp).testTag("tab_card_themes")
                )
                Spacer(modifier = Modifier.width(10.dp))
                ThemeStoreTab(
                    label = "TABLE FRAMES",
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    modifier = Modifier.width(180.dp).testTag("tab_table_frames")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (activeTab == 0) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 185.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(CardSkinOption.entries, key = { it.id }) { skin ->
                        val selected = skin == rules.selectedSkin
                        CardThemeStoreCard(
                            skin = skin,
                            rules = rules,
                            selected = selected,
                            onSelect = { onSelectSkin(skin) }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "WOOD FRAMES",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = ArenaTextSecondary
                    )
                    // 3-column rows of Table Frame corner previews (exact Screenshot 12 feel!)
                    TableFrameOption.entries.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { frame ->
                                TableFrameStoreCard(
                                    frame = frame,
                                    feltTheme = rules.tableTheme,
                                    selected = frame == rules.tableFrame,
                                    onSelect = { onSelectTableFrame(frame) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Text(
                        text = "FELT COLORS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = ArenaTextSecondary
                    )
                    TableFeltTheme.entries.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { felt ->
                                val selected = felt == rules.tableTheme
                                val colors = felt.colors()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CarbonCard,
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) ArenaCrimson else CarbonBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectTableTheme(felt) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    Brush.radialGradient(listOf(colors.feltInner, colors.base))
                                                )
                                                .border(1.dp, colors.railHighlight.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                        )
                                        Text(
                                            text = felt.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) ArenaGoldBright else ArenaTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Sound pack strip neatly integrated at bottom of Table tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarbonCard,
                        border = BorderStroke(1.dp, CarbonBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = if (rules.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                        contentDescription = null,
                                        tint = ArenaGold
                                    )
                                    Text(
                                        text = "TABLE SOUND PACK",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = ArenaTextPrimary
                                    )
                                }
                                Switch(
                                    checked = rules.soundEnabled,
                                    onCheckedChange = { onToggleSound() },
                                    colors = SwitchDefaults.colors(checkedThumbColor = CarbonBg, checkedTrackColor = ArenaJade)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoundPack.entries.forEach { pack ->
                                    val sel = pack == rules.soundPack
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (sel) ArenaCrimsonDark else CarbonElevated,
                                        border = BorderStroke(1.dp, if (sel) ArenaCrimson else CarbonBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clickable {
                                                onSelectSoundPack(pack)
                                                onPreviewSound(pack)
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, null, tint = ArenaGoldBright, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = pack.label.substringBefore(" "),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ArenaTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ThemeStoreTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = if (selected) ArenaCrimsonDark else CarbonElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ArenaCrimson else CarbonBorderStrong
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                ),
                color = if (selected) Color.White else ArenaTextSecondary
            )
        }
    }
}

@Composable
private fun CardThemeStoreCard(
    skin: CardSkinOption,
    rules: GameRuleSettings,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CarbonCard,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) ArenaCrimson else CarbonBorderStrong
        ),
        modifier = Modifier.testTag("skin_card_${skin.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(Color.Red, CircleShape)
                        )
                    }
                    Text(
                        text = skin.label.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = ArenaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "FREE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = ArenaJade
                )
            }

            // Fanned 3-card preview matching Screenshot 14!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                contentAlignment = Alignment.Center
            ) {
                PlayingCardFace(
                    card = PlayingCard(Rank.ACE, Suit.SPADES),
                    width = 48.dp,
                    height = 68.dp,
                    showPowerTag = false,
                    rules = rules,
                    modifier = Modifier.offset(x = (-32).dp, y = 2.dp).rotate(-10f)
                )
                PlayingCardBack(
                    width = 50.dp,
                    height = 72.dp,
                    skin = skin
                )
                PlayingCardFace(
                    card = PlayingCard(Rank.KING, Suit.HEARTS),
                    width = 48.dp,
                    height = 68.dp,
                    showPowerTag = false,
                    rules = rules,
                    modifier = Modifier.offset(x = 32.dp, y = 2.dp).rotate(10f)
                )
            }

            Button(
                onClick = onSelect,
                enabled = !selected,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaCrimson,
                    contentColor = Color.White,
                    disabledContainerColor = CarbonElevated,
                    disabledContentColor = ArenaTextMuted
                ),
                modifier = Modifier.fillMaxWidth().height(38.dp)
            ) {
                Text(
                    text = if (selected) "CURRENTLY IN USE" else "USE THEME",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TableFrameStoreCard(
    frame: TableFrameOption,
    feltTheme: TableFeltTheme,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val felt = feltTheme.colors()
    Surface(
        modifier = modifier.testTag("frame_card_${frame.id}"),
        shape = RoundedCornerShape(12.dp),
        color = CarbonCard,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) ArenaCrimson else CarbonBorderStrong
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (selected) {
                        Box(modifier = Modifier.size(8.dp).background(Color.Red, CircleShape))
                    }
                    Text(
                        text = frame.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = ArenaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "FREE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                    color = ArenaJade
                )
            }

            // Corner wood + brass + felt preview swatch matching Screenshot 12!
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                val outer = Color(frame.outerColorHex)
                val mid = Color(frame.midColorHex)
                val inner = Color(frame.innerColorHex)
                val brass = Color(frame.brassColorHex)

                drawRect(brush = Brush.radialGradient(listOf(felt.feltInner, felt.base)))
                // Top & right wood rail
                drawRect(
                    brush = Brush.verticalGradient(listOf(mid, inner, outer)),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 13.dp.toPx())
                )
                drawRect(
                    brush = Brush.horizontalGradient(listOf(inner, mid, outer)),
                    topLeft = Offset(size.width - 15.dp.toPx(), 0f),
                    size = Size(15.dp.toPx(), size.height)
                )
                // Brass circular bezel socket on right (exact look of Screenshot 12!)
                val cx = size.width - 18.dp.toPx()
                val cy = size.height * 0.6f
                val r = 16.dp.toPx()
                drawCircle(color = outer, radius = r, center = Offset(cx, cy))
                drawCircle(color = brass, radius = r - 2.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                drawCircle(color = Color(0xFF0A0A0A), radius = r - 5.dp.toPx(), center = Offset(cx, cy))
            }

            Button(
                onClick = onSelect,
                enabled = !selected,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaCrimson,
                    contentColor = Color.White,
                    disabledContainerColor = CarbonElevated,
                    disabledContentColor = ArenaTextMuted
                ),
                modifier = Modifier.fillMaxWidth().height(36.dp)
            ) {
                Text(
                    text = if (selected) "CURRENTLY IN USE" else "USE FRAME",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    maxLines = 1
                )
            }
        }
    }
}
