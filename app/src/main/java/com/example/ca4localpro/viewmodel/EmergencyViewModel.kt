package com.example.ca4localpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ca4localpro.data.repository.EmergencyRepository
import com.example.ca4localpro.data.repository.EmergencyRequest
import com.example.ca4localpro.data.repository.EmergencyStatus
import com.example.ca4localpro.di.Injection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class EmergencyUiState {
    object Idle : EmergencyUiState()
    object Submitting : EmergencyUiState()
    data class Success(val request: EmergencyRequest) : EmergencyUiState()
    data class Error(val message: String) : EmergencyUiState()
}

class EmergencyViewModel @JvmOverloads constructor(
    private val emergencyRepository: EmergencyRepository = Injection.provideEmergencyRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<EmergencyUiState>(EmergencyUiState.Idle)
    val uiState: StateFlow<EmergencyUiState> = _uiState.asStateFlow()

    private val _requestsList = MutableStateFlow<List<EmergencyRequest>>(emptyList())
    val requestsList: StateFlow<List<EmergencyRequest>> = _requestsList.asStateFlow()

    fun createEmergencyRequest(
        customerId: String,
        customerName: String,
        customerPhone: String,
        categoryId: String,
        categoryTitle: String,
        problemDescription: String,
        serviceAddress: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        if (problemDescription.isBlank()) {
            _uiState.value = EmergencyUiState.Error("Please describe the emergency issue.")
            return
        }
        if (serviceAddress.isBlank()) {
            _uiState.value = EmergencyUiState.Error("Please provide a service address.")
            return
        }
        if (customerPhone.isBlank()) {
            _uiState.value = EmergencyUiState.Error("Please provide a contact phone number.")
            return
        }

        viewModelScope.launch {
            _uiState.value = EmergencyUiState.Submitting
            val result = emergencyRepository.createEmergencyRequest(
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                categoryId = categoryId,
                categoryTitle = categoryTitle,
                problemDescription = problemDescription,
                serviceAddress = serviceAddress,
                latitude = latitude,
                longitude = longitude
            )
            result.onSuccess { req ->
                _uiState.value = EmergencyUiState.Success(req)
                loadCustomerEmergencyRequests(customerId)
            }.onFailure { e ->
                _uiState.value = EmergencyUiState.Error(e.message ?: "Failed to submit emergency request.")
            }
        }
    }

    fun loadCustomerEmergencyRequests(customerId: String) {
        viewModelScope.launch {
            val result = emergencyRepository.getCustomerEmergencyRequests(customerId)
            result.onSuccess { list ->
                _requestsList.value = list
            }
        }
    }

    fun loadAvailableEmergencyRequests(categoryId: String? = null) {
        viewModelScope.launch {
            val result = emergencyRepository.getAvailableEmergencyRequests(categoryId)
            result.onSuccess { list ->
                _requestsList.value = list
            }
        }
    }

    fun acceptEmergencyRequest(
        requestId: String,
        providerId: String,
        providerName: String,
        providerPhone: String
    ) {
        viewModelScope.launch {
            val result = emergencyRepository.acceptEmergencyRequest(
                requestId = requestId,
                providerId = providerId,
                providerName = providerName,
                providerPhone = providerPhone
            )
            result.onSuccess {
                loadAvailableEmergencyRequests()
            }
        }
    }

    fun updateStatus(requestId: String, newStatus: EmergencyStatus) {
        viewModelScope.launch {
            emergencyRepository.updateEmergencyStatus(requestId, newStatus)
            loadAvailableEmergencyRequests()
        }
    }

    fun cancelEmergencyRequest(requestId: String, customerId: String = "") {
        viewModelScope.launch {
            emergencyRepository.cancelEmergencyRequest(requestId)
            if (customerId.isNotBlank()) loadCustomerEmergencyRequests(customerId)
        }
    }

    fun resetState() {
        _uiState.value = EmergencyUiState.Idle
    }
}
