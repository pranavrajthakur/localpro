package com.example.ca4localpro.data.remote

import com.example.ca4localpro.data.repository.*
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable

@Serializable
data class QuoteRequestDto(
    val id: String? = null,
    val customer_id: String,
    val customer_name: String? = null,
    val customer_phone: String? = null,
    val category_id: String,
    val category_title: String,
    val description: String,
    val service_address: String,
    val preferred_date: String,
    val preferred_time: String,
    val status: String,
    val accepted_quotation_id: String? = null,
    val created_at: String? = null
)

@Serializable
data class ProviderQuotationDto(
    val id: String? = null,
    val request_id: String,
    val provider_id: String,
    val provider_name: String? = null,
    val provider_phone: String? = null,
    val provider_rating: Float = 4.8f,
    val is_verified: Boolean = true,
    val proposed_price: Double,
    val estimated_completion_time: String,
    val provider_note: String,
    val created_at: String? = null
)

class RemoteQuoteRepository : QuoteRepository {

    private val supabase = SupabaseClientProvider.client

    override suspend fun createQuoteRequest(
        customerId: String,
        customerName: String,
        customerPhone: String,
        categoryId: String,
        categoryTitle: String,
        description: String,
        serviceAddress: String,
        preferredDate: String,
        preferredTime: String
    ): Result<QuoteRequest> {
        return try {
            val dto = QuoteRequestDto(
                customer_id = customerId,
                customer_name = customerName,
                customer_phone = customerPhone,
                category_id = categoryId,
                category_title = categoryTitle,
                description = description,
                service_address = serviceAddress,
                preferred_date = preferredDate,
                preferred_time = preferredTime,
                status = QuoteRequestStatus.OPEN.name
            )

            val insertedDto = supabase.postgrest["custom_quote_requests"].insert(dto) {
                select()
            }.decodeSingle<QuoteRequestDto>()

            Result.success(mapRequestDto(insertedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCustomerQuoteRequests(customerId: String): Result<List<QuoteRequest>> {
        return try {
            val dtos = supabase.postgrest["custom_quote_requests"].select {
                filter { eq("customer_id", customerId) }
            }.decodeList<QuoteRequestDto>()

            Result.success(dtos.map { mapRequestDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getOpenQuoteRequests(categoryId: String?): Result<List<QuoteRequest>> {
        return try {
            val dtos = supabase.postgrest["custom_quote_requests"].select {
                filter { eq("status", QuoteRequestStatus.OPEN.name) }
            }.decodeList<QuoteRequestDto>()

            Result.success(dtos.map { mapRequestDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun submitProviderQuotation(
        requestId: String,
        providerId: String,
        providerName: String,
        providerPhone: String,
        providerRating: Float,
        isVerified: Boolean,
        proposedPrice: Double,
        estimatedCompletionTime: String,
        providerNote: String
    ): Result<ProviderQuotation> {
        return try {
            val dto = ProviderQuotationDto(
                request_id = requestId,
                provider_id = providerId,
                provider_name = providerName,
                provider_phone = providerPhone,
                provider_rating = providerRating,
                is_verified = isVerified,
                proposed_price = proposedPrice,
                estimated_completion_time = estimatedCompletionTime,
                provider_note = providerNote
            )

            val insertedDto = supabase.postgrest["provider_quotations"].insert(dto) {
                select()
            }.decodeSingle<ProviderQuotationDto>()

            Result.success(mapQuotationDto(insertedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getQuotationsForRequest(requestId: String): Result<List<ProviderQuotation>> {
        return try {
            val dtos = supabase.postgrest["provider_quotations"].select {
                filter { eq("request_id", requestId) }
            }.decodeList<ProviderQuotationDto>()

            Result.success(dtos.map { mapQuotationDto(it) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun acceptQuotation(
        quoteRequest: QuoteRequest,
        quotation: ProviderQuotation,
        bookingRepository: BookingRepository
    ): Result<Booking> {
        return try {
            // Update request status to ACCEPTED
            supabase.postgrest["custom_quote_requests"].update(
                mapOf(
                    "status" to QuoteRequestStatus.ACCEPTED.name,
                    "accepted_quotation_id" to quotation.id
                )
            ) {
                filter {
                    eq("id", quoteRequest.id)
                    eq("status", QuoteRequestStatus.OPEN.name)
                }
            }

            // Create booking preserving agreed quotation price!
            bookingRepository.createBooking(
                customerId = quoteRequest.customerId,
                customerName = quoteRequest.customerName,
                customerPhone = quoteRequest.customerPhone,
                providerId = quotation.providerId,
                providerName = quotation.providerName,
                providerPhone = quotation.providerPhone,
                serviceId = "custom_quote_${quoteRequest.id}",
                serviceName = "Custom Quote: ${quoteRequest.categoryTitle}",
                description = quoteRequest.description,
                serviceAddress = quoteRequest.serviceAddress,
                preferredDate = quoteRequest.preferredDate,
                preferredTime = quoteRequest.preferredTime,
                estimatedPrice = quotation.proposedPrice
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapRequestDto(dto: QuoteRequestDto): QuoteRequest {
        val st = try {
            QuoteRequestStatus.valueOf(dto.status.uppercase())
        } catch (e: Exception) {
            QuoteRequestStatus.OPEN
        }

        return QuoteRequest(
            id = dto.id ?: "Q-000",
            customerId = dto.customer_id,
            customerName = dto.customer_name ?: "Customer",
            customerPhone = dto.customer_phone ?: "",
            categoryId = dto.category_id,
            categoryTitle = dto.category_title,
            description = dto.description,
            serviceAddress = dto.service_address,
            preferredDate = dto.preferred_date,
            preferredTime = dto.preferred_time,
            status = st,
            acceptedQuotationId = dto.accepted_quotation_id,
            createdAt = dto.created_at ?: "Just now"
        )
    }

    private fun mapQuotationDto(dto: ProviderQuotationDto): ProviderQuotation {
        return ProviderQuotation(
            id = dto.id ?: "PQ-000",
            requestId = dto.request_id,
            providerId = dto.provider_id,
            providerName = dto.provider_name ?: "Provider",
            providerPhone = dto.provider_phone ?: "",
            providerRating = dto.provider_rating,
            isVerified = dto.is_verified,
            proposedPrice = dto.proposed_price,
            estimatedCompletionTime = dto.estimated_completion_time,
            providerNote = dto.provider_note,
            createdAt = dto.created_at ?: "Just now"
        )
    }
}
