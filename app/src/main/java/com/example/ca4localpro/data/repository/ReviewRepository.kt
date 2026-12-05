package com.example.ca4localpro.data.repository

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class ReviewStatus(val displayName: String) {
    PUBLISHED("Published"),
    PENDING_MODERATION("Under Review"),
    HIDDEN("Hidden")
}

@Immutable
@Serializable
data class ReviewItem(
    val id: String,
    val bookingId: String,
    val customerId: String,
    val customerName: String,
    val providerId: String,
    val rating: Float,
    val comment: String,
    val status: ReviewStatus = ReviewStatus.PUBLISHED,
    val isVerifiedBooking: Boolean = true,
    val createdAt: String = "Just now",
    val updatedAt: String = "Just now"
)

@Immutable
@Serializable
data class RatingSummary(
    val averageRating: Float = 0.0f,
    val reviewCount: Int = 0,
    val starDistribution: Map<Int, Int> = mapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0)
)

interface ReviewRepository {
    suspend fun submitReview(
        bookingId: String,
        customerId: String,
        customerName: String,
        providerId: String,
        rating: Float,
        comment: String
    ): Result<ReviewItem>

    suspend fun getReviewsForProvider(
        providerId: String,
        filterRating: Int? = null,
        sortOption: SortOption = SortOption.RATING_DESC
    ): Result<List<ReviewItem>>

    suspend fun getRatingSummaryForProvider(providerId: String): Result<RatingSummary>

    suspend fun reportReview(
        reviewId: String,
        reporterId: String,
        reason: String
    ): Result<Unit>
}

class MockReviewRepository : ReviewRepository {

    private val reviews = mutableListOf(
        ReviewItem(
            id = "REV-101",
            bookingId = "LP-8412",
            customerId = "c101",
            customerName = "Rahul Sharma",
            providerId = "p3",
            rating = 5.0f,
            comment = "Extremely skilled electrical engineer. Solved a complex wiring fault instantly!",
            status = ReviewStatus.PUBLISHED,
            isVerifiedBooking = true,
            createdAt = "2 days ago"
        ),
        ReviewItem(
            id = "REV-102",
            bookingId = "LP-7910",
            customerId = "c102",
            customerName = "Priya Verma",
            providerId = "p1",
            rating = 4.5f,
            comment = "Arrived on time and fixed bathroom leak cleanly. Very polite pro.",
            status = ReviewStatus.PUBLISHED,
            isVerifiedBooking = true,
            createdAt = "3 days ago"
        ),
        ReviewItem(
            id = "REV-103",
            bookingId = "LP-7501",
            customerId = "c103",
            customerName = "Amit Mehta",
            providerId = "p2",
            rating = 5.0f,
            comment = "Excellent AC jet servicing! Cooling is back like brand new.",
            status = ReviewStatus.PUBLISHED,
            isVerifiedBooking = true,
            createdAt = "5 days ago"
        )
    )

    override suspend fun submitReview(
        bookingId: String,
        customerId: String,
        customerName: String,
        providerId: String,
        rating: Float,
        comment: String
    ): Result<ReviewItem> {
        // Enforce 1 review per booking
        if (reviews.any { it.bookingId == bookingId }) {
            return Result.failure(Exception("Review already submitted for this booking."))
        }

        val clampedRating = rating.coerceIn(1.0f, 5.0f)
        val newReview = ReviewItem(
            id = "REV-${(100..999).random()}",
            bookingId = bookingId,
            customerId = customerId,
            customerName = customerName,
            providerId = providerId,
            rating = clampedRating,
            comment = comment.ifBlank { "Great service!" },
            status = ReviewStatus.PUBLISHED,
            isVerifiedBooking = true,
            createdAt = "Just now"
        )
        reviews.add(0, newReview)
        return Result.success(newReview)
    }

    override suspend fun getReviewsForProvider(
        providerId: String,
        filterRating: Int?,
        sortOption: SortOption
    ): Result<List<ReviewItem>> {
        var list = reviews.filter { (it.providerId == providerId || providerId.isBlank()) && it.status == ReviewStatus.PUBLISHED }

        if (filterRating != null && filterRating in 1..5) {
            list = list.filter { it.rating.toInt() == filterRating }
        }

        list = when (sortOption) {
            SortOption.RATING_DESC -> list.sortedByDescending { it.rating }
            SortOption.PRICE_ASC -> list.sortedBy { it.rating }
            SortOption.PRICE_DESC -> list.sortedByDescending { it.rating }
            SortOption.DISTANCE_ASC -> list
        }

        return Result.success(list)
    }

    override suspend fun getRatingSummaryForProvider(providerId: String): Result<RatingSummary> {
        val list = reviews.filter { (it.providerId == providerId || providerId.isBlank()) && it.status == ReviewStatus.PUBLISHED }
        if (list.isEmpty()) {
            return Result.success(RatingSummary(averageRating = 4.8f, reviewCount = 0))
        }

        val avg = list.map { it.rating }.average().toFloat()
        val dist = mutableMapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0)
        list.forEach { r ->
            val star = r.rating.toInt().coerceIn(1, 5)
            dist[star] = (dist[star] ?: 0) + 1
        }

        return Result.success(
            RatingSummary(
                averageRating = (avg * 10).toInt() / 10.0f,
                reviewCount = list.size,
                starDistribution = dist
            )
        )
    }

    override suspend fun reportReview(
        reviewId: String,
        reporterId: String,
        reason: String
    ): Result<Unit> {
        return Result.success(Unit)
    }
}
