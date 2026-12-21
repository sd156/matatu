package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.online.TableChatMessage
import com.example.online.TableVoiceRecorder
import com.example.online.TableVoiceRepository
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
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay

private val QUICK_TABLE_REACTIONS = listOf(
    "Sawa!",
    "Play fast!",
    "Eeeh!",
    "Matatu!",
    "Nice cut!",
    "GG!"
)

data class TableVoiceUiState(
    val messages: List<TableChatMessage> = emptyList(),
    val unreadCount: Int = 0,
    val playingId: String? = null,
    val isSending: Boolean = false,
    val autoPlayEnabled: Boolean = true,
    val latestIncomingPop: TableChatMessage? = null,
    val canChat: Boolean = false,
    val currentUid: String = ""
)

@Composable
fun rememberTableVoiceController(
    isSending: Boolean,
    onSendVoice: (audioBase64: String, durationMs: Int) -> Unit,
    onPermissionDenied: () -> Unit
): TableVoiceController {
    val context = LocalContext.current
    val recorder = remember(context) { TableVoiceRecorder(context.applicationContext) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recorder.startRecording()) {
                isRecording = true
                recordSeconds = 0
            }
        } else {
            onPermissionDenied()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording && recordSeconds < (TableVoiceRepository.MAX_DURATION_MS / 1000)) {
                delay(1000L)
                if (isRecording) {
                    recordSeconds += 1
                }
            }
            if (isRecording) {
                val clip = recorder.stopAndEncode()
                isRecording = false
                if (clip != null) {
                    onSendVoice(clip.audioBase64, clip.durationMs)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopAndDiscard()
        }
    }

    return remember(isRecording, recordSeconds, isSending) {
        TableVoiceController(
            isRecording = isRecording,
            recordSeconds = recordSeconds,
            onToggleRecord = {
                if (isSending) return@TableVoiceController
                if (isRecording) {
                    val clip = recorder.stopAndEncode()
                    isRecording = false
                    if (clip != null) {
                        onSendVoice(clip.audioBase64, clip.durationMs)
                    }
                } else {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        if (recorder.startRecording()) {
                            isRecording = true
                            recordSeconds = 0
                        }
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            },
            onCancelRecord = {
                recorder.stopAndDiscard()
                isRecording = false
                recordSeconds = 0
            }
        )
    }
}

class TableVoiceController(
    val isRecording: Boolean,
    val recordSeconds: Int,
    val onToggleRecord: () -> Unit,
    val onCancelRecord: () -> Unit
)

