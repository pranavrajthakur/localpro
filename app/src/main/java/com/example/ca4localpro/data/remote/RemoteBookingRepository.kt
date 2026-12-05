package com.example.ca4localpro.data.remote

import com.example.ca4localpro.data.repository.Booking
import com.example.ca4localpro.data.repository.BookingRepository
import com.example.ca4localpro.data.repository.BookingStatus
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable

@Serializable
data class BookingDto(
    val id: String? = null,
    val customer_id: String,
    val customer_name: String? = null,
    val customer_phone: String? = null,
    val provider_id: String,
    val provider_name: String? = null,
    val provider_phone: String? = null,
    val service_id: String? = null,
    val service_name: String,
    val description: String,
    val service_address: String,
    val preferred_date: String,
    val preferred_time: String,
    val quoted_price: Double? = null,
    val final_price: Double? = null,
    val status: String,
    val rejection_reason: String? = null,
    val cancellation_reason: String? = null,
    val created_at: String? = null
)

class RemoteBookingRepository : BookingRepository {

    private val supabase = SupabaseClientProvider.client

    override suspend fun createBooking(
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
    ): Result<Booking> {
        return try {
            val dto = BookingDto(
                customer_id = customerId,
                customer_name = customerName,
                customer_phone = customerPhone,
                provider_id = providerId,
                provider_name = providerName,
                provider_phone = providerPhone,
                service_id = serviceId,
                service_name = serviceName,
                description = description,
                service_address = serviceAddress,
                preferred_date = preferredDate,
                preferred_time = preferredTime,
                quoted_price = estimatedPrice,
                final_price = estimatedPrice,
                status = BookingStatus.PENDING.name
            )

            val insertedDto = supabase.postgrest["bookings"].insert(dto) {
                select()
            }.decodeSingle<BookingDto>()

            Result.success(mapBookingDto(insertedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCustomerBookings(customerId: String): Result<List<Booking>> {
        return try {
            val dtos = supabase.postgrest["bookings"].select {
                filter { eq("customer_id", customerId) }
            }.decodeList<BookingDto>()

            Result.success(dtos.map { mapBookingDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProviderBookings(providerId: String): Result<List<Booking>> {
        return try {
            val dtos = supabase.postgrest["bookings"].select {
                filter { eq("provider_id", providerId) }
            }.decodeList<BookingDto>()

            Result.success(dtos.map { mapBookingDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateBookingStatus(
        bookingId: String,
        newStatus: BookingStatus,
        quotedPrice: Double?,
        finalPrice: Double?,
        reason: String?
    ): Result<Booking> {
        return try {
            val updateMap = mutableMapOf<String, Any?>(
                "status" to newStatus.name
            )
            if (quotedPrice != null) updateMap["quoted_price"] = quotedPrice
            if (finalPrice != null) updateMap["final_price"] = finalPrice
            if (newStatus == BookingStatus.REJECTED && reason != null) updateMap["rejection_reason"] = reason
            if (newStatus == BookingStatus.CANCELLED && reason != null) updateMap["cancellation_reason"] = reason

            val updatedDto = supabase.postgrest["bookings"].update(updateMap) {
                select()
                filter { eq("id", bookingId) }
            }.decodeSingle<BookingDto>()

            Result.success(mapBookingDto(updatedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun cancelBooking(bookingId: String, reason: String?): Result<Booking> {
        return updateBookingStatus(bookingId, BookingStatus.CANCELLED, reason = reason)
    }

    private fun mapBookingDto(dto: BookingDto): Booking {
        val statusEnum = try {
            BookingStatus.valueOf(dto.status.uppercase())
        } catch (e: Exception) {
            BookingStatus.PENDING
        }

        return Booking(
            id = dto.id ?: "LP-000",
            customerId = dto.customer_id,
            customerName = dto.customer_name ?: "Customer",
            customerPhone = dto.customer_phone ?: "",
            providerId = dto.provider_id,
            providerName = dto.provider_name ?: "Service Provider",
            providerPhone = dto.provider_phone ?: "",
            serviceId = dto.service_id,
            serviceName = dto.service_name,
            description = dto.description,
            serviceAddress = dto.service_address,
            preferredDate = dto.preferred_date,
            preferredTime = dto.preferred_time,
            quotedPrice = dto.quoted_price,
            finalPrice = dto.final_price,
            status = statusEnum,
            rejectionReason = dto.rejection_reason,
            cancellationReason = dto.cancellation_reason,
            createdAt = dto.created_at ?: ""
        )
    }
}
