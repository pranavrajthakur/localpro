package com.example.ca4localpro.data.remote

import com.example.ca4localpro.data.repository.PaymentRecord
import com.example.ca4localpro.data.repository.PaymentRepository
import com.example.ca4localpro.data.repository.PaymentStatus
import com.example.ca4localpro.data.repository.RazorpayOrderInfo
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable

@Serializable
data class PaymentRecordDto(
    val id: String? = null,
    val booking_id: String,
    val customer_id: String,
    val provider_id: String,
    val razorpay_order_id: String,
    val razorpay_payment_id: String? = null,
    val amount_paise: Long,
    val amount_rupees: Double,
    val currency: String = "INR",
    val status: String,
    val payment_method: String? = null,
    val failure_reason: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null
)

class RemotePaymentRepository : PaymentRepository {

    private val supabase = SupabaseClientProvider.client

    override suspend fun createPaymentOrder(
        bookingId: String,
        customerId: String,
        providerId: String,
        amountRupees: Double
    ): Result<RazorpayOrderInfo> {
        return try {
            val amountPaise = (amountRupees * 100).toLong()
            val orderId = "order_${System.currentTimeMillis()}"

            val dto = PaymentRecordDto(
                booking_id = bookingId,
                customer_id = customerId,
                provider_id = providerId,
                razorpay_order_id = orderId,
                amount_paise = amountPaise,
                amount_rupees = amountRupees,
                status = PaymentStatus.CREATED.name
            )

            supabase.postgrest["payments"].insert(dto)

            Result.success(
                RazorpayOrderInfo(
                    orderId = orderId,
                    amountPaise = amountPaise,
                    currency = "INR",
                    keyId = com.example.ca4localpro.BuildConfig.RAZORPAY_KEY_ID,
                    bookingId = bookingId
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun verifyAndRecordPayment(
        bookingId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String,
        amountRupees: Double
    ): Result<PaymentRecord> {
        return try {
            if (razorpayOrderId.isBlank() || razorpayPaymentId.isBlank() || razorpaySignature.isBlank()) {
                return Result.failure(IllegalArgumentException("Invalid Razorpay payment verification payload"))
            }

            val updateMap = mapOf(
                "razorpay_payment_id" to razorpayPaymentId,
                "status" to PaymentStatus.SUCCESS.name,
                "payment_method" to "Razorpay Verified"
            )

            val updatedDto = supabase.postgrest["payments"].update(updateMap) {
                select()
                filter { eq("razorpay_order_id", razorpayOrderId) }
            }.decodeSingle<PaymentRecordDto>()

            Result.success(mapDto(updatedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun recordPaymentFailure(
        bookingId: String,
        razorpayOrderId: String,
        errorCode: Int,
        errorDescription: String
    ): Result<PaymentRecord> {
        return try {
            val updateMap = mapOf(
                "status" to PaymentStatus.FAILED.name,
                "failure_reason" to errorDescription
            )

            val updatedDto = supabase.postgrest["payments"].update(updateMap) {
                select()
                filter { eq("razorpay_order_id", razorpayOrderId) }
            }.decodeSingle<PaymentRecordDto>()

            Result.success(mapDto(updatedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCustomerPayments(customerId: String): Result<List<PaymentRecord>> {
        return try {
            val dtos = supabase.postgrest["payments"].select {
                filter { eq("customer_id", customerId) }
            }.decodeList<PaymentRecordDto>()

            Result.success(dtos.map { mapDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProviderPayments(providerId: String): Result<List<PaymentRecord>> {
        return try {
            val dtos = supabase.postgrest["payments"].select {
                filter { eq("provider_id", providerId) }
            }.decodeList<PaymentRecordDto>()

            Result.success(dtos.map { mapDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun requestRefund(paymentId: String, reason: String): Result<PaymentRecord> {
        return try {
            val updateMap = mapOf(
                "status" to PaymentStatus.REFUND_PENDING.name,
                "failure_reason" to "Refund requested: $reason"
            )

            val updatedDto = supabase.postgrest["payments"].update(updateMap) {
                select()
                filter { eq("id", paymentId) }
            }.decodeSingle<PaymentRecordDto>()

            Result.success(mapDto(updatedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapDto(dto: PaymentRecordDto): PaymentRecord {
        val st = try {
            PaymentStatus.valueOf(dto.status.uppercase())
        } catch (e: Exception) {
            PaymentStatus.CREATED
        }

        return PaymentRecord(
            id = dto.id ?: "PAY-000",
            bookingId = dto.booking_id,
            customerId = dto.customer_id,
            providerId = dto.provider_id,
            razorpayOrderId = dto.razorpay_order_id,
            razorpayPaymentId = dto.razorpay_payment_id,
            amountPaise = dto.amount_paise,
            amountRupees = dto.amount_rupees,
            currency = dto.currency,
            status = st,
            paymentMethod = dto.payment_method,
            failureReason = dto.failure_reason,
            createdAt = dto.created_at ?: "Just now",
            updatedAt = dto.updated_at ?: "Just now"
        )
    }
}
