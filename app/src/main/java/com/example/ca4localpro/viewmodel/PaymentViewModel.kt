package com.example.ca4localpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ca4localpro.data.repository.*
import com.example.ca4localpro.di.Injection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PaymentUiState {
    object Idle : PaymentUiState()
    object OrderProcessing : PaymentUiState()
    data class CheckoutReady(val orderInfo: RazorpayOrderInfo) : PaymentUiState()
    object Verifying : PaymentUiState()
    data class Success(val paymentRecord: PaymentRecord) : PaymentUiState()
    data class Error(val message: String) : PaymentUiState()
}

class PaymentViewModel @JvmOverloads constructor(
    private val paymentRepository: PaymentRepository = Injection.providePaymentRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<PaymentUiState>(PaymentUiState.Idle)
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()

    private val _customerPayments = MutableStateFlow<List<PaymentRecord>>(emptyList())
    val customerPayments: StateFlow<List<PaymentRecord>> = _customerPayments.asStateFlow()

    fun initiatePaymentOrder(
        bookingId: String,
        customerId: String,
        providerId: String,
        amountRupees: Double
    ) {
        if (amountRupees <= 0) {
            _uiState.value = PaymentUiState.Error("Invalid payment amount.")
            return
        }

        viewModelScope.launch {
            _uiState.value = PaymentUiState.OrderProcessing
            val result = paymentRepository.createPaymentOrder(bookingId, customerId, providerId, amountRupees)
            result.onSuccess { orderInfo ->
                _uiState.value = PaymentUiState.CheckoutReady(orderInfo)
            }.onFailure { e ->
                _uiState.value = PaymentUiState.Error(e.message ?: "Failed to create payment order.")
            }
        }
    }

    fun verifyPayment(
        bookingId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String,
        amountRupees: Double,
        customerId: String = ""
    ) {
        viewModelScope.launch {
            _uiState.value = PaymentUiState.Verifying
            val result = paymentRepository.verifyAndRecordPayment(
                bookingId = bookingId,
                razorpayOrderId = razorpayOrderId,
                razorpayPaymentId = razorpayPaymentId,
                razorpaySignature = razorpaySignature,
                amountRupees = amountRupees
            )
            result.onSuccess { record ->
                _uiState.value = PaymentUiState.Success(record)
                if (customerId.isNotBlank()) loadCustomerPayments(customerId)
            }.onFailure { e ->
                _uiState.value = PaymentUiState.Error(e.message ?: "Payment verification failed.")
            }
        }
    }

    fun recordFailure(bookingId: String, orderId: String, code: Int, description: String) {
        viewModelScope.launch {
            paymentRepository.recordPaymentFailure(bookingId, orderId, code, description)
            _uiState.value = PaymentUiState.Error("Payment cancelled/failed: $description")
        }
    }

    fun loadCustomerPayments(customerId: String) {
        viewModelScope.launch {
            val result = paymentRepository.getCustomerPayments(customerId)
            result.onSuccess { list ->
                _customerPayments.value = list
            }
        }
    }

    fun requestRefund(paymentId: String, reason: String, customerId: String = "") {
        viewModelScope.launch {
            paymentRepository.requestRefund(paymentId, reason)
            if (customerId.isNotBlank()) loadCustomerPayments(customerId)
        }
    }

    fun resetState() {
        _uiState.value = PaymentUiState.Idle
    }
}
