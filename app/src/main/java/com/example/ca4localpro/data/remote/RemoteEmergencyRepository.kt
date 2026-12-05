package com.example.ca4localpro.data.remote

import com.example.ca4localpro.data.repository.EmergencyRequest
import com.example.ca4localpro.data.repository.EmergencyRepository
import com.example.ca4localpro.data.repository.EmergencyStatus
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable

@Serializable
data class EmergencyRequestDto(
    val id: String? = null,
    val customer_id: String,
    val customer_name: String? = null,
    val customer_phone: String? = null,
    val category_id: String,
    val category_title: String,
    val problem_description: String,
    val service_address: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val assigned_provider_id: String? = null,
    val assigned_provider_name: String? = null,
    val assigned_provider_phone: String? = null,
    val status: String,
    val created_at: String? = null
)

class RemoteEmergencyRepository : EmergencyRepository {

    private val supabase = SupabaseClientProvider.client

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
        return try {
            val dto = EmergencyRequestDto(
                customer_id = customerId,
                customer_name = customerName,
                customer_phone = customerPhone,
                category_id = categoryId,
                category_title = categoryTitle,
                problem_description = problemDescription,
                service_address = serviceAddress,
                latitude = latitude,
                longitude = longitude,
                status = EmergencyStatus.REQUESTED.name
            )

            val insertedDto = supabase.postgrest["emergency_requests"].insert(dto) {
                select()
            }.decodeSingle<EmergencyRequestDto>()

            Result.success(mapDto(insertedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCustomerEmergencyRequests(customerId: String): Result<List<EmergencyRequest>> {
        return try {
            val dtos = supabase.postgrest["emergency_requests"].select {
                filter { eq("customer_id", customerId) }
            }.decodeList<EmergencyRequestDto>()

            Result.success(dtos.map { mapDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAvailableEmergencyRequests(categoryId: String?): Result<List<EmergencyRequest>> {
        return try {
            val dtos = supabase.postgrest["emergency_requests"].select {
                filter { eq("status", EmergencyStatus.REQUESTED.name) }
            }.decodeList<EmergencyRequestDto>()

            Result.success(dtos.map { mapDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun acceptEmergencyRequest(
        requestId: String,
        providerId: String,
        providerName: String,
        providerPhone: String
    ): Result<EmergencyRequest> {
        return try {
            val updateData = mapOf(
                "assigned_provider_id" to providerId,
                "assigned_provider_name" to providerName,
                "assigned_provider_phone" to providerPhone,
                "status" to EmergencyStatus.PROVIDER_ACCEPTED.name
            )

            val updatedDto = supabase.postgrest["emergency_requests"].update(updateData) {
                select()
                filter {
                    eq("id", requestId)
                    eq("status", EmergencyStatus.REQUESTED.name) // Ensure single provider assignment!
                }
            }.decodeSingle<EmergencyRequestDto>()

            Result.success(mapDto(updatedDto))
        } catch (e: Exception) {
            Result.failure(Exception("Request already accepted by another provider or unavailable."))
        }
    }

    override suspend fun updateEmergencyStatus(
        requestId: String,
        newStatus: EmergencyStatus
    ): Result<EmergencyRequest> {
        return try {
            val updatedDto = supabase.postgrest["emergency_requests"].update(mapOf("status" to newStatus.name)) {
                select()
                filter { eq("id", requestId) }
            }.decodeSingle<EmergencyRequestDto>()

            Result.success(mapDto(updatedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun cancelEmergencyRequest(requestId: String): Result<EmergencyRequest> {
        return updateEmergencyStatus(requestId, EmergencyStatus.CANCELLED)
    }

    private fun mapDto(dto: EmergencyRequestDto): EmergencyRequest {
        val st = try {
            EmergencyStatus.valueOf(dto.status.uppercase())
        } catch (e: Exception) {
            EmergencyStatus.REQUESTED
        }

        return EmergencyRequest(
            id = dto.id ?: "EMG-000",
            customerId = dto.customer_id,
            customerName = dto.customer_name ?: "Customer",
            customerPhone = dto.customer_phone ?: "",
            categoryId = dto.category_id,
            categoryTitle = dto.category_title,
            problemDescription = dto.problem_description,
            serviceAddress = dto.service_address,
            latitude = dto.latitude,
            longitude = dto.longitude,
            assignedProviderId = dto.assigned_provider_id,
            assignedProviderName = dto.assigned_provider_name,
            assignedProviderPhone = dto.assigned_provider_phone,
            status = st,
            createdAt = dto.created_at ?: "Just now"
        )
    }
}
