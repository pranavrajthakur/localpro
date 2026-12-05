package com.example.ca4localpro.data.remote

import com.example.ca4localpro.data.repository.RatingSummary
import com.example.ca4localpro.data.repository.ReviewItem
import com.example.ca4localpro.data.repository.ReviewRepository
import com.example.ca4localpro.data.repository.ReviewStatus
import com.example.ca4localpro.data.repository.SortOption
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable

@Serializable
data class ReviewDto(
    val id: String? = null,
    val booking_id: String,
    val customer_id: String,
    val customer_name: String? = null,
    val provider_id: String,
    val rating: Float,
    val review_text: String,
    val review_status: String = "PUBLISHED",
    val is_verified_booking: Boolean = true,
    val created_at: String? = null,
    val updated_at: String? = null
)

class RemoteReviewRepository : ReviewRepository {

    private val supabase = SupabaseClientProvider.client

    override suspend fun submitReview(
        bookingId: String,
        customerId: String,
        customerName: String,
        providerId: String,
        rating: Float,
        comment: String
    ): Result<ReviewItem> {
        return try {
            val dto = ReviewDto(
                booking_id = bookingId,
                customer_id = customerId,
                customer_name = customerName,
                provider_id = providerId,
                rating = rating.coerceIn(1.0f, 5.0f),
                review_text = comment,
                review_status = ReviewStatus.PUBLISHED.name,
                is_verified_booking = true
            )

            val insertedDto = supabase.postgrest["reviews"].insert(dto) {
                select()
            }.decodeSingle<ReviewDto>()

            Result.success(mapDto(insertedDto))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getReviewsForProvider(
        providerId: String,
        filterRating: Int?,
        sortOption: SortOption
    ): Result<List<ReviewItem>> {
        return try {
            val dtos = supabase.postgrest["reviews"].select {
                filter {
                    eq("provider_id", providerId)
                    eq("review_status", ReviewStatus.PUBLISHED.name)
                }
            }.decodeList<ReviewDto>()

            var list = dtos.map { mapDto(it) }

            if (filterRating != null && filterRating in 1..5) {
                list = list.filter { it.rating.toInt() == filterRating }
            }

            list = when (sortOption) {
                SortOption.RATING_DESC -> list.sortedByDescending { it.rating }
                SortOption.PRICE_ASC -> list.sortedBy { it.rating }
                SortOption.PRICE_DESC -> list.sortedByDescending { it.rating }
                SortOption.DISTANCE_ASC -> list
            }

            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getRatingSummaryForProvider(providerId: String): Result<RatingSummary> {
        return try {
            val dtos = supabase.postgrest["reviews"].select {
                filter {
                    eq("provider_id", providerId)
                    eq("review_status", ReviewStatus.PUBLISHED.name)
                }
            }.decodeList<ReviewDto>()

            if (dtos.isEmpty()) {
                return Result.success(RatingSummary(averageRating = 4.8f, reviewCount = 0))
            }

            val avg = dtos.map { it.rating }.average().toFloat()
            val dist = mutableMapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0)
            dtos.forEach { r ->
                val star = r.rating.toInt().coerceIn(1, 5)
                dist[star] = (dist[star] ?: 0) + 1
            }

            Result.success(
                RatingSummary(
                    averageRating = (avg * 10).toInt() / 10.0f,
                    reviewCount = dtos.size,
                    starDistribution = dist
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun reportReview(
        reviewId: String,
        reporterId: String,
        reason: String
    ): Result<Unit> {
        return try {
            val reportMap = mapOf(
                "review_id" to reviewId,
                "reporter_id" to reporterId,
                "reason" to reason
            )
            supabase.postgrest["review_reports"].insert(reportMap)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapDto(dto: ReviewDto): ReviewItem {
        val st = try {
            ReviewStatus.valueOf(dto.review_status.uppercase())
        } catch (e: Exception) {
            ReviewStatus.PUBLISHED
        }

        return ReviewItem(
            id = dto.id ?: "REV-000",
            bookingId = dto.booking_id,
            customerId = dto.customer_id,
            customerName = dto.customer_name ?: "Customer",
            providerId = dto.provider_id,
            rating = dto.rating,
            comment = dto.review_text,
            status = st,
            isVerifiedBooking = dto.is_verified_booking,
            createdAt = dto.created_at ?: "Just now",
            updatedAt = dto.updated_at ?: "Just now"
        )
    }
}
