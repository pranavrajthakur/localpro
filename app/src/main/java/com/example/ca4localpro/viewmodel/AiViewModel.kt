package com.example.ca4localpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ca4localpro.data.model.ServiceProvider
import com.example.ca4localpro.data.repository.*
import com.example.ca4localpro.di.Injection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AiSearchUiState {
    object Idle : AiSearchUiState()
    object Analyzing : AiSearchUiState()
    data class IntentResolved(val intent: AiSearchIntent) : AiSearchUiState()
    data class ClarificationNeeded(val message: String) : AiSearchUiState()
    data class Error(val message: String) : AiSearchUiState()
}

class AiViewModel @JvmOverloads constructor(
    private val aiRepository: AiRepository = Injection.provideAiRepository(),
    private val serviceRepository: ServiceRepository = Injection.provideServiceRepository()
) : ViewModel() {

    private val _searchUiState = MutableStateFlow<AiSearchUiState>(AiSearchUiState.Idle)
    val searchUiState: StateFlow<AiSearchUiState> = _searchUiState.asStateFlow()

    private val _aiRecommendedProviders = MutableStateFlow<List<ServiceProvider>>(emptyList())
    val aiRecommendedProviders: StateFlow<List<ServiceProvider>> = _aiRecommendedProviders.asStateFlow()

    private val _aiReviewSummary = MutableStateFlow<AiReviewSummary?>(null)
    val aiReviewSummary: StateFlow<AiReviewSummary?> = _aiReviewSummary.asStateFlow()

    fun analyzeNaturalLanguageSearch(query: String) {
        if (query.isBlank()) {
            _searchUiState.value = AiSearchUiState.Idle
            return
        }

        viewModelScope.launch {
            _searchUiState.value = AiSearchUiState.Analyzing
            val result = aiRepository.parseNaturalLanguageQuery(query)

            result.onSuccess { intent ->
                if (intent.confidence < 0.5f) {
                    _searchUiState.value = AiSearchUiState.ClarificationNeeded(
                        "I'm not completely sure about your request. Could you specify if you need Plumbing, Electrical, AC Repair, or Cleaning?"
                    )
                } else {
                    _searchUiState.value = AiSearchUiState.IntentResolved(intent)
                    loadSmartRecommendations(intent.category, query)
                }
            }.onFailure {
                // Seamless fallback to keyword search
                _searchUiState.value = AiSearchUiState.Error("AI search temporarily unavailable. Switching to standard keyword search.")
            }
        }
    }

    private fun loadSmartRecommendations(categoryId: String, query: String) {
        viewModelScope.launch {
            val listResult = serviceRepository.searchProvidersFiltered(
                query = query,
                categoryId = if (categoryId == "all") null else categoryId,
                sortOption = SortOption.RATING_DESC
            )
            listResult.onSuccess { list ->
                _aiRecommendedProviders.value = list
            }
        }
    }

    fun loadAiReviewSummary(providerId: String, reviews: List<ReviewItem>) {
        viewModelScope.launch {
            val result = aiRepository.getAiReviewSummary(providerId, reviews)
            result.onSuccess { summary ->
                _aiReviewSummary.value = summary
            }
        }
    }

    fun resetState() {
        _searchUiState.value = AiSearchUiState.Idle
        _aiRecommendedProviders.value = emptyList()
    }
}
