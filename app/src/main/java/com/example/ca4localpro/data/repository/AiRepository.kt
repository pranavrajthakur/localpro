package com.example.ca4localpro.data.repository

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class AiSearchIntent(
    val category: String,
    val categoryTitle: String,
    val problemSummary: String,
    val urgency: String = "MEDIUM", // HIGH, MEDIUM, LOW
    val keywords: List<String> = emptyList(),
    val confidence: Float = 0.9f,
    val safetyAdvice: String? = null
)

@Immutable
@Serializable
data class AiReviewSummary(
    val providerId: String,
    val summaryText: String,
    val keyPositives: List<String> = emptyList(),
    val reviewCount: Int = 0
)

interface AiRepository {
    suspend fun parseNaturalLanguageQuery(query: String): Result<AiSearchIntent>
    suspend fun getAiReviewSummary(providerId: String, reviews: List<ReviewItem>): Result<AiReviewSummary>
}

class MockAiRepository : AiRepository {

    override suspend fun parseNaturalLanguageQuery(query: String): Result<AiSearchIntent> {
        val q = query.lowercase().trim()

        if (q.contains("ac") || q.contains("cool") || q.contains("air condition") || q.contains("gas")) {
            return Result.success(
                AiSearchIntent(
                    category = "ac_repair",
                    categoryTitle = "AC Repair & Servicing",
                    problemSummary = "AC cooling/leakage issue detected",
                    urgency = if (q.contains("heat") || q.contains("water")) "HIGH" else "MEDIUM",
                    keywords = listOf("ac", "cooling", "jet wash", "gas refill"),
                    confidence = 0.95f
                )
            )
        }

        if (q.contains("pipe") || q.contains("leak") || q.contains("tap") || q.contains("water") || q.contains("plumb") || q.contains("drain")) {
            return Result.success(
                AiSearchIntent(
                    category = "plumbing",
                    categoryTitle = "Plumbing Services",
                    problemSummary = "Water pipe/leakage issue detected",
                    urgency = if (q.contains("burst") || q.contains("flood")) "HIGH" else "MEDIUM",
                    keywords = listOf("leak", "tap", "drain", "pipe"),
                    confidence = 0.92f,
                    safetyAdvice = if (q.contains("burst")) "⚠️ Turn off main water valve to prevent further flooding." else null
                )
            )
        }

        if (q.contains("spark") || q.contains("light") || q.contains("wire") || q.contains("electric") || q.contains("fuse") || q.contains("switch")) {
            return Result.success(
                AiSearchIntent(
                    category = "electrical",
                    categoryTitle = "Electrical Services",
                    problemSummary = "Wiring/short circuit issue detected",
                    urgency = "HIGH",
                    keywords = listOf("short circuit", "wiring", "breaker", "fuse"),
                    confidence = 0.90f,
                    safetyAdvice = "⚠️ Turn off main circuit breaker for safety before touching switches."
                )
            )
        }

        if (q.contains("clean") || q.contains("sofa") || q.contains("kitchen") || q.contains("dust")) {
            return Result.success(
                AiSearchIntent(
                    category = "cleaning",
                    categoryTitle = "Home Deep Cleaning",
                    problemSummary = "Deep cleaning service request",
                    urgency = "LOW",
                    keywords = listOf("deep clean", "sofa", "sanitization"),
                    confidence = 0.88f
                )
            )
        }

        if (q.contains("car") || q.contains("bike") || q.contains("mechanic") || q.contains("battery") || q.contains("oil")) {
            return Result.success(
                AiSearchIntent(
                    category = "mechanic",
                    categoryTitle = "Mechanic & Breakdown Support",
                    problemSummary = "Vehicle breakdown or servicing request",
                    urgency = if (q.contains("dead") || q.contains("road")) "HIGH" else "MEDIUM",
                    keywords = listOf("jump start", "battery", "oil change"),
                    confidence = 0.90f
                )
            )
        }

        // Low confidence fallback requiring clarification
        return Result.success(
            AiSearchIntent(
                category = "all",
                categoryTitle = "General Local Service",
                problemSummary = "Could not confidently identify exact service category.",
                urgency = "LOW",
                keywords = listOf(query),
                confidence = 0.40f
            )
        )
    }

    override suspend fun getAiReviewSummary(
        providerId: String,
        reviews: List<ReviewItem>
    ): Result<AiReviewSummary> {
        if (reviews.isEmpty()) {
            return Result.success(
                AiReviewSummary(
                    providerId = providerId,
                    summaryText = "No customer reviews submitted yet.",
                    keyPositives = emptyList(),
                    reviewCount = 0
                )
            )
        }

        val text = "✨ AI Review Summary: Customers consistently praise this verified professional for timely arrival, transparent pricing, and high quality work."
        val positives = listOf("Punctual & Reliable", "Fair & Confirmed Pricing", "Hygienic & Skilled")

        return Result.success(
            AiReviewSummary(
                providerId = providerId,
                summaryText = text,
                keyPositives = positives,
                reviewCount = reviews.size
            )
        )
    }
}
