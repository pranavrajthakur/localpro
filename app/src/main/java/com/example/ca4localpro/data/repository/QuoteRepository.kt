package com.example.ca4localpro.data.repository

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class QuoteRequestStatus(val displayName: String) {
    OPEN("Accepting Quotes"),
    ACCEPTED("Quote Accepted"),
    CLOSED("Closed"),
    CANCELLED("Cancelled")
}

@Immutable
@Serializable
data class QuoteRequest(
    val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val categoryId: String,
    val categoryTitle: String,
    val description: String,
    val serviceAddress: String,
    val preferredDate: String,
    val preferredTime: String,
    val status: QuoteRequestStatus = QuoteRequestStatus.OPEN,
    val acceptedQuotationId: String? = null,
    val quotationsCount: Int = 0,
    val createdAt: String = "Just now"
)

@Immutable
@Serializable
data class ProviderQuotation(
    val id: String,
    val requestId: String,
    val providerId: String,
    val providerName: String,
    val providerPhone: String,
    val providerRating: Float = 4.8f,
    val isVerified: Boolean = true,
    val proposedPrice: Double,
    val estimatedCompletionTime: String,
    val providerNote: String,
    val createdAt: String = "Just now"
)

interface QuoteRepository {
    suspend fun createQuoteRequest(
        customerId: String,
        customerName: String,
        customerPhone: String,
        categoryId: String,
        categoryTitle: String,
        description: String,
        serviceAddress: String,
        preferredDate: String,
        preferredTime: String
    ): Result<QuoteRequest>

    suspend fun getCustomerQuoteRequests(customerId: String): Result<List<QuoteRequest>>
    suspend fun getOpenQuoteRequests(categoryId: String? = null): Result<List<QuoteRequest>>
    
    suspend fun submitProviderQuotation(
        requestId: String,
        providerId: String,
        providerName: String,
        providerPhone: String,
        providerRating: Float,
        isVerified: Boolean,
        proposedPrice: Double,
        estimatedCompletionTime: String,
        providerNote: String
    ): Result<ProviderQuotation>

    suspend fun getQuotationsForRequest(requestId: String): Result<List<ProviderQuotation>>
    
    suspend fun acceptQuotation(
        quoteRequest: QuoteRequest,
        quotation: ProviderQuotation,
        bookingRepository: BookingRepository
    ): Result<Booking>
}

class MockQuoteRepository : QuoteRepository {
    private val requests = mutableListOf(
        QuoteRequest(
            id = "Q-301",
            customerId = "c101",
            customerName = "Rahul Sharma",
            customerPhone = "+91 98765 43210",
            categoryId = "plumbing",
            categoryTitle = "Plumbing",
            description = "Complete bathroom fitting replacement and custom shower panel installation.",
            serviceAddress = "42 Park Street, Connaught Place",
            preferredDate = "Tomorrow",
            preferredTime = "10:00 AM",
            status = QuoteRequestStatus.OPEN,
            quotationsCount = 2,
            createdAt = "1 hour ago"
        )
    )

    private val quotations = mutableListOf(
        ProviderQuotation(
            id = "PQ-101",
            requestId = "Q-301",
            providerId = "p1",
            providerName = "Raj Plumbing & Sanitary Work",
            providerPhone = "+91 98765 43210",
            providerRating = 4.8f,
            isVerified = true,
            proposedPrice = 1200.0,
            estimatedCompletionTime = "2 hours",
            providerNote = "Price includes all labor and sealing materials.",
            createdAt = "30 mins ago"
        ),
        ProviderQuotation(
            id = "PQ-102",
            requestId = "Q-301",
            providerId = "p3",
            providerName = "SparkFix Plumbing & Hardware",
            providerPhone = "+91 99887 76655",
            providerRating = 4.6f,
            isVerified = true,
            proposedPrice = 999.0,
            estimatedCompletionTime = "1.5 hours",
            providerNote = "Available tomorrow morning 10 AM. Free inspection included.",
            createdAt = "15 mins ago"
        )
    )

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
        val req = QuoteRequest(
            id = "Q-${(100..999).random()}",
            customerId = customerId,
            customerName = customerName,
            customerPhone = customerPhone,
            categoryId = categoryId,
            categoryTitle = categoryTitle,
            description = description,
            serviceAddress = serviceAddress,
            preferredDate = preferredDate,
            preferredTime = preferredTime,
            status = QuoteRequestStatus.OPEN,
            quotationsCount = 0,
            createdAt = "Just now"
        )
        requests.add(0, req)
        return Result.success(req)
    }

    override suspend fun getCustomerQuoteRequests(customerId: String): Result<List<QuoteRequest>> {
        return Result.success(requests.filter { it.customerId == customerId || customerId.isBlank() })
    }

    override suspend fun getOpenQuoteRequests(categoryId: String?): Result<List<QuoteRequest>> {
        return Result.success(requests.filter { it.status == QuoteRequestStatus.OPEN })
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
        val quotation = ProviderQuotation(
            id = "PQ-${(100..999).random()}",
            requestId = requestId,
            providerId = providerId,
            providerName = providerName,
            providerPhone = providerPhone,
            providerRating = providerRating,
            isVerified = isVerified,
            proposedPrice = proposedPrice,
            estimatedCompletionTime = estimatedCompletionTime,
            providerNote = providerNote,
            createdAt = "Just now"
        )
        quotations.add(0, quotation)

        // Increment count
        val index = requests.indexOfFirst { it.id == requestId }
        if (index != -1) {
            val req = requests[index]
            requests[index] = req.copy(quotationsCount = req.quotationsCount + 1)
        }

        return Result.success(quotation)
    }

    override suspend fun getQuotationsForRequest(requestId: String): Result<List<ProviderQuotation>> {
        return Result.success(quotations.filter { it.requestId == requestId })
    }

    override suspend fun acceptQuotation(
        quoteRequest: QuoteRequest,
        quotation: ProviderQuotation,
        bookingRepository: BookingRepository
    ): Result<Booking> {
        val reqIndex = requests.indexOfFirst { it.id == quoteRequest.id }
        if (reqIndex != -1) {
            val req = requests[reqIndex]
            if (req.status != QuoteRequestStatus.OPEN) {
                return Result.failure(Exception("Quote request is no longer open."))
            }
            requests[reqIndex] = req.copy(
                status = QuoteRequestStatus.ACCEPTED,
                acceptedQuotationId = quotation.id
            )
        }

        // Convert accepted quote into a confirmed booking preserving agreed quotation price!
        return bookingRepository.createBooking(
            customerId = quoteRequest.customerId,
            customerName = quoteRequest.customerName,
            customerPhone = quoteRequest.customerPhone,
            providerId = quotation.providerId,
            providerName = quotation.providerName,
            providerPhone = quotation.providerPhone,
            serviceId = "custom_quote_${quoteRequest.id}",
            serviceName = "Custom Service: ${quoteRequest.categoryTitle}",
            description = quoteRequest.description,
            serviceAddress = quoteRequest.serviceAddress,
            preferredDate = quoteRequest.preferredDate,
            preferredTime = quoteRequest.preferredTime,
            estimatedPrice = quotation.proposedPrice
        )
    }
}
