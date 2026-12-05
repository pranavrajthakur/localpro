package com.example.ca4localpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ca4localpro.data.repository.Booking
import com.example.ca4localpro.data.repository.BookingRepository
import com.example.ca4localpro.data.repository.BookingStatus
import com.example.ca4localpro.di.Injection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class BookingListUiState {
    object Loading : BookingListUiState()
    data class Success(val bookings: List<Booking>) : BookingListUiState()
    data class Empty(val message: String = "No bookings found.") : BookingListUiState()
    data class Error(val message: String) : BookingListUiState()
}

sealed class CreateBookingUiState {
    object Idle : CreateBookingUiState()
    object Submitting : CreateBookingUiState()
    data class Success(val booking: Booking) : CreateBookingUiState()
    data class Error(val message: String) : CreateBookingUiState()
}

class BookingViewModel @JvmOverloads constructor(
    private val bookingRepository: BookingRepository = Injection.provideBookingRepository()
) : ViewModel() {

    private val _customerBookingsUiState = MutableStateFlow<BookingListUiState>(BookingListUiState.Loading)
    val customerBookingsUiState: StateFlow<BookingListUiState> = _customerBookingsUiState.asStateFlow()

    private val _providerBookingsUiState = MutableStateFlow<BookingListUiState>(BookingListUiState.Loading)
    val providerBookingsUiState: StateFlow<BookingListUiState> = _providerBookingsUiState.asStateFlow()

    private val _createBookingUiState = MutableStateFlow<CreateBookingUiState>(CreateBookingUiState.Idle)
    val createBookingUiState: StateFlow<CreateBookingUiState> = _createBookingUiState.asStateFlow()

    fun loadCustomerBookings(customerId: String) {
        viewModelScope.launch {
            _customerBookingsUiState.value = BookingListUiState.Loading
            val result = bookingRepository.getCustomerBookings(customerId)
            result.onSuccess { list ->
                if (list.isEmpty()) {
                    _customerBookingsUiState.value = BookingListUiState.Empty("No service bookings placed yet.")
                } else {
                    _customerBookingsUiState.value = BookingListUiState.Success(list)
                }
            }.onFailure { e ->
                _customerBookingsUiState.value = BookingListUiState.Error(e.message ?: "Failed to load bookings.")
            }
        }
    }

    fun loadProviderBookings(providerId: String) {
        viewModelScope.launch {
            _providerBookingsUiState.value = BookingListUiState.Loading
            val result = bookingRepository.getProviderBookings(providerId)
            result.onSuccess { list ->
                if (list.isEmpty()) {
                    _providerBookingsUiState.value = BookingListUiState.Empty("No job requests assigned yet.")
                } else {
                    _providerBookingsUiState.value = BookingListUiState.Success(list)
                }
            }.onFailure { e ->
                _providerBookingsUiState.value = BookingListUiState.Error(e.message ?: "Failed to load job requests.")
            }
        }
    }

    fun createBooking(
        customerId: String,
        customerName: String,
        customerPhone: String,
        providerId: String,
        providerName: String,
        providerPhone: String,
        serviceId: String?,
        serviceName: String,
        description: String,
        serviceAddress: String,
        preferredDate: String,
        preferredTime: String,
        estimatedPrice: Double
    ) {
        if (description.isBlank()) {
            _createBookingUiState.value = CreateBookingUiState.Error("Please describe the issue or service requested.")
            return
        }
        if (serviceAddress.isBlank()) {
            _createBookingUiState.value = CreateBookingUiState.Error("Please provide a valid service address.")
            return
        }
        if (customerPhone.isBlank()) {
            _createBookingUiState.value = CreateBookingUiState.Error("Please provide a contact phone number.")
            return
        }

        viewModelScope.launch {
            _createBookingUiState.value = CreateBookingUiState.Submitting
            val result = bookingRepository.createBooking(
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                providerId = providerId,
                providerName = providerName,
                providerPhone = providerPhone,
                serviceId = serviceId,
                serviceName = serviceName,
                description = description,
                serviceAddress = serviceAddress,
                preferredDate = preferredDate,
                preferredTime = preferredTime,
                estimatedPrice = estimatedPrice
            )

            result.onSuccess { booking ->
                _createBookingUiState.value = CreateBookingUiState.Success(booking)
                loadCustomerBookings(customerId)
            }.onFailure { e ->
                _createBookingUiState.value = CreateBookingUiState.Error(e.message ?: "Failed to submit booking.")
            }
        }
    }

    fun updateStatus(
        bookingId: String,
        newStatus: BookingStatus,
        quotedPrice: Double? = null,
        finalPrice: Double? = null,
        reason: String? = null,
        customerId: String = "",
        providerId: String = ""
    ) {
        viewModelScope.launch {
            val result = bookingRepository.updateBookingStatus(
                bookingId = bookingId,
                newStatus = newStatus,
                quotedPrice = quotedPrice,
                finalPrice = finalPrice,
                reason = reason
            )

            result.onSuccess {
                if (customerId.isNotBlank()) loadCustomerBookings(customerId)
                if (providerId.isNotBlank()) loadProviderBookings(providerId)
            }
        }
    }

    fun cancelBooking(bookingId: String, reason: String? = null, customerId: String = "") {
        viewModelScope.launch {
            val result = bookingRepository.cancelBooking(bookingId, reason)
            result.onSuccess {
                if (customerId.isNotBlank()) loadCustomerBookings(customerId)
            }
        }
    }

    fun resetCreateState() {
        _createBookingUiState.value = CreateBookingUiState.Idle
    }
}
