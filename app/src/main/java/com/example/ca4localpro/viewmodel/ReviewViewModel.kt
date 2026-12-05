package com.example.ca4localpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ca4localpro.data.repository.RatingSummary
import com.example.ca4localpro.data.repository.ReviewItem
import com.example.ca4localpro.data.repository.ReviewRepository
import com.example.ca4localpro.data.repository.SortOption
import com.example.ca4localpro.di.Injection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class SubmitReviewUiState {
    object Idle : SubmitReviewUiState()
    object Submitting : SubmitReviewUiState()
    data class Success(val review: ReviewItem) : SubmitReviewUiState()
    data class Error(val message: String) : SubmitReviewUiState()
}

class ReviewViewModel @JvmOverloads constructor(
    private val reviewRepository: ReviewRepository = Injection.provideReviewRepository()
) : ViewModel() {

    private val _submitState = MutableStateFlow<SubmitReviewUiState>(SubmitReviewUiState.Idle)
    val submitState: StateFlow<SubmitReviewUiState> = _submitState.asStateFlow()

    private val _providerReviews = MutableStateFlow<List<ReviewItem>>(emptyList())
    val providerReviews: StateFlow<List<ReviewItem>> = _providerReviews.asStateFlow()

    private val _ratingSummary = MutableStateFlow(RatingSummary())
    val ratingSummary: StateFlow<RatingSummary> = _ratingSummary.asStateFlow()

    fun loadProviderReviews(providerId: String, filterRating: Int? = null, sortOption: SortOption = SortOption.RATING_DESC) {
        viewModelScope.launch {
            val listResult = reviewRepository.getReviewsForProvider(providerId, filterRating, sortOption)
            listResult.onSuccess { list ->
                _providerReviews.value = list
            }

            val summaryResult = reviewRepository.getRatingSummaryForProvider(providerId)
            summaryResult.onSuccess { summary ->
                _ratingSummary.value = summary
            }
        }
    }

    fun submitReview(
        bookingId: String,
        customerId: String,
        customerName: String,
        providerId: String,
        rating: Float,
        comment: String
    ) {
        if (rating < 1.0f || rating > 5.0f) {
            _submitState.value = SubmitReviewUiState.Error("Please select a rating between 1 and 5 stars.")
            return
        }

        viewModelScope.launch {
            _submitState.value = SubmitReviewUiState.Submitting
            val result = reviewRepository.submitReview(
                bookingId = bookingId,
                customerId = customerId,
                customerName = customerName,
                providerId = providerId,
                rating = rating,
                comment = comment
            )

            result.onSuccess { review ->
                _submitState.value = SubmitReviewUiState.Success(review)
                loadProviderReviews(providerId)
            }.onFailure { e ->
                _submitState.value = SubmitReviewUiState.Error(e.message ?: "Failed to submit review.")
            }
        }
    }

    fun reportReview(reviewId: String, reporterId: String, reason: String) {
        viewModelScope.launch {
            reviewRepository.reportReview(reviewId, reporterId, reason)
        }
    }

    fun resetSubmitState() {
        _submitState.value = SubmitReviewUiState.Idle
    }
}
