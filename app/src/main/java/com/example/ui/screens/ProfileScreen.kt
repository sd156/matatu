package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PLAYER_AVATARS
import com.example.ui.components.PlayerAvatarBadge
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
import com.example.ui.theme.OnBrass

@Composable
fun ProfileScreen(
    currentName: String,
    currentAvatarId: Int,
    onSave: (name: String, avatarId: Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var nameInput by remember(currentName) { mutableStateOf(currentName) }
    var selectedAvatarId by remember(currentAvatarId) { mutableIntStateOf(currentAvatarId) }
    val trimmed = nameInput.trim()
    val isValid = trimmed.length >= 2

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
            // Header bar: < BACK | COMPLETE YOUR PROFILE | SAVE
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, CarbonBorderStrong),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBack)
                        .testTag("profile_back_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = ArenaTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "BACK",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = ArenaTextPrimary
                        )
                    }
                }

                Text(
                    text = "COMPLETE YOUR PROFILE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    ),
                    color = ArenaGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Button(
                    onClick = { onSave(trimmed, selectedAvatarId) },
                    enabled = isValid,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArenaGold,
                        contentColor = OnBrass,
                        disabledContainerColor = CarbonElevated,
                        disabledContentColor = ArenaTextMuted
                    ),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("profile_save_button")
                ) {
                    Text(
                        text = "SAVE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    )
                }
            }

            // Gold hairline divider under header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ArenaGold.copy(alpha = 0.4f))
            )

            Spacer(modifier = Modifier.height(12.dp))

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 600.dp

                val previewColumn: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod
                            .clip(RoundedCornerShape(14.dp))
                            .background(CarbonCard)
                            .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PlayerAvatarBadge(
                            avatarId = selectedAvatarId,
                            size = if (isWide) 104.dp else 88.dp,
                            borderColor = ArenaGoldBright
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "USERNAME",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = ArenaTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(18) },
                            singleLine = true,
                            placeholder = {
                                Text("Enter your name", color = ArenaTextMuted)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ArenaGold,
                                unfocusedBorderColor = CarbonBorderStrong,
                                focusedTextColor = ArenaTextPrimary,
                                unfocusedTextColor = ArenaTextPrimary,
                                cursorColor = ArenaGoldBright,
                                focusedContainerColor = CarbonBg,
                                unfocusedContainerColor = CarbonBg
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isValid) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = ArenaJade,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Looks good!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaJade
                                )
                            } else {
                                Text(
                                    text = "At least 2 characters required",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaTextMuted
                                )
                            }
                        }
                    }
                }

                val avatarGrid: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod
                            .clip(RoundedCornerShape(14.dp))
                            .background(CarbonCard)
                            .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "SELECT AVATAR (${selectedAvatarId + 1} / ${PLAYER_AVATARS.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = ArenaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 58.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(PLAYER_AVATARS, key = { it.id }) { spec ->
                                val selected = spec.id == selectedAvatarId
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) ArenaGoldBright else CarbonBorderStrong,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedAvatarId = spec.id }
                                        .padding(3.dp)
                                        .testTag("avatar_option_${spec.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PlayerAvatarBadge(
                                        avatarId = spec.id,
                                        size = 48.dp,
                                        borderColor = if (selected) ArenaGoldBright else CarbonBorder
                                    )
                                }
                            }
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        previewColumn(Modifier.widthIn(min = 240.dp, max = 300.dp).fillMaxSize())
                        avatarGrid(Modifier.weight(1f).fillMaxSize())
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        previewColumn(Modifier.fillMaxWidth())
                        avatarGrid(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
        }
    }
}
