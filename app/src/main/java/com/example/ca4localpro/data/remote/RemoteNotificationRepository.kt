package com.example.ca4localpro.data.remote

import com.example.ca4localpro.data.repository.NotificationItem
import com.example.ca4localpro.data.repository.NotificationPreferences
import com.example.ca4localpro.data.repository.NotificationRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable

@Serializable
data class NotificationDto(
    val id: String? = null,
    val user_id: String,
    val title: String,
    val message: String,
    val category: String = "BOOKING",
    val target_route: String = "main?tab=bookings",
    val is_read: Boolean = false,
    val created_at: String? = null
)

@Serializable
data class DeviceTokenDto(
    val id: String? = null,
    val user_id: String,
    val device_token: String,
    val platform: String = "android",
    val is_active: Boolean = true
)

class RemoteNotificationRepository : NotificationRepository {

    private val supabase = SupabaseClientProvider.client

    override suspend fun registerDeviceToken(userId: String, token: String): Result<Unit> {
        return try {
            val dto = DeviceTokenDto(
                user_id = userId,
                device_token = token,
                platform = "android",
                is_active = true
            )
            supabase.postgrest["device_tokens"].upsert(dto)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deactivateDeviceToken(userId: String, token: String): Result<Unit> {
        return try {
            supabase.postgrest["device_tokens"].update(mapOf("is_active" to false)) {
                filter {
                    eq("user_id", userId)
                    eq("device_token", token)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getNotifications(userId: String): Result<List<NotificationItem>> {
        return try {
            val dtos = supabase.postgrest["notifications"].select {
                filter { eq("user_id", userId) }
            }.decodeList<NotificationDto>()

            Result.success(dtos.map { mapDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun markAsRead(notificationId: String): Result<Unit> {
        return try {
            supabase.postgrest["notifications"].update(mapOf("is_read" to true)) {
                filter { eq("id", notificationId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun markAllAsRead(userId: String): Result<Unit> {
        return try {
            supabase.postgrest["notifications"].update(mapOf("is_read" to true)) {
                filter { eq("user_id", userId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getNotificationPreferences(userId: String): Result<NotificationPreferences> {
        return Result.success(NotificationPreferences(userId = userId))
    }

    override suspend fun updateNotificationPreferences(
        userId: String,
        prefs: NotificationPreferences
    ): Result<NotificationPreferences> {
        return Result.success(prefs)
    }

    private fun mapDto(dto: NotificationDto): NotificationItem {
        return NotificationItem(
            id = dto.id ?: "NOTIF-000",
            userId = dto.user_id,
            title = dto.title,
            message = dto.message,
            category = dto.category,
            targetRoute = dto.target_route,
            isRead = dto.is_read,
            createdAt = dto.created_at ?: "Just now"
        )
    }
}
