package com.example.service

import com.example.data.model.BroadcastState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-scoped state holder keeping MockLocationService and MainViewModel synchronized
 * even when the user triggers Stop directly from the persistent foreground notification.
 */
object MockLocationStateHolder {
    private val _broadcastState = MutableStateFlow<BroadcastState>(BroadcastState.Idle)
    val broadcastState: StateFlow<BroadcastState> = _broadcastState.asStateFlow()

    private val _mockSetupRequiredEvent = MutableStateFlow(false)
    val mockSetupRequiredEvent: StateFlow<Boolean> = _mockSetupRequiredEvent.asStateFlow()

    private val _lastErrorMessage = MutableStateFlow<String?>(null)
    val lastErrorMessage: StateFlow<String?> = _lastErrorMessage.asStateFlow()

    fun updateState(state: BroadcastState) {
        _broadcastState.value = state
    }

    fun signalMockSetupRequired(message: String) {
        _lastErrorMessage.value = message
        _mockSetupRequiredEvent.value = true
    }

    fun consumeMockSetupRequired() {
        _mockSetupRequiredEvent.value = false
    }

    fun clearError() {
        _lastErrorMessage.value = null
    }
}
