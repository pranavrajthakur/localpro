package com.example.ca4localpro.data.repository

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class NotificationItem(
    val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val category: String = "BOOKING",
    val targetRoute: String = "main?tab=bookings",
    val isRead: Boolean = false,
    val createdAt: String = "Just now"
)

@Immutable
@Serializable
data class NotificationPreferences(
    val userId: String,
    val bookingUpdates: Boolean = true,
    val emergencyAlerts: Boolean = true,
    val customQuotes: Boolean = true,
    val paymentUpdates: Boolean = true
)

interface NotificationRepository {
    suspend fun registerDeviceToken(userId: String, token: String): Result<Unit>
    suspend fun deactivateDeviceToken(userId: String, token: String): Result<Unit>
    suspend fun getNotifications(userId: String): Result<List<NotificationItem>>
    suspend fun markAsRead(notificationId: String): Result<Unit>
    suspend fun markAllAsRead(userId: String): Result<Unit>
    suspend fun getNotificationPreferences(userId: String): Result<NotificationPreferences>
    suspend fun updateNotificationPreferences(userId: String, prefs: NotificationPreferences): Result<NotificationPreferences>
}

class MockNotificationRepository : NotificationRepository {

    private val notifications = mutableListOf(
        NotificationItem(
            id = "NOTIF-101",
            userId = "c101",
            title = "Booking Request Accepted 🎉",
            message = "QuickCool AC Services accepted your booking order #LP-8921.",
            category = "BOOKING",
            targetRoute = "main?tab=bookings",
            isRead = false,
            createdAt = "10 mins ago"
        ),
        NotificationItem(
            id = "NOTIF-102",
            userId = "c101",
            title = "New Custom Quote Received 📝",
            message = "Raj Plumbing submitted a quotation of ₹1,200 for your request #Q-301.",
            category = "QUOTE",
            targetRoute = "main?tab=bookings",
            isRead = false,
            createdAt = "30 mins ago"
        ),
        NotificationItem(
            id = "NOTIF-103",
            userId = "c101",
            title = "Payment Confirmed 💳",
            message = "Your payment of ₹299 for SparkFix Electrical was verified.",
            category = "PAYMENT",
            targetRoute = "main?tab=bookings",
            isRead = true,
            createdAt = "Yesterday"
        )
    )

    private var prefsMap = mutableMapOf<String, NotificationPreferences>()

    override suspend fun registerDeviceToken(userId: String, token: String): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun deactivateDeviceToken(userId: String, token: String): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun getNotifications(userId: String): Result<List<NotificationItem>> {
        return Result.success(notifications.filter { it.userId == userId || userId.isBlank() })
    }

    override suspend fun markAsRead(notificationId: String): Result<Unit> {
        val index = notifications.indexOfFirst { it.id == notificationId }
        if (index != -1) {
            notifications[index] = notifications[index].copy(isRead = true)
        }
        return Result.success(Unit)
    }

    override suspend fun markAllAsRead(userId: String): Result<Unit> {
        for (i in notifications.indices) {
            if (notifications[i].userId == userId || userId.isBlank()) {
                notifications[i] = notifications[i].copy(isRead = true)
            }
        }
        return Result.success(Unit)
    }

    override suspend fun getNotificationPreferences(userId: String): Result<NotificationPreferences> {
        val p = prefsMap.getOrPut(userId) { NotificationPreferences(userId = userId) }
        return Result.success(p)
    }

    override suspend fun updateNotificationPreferences(
        userId: String,
        prefs: NotificationPreferences
    ): Result<NotificationPreferences> {
        prefsMap[userId] = prefs
        return Result.success(prefs)
    }
}