@Composable
fun FloatingTableVoiceControls(
    voiceState: TableVoiceUiState,
    controller: TableVoiceController,
    onOpenConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Cancel button while recording
        AnimatedVisibility(visible = controller.isRecording) {
            Surface(
                shape = CircleShape,
                color = FeltDeep.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, FeltBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = controller.onCancelRecord)
                    .testTag("table_voice_cancel_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_voice_cancel),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Live recording pill OR Conversation button
        if (controller.isRecording) {
            Surface(
                shape = RoundedCornerShape(50),
                color = CrimsonAlert.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, IvoryCream.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = IvoryCream,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format("0:%02d / 0:15", controller.recordSeconds),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCream
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = FeltDeep.copy(alpha = 0.88f),
                border = BorderStroke(
                    1.dp,
                    if (voiceState.unreadCount > 0) BrassGoldBright else BrassGold.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenConversation)
                    .testTag("table_chat_open_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Forum,
                        contentDescription = stringResource(R.string.cd_voice_chat_open),
                        tint = if (voiceState.unreadCount > 0) BrassGoldBright else TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    if (voiceState.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .background(BrassGold, CircleShape)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${voiceState.unreadCount.coerceAtMost(9)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OnBrass
                            )
                        }
                    }
                }
            }
        }

        // Primary Tap-to-Voice Mic button (48.dp touch target)
        Surface(
            shape = CircleShape,
            color = if (controller.isRecording) CrimsonAlert else BrassGold,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (controller.isRecording) IvoryCream else BrassGoldBright
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(48.dp)
                .scale(if (controller.isRecording) pulseScale else 1f)
                .clip(CircleShape)
                .clickable(enabled = voiceState.canChat && !voiceState.isSending, onClick = controller.onToggleRecord)
                .testTag("table_voice_mic_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (controller.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = stringResource(
                        if (controller.isRecording) R.string.cd_voice_stop_send else R.string.cd_voice_record
                    ),
                    tint = if (controller.isRecording) IvoryCream else OnBrass,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun IncomingVoicePopBubble(
    message: TableChatMessage?,
    isPlaying: Boolean,
    onPlayTap: (TableChatMessage) -> Unit,
    onOpenConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f) + slideInVertically { -it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        if (message != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = FeltPrimary.copy(alpha = 0.96f),
                border = BorderStroke(1.3.dp, if (message.isVoice) JadeWin else BrassGoldBright),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        if (message.isVoice) onPlayTap(message) else onOpenConversation()
                    }
                    .testTag("incoming_voice_pop")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.isVoice) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(JadeWin, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.cd_voice_stop else R.string.cd_voice_play
                                ),
                                tint = FeltDeep,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = message.senderName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = JadeWin,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Voice · ${formatVoiceDuration(message.durationMs)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = message.senderName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BrassGoldBright
                            )
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TableConversationPopupDialog(
    voiceState: TableVoiceUiState,
    controller: TableVoiceController,
    onPlayVoice: (TableChatMessage) -> Unit,
    onSendText: (String) -> Unit,
    onToggleAutoPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(voiceState.messages.size) {
        if (voiceState.messages.isNotEmpty()) {
            listState.animateScrollToItem(voiceState.messages.lastIndex)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = 460.dp)
                .testTag("table_conversation_popup"),
            shape = RoundedCornerShape(24.dp),
            color = FeltPrimary,
            border = BorderStroke(1.5.dp, BrassGoldBright.copy(alpha = 0.78f)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.voice_chat_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.voice_autoplay_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = voiceState.autoPlayEnabled,
                            onCheckedChange = { onToggleAutoPlay() },
                            modifier = Modifier.scale(0.75f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = FeltDeep,
                                checkedTrackColor = JadeWin
                            )
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close conversation",
                                tint = TextSecondary
                            )
                        }
                    }
                }

                // Quick reaction chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_TABLE_REACTIONS.forEach { reaction ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = FeltSurface,
                            border = BorderStroke(1.dp, FeltBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = voiceState.canChat && !voiceState.isSending) {
                                    onSendText(reaction)
                                }
                        ) {
                            Text(
                                text = reaction,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BrassGoldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Messages & voice notes timeline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 96.dp, max = 220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(FeltDeep.copy(alpha = 0.78f))
                        .border(1.dp, FeltBorder, RoundedCornerShape(16.dp))
                        .padding(10.dp)
                ) {
                    if (voiceState.messages.isEmpty()) {
                        Text(
                            text = if (voiceState.canChat) {
                                stringResource(R.string.voice_tap_to_talk)
                            } else {
                                "Waiting for your opponent to join the table…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(voiceState.messages, key = { it.id }) { msg ->
                                val isMine = msg.senderUid == voiceState.currentUid
                                val isPlaying = voiceState.playingId == msg.id
                                TableChatBubbleRow(
                                    message = msg,
                                    isMine = isMine,
                                    isPlaying = isPlaying,
                                    onPlayTap = { onPlayVoice(msg) }
                                )
                            }
                        }
                    }
                }

                // Composer: Tap-to-Voice mic + text input + Send
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (controller.isRecording) CrimsonAlert else BrassGold,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                enabled = voiceState.canChat && !voiceState.isSending,
                                onClick = controller.onToggleRecord
                            )
                            .testTag("popup_voice_mic_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (controller.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = stringResource(
                                    if (controller.isRecording) R.string.cd_voice_stop_send else R.string.cd_voice_record
                                ),
                                tint = if (controller.isRecording) IvoryCream else OnBrass,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (controller.isRecording) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = CrimsonAlert.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, CrimsonAlert)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${stringResource(R.string.voice_recording)} (0:${String.format("%02d", controller.recordSeconds)})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCream
                                )
                                IconButton(onClick = controller.onCancelRecord) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_voice_cancel),
                                        tint = IvoryCream
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it.take(200) },
                            placeholder = {
                                Text(
                                    stringResource(R.string.voice_chat_placeholder),
                                    color = TextTertiary,
                                    fontSize = 13.sp
                                )
                            },
                            singleLine = true,
                            enabled = voiceState.canChat,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("popup_chat_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrassGoldBright,
                                unfocusedBorderColor = FeltBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = BrassGoldBright
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (inputText.isNotBlank() && voiceState.canChat && !voiceState.isSending) JadeWin else FeltSurface,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    enabled = inputText.isNotBlank() && voiceState.canChat && !voiceState.isSending
                                ) {
                                    val msg = inputText
                                    inputText = ""
                                    onSendText(msg)
                                }
                                .testTag("popup_chat_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.cd_send_message),
                                    tint = if (inputText.isNotBlank() && voiceState.canChat) FeltDeep else TextTertiary,
                                    modifier = Modifier.size(20.dp)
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
private fun TableChatBubbleRow(
    message: TableChatMessage,
    isMine: Boolean,
    isPlaying: Boolean,
    onPlayTap: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isMine) BrassGold.copy(alpha = 0.22f) else FeltSurface,
            border = BorderStroke(
                1.dp,
                when {
                    isPlaying -> JadeWin
                    isMine -> BrassGold.copy(alpha = 0.6f)
                    else -> FeltBorder
                }
            ),
            modifier = Modifier
                .widthIn(max = 260.dp)
                .then(if (message.isVoice) Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onPlayTap) else Modifier)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text(
                    text = if (isMine) "You" else message.senderName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isMine) BrassGoldBright else JadeWin
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (message.isVoice) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(if (isPlaying) JadeWin else BrassGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.cd_voice_stop else R.string.cd_voice_play
                                ),
                                tint = FeltDeep,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = if (isPlaying) JadeWin else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatVoiceDuration(message.durationMs),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

private fun formatVoiceDuration(durationMs: Int): String {
    val secs = ((durationMs + 500) / 1000).coerceAtLeast(1)
    return "0:${String.format("%02d", secs)}"
}
