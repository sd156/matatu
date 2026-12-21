package com.example.online

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.model.GameRuleSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class OnlineLobbyUiState(
    val waitingRooms: List<OnlineRoom> = emptyList(),
    val myRooms: List<OnlineRoom> = emptyList(),
    val onlinePlayers: List<OnlinePresence> = emptyList(),
    val chatMessages: List<LobbyMessage> = emptyList(),
    val activeWaitingCode: String? = null,
    val isBusy: Boolean = false,
    val isSendingChat: Boolean = false,
    val statusMessage: String = "",
    val errorMessage: String? = null
)

class OnlineLobbyViewModel(
    application: Application,
    private val currentUid: String,
    private val displayName: String
) : AndroidViewModel(application) {

    private val repo = OnlineMatchRepository(application)
    private val chatRepo = OnlineChatRepository(application)
    private var presenceJob: Job? = null

    private val _uiState = MutableStateFlow(OnlineLobbyUiState())
    val uiState: StateFlow<OnlineLobbyUiState> = _uiState.asStateFlow()

    init {
        // Start low-data presence heartbeat loop (every 60s)
        presenceJob = viewModelScope.launch {
            while (isActive) {
                runCatching { chatRepo.updatePresence(currentUid, displayName) }
                delay(60_000L)
            }
        }

        viewModelScope.launch {
            repo.observeWaitingRooms().collect { rooms ->
                _uiState.update { it.copy(waitingRooms = rooms.filter { r -> r.hostUid != currentUid }) }
            }
        }
        viewModelScope.launch {
            repo.observeMyRooms(currentUid).collect { rooms ->
                _uiState.update { current ->
                    val autoCode = current.activeWaitingCode
                        ?.takeIf { code -> rooms.any { it.id == code } }
                        ?: rooms.firstOrNull { it.hostUid == currentUid && it.statusEnum == OnlineRoomStatus.WAITING }?.id
                    current.copy(myRooms = rooms, activeWaitingCode = autoCode)
                }
            }
        }
        viewModelScope.launch {
            chatRepo.observeOnlinePlayers(currentUid).collect { players ->
                _uiState.update { it.copy(onlinePlayers = players) }
            }
        }
        viewModelScope.launch {
            chatRepo.observeLobbyChat().collect { msgs ->
                _uiState.update { it.copy(chatMessages = msgs) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        presenceJob?.cancel()
    }

    suspend fun removePresenceBeforeSignOut() {
        presenceJob?.cancel()
        runCatching { chatRepo.removePresence(currentUid) }
    }

    fun sendChat(text: String, onSent: () -> Unit = {}) {
        val clean = text.trim()
        if (clean.isEmpty() || _uiState.value.isSendingChat) return
        _uiState.update { it.copy(isSendingChat = true, errorMessage = null) }
        viewModelScope.launch {
            val result = chatRepo.sendLobbyMessage(currentUid, displayName, clean)
            result.onSuccess {
                _uiState.update { it.copy(isSendingChat = false) }
                onSent()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSendingChat = false,
                        errorMessage = err.localizedMessage ?: "Could not send message."
                    )
                }
            }
        }
    }

    fun createRoom(rules: GameRuleSettings, stakeCoins: Int = 0, onCreated: (String) -> Unit) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Creating online table…") }
        viewModelScope.launch {
            val result = repo.createWaitingRoom(displayName, rules, stakeCoins)
            result.onSuccess { code ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        activeWaitingCode = code,
                        statusMessage = "Share code $code with your opponent!"
                    )
                }
                onCreated(code)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = err.localizedMessage ?: "Could not create room."
                    )
                }
            }
        }
    }

    fun joinRoom(rawCode: String, currentBalance: Int = Int.MAX_VALUE, onJoined: (OnlineRoom) -> Unit) {
        if (_uiState.value.isBusy) return
        val code = rawCode.trim().uppercase()
        _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Joining $code…") }
        viewModelScope.launch {
            val result = repo.joinRoom(code, displayName, currentBalance)
            result.onSuccess { room ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Joined room ${room.id}!"
                    )
                }
                onJoined(room)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = err.localizedMessage ?: "Could not join room $code."
                    )
                }
            }
        }
    }

    fun leaveOrCloseRoom(room: OnlineRoom) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repo.closeOrLeaveRoom(room.id, room)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        activeWaitingCode = if (it.activeWaitingCode == room.id) null else it.activeWaitingCode,
                        statusMessage = "Closed room ${room.id}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Could not close room.")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    class Factory(
        private val application: Application,
        private val uid: String,
        private val displayName: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnlineLobbyViewModel(application, uid, displayName) as T
        }
    }
}
