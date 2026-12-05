package com.example.ca4localpro.data.repository

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class EmergencyStatus(val displayName: String) {
    REQUESTED("Emergency Requested"),
    PROVIDER_ACCEPTED("Pro Accepted"),
    ON_THE_WAY("Pro On The Way"),
    IN_PROGRESS("Job In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    EXPIRED("Expired")
}

@Immutable
@Serializable
data class EmergencyRequest(
    val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val categoryId: String,
    val categoryTitle: String,
    val problemDescription: String,
    val serviceAddress: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val assignedProviderId: String? = null,
    val assignedProviderName: String? = null,
    val assignedProviderPhone: String? = null,
    val status: EmergencyStatus = EmergencyStatus.REQUESTED,
    val createdAt: String = "Just now"
)

interface EmergencyRepository {
    suspend fun createEmergencyRequest(
        customerId: String,
        customerName: String,
        customerPhone: String,
        categoryId: String,
        categoryTitle: String,
        problemDescription: String,
        serviceAddress: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Result<EmergencyRequest>

    suspend fun getCustomerEmergencyRequests(customerId: String): Result<List<EmergencyRequest>>
    suspend fun getAvailableEmergencyRequests(categoryId: String? = null): Result<List<EmergencyRequest>>
    suspend fun acceptEmergencyRequest(requestId: String, providerId: String, providerName: String, providerPhone: String): Result<EmergencyRequest>
    suspend fun updateEmergencyStatus(requestId: String, newStatus: EmergencyStatus): Result<EmergencyRequest>
    suspend fun cancelEmergencyRequest(requestId: String): Result<EmergencyRequest>
}

class MockEmergencyRepository : EmergencyRepository {
    private val requests = mutableListOf(
        EmergencyRequest(
            id = "EMG-102",
            customerId = "c101",
            customerName = "Rahul Sharma",
            customerPhone = "+91 98765 43210",
            categoryId = "plumbing",
            categoryTitle = "Emergency Plumbing",
            problemDescription = "Main pipe burst under kitchen sink! Water flooding floor.",
            serviceAddress = "42 Park Street, Connaught Place",
            latitude = 28.6315,
            longitude = 77.2167,
            assignedProviderId = "p1",
            assignedProviderName = "Raj Plumbing & Sanitary Work",
            assignedProviderPhone = "+91 98765 43210",
            status = EmergencyStatus.PROVIDER_ACCEPTED,
            createdAt = "10 mins ago"
        )
    )

    override suspend fun createEmergencyRequest(
        customerId: String,
        customerName: String,
        customerPhone: String,
        categoryId: String,
        categoryTitle: String,
        problemDescription: String,
        serviceAddress: String,
        latitude: Double?,
        longitude: Double?
    ): Result<EmergencyRequest> {
        val req = EmergencyRequest(
            id = "EMG-${(100..999).random()}",
            customerId = customerId,
            customerName = customerName,
            customerPhone = customerPhone,
            categoryId = categoryId,
            categoryTitle = categoryTitle,
            problemDescription = problemDescription,
            serviceAddress = serviceAddress,
            latitude = latitude,
            longitude = longitude,
            status = EmergencyStatus.REQUESTED,
            createdAt = "Just now"
        )
        requests.add(0, req)
        return Result.success(req)
    }

    override suspend fun getCustomerEmergencyRequests(customerId: String): Result<List<EmergencyRequest>> {
        return Result.success(requests.filter { it.customerId == customerId || customerId.isBlank() })
    }

    override suspend fun getAvailableEmergencyRequests(categoryId: String?): Result<List<EmergencyRequest>> {
        return Result.success(requests.filter { it.status == EmergencyStatus.REQUESTED })
    }

    override suspend fun acceptEmergencyRequest(
        requestId: String,
        providerId: String,
        providerName: String,
        providerPhone: String
    ): Result<EmergencyRequest> {
        val index = requests.indexOfFirst { it.id == requestId }
        if (index == -1) return Result.failure(Exception("Request not found"))
        val current = requests[index]
        if (current.status != EmergencyStatus.REQUESTED) {
            return Result.failure(Exception("Request already accepted by another provider."))
        }
        val updated = current.copy(
            assignedProviderId = providerId,
            assignedProviderName = providerName,
            assignedProviderPhone = providerPhone,
            status = EmergencyStatus.PROVIDER_ACCEPTED
        )
        requests[index] = updated
        return Result.success(updated)
    }

    override suspend fun updateEmergencyStatus(requestId: String, newStatus: EmergencyStatus): Result<EmergencyRequest> {
        val index = requests.indexOfFirst { it.id == requestId }
        if (index == -1) return Result.failure(Exception("Request not found"))
        val current = requests[index]
        val updated = current.copy(status = newStatus)
        requests[index] = updated
        return Result.success(updated)
    }

    override suspend fun cancelEmergencyRequest(requestId: String): Result<EmergencyRequest> {
        return updateEmergencyStatus(requestId, EmergencyStatus.CANCELLED)
    }
}
