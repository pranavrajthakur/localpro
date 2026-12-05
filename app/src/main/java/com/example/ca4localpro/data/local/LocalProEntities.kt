package com.example.ca4localpro.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ca4localpro.data.model.ServiceCategory
import com.example.ca4localpro.data.model.ServiceProvider
import com.example.ca4localpro.data.repository.Booking
import com.example.ca4localpro.data.repository.BookingStatus
import com.example.ca4localpro.data.repository.NotificationItem

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val providerCount: Int
) {
    fun toDomain() = ServiceCategory(
        id = id,
        title = title,
        description = description,
        iconName = iconName,
        providerCount = providerCount
    )
}

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val avatarUrl: String?,
    val categoryId: String,
    val categoryName: String,
    val rating: Float,
    val reviewCount: Int,
    val distanceKm: Double,
    val startingPrice: Double,
    val isVerified: Boolean,
    val isEmergencyAvailable: Boolean,
    val yearsExperience: Int,
    val bio: String,
    val locationAddress: String,
    val phone: String
) {
    fun toDomain() = ServiceProvider(
        id = id,
        name = name,
        avatarUrl = avatarUrl,
        categoryId = categoryId,
        categoryName = categoryName,
        rating = rating,
        reviewCount = reviewCount,
        distanceKm = distanceKm,
        startingPrice = startingPrice,
        isVerified = isVerified,
        isEmergencyAvailable = isEmergencyAvailable,
        yearsExperience = yearsExperience,
        bio = bio,
        locationAddress = locationAddress,
        phone = phone
    )
}

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val providerId: String,
    val providerName: String,
    val providerPhone: String,
    val serviceId: String?,
    val serviceName: String,
    val description: String,
    val serviceAddress: String,
    val preferredDate: String,
    val preferredTime: String,
    val quotedPrice: Double?,
    val statusName: String,
    val isPendingSync: Boolean = false
) {
    fun toDomain(): Booking {
        val st = try { BookingStatus.valueOf(statusName) } catch (e: Exception) { BookingStatus.PENDING }
        return Booking(
            id = id,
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
            quotedPrice = quotedPrice,
            status = st
        )
    }
}

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val category: String,
    val targetRoute: String,
    val isRead: Boolean,
    val createdAt: String
) {
    fun toDomain() = NotificationItem(
        id = id,
        userId = userId,
        title = title,
        message = message,
        category = category,
        targetRoute = targetRoute,
        isRead = isRead,
        createdAt = createdAt
    )
}
