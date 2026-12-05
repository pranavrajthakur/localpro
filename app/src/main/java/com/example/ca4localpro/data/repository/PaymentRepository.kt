package com.example.ca4localpro.data.repository

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class PaymentStatus(val displayName: String) {
    CREATED("Order Created"),
    PENDING("Payment Pending"),
    SUCCESS("Payment Success"),
    FAILED("Payment Failed"),
    REFUND_PENDING("Refund Pending"),
    REFUNDED("Refunded"),
    PARTIALLY_REFUNDED("Partially Refunded")
}

@Immutable
@Serializable
data class RazorpayOrderInfo(
    val orderId: String,
    val amountPaise: Long,
    val currency: String = "INR",
    val keyId: String,
    val bookingId: String
)

@Immutable
@Serializable
data class PaymentRecord(
    val id: String,
    val bookingId: String,
    val customerId: String,
    val providerId: String,
    val razorpayOrderId: String,
    val razorpayPaymentId: String? = null,
    val amountPaise: Long,
    val amountRupees: Double,
    val currency: String = "INR",
    val status: PaymentStatus = PaymentStatus.CREATED,
    val paymentMethod: String? = null,
    val failureReason: String? = null,
    val createdAt: String = "Just now",
    val updatedAt: String = "Just now"
)

interface PaymentRepository {
    suspend fun createPaymentOrder(
        bookingId: String,
        customerId: String,
        providerId: String,
        amountRupees: Double
    ): Result<RazorpayOrderInfo>

    suspend fun verifyAndRecordPayment(
        bookingId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String,
        amountRupees: Double
    ): Result<PaymentRecord>

    suspend fun recordPaymentFailure(
        bookingId: String,
        razorpayOrderId: String,
        errorCode: Int,
        errorDescription: String
    ): Result<PaymentRecord>

    suspend fun getCustomerPayments(customerId: String): Result<List<PaymentRecord>>

    suspend fun getProviderPayments(providerId: String): Result<List<PaymentRecord>>

    suspend fun requestRefund(
        paymentId: String,
        reason: String
    ): Result<PaymentRecord>
}

class MockPaymentRepository : PaymentRepository {

    private val payments = mutableListOf(
        PaymentRecord(
            id = "PAY-901",
            bookingId = "LP-8412",
            customerId = "c101",
            providerId = "p3",
            razorpayOrderId = "order_N192038102",
            razorpayPaymentId = "pay_P891230192",
            amountPaise = 29900L,
            amountRupees = 299.0,
            currency = "INR",
            status = PaymentStatus.SUCCESS,
            paymentMethod = "UPI (rahul@okicici)",
            createdAt = "30 Nov 2026, 11:15 AM",
            updatedAt = "30 Nov 2026, 11:15 AM"
        )
    )

    override suspend fun createPaymentOrder(
        bookingId: String,
        customerId: String,
        providerId: String,
        amountRupees: Double
    ): Result<RazorpayOrderInfo> {
        val amountPaise = (amountRupees * 100).toLong()
        val orderId = "order_${(10000000..99999999).random()}"
        
        val newRecord = PaymentRecord(
            id = "PAY-${(100..999).random()}",
            bookingId = bookingId,
            customerId = customerId,
            providerId = providerId,
            razorpayOrderId = orderId,
            amountPaise = amountPaise,
            amountRupees = amountRupees,
            status = PaymentStatus.CREATED,
            createdAt = "Just now"
        )
        payments.add(0, newRecord)

        return Result.success(
            RazorpayOrderInfo(
                orderId = orderId,
                amountPaise = amountPaise,
                currency = "INR",
                keyId = com.example.ca4localpro.BuildConfig.RAZORPAY_KEY_ID,
                bookingId = bookingId
            )
        )
    }

    override suspend fun verifyAndRecordPayment(
        bookingId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String,
        amountRupees: Double
    ): Result<PaymentRecord> {
        val index = payments.indexOfFirst { it.razorpayOrderId == razorpayOrderId || it.bookingId == bookingId }
        val record = if (index != -1) {
            val current = payments[index]
            val updated = current.copy(
                razorpayPaymentId = razorpayPaymentId,
                status = PaymentStatus.SUCCESS,
                paymentMethod = "Razorpay Verified (UPI/Card)",
                updatedAt = "Just now"
            )
            payments[index] = updated
            updated
        } else {
            val newRecord = PaymentRecord(
                id = "PAY-${(100..999).random()}",
                bookingId = bookingId,
                customerId = "c101",
                providerId = "p1",
                razorpayOrderId = razorpayOrderId,
                razorpayPaymentId = razorpayPaymentId,
                amountPaise = (amountRupees * 100).toLong(),
                amountRupees = amountRupees,
                status = PaymentStatus.SUCCESS,
                paymentMethod = "Razorpay Verified (UPI/Card)",
                createdAt = "Just now"
            )
            payments.add(0, newRecord)
            newRecord
        }

        return Result.success(record)
    }

    override suspend fun recordPaymentFailure(
        bookingId: String,
        razorpayOrderId: String,
        errorCode: Int,
        errorDescription: String
    ): Result<PaymentRecord> {
        val index = payments.indexOfFirst { it.razorpayOrderId == razorpayOrderId || it.bookingId == bookingId }
        if (index != -1) {
            val current = payments[index]
            val updated = current.copy(
                status = PaymentStatus.FAILED,
                failureReason = errorDescription,
                updatedAt = "Just now"
            )
            payments[index] = updated
            return Result.success(updated)
        }
        return Result.failure(Exception("Payment record not found"))
    }

    override suspend fun getCustomerPayments(customerId: String): Result<List<PaymentRecord>> {
        return Result.success(payments.filter { it.customerId == customerId || customerId.isBlank() })
    }

    override suspend fun getProviderPayments(providerId: String): Result<List<PaymentRecord>> {
        return Result.success(payments.filter { it.providerId == providerId || providerId.isBlank() })
    }

    override suspend fun requestRefund(paymentId: String, reason: String): Result<PaymentRecord> {
        val index = payments.indexOfFirst { it.id == paymentId }
        if (index == -1) return Result.failure(Exception("Payment not found"))
        val current = payments[index]
        val updated = current.copy(
            status = PaymentStatus.REFUND_PENDING,
            failureReason = "Refund requested: $reason",
            updatedAt = "Just now"
        )
        payments[index] = updated
        return Result.success(updated)
    }
}
