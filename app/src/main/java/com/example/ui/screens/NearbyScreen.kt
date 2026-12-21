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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.nearby.DiscoveredNearbyTable
import com.example.nearby.NearbyLinkStatus
import com.example.nearby.NearbySessionState
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.FeltBorder
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltPrimary
import com.example.ui.theme.FeltSurface
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeWin
import com.example.ui.theme.OnBrass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun NearbyScreen(
    session: NearbySessionState,
    onStartPassAndPlay: (List<String>) -> Unit,
    onHostTable: (String) -> Unit,
    onScanTables: () -> Unit,
    onJoinTable: (hostIp: String, port: Int, pin: String, guestName: String) -> Unit,
    onStartNearbyMatch: () -> Unit,
    onStopNearby: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        onStopNearby()
        onBack()
    }

    var passCount by remember { mutableIntStateOf(2) }
    var p1Name by remember { mutableStateOf("Player 1") }
    var p2Name by remember { mutableStateOf("Player 2") }
    var p3Name by remember { mutableStateOf("Player 3") }
    var p4Name by remember { mutableStateOf("Player 4") }

    var myWifiName by remember { mutableStateOf("You") }
    var selectedTable by remember { mutableStateOf<DiscoveredNearbyTable?>(null) }
    var manualIp by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("") }
    var joinPin by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BrassGoldBright,
        unfocusedBorderColor = FeltBorder,
        focusedLabelColor = BrassGoldBright,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = BrassGoldBright,
        focusedContainerColor = FeltDeep.copy(alpha = 0.65f),
        unfocusedContainerColor = FeltDeep.copy(alpha = 0.5f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FeltDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onStopNearby()
                        onBack()
                    },
                    modifier = Modifier.testTag("nearby_back_button")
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
                        text = stringResource(R.string.nearby_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.nearby_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 1: Pass & Play (Fastest — One Phone!)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = FeltPrimary,
                    border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(BrassGold.copy(alpha = 0.18f), CircleShape)
                                        .border(1.dp, BrassGoldBright, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhoneAndroid,
                                        contentDescription = null,
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.pass_play_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = BrassGoldBright
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = JadeContainer,
                                border = BorderStroke(1.dp, JadeWin.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "FASTEST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JadeWin,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.pass_play_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        // Player count chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(2, 3, 4).forEach { count ->
                                val selected = passCount == count
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { passCount = count }
                                        .testTag("pass_play_count_$count"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) BrassGold else FeltSurface,
                                    border = BorderStroke(
                                        width = if (selected) 0.dp else 1.dp,
                                        color = if (selected) Color.Transparent else FeltBorder
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$count Players",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) OnBrass else TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Compact player name inputs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = p1Name,
                                onValueChange = { p1Name = it.take(16) },
                                label = { Text("Seat 1") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pass_name_1")
                            )
                            OutlinedTextField(
                                value = p2Name,
                                onValueChange = { p2Name = it.take(16) },
                                label = { Text("Seat 2") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pass_name_2")
                            )
                        }

                        if (passCount >= 3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = p3Name,
                                    onValueChange = { p3Name = it.take(16) },
                                    label = { Text("Seat 3") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                if (passCount == 4) {
                                    OutlinedTextField(
                                        value = p4Name,
                                        onValueChange = { p4Name = it.take(16) },
                                        label = { Text("Seat 4") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val names = listOf(p1Name, p2Name, p3Name, p4Name).take(passCount)
                                onStartPassAndPlay(names)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("start_pass_play_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassGold,
                                contentColor = OnBrass
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.pass_play_start),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // Card 2: 2 Phones · Local Wi-Fi / Hotspot
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = FeltPrimary,
                    border = BorderStroke(1.dp, FeltBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(FeltSurface, CircleShape)
                                    .border(1.dp, BrassGold.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Wifi,
                                    contentDescription = null,
                                    tint = BrassGoldBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.nearby_wifi_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }

                        Text(
                            text = stringResource(R.string.nearby_wifi_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        OutlinedTextField(
                            value = myWifiName,
                            onValueChange = { myWifiName = it.take(16) },
                            label = { Text("Your table name") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wifi_player_name_input")
                        )

                        session.errorMessage?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CrimsonAlert.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFFB4B4),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }

                        when (session.status) {
                            NearbyLinkStatus.HOSTING -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = FeltDeep.copy(alpha = 0.85f),
                                    border = BorderStroke(1.2.dp, BrassGold)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "TABLE PIN",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrassGoldBright
                                        )
                                        Text(
                                            text = session.joinPin,
                                            style = MaterialTheme.typography.displayMedium.copy(
                                                letterSpacing = 6.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = TextPrimary
                                        )
                                        if (session.hostIp.isNotEmpty()) {
                                            Text(
                                                text = "IP ${session.hostIp} · Port ${session.hostPort}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = BrassGoldBright
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Waiting for your friend to join…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = onStopNearby,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("cancel_host_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, FeltBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                                ) {
                                    Text("Cancel Hosting")
                                }
                            }

                            NearbyLinkStatus.CONNECTED -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = JadeContainer,
                                    border = BorderStroke(1.2.dp, JadeWin)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = JadeWin,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = "Connected: ${session.hostName} vs ${session.guestName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                        if (session.isHost) {
                                            Button(
                                                onClick = onStartNearbyMatch,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("start_nearby_match_button"),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = BrassGold,
                                                    contentColor = OnBrass
                                                )
                                            ) {
                                                Text(
                                                    text = "Deal Nearby Match",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "Waiting for ${session.hostName} to deal…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            NearbyLinkStatus.CONNECTING -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = BrassGoldBright
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Joining table…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }

                            else -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onHostTable(myWifiName) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("host_nearby_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = FeltSurface,
                                            contentColor = BrassGoldBright
                                        ),
                                        border = BorderStroke(1.2.dp, BrassGold.copy(alpha = 0.7f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Groups,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.nearby_host_button),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            selectedTable = null
                                            onScanTables()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("scan_nearby_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BrassGold,
                                            contentColor = OnBrass
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Radar,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Find",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }

                                if (session.status == NearbyLinkStatus.SCANNING) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = BrassGoldBright
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (session.discoveredTables.isEmpty()) {
                                                "Scanning local Wi-Fi / Hotspot…"
                                            } else {
                                                "Found ${session.discoveredTables.size} table(s) nearby"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                session.discoveredTables.forEach { table ->
                                    val isChosen = selectedTable == table
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedTable = table }
                                            .testTag("discovered_table_${table.port}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isChosen) JadeContainer else FeltSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isChosen) JadeWin else FeltBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "${table.displayName}'s Table",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary
                                                )
                                                Text(
                                                    text = "${table.hostAddress}:${table.port}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                            Text(
                                                text = if (isChosen) "Selected" else "Tap",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isChosen) JadeWin else BrassGoldBright
                                            )
                                        }
                                    }
                                }

                                selectedTable?.let { target ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = joinPin,
                                            onValueChange = { joinPin = it.filter(Char::isDigit).take(4) },
                                            label = { Text("4-digit PIN") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            colors = fieldColors,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("join_pin_input")
                                        )
                                        Button(
                                            onClick = {
                                                onJoinTable(target.hostAddress, target.port, joinPin, myWifiName)
                                            },
                                            modifier = Modifier
                                                .height(54.dp)
                                                .testTag("confirm_join_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = BrassGold,
                                                contentColor = OnBrass
                                            )
                                        ) {
                                            Text(stringResource(R.string.nearby_join_button))
                                        }
                                    }
                                }

                                HorizontalDivider(color = FeltBorder.copy(alpha = 0.45f))

                                OutlinedButton(
                                    onClick = { showManual = !showManual },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("toggle_manual_join_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, FeltBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                                ) {
                                    Text(if (showManual) "Hide Manual IP Join" else "Enter Host IP & PIN Manually")
                                }

                                if (showManual) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = manualIp,
                                                onValueChange = { manualIp = it.take(15) },
                                                label = { Text("Host IP") },
                                                placeholder = { Text("192.168.43.1") },
                                                singleLine = true,
                                                colors = fieldColors,
                                                modifier = Modifier
                                                    .weight(1.4f)
                                                    .testTag("manual_ip_input")
                                            )
                                            OutlinedTextField(
                                                value = manualPort,
                                                onValueChange = { manualPort = it.filter(Char::isDigit).take(5) },
                                                label = { Text("Port") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                colors = fieldColors,
                                                modifier = Modifier
                                                    .weight(0.8f)
                                                    .testTag("manual_port_input")
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = joinPin,
                                                onValueChange = { joinPin = it.filter(Char::isDigit).take(4) },
                                                label = { Text("PIN") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                colors = fieldColors,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(
                                                onClick = {
                                                    val portInt = manualPort.toIntOrNull() ?: 0
                                                    onJoinTable(manualIp, portInt, joinPin, myWifiName)
                                                },
                                                modifier = Modifier
                                                    .height(54.dp)
                                                    .testTag("manual_join_submit_button"),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = BrassGold,
                                                    contentColor = OnBrass
                                                )
                                            ) {
                                                Text(stringResource(R.string.nearby_join_button))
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
    }
}
