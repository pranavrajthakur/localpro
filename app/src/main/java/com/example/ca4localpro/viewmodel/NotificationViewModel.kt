package com.example.ca4localpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ca4localpro.data.repository.NotificationItem
import com.example.ca4localpro.data.repository.NotificationPreferences
import com.example.ca4localpro.data.repository.NotificationRepository
import com.example.ca4localpro.di.Injection
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class NotificationUiState {
    object Loading : NotificationUiState()
    data class Success(val notifications: List<NotificationItem>) : NotificationUiState()
    data class Empty(val message: String = "No in-app notifications.") : NotificationUiState()
    data class Error(val message: String) : NotificationUiState()
}

class NotificationViewModel @JvmOverloads constructor(
    private val notificationRepository: NotificationRepository = Injection.provideNotificationRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<NotificationUiState>(NotificationUiState.Loading)
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private val _preferences = MutableStateFlow(NotificationPreferences(userId = ""))
    val preferences: StateFlow<NotificationPreferences> = _preferences.asStateFlow()

    fun loadNotifications(userId: String) {
        viewModelScope.launch {
            _uiState.value = NotificationUiState.Loading
            val result = notificationRepository.getNotifications(userId)
            result.onSuccess { list ->
                if (list.isEmpty()) {
                    _uiState.value = NotificationUiState.Empty()
                } else {
                    _uiState.value = NotificationUiState.Success(list)
                }
            }.onFailure { e ->
                _uiState.value = NotificationUiState.Error(e.message ?: "Failed to load notifications.")
            }
        }
    }

    fun markAsRead(notificationId: String, userId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId)
            loadNotifications(userId)
        }
    }

    fun markAllAsRead(userId: String) {
        viewModelScope.launch {
            notificationRepository.markAllAsRead(userId)
            loadNotifications(userId)
        }
    }

    fun loadPreferences(userId: String) {
        viewModelScope.launch {
            val result = notificationRepository.getNotificationPreferences(userId)
            result.onSuccess { prefs ->
                _preferences.value = prefs
            }
        }
    }

    fun updatePreferences(userId: String, prefs: NotificationPreferences) {
        viewModelScope.launch {
            val result = notificationRepository.updateNotificationPreferences(userId, prefs)
            result.onSuccess { updated ->
                _preferences.value = updated
            }
        }
    }

    fun registerFcmToken(userId: String) {
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val token = task.result
                    viewModelScope.launch {
                        notificationRepository.registerDeviceToken(userId, token)
                    }
                }
            }
        } catch (e: Exception) {
            // Unconfigured google-services.json fallback
        }
    }
}
