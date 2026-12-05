package com.example.ca4localpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ca4localpro.data.repository.*
import com.example.ca4localpro.di.Injection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class QuoteUiState {
    object Idle : QuoteUiState()
    object Submitting : QuoteUiState()
    data class Success(val request: QuoteRequest) : QuoteUiState()
    data class Error(val message: String) : QuoteUiState()
}

class QuoteViewModel @JvmOverloads constructor(
    private val quoteRepository: QuoteRepository = Injection.provideQuoteRepository(),
    private val bookingRepository: BookingRepository = Injection.provideBookingRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<QuoteUiState>(QuoteUiState.Idle)
    val uiState: StateFlow<QuoteUiState> = _uiState.asStateFlow()

    private val _customerQuoteRequests = MutableStateFlow<List<QuoteRequest>>(emptyList())
    val customerQuoteRequests: StateFlow<List<QuoteRequest>> = _customerQuoteRequests.asStateFlow()

    private val _providerOpenRequests = MutableStateFlow<List<QuoteRequest>>(emptyList())
    val providerOpenRequests: StateFlow<List<QuoteRequest>> = _providerOpenRequests.asStateFlow()

    private val _quotationsForRequest = MutableStateFlow<List<ProviderQuotation>>(emptyList())
    val quotationsForRequest: StateFlow<List<ProviderQuotation>> = _quotationsForRequest.asStateFlow()

    fun createQuoteRequest(
        customerId: String,
        customerName: String,
        customerPhone: String,
        categoryId: String,
        categoryTitle: String,
        description: String,
        serviceAddress: String,
        preferredDate: String,
        preferredTime: String
    ) {
        if (description.isBlank()) {
            _uiState.value = QuoteUiState.Error("Please describe the work required.")
            return
        }
        if (serviceAddress.isBlank()) {
            _uiState.value = QuoteUiState.Error("Please provide a service address.")
            return
        }

        viewModelScope.launch {
            _uiState.value = QuoteUiState.Submitting
            val result = quoteRepository.createQuoteRequest(
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                categoryId = categoryId,
                categoryTitle = categoryTitle,
                description = description,
                serviceAddress = serviceAddress,
                preferredDate = preferredDate,
                preferredTime = preferredTime
            )
            result.onSuccess { req ->
                _uiState.value = QuoteUiState.Success(req)
                loadCustomerQuoteRequests(customerId)
            }.onFailure { e ->
                _uiState.value = QuoteUiState.Error(e.message ?: "Failed to submit quote request.")
            }
        }
    }

    fun loadCustomerQuoteRequests(customerId: String) {
        viewModelScope.launch {
            val result = quoteRepository.getCustomerQuoteRequests(customerId)
            result.onSuccess { list ->
                _customerQuoteRequests.value = list
            }
        }
    }

    fun loadOpenQuoteRequests(categoryId: String? = null) {
        viewModelScope.launch {
            val result = quoteRepository.getOpenQuoteRequests(categoryId)
            result.onSuccess { list ->
                _providerOpenRequests.value = list
            }
        }
    }

    fun loadQuotationsForRequest(requestId: String) {
        viewModelScope.launch {
            val result = quoteRepository.getQuotationsForRequest(requestId)
            result.onSuccess { list ->
                _quotationsForRequest.value = list
            }
        }
    }

    fun submitProviderQuotation(
        requestId: String,
        providerId: String,
        providerName: String,
        providerPhone: String,
        providerRating: Float,
        isVerified: Boolean,
        proposedPrice: Double,
        estimatedCompletionTime: String,
        providerNote: String
    ) {
        viewModelScope.launch {
            val result = quoteRepository.submitProviderQuotation(
                requestId = requestId,
                providerId = providerId,
                providerName = providerName,
                providerPhone = providerPhone,
                providerRating = providerRating,
                isVerified = isVerified,
                proposedPrice = proposedPrice,
                estimatedCompletionTime = estimatedCompletionTime,
                providerNote = providerNote
            )
            result.onSuccess {
                loadOpenQuoteRequests()
            }
        }
    }

    fun acceptQuotation(quoteRequest: QuoteRequest, quotation: ProviderQuotation, onBookingCreated: () -> Unit) {
        viewModelScope.launch {
            val result = quoteRepository.acceptQuotation(quoteRequest, quotation, bookingRepository)
            result.onSuccess {
                loadCustomerQuoteRequests(quoteRequest.customerId)
                onBookingCreated()
            }
        }
    }

    fun resetState() {
        _uiState.value = QuoteUiState.Idle
    }
}
