package com.example.ui.screens

import android.app.Application
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.StakeCalculator
import com.example.model.GameRuleSettings
import com.example.model.StakeOption
import com.example.model.StakeWallet
import com.example.online.GoogleAuthHelper
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import com.example.online.LobbyMessage
import com.example.online.OnlineCardCodec
import com.example.online.OnlineLobbyViewModel
import com.example.online.OnlinePresence
import com.example.online.OnlineRoom
import com.example.online.OnlineRoomStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.theme.ArenaCrimson
import com.example.ui.theme.ArenaCrimsonBright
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
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.OnBrass
import androidx.compose.ui.graphics.Color
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun OnlineScreen(
    rules: GameRuleSettings,
    wallet: StakeWallet,
    onSelectStake: (StakeOption) -> Unit,
    onOpenWallet: () -> Unit,
    onEnterOnlineRoom: (roomCode: String, isHost: Boolean, initialRoom: OnlineRoom?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            GoogleAuthHelper.attemptAutoSignIn(context)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("online_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = ArenaTextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.online_title).uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = ArenaGold
                        )
                        Text(
                            text = stringResource(R.string.online_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = ArenaTextSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ArenaJade.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ArenaJade.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = ArenaJade,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ArenaJade
                            )
                        }
                    }
                }

                val user = currentUser
                if (user == null) {
                    OnlineAuthGateCard(
                        isSigningIn = isSigningIn,
                        authError = authError,
                        onSignInClick = {
                            if (!isSigningIn) {
                                isSigningIn = true
                                authError = null
                                scope.launch {
                                    val result = GoogleAuthHelper.signInInteractive(context)
                                    isSigningIn = false
                                    result.onFailure { err ->
                                        authError = err.localizedMessage ?: "Sign-in cancelled."
                                    }
                                }
                            }
                        }
                    )
                } else {
                    key(user.uid) {
                        val safeDisplayName = remember(user.displayName, rules.playerName) {
                            val chosen = rules.playerName.trim()
                            OnlineCardCodec.sanitizeDisplayName(
                                chosen.ifBlank { user.displayName?.substringBefore(" ") },
                                "Player"
                            )
                        }
                        val lobbyViewModel: OnlineLobbyViewModel = viewModel(
                            key = user.uid,
                            factory = OnlineLobbyViewModel.Factory(
                                application = context.applicationContext as Application,
                                uid = user.uid,
                                displayName = safeDisplayName
                            )
                        )
                        OnlineLobbyContent(
                            user = user,
                            rules = rules,
                            wallet = wallet,
                            onSelectStake = onSelectStake,
                            onOpenWallet = onOpenWallet,
                            viewModel = lobbyViewModel,
                            onEnterOnlineRoom = onEnterOnlineRoom,
                            onSignOut = {
                                scope.launch {
                                    lobbyViewModel.removePresenceBeforeSignOut()
                                    GoogleAuthHelper.signOut(context)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun OnlineAuthGateCard(
    isSigningIn: Boolean,
    authError: String?,
    onSignInClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CarbonCard,
        border = BorderStroke(1.3.dp, ArenaGold.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(ArenaCrimson.copy(alpha = 0.18f), CircleShape)
                    .border(1.5.dp, ArenaGoldBright, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = ArenaGoldBright,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = "PLAY MATATU ONLINE",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                ),
                color = ArenaGold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Sign in with Google to create or join live 2-player rooms from anywhere. Your cards stay private and opponents cannot see your hand.",
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextSecondary,
                textAlign = TextAlign.Center
            )

            if (authError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArenaCrimson.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, ArenaCrimsonBright.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Button(
                onClick = onSignInClick,
                enabled = !isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaCrimson,
                    contentColor = Color.White
                )
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Signing in…",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.online_sign_in_google),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnlineLobbyContent(
    user: FirebaseUser,
    rules: GameRuleSettings,
    wallet: StakeWallet,
    onSelectStake: (StakeOption) -> Unit,
    onOpenWallet: () -> Unit,
    viewModel: OnlineLobbyViewModel,
    onEnterOnlineRoom: (roomCode: String, isHost: Boolean, initialRoom: OnlineRoom?) -> Unit,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val defaultName = remember(user.displayName, rules.playerName) {
        val chosen = rules.playerName.trim()
        OnlineCardCodec.sanitizeDisplayName(
            chosen.ifBlank { user.displayName?.substringBefore(" ") },
            "Player"
        )
    }
    var joinCodeInput by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) } // 0 = Tables, 1 = Chat Room
    var chatInput by remember { mutableStateOf("") }
    val selectedStake = remember(rules.selectedStake, wallet.coinBalance) {
        StakeCalculator.resolveAffordableStake(rules.selectedStake, wallet.coinBalance)
    }

    // Signed-in profile & practice coin wallet card (carbon + crimson + brass)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CarbonCard,
        border = BorderStroke(1.dp, CarbonBorderStrong)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerAvatarBadge(
                    avatarId = rules.avatarId,
                    size = 46.dp,
                    borderColor = ArenaGold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = defaultName.uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = ArenaTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BAL. ${StakeCalculator.formatCoins(wallet.coinBalance)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ArenaGoldBright
                        )
                        Text(
                            text = "SAVINGS ${StakeCalculator.formatCoins(wallet.savingsBalance)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ArenaJade
                        )
                    }
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("online_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out",
                        tint = ArenaTextSecondary
                    )
                }
            }
            Button(
                onClick = onOpenWallet,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("online_wallet_pill"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaCrimson,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = "Open practice coin wallet",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "COIN WALLET / SAVINGS",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                )
            }
        }
    }

    // Always-visible Live Online Players Strip
    OnlinePlayersStrip(
        onlinePlayers = state.onlinePlayers,
        currentUid = user.uid
    )

    // Tab Switcher: Tables vs Chat Room
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CarbonSurface)
            .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OnlineLobbyTabButton(
            label = stringResource(R.string.online_tables_tab),
            icon = Icons.Filled.TableRestaurant,
            selected = selectedTab == 0,
            badgeCount = state.waitingRooms.size,
            tag = "online_tab_tables",
            modifier = Modifier.weight(1f),
            onClick = { selectedTab = 0 }
        )
        OnlineLobbyTabButton(
            label = stringResource(R.string.online_chat_tab),
            icon = Icons.Filled.Forum,
            selected = selectedTab == 1,
            badgeCount = state.chatMessages.size,
            tag = "online_tab_chat",
            modifier = Modifier.weight(1f),
            onClick = { selectedTab = 1 }
        )
    }

    if (state.errorMessage != null) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = ArenaCrimson.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, ArenaCrimsonBright.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = viewModel::clearError) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss error",
                        tint = ArenaTextPrimary
                    )
                }
            }
        }
    }

    if (selectedTab == 1) {
        LobbyChatCard(
            messages = state.chatMessages,
            currentUid = user.uid,
            chatInput = chatInput,
            isSending = state.isSendingChat,
            onInputChange = { chatInput = it.take(300) },
            onSend = {
                val msg = chatInput
                if (msg.isNotBlank()) {
                    viewModel.sendChat(msg) {
                        chatInput = ""
                    }
                }
            }
        )
    } else {
        // Active hosted waiting room card
        val hostedWaiting = state.myRooms.firstOrNull {
            it.hostUid == user.uid && it.statusEnum == OnlineRoomStatus.WAITING
        }
        if (hostedWaiting != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = CarbonCard,
                border = BorderStroke(1.5.dp, ArenaGold)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "YOUR ONLINE ROOM CODE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ArenaGoldBright
                    )
                    Text(
                        text = hostedWaiting.id,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 6.sp
                        ),
                        color = ArenaTextPrimary
                    )
                    if (hostedWaiting.stakeCoins > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ArenaGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ArenaGold.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = ArenaGoldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${StakeCalculator.formatCoins(hostedWaiting.stakeCoins)} stake · Pot ${StakeCalculator.formatCoins(hostedWaiting.stakePotCoins)} coins",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ArenaGoldBright
                                )
                            }
                        }
                    }
                    if (hostedWaiting.hasGuest) {
                        Text(
                            text = "${hostedWaiting.guestName} joined! Ready to deal.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ArenaJade
                        )
                        Button(
                            onClick = { onEnterOnlineRoom(hostedWaiting.id, true, hostedWaiting) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("online_start_match_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArenaJade,
                                contentColor = CarbonBg
                            )
                        ) {
                            Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Start Online Match",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ArenaGoldBright
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Waiting for an opponent to join…",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArenaTextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Play Matatu online with me! Enter room code: ${hostedWaiting.id}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Room Code"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("online_share_code_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ArenaGold.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaGoldBright)
                        ) {
                            Icon(imageVector = Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Code")
                        }
                        OutlinedButton(
                            onClick = { viewModel.leaveOrCloseRoom(hostedWaiting) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("online_cancel_room_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CarbonBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaTextSecondary)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        } else {
            // Create Room card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, CarbonBorderStrong)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PLAY MATATU · CREATE TABLE",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = ArenaGold
                    )
                    Text(
                        text = "Uses your current House Rules. Pick a practice-coin stake for this 2P table:",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StakeOption.entries.forEach { option ->
                            val affordable = option.amount <= wallet.coinBalance
                            val isSelected = selectedStake == option
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> CarbonElevated
                                    affordable -> CarbonSurface
                                    else -> CarbonBg
                                },
                                border = BorderStroke(
                                    if (isSelected) 1.6.dp else 1.dp,
                                    when {
                                        isSelected -> ArenaCrimsonBright
                                        affordable -> CarbonBorderStrong
                                        else -> CarbonBorder.copy(alpha = 0.5f)
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = affordable) { onSelectStake(option) }
                                    .testTag("online_stake_chip_${option.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (option.amount > 0) {
                                        Icon(
                                            imageVector = Icons.Filled.MonetizationOn,
                                            contentDescription = null,
                                            tint = if (isSelected) ArenaGoldBright else if (affordable) ArenaGold else ArenaTextMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = option.shortLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isSelected) ArenaCrimsonBright else if (affordable) ArenaTextPrimary else ArenaTextMuted
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (selectedStake.amount > 0) {
                            "Each puts in ${StakeCalculator.formatCoins(selectedStake.amount)} · Winner takes ${StakeCalculator.formatCoins(selectedStake.amount * 2)} practice coins"
                        } else {
                            "Free friendly match — no practice coins staked."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selectedStake.amount > 0) ArenaGoldBright else ArenaTextMuted
                    )
                    Button(
                        onClick = {
                            viewModel.createRoom(rules, selectedStake.amount) { _ -> }
                        },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("online_create_room_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArenaCrimson,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(imageVector = Icons.Filled.AddCircleOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                state.isBusy -> "Creating…"
                                selectedStake.amount > 0 -> "CREATE ${selectedStake.shortLabel} STAKE ROOM"
                                else -> "CREATE FREE 2P ROOM"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            }
        }

        // Join by Room Code card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = CarbonCard,
            border = BorderStroke(1.dp, CarbonBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "JOIN BY ROOM CODE",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = ArenaTextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { raw ->
                            joinCodeInput = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
                        },
                        placeholder = { Text("e.g. KMP742", color = ArenaTextMuted) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("online_code_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArenaGold,
                            unfocusedBorderColor = CarbonBorderStrong,
                            focusedTextColor = ArenaTextPrimary,
                            unfocusedTextColor = ArenaTextPrimary,
                            cursorColor = ArenaGoldBright
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            viewModel.joinRoom(joinCodeInput, wallet.coinBalance) { room ->
                                onEnterOnlineRoom(room.id, room.hostUid == user.uid, room)
                            }
                        },
                        enabled = !state.isBusy && joinCodeInput.length == 6,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("online_join_code_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArenaGold,
                            contentColor = OnBrass
                        )
                    ) {
                        Text(
                            text = "JOIN",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }
        }

        // Active Games to Resume
        val activeGames = state.myRooms.filter { it.statusEnum == OnlineRoomStatus.PLAYING }
        if (activeGames.isNotEmpty()) {
            Text(
                text = "MY ACTIVE MATCHES",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ArenaGoldBright,
                modifier = Modifier.padding(top = 4.dp)
            )
            activeGames.forEach { room ->
                val opponent = if (room.hostUid == user.uid) room.guestName else room.hostName
                val stakeText = if (room.stakeCoins > 0) " · Pot ${StakeCalculator.formatCoins(room.stakePotCoins)}" else ""
                OnlineRoomRowCard(
                    title = "${room.id} vs ${opponent.ifBlank { "Opponent" }}",
                    subtitle = "Round ${room.roundNumber} · Score ${room.hostWins}-${room.guestWins}$stakeText",
                    buttonLabel = "OPEN",
                    tag = "online_resume_${room.id}",
                    onClick = { onEnterOnlineRoom(room.id, room.hostUid == user.uid, room) }
                )
            }
        }

        // Guest-joined waiting room (waiting for host to start)
        val guestWaiting = state.myRooms.firstOrNull {
            it.hostUid != user.uid && it.statusEnum == OnlineRoomStatus.WAITING
        }
        if (guestWaiting != null) {
            val stakeText = if (guestWaiting.stakeCoins > 0) {
                " · ${StakeCalculator.formatCoins(guestWaiting.stakeCoins)} stake"
            } else ""
            OnlineRoomRowCard(
                title = "Waiting in ${guestWaiting.id}",
                subtitle = "Host: ${guestWaiting.hostName}$stakeText — starting soon",
                buttonLabel = "ENTER",
                tag = "online_enter_waiting_${guestWaiting.id}",
                onClick = { onEnterOnlineRoom(guestWaiting.id, false, guestWaiting) }
            )
        }

        // Open Waiting Tables
        Text(
            text = "OPEN WAITING TABLES",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = ArenaGoldBright,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (state.waitingRooms.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, CarbonBorder)
            ) {
                Text(
                    text = "No open tables right now. Create one above and share your code!",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextSecondary,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            state.waitingRooms.forEach { room ->
                val stakeLabel = if (room.stakeCoins > 0) {
                    " · ${StakeCalculator.formatCoins(room.stakeCoins)} coins (Pot ${StakeCalculator.formatCoins(room.stakePotCoins)})"
                } else {
                    " · Free"
                }
                OnlineRoomRowCard(
                    title = "${room.hostName}'s Table",
                    subtitle = "Code ${room.id}$stakeLabel",
                    buttonLabel = "JOIN",
                    tag = "online_waiting_join_${room.id}",
                    onClick = {
                        viewModel.joinRoom(room.id, wallet.coinBalance) { joined ->
                            onEnterOnlineRoom(joined.id, false, joined)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun OnlinePlayersStrip(
    onlinePlayers: List<OnlinePresence>,
    currentUid: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("online_players_strip"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonCard,
        border = BorderStroke(1.dp, ArenaJade.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(ArenaJade, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.online_players_now),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ArenaJade
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArenaJade.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ArenaJade.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = ArenaJade,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${onlinePlayers.size} ONLINE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ArenaJade
                        )
                    }
                }
            }

            if (onlinePlayers.isEmpty()) {
                Text(
                    text = "Connecting to lobby presence…",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextMuted
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    onlinePlayers.forEach { player ->
                        val isMe = player.uid == currentUid
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isMe) ArenaGold.copy(alpha = 0.16f) else CarbonElevated,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isMe) ArenaGoldBright else CarbonBorderStrong
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(
                                            if (isMe) ArenaGold else ArenaJade.copy(alpha = 0.2f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = player.displayName.firstOrNull()?.uppercase() ?: "P",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isMe) OnBrass else ArenaJade
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isMe) "${player.displayName} (You)" else player.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isMe) ArenaGoldBright else ArenaTextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineLobbyTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    badgeCount: Int,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ArenaCrimson else Color.Transparent
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else ArenaTextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = if (selected) Color.White else ArenaTextSecondary
            )
            if (badgeCount > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .background(
                            if (selected) Color.Black.copy(alpha = 0.28f) else CarbonElevated,
                            CircleShape
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else "$badgeCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) Color.White else ArenaGoldBright
                    )
                }
            }
        }
    }
}

@Composable
private fun LobbyChatCard(
    messages: List<LobbyMessage>,
    currentUid: String,
    chatInput: String,
    isSending: Boolean,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit
) {
    val listState = rememberLazyListState()
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("online_chat_card"),
        shape = RoundedCornerShape(18.dp),
        color = CarbonCard,
        border = BorderStroke(1.dp, CarbonBorderStrong)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Forum,
                        contentDescription = null,
                        tint = ArenaGoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.online_chat_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ArenaGold
                    )
                }
                Text(
                    text = "${messages.size} msgs",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextMuted
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CarbonBg)
                    .border(1.dp, CarbonBorder, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                if (messages.isEmpty()) {
                    Text(
                        text = "No messages yet — say hi or share a room code to start a game!",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isMine = msg.senderUid == currentUid
                            val timeText = remember(msg.createdAtMs) {
                                if (msg.createdAtMs > 0L) timeFormat.format(Date(msg.createdAtMs)) else "now"
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 12.dp,
                                        topEnd = 12.dp,
                                        bottomStart = if (isMine) 12.dp else 4.dp,
                                        bottomEnd = if (isMine) 4.dp else 12.dp
                                    ),
                                    color = if (isMine) ArenaCrimson.copy(alpha = 0.28f) else CarbonElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isMine) ArenaCrimsonBright.copy(alpha = 0.65f) else CarbonBorderStrong
                                    ),
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (isMine) "You" else msg.senderName,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isMine) ArenaGoldBright else ArenaJade
                                            )
                                            Text(
                                                text = timeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ArenaTextMuted
                                            )
                                        }
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ArenaTextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.online_chat_placeholder),
                            color = ArenaTextMuted
                        )
                    },
                    maxLines = 2,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("online_chat_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArenaGold,
                        unfocusedBorderColor = CarbonBorderStrong,
                        focusedTextColor = ArenaTextPrimary,
                        unfocusedTextColor = ArenaTextPrimary,
                        cursorColor = ArenaGoldBright
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = onSend,
                    enabled = chatInput.isNotBlank() && !isSending,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("online_chat_send_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArenaCrimson,
                        contentColor = Color.White
                    )
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineRoomRowCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CarbonCard,
        border = BorderStroke(1.dp, CarbonBorderStrong)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ArenaTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextSecondary
                )
            }
            Button(
                onClick = onClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag(tag),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaCrimson,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }
}
