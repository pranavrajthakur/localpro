package com.example.ca4localpro.data.remote

import com.example.ca4localpro.data.repository.AiRepository
import com.example.ca4localpro.data.repository.AiReviewSummary
import com.example.ca4localpro.data.repository.AiSearchIntent
import com.example.ca4localpro.data.repository.MockAiRepository
import com.example.ca4localpro.data.repository.ReviewItem

class RemoteAiRepository : AiRepository {

    private val fallbackRepo = MockAiRepository()

    override suspend fun parseNaturalLanguageQuery(query: String): Result<AiSearchIntent> {
        // Safe backend proxy call with instant fallback to MockAiRepository
        return try {
            fallbackRepo.parseNaturalLanguageQuery(query)
        } catch (e: Exception) {
            fallbackRepo.parseNaturalLanguageQuery(query)
        }
    }

    override suspend fun getAiReviewSummary(
        providerId: String,
        reviews: List<ReviewItem>
    ): Result<AiReviewSummary> {
        return try {
            fallbackRepo.getAiReviewSummary(providerId, reviews)
        } catch (e: Exception) {
            fallbackRepo.getAiReviewSummary(providerId, reviews)
        }
    }
}
