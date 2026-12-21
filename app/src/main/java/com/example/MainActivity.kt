package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NearbyScreen
import com.example.ui.screens.OnlineScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkinsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.MatatuTheme
import com.example.viewmodel.HapticCue
import com.example.viewmodel.MatatuViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MatatuTheme {
                val viewModel: MatatuViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
                val nearbySession by viewModel.nearbySession.collectAsStateWithLifecycle()
                val haptic = LocalHapticFeedback.current

                LaunchedEffect(Unit) {
                    viewModel.haptics.collect { cue ->
                        when (cue) {
                            HapticCue.CARD_TAP,
                            HapticCue.CARD_PLAY -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            HapticCue.POWER_ACTION,
                            HapticCue.PENALTY,
                            HapticCue.VICTORY,
                            HapticCue.DEFEAT,
                            HapticCue.INVALID -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                }

                when (uiState.screen) {
                    AppScreen.HOME -> HomeScreen(
                        uiState = uiState,
                        onSelectPlayerCount = viewModel::selectPlayerCount,
                        onSelectStake = viewModel::selectStake,
                        onStartNewMatch = { viewModel.startNewMatch() },
                        onResumeMatch = viewModel::resumeMatch,
                        onOpenNearby = { viewModel.openScreen(AppScreen.NEARBY) },
                        onOpenOnline = { viewModel.openScreen(AppScreen.ONLINE) },
                        onOpenWallet = { viewModel.openScreen(AppScreen.WALLET) },
                        onOpenSkins = { viewModel.openScreen(AppScreen.SKINS) },
                        onOpenRules = { viewModel.openScreen(AppScreen.RULES) },
                        onOpenSettings = { viewModel.openScreen(AppScreen.SETTINGS) },
                        onOpenProfile = { viewModel.openScreen(AppScreen.PROFILE) },
                        onTellJoke = viewModel::tellRandomJoke
                    )

                    AppScreen.GAME -> GameScreen(
                        uiState = uiState,
                        voiceState = voiceState,
                        onCardTap = viewModel::onHumanCardTap,
                        onDrawTap = viewModel::onHumanDrawTap,
                        onPassTap = viewModel::onHumanPassTurn,
                        onSortToggle = viewModel::toggleSortMode,
                        onSuitPicked = viewModel::onSuitPicked,
                        onCancelSuitPicker = viewModel::cancelSuitPicker,
                        onCutDecision = viewModel::onCutDecision,
                        onNextRound = viewModel::startNextRound,
                        onBackPressed = viewModel::navigateBack,
                        onDismissLeave = viewModel::dismissLeaveConfirm,
                        onConfirmLeave = viewModel::returnToHome,
                        onToggleQuickRules = viewModel::toggleQuickRulesSheet,
                        onToggleSound = viewModel::toggleSound,
                        onOpenSkins = { viewModel.openScreen(AppScreen.SKINS) },
                        onOpenSettings = { viewModel.openScreen(AppScreen.SETTINGS) },
                        onRevealHandoff = viewModel::revealPassHandoff,
                        onSendVoice = viewModel::sendTableVoiceClip,
                        onSendChatText = viewModel::sendTableTextMessage,
                        onPlayVoice = viewModel::playOrStopVoice,
                        onToggleAutoPlayVoice = viewModel::toggleAutoPlayVoice,
                        onConversationOpenChange = viewModel::setConversationPopupOpen,
                        onVoicePermissionDenied = viewModel::onVoicePermissionDenied
                    )

                    AppScreen.SKINS -> SkinsScreen(
                        rules = uiState.rules,
                        onSelectSkin = viewModel::selectSkin,
                        onSelectTableTheme = viewModel::selectTableTheme,
                        onSelectTableFrame = viewModel::selectTableFrame,
                        onToggleSound = viewModel::toggleSound,
                        onSelectSoundPack = viewModel::selectSoundPack,
                        onPreviewSound = viewModel::previewSoundPack,
                        onPreviewShuffle = viewModel::previewDeckShuffle,
                        onBack = viewModel::navigateBack
                    )

                    AppScreen.RULES -> RulesScreen(
                        rules = uiState.rules,
                        onCustomizeRules = { viewModel.openScreen(AppScreen.SETTINGS) },
                        onBack = viewModel::navigateBack
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        rules = uiState.rules,
                        loungeJoke = uiState.loungeJoke,
                        onApplyPreset = viewModel::applyPreset,
                        onTogglePickTwo = viewModel::togglePickTwo,
                        onTogglePickThree = viewModel::togglePickThree,
                        onToggleStacking = viewModel::toggleStacking,
                        onToggleSkipCards = viewModel::toggleSkipCards,
                        onToggleWildAce = viewModel::toggleWildAce,
                        onToggleAceSpadesShield = viewModel::toggleAceSpadesShield,
                        onToggleCutterSeven = viewModel::toggleCutterSeven,
                        onToggleJokers = viewModel::toggleJokers,
                        onSelectJokerPower = viewModel::setJokerPower,
                        onToggleTableJokes = viewModel::toggleTableJokes,
                        onTellRandomJoke = viewModel::tellRandomJoke,
                        onToggleHaptics = viewModel::toggleHaptics,
                        onSelectCutThreshold = viewModel::setCutThreshold,
                        onSelectDifficulty = viewModel::setDifficulty,
                        onResetStats = viewModel::resetStats,
                        onBack = viewModel::navigateBack
                    )

                    AppScreen.WALLET -> WalletScreen(
                        wallet = uiState.wallet,
                        rules = uiState.rules,
                        onSelectStake = viewModel::selectStake,
                        onClaimDailyBonus = viewModel::claimDailyBonus,
                        onClaimEmergencyRefill = viewModel::claimEmergencyRefill,
                        onDepositToSavings = viewModel::depositToSavings,
                        onWithdrawFromSavings = viewModel::withdrawFromSavings,
                        onBack = viewModel::navigateBack
                    )

                    AppScreen.PROFILE -> ProfileScreen(
                        currentName = uiState.rules.playerName,
                        currentAvatarId = uiState.rules.avatarId,
                        onSave = { name, avatarId ->
                            viewModel.saveProfile(name, avatarId)
                            viewModel.navigateBack()
                        },
                        onBack = viewModel::navigateBack
                    )

                    AppScreen.NEARBY -> NearbyScreen(
                        session = nearbySession,
                        onStartPassAndPlay = viewModel::startPassAndPlayMatch,
                        onHostTable = viewModel::hostNearbyTable,
                        onScanTables = viewModel::scanNearbyTables,
                        onJoinTable = viewModel::joinNearbyTable,
                        onStartNearbyMatch = viewModel::startNearbyMatch,
                        onStopNearby = viewModel::stopNearby,
                        onBack = viewModel::navigateBack
                    )

                    AppScreen.ONLINE -> OnlineScreen(
                        rules = uiState.rules,
                        wallet = uiState.wallet,
                        onSelectStake = viewModel::selectStake,
                        onOpenWallet = { viewModel.openScreen(AppScreen.WALLET) },
                        onEnterOnlineRoom = viewModel::enterOnlineRoom,
                        onBack = viewModel::navigateBack
                    )
                }
            }
        }
    }
}
