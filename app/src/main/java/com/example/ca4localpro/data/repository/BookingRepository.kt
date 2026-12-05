package com.example.ca4localpro.data.repository

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class BookingStatus(val displayName: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    ON_THE_WAY("On The Way"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

@Immutable
@Serializable
data class Booking(
    val id: String,
    val customerId: String,
    val customerName: String = "Customer",
    val customerPhone: String = "",
    val providerId: String,
    val providerName: String,
    val providerPhone: String = "",
    val serviceId: String? = null,
    val serviceName: String,
    val description: String,
    val serviceAddress: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val preferredDate: String,
    val preferredTime: String,
    val quotedPrice: Double? = null,
    val finalPrice: Double? = null,
    val status: BookingStatus = BookingStatus.PENDING,
    val rejectionReason: String? = null,
    val cancellationReason: String? = null,
    val createdAt: String = ""
)

interface BookingRepository {
    suspend fun createBooking(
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
    ): Result<Booking>

    suspend fun getCustomerBookings(customerId: String): Result<List<Booking>>

    suspend fun getProviderBookings(providerId: String): Result<List<Booking>>

    suspend fun updateBookingStatus(
        bookingId: String,
        newStatus: BookingStatus,
        quotedPrice: Double? = null,
        finalPrice: Double? = null,
        reason: String? = null
    ): Result<Booking>

    suspend fun cancelBooking(bookingId: String, reason: String? = null): Result<Booking>
}

class MockBookingRepository : BookingRepository {

    private val bookings = mutableListOf(
        Booking(
            id = "LP-8921",
            customerId = "c101",
            customerName = "Rahul Sharma",
            customerPhone = "+91 98765 43210",
            providerId = "p2",
            providerName = "QuickCool AC Services",
            providerPhone = "+91 98123 45678",
            serviceId = "s201",
            serviceName = "AC Water Leak Repair & Servicing",
            description = "Indoor unit is leaking water heavily from right corner.",
            serviceAddress = "42 Park Street, Connaught Place",
            preferredDate = "Today",
            preferredTime = "4:00 PM",
            quotedPrice = 499.0,
            finalPrice = 499.0,
            status = BookingStatus.ACCEPTED,
            createdAt = "2026-12-02 10:30 AM"
        ),
        Booking(
            id = "LP-8412",
            customerId = "c101",
            customerName = "Rahul Sharma",
            customerPhone = "+91 98765 43210",
            providerId = "p3",
            providerName = "SparkFix Electrical Solutions",
            providerPhone = "+91 99887 76655",
            serviceId = "s301",
            serviceName = "Short Circuit Inspection & Fuse Repair",
            description = "Main breaker tripped after sparking sound.",
            serviceAddress = "42 Park Street, Connaught Place",
            preferredDate = "30 Nov 2026",
            preferredTime = "11:00 AM",
            quotedPrice = 299.0,
            finalPrice = 299.0,
            status = BookingStatus.COMPLETED,
            createdAt = "2026-11-30 09:15 AM"
        )
    )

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
        val newBooking = Booking(
            id = "LP-${(1000..9999).random()}",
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
            quotedPrice = estimatedPrice,
            finalPrice = estimatedPrice,
            status = BookingStatus.PENDING,
            createdAt = "Just now"
        )
        bookings.add(0, newBooking)
        return Result.success(newBooking)
    }

    override suspend fun getCustomerBookings(customerId: String): Result<List<Booking>> {
        return Result.success(bookings.filter { it.customerId == customerId || customerId.isBlank() })
    }

    override suspend fun getProviderBookings(providerId: String): Result<List<Booking>> {
        return Result.success(bookings.filter { it.providerId == providerId || providerId.isBlank() })
    }

    override suspend fun updateBookingStatus(
        bookingId: String,
        newStatus: BookingStatus,
        quotedPrice: Double?,
        finalPrice: Double?,
        reason: String?
    ): Result<Booking> {
        val index = bookings.indexOfFirst { it.id == bookingId }
        if (index == -1) return Result.failure(Exception("Booking not found"))

        val current = bookings[index]
        val updated = current.copy(
            status = newStatus,
            quotedPrice = quotedPrice ?: current.quotedPrice,
            finalPrice = finalPrice ?: current.finalPrice ?: quotedPrice,
            rejectionReason = if (newStatus == BookingStatus.REJECTED) reason else current.rejectionReason,
            cancellationReason = if (newStatus == BookingStatus.CANCELLED) reason else current.cancellationReason
        )
        bookings[index] = updated
        return Result.success(updated)
    }

    override suspend fun cancelBooking(bookingId: String, reason: String?): Result<Booking> {
        return updateBookingStatus(bookingId, BookingStatus.CANCELLED, reason = reason)
    }
}
