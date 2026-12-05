package com.example.ca4localpro.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ca4localpro.data.auth.AuthRepository
import com.example.ca4localpro.data.auth.DefaultAuthRepository
import com.example.ca4localpro.di.Injection
import com.example.ca4localpro.data.local.AuthSessionManager
import com.example.ca4localpro.data.model.*
import com.example.ca4localpro.data.repository.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AuthViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = DefaultAuthRepository(
        authDataSource = Injection.provideAuthDataSource(),
        sessionManager = AuthSessionManager(application)
    )
) : AndroidViewModel(application) {

    val authState: StateFlow<AuthState> = authRepository.authState

    val currentUser: StateFlow<UserProfile?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    var loginPhone = MutableStateFlow("")
    var loginPassword = MutableStateFlow("")

    var registerName = MutableStateFlow("")
    var registerPhone = MutableStateFlow("")
    var registerPassword = MutableStateFlow("")
    var registerConfirmPassword = MutableStateFlow("")
    var registerRole = MutableStateFlow(UserRole.CUSTOMER)

    var otpToken = MutableStateFlow("")

    var forgotPasswordPhone = MutableStateFlow("")
    var resetNewPassword = MutableStateFlow("")
    var resetConfirmPassword = MutableStateFlow("")

    var authMessage = MutableStateFlow<String?>(null)
    var authError = MutableStateFlow<String?>(null)
    var isLoading = MutableStateFlow(false)

    fun checkSession() {
        viewModelScope.launch {
            authRepository.checkSession()
        }
    }

    fun loginWithPhone(onSuccess: () -> Unit) {
        val phone = loginPhone.value.trim()
        val password = loginPassword.value

        val digits = phone.filter { it.isDigit() }
        if (digits.length < 10) {
            authError.value = "Please enter a valid 10-digit phone number"
            return
        }
        if (password.length < 6) {
            authError.value = "Password must be at least 6 characters"
            return
        }

        isLoading.value = true
        authError.value = null

        viewModelScope.launch {
            val result = authRepository.loginWithPhone(phone, password)
            isLoading.value = false
            result.onSuccess {
                authError.value = null
                onSuccess()
            }.onFailure { exception ->
                authError.value = exception.message ?: "Authentication failed. Please check your phone number and password."
            }
        }
    }

    fun sendRegistrationOtp(onNavigateToVerifyOtp: () -> Unit) {
        val name = registerName.value.trim()
        val phone = registerPhone.value.trim()
        val password = registerPassword.value
        val confirmPassword = registerConfirmPassword.value
        val role = registerRole.value

        if (name.isBlank()) {
            authError.value = "Please enter your full name"
            return
        }
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 10) {
            authError.value = "Please enter a valid 10-digit phone number"
            return
        }
        if (password.length < 6) {
            authError.value = "Password must be at least 6 characters"
            return
        }
        if (confirmPassword.isNotEmpty() && password != confirmPassword) {
            authError.value = "Passwords do not match"
            return
        }
        if (role == UserRole.ADMIN) {
            authError.value = "Admin account creation is restricted"
            return
        }

        isLoading.value = true
        authError.value = null

        viewModelScope.launch {
            val result = authRepository.sendPhoneOtp(phone)
            isLoading.value = false
            result.onSuccess {
                authMessage.value = "OTP sent to +91 $digits. Please verify to complete registration."
                onNavigateToVerifyOtp()
            }.onFailure { exception ->
                authError.value = exception.message ?: "Failed to send OTP to phone number."
            }
        }
    }

    fun verifyOtpAndCompleteRegistration(onSuccess: () -> Unit) {
        val name = registerName.value.trim()
        val phone = registerPhone.value.trim()
        val password = registerPassword.value
        val role = registerRole.value
        val code = otpToken.value.trim()

        if (code.length < 6) {
            authError.value = "Please enter the 6-digit OTP code"
            return
        }

        isLoading.value = true
        authError.value = null

        viewModelScope.launch {
            val verifyResult = authRepository.verifyPhoneOtp(phone, code)
            if (verifyResult.isSuccess) {
                val regResult = authRepository.registerWithPhone(name, phone, password, role)
                isLoading.value = false
                regResult.onSuccess {
                    otpToken.value = ""
                    onSuccess()
                }.onFailure { exception ->
                    authError.value = exception.message ?: "Registration failed after OTP verification."
                }
            } else {
                isLoading.value = false
                authError.value = verifyResult.exceptionOrNull()?.message ?: "Invalid OTP code. Please try again."
            }
        }
    }

    fun sendPasswordResetOtp(onNavigateToVerifyOtp: () -> Unit) {
        val phone = forgotPasswordPhone.value.trim()
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 10) {
            authError.value = "Please enter a valid 10-digit phone number"
            return
        }

        isLoading.value = true
        authError.value = null

        viewModelScope.launch {
            val result = authRepository.resetPasswordForPhone(phone)
            isLoading.value = false
            result.onSuccess {
                authMessage.value = "Password reset OTP sent to +91 $digits."
                onNavigateToVerifyOtp()
            }.onFailure { exception ->
                authError.value = exception.message ?: "Failed to send password reset OTP."
            }
        }
    }

    fun verifyResetOtp(onNavigateToResetPassword: () -> Unit) {
        val phone = forgotPasswordPhone.value.trim()
        val code = otpToken.value.trim()

        if (code.length < 6) {
            authError.value = "Please enter the 6-digit OTP code"
            return
        }

        isLoading.value = true
        authError.value = null

        viewModelScope.launch {
            val result = authRepository.verifyPhoneOtp(phone, code)
            isLoading.value = false
            result.onSuccess {
                otpToken.value = ""
                onNavigateToResetPassword()
            }.onFailure { exception ->
                authError.value = exception.message ?: "Invalid OTP code. Please try again."
            }
        }
    }

    fun updatePassword(onSuccess: () -> Unit) {
        val newPassword = resetNewPassword.value
        val confirmPassword = resetConfirmPassword.value

        if (newPassword.length < 6) {
            authError.value = "Password must be at least 6 characters"
            return
        }
        if (newPassword != confirmPassword) {
            authError.value = "Passwords do not match"
            return
        }

        isLoading.value = true
        authError.value = null

        viewModelScope.launch {
            val result = authRepository.updatePassword(newPassword)
            isLoading.value = false
            result.onSuccess {
                authMessage.value = "Password successfully updated! Please sign in with your new password."
                resetNewPassword.value = ""
                resetConfirmPassword.value = ""
                onSuccess()
            }.onFailure { exception ->
                authError.value = exception.message ?: "Failed to update password. Please try again."
            }
        }
    }

    fun logout(onSuccess: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            loginPhone.value = ""
            loginPassword.value = ""
            registerName.value = ""
            registerPhone.value = ""
            registerPassword.value = ""
            registerConfirmPassword.value = ""
            forgotPasswordPhone.value = ""
            resetNewPassword.value = ""
            resetConfirmPassword.value = ""
            otpToken.value = ""
            authError.value = null
            authMessage.value = null
            onSuccess()
        }
    }

    fun switchRole() {
        authRepository.switchRole()
    }
}

// Home ViewModel
class HomeViewModel @JvmOverloads constructor(
    private val serviceRepository: ServiceRepository = Injection.provideServiceRepository()
) : ViewModel() {

    private val _categories = MutableStateFlow<List<ServiceCategory>>(emptyList())
    val categories: StateFlow<List<ServiceCategory>> = _categories.asStateFlow()

    private val _nearbyProviders = MutableStateFlow<List<ServiceProvider>>(emptyList())
    val nearbyProviders: StateFlow<List<ServiceProvider>> = _nearbyProviders.asStateFlow()

    private val _recommendedProviders = MutableStateFlow<List<ServiceProvider>>(emptyList())
    val recommendedProviders: StateFlow<List<ServiceProvider>> = _recommendedProviders.asStateFlow()

    private val _emergencyProviders = MutableStateFlow<List<ServiceProvider>>(emptyList())
    val emergencyProviders: StateFlow<List<ServiceProvider>> = _emergencyProviders.asStateFlow()

    val currentAddress = MutableStateFlow("42 Park Street, Connaught Place")
    val searchQuery = MutableStateFlow("")

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _categories.value = serviceRepository.getCategories().getOrDefault(emptyList())
            _nearbyProviders.value = serviceRepository.getNearbyProviders().getOrDefault(emptyList())
            _recommendedProviders.value = serviceRepository.getRecommendedProviders().getOrDefault(emptyList())
            _emergencyProviders.value = serviceRepository.getEmergencyProviders().getOrDefault(emptyList())
        }
    }
}

// Provider List UI State
sealed class ProviderListUiState {
    object Loading : ProviderListUiState()
    data class Success(val providers: List<ServiceProvider>) : ProviderListUiState()
    data class Empty(val message: String = "No service professionals found matching your search.") : ProviderListUiState()
    data class Error(val message: String) : ProviderListUiState()
}

// Provider ViewModel
class ProviderViewModel @JvmOverloads constructor(
    private val serviceRepository: ServiceRepository = Injection.provideServiceRepository()
) : ViewModel() {

    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow<String?>(null)
    val minRatingFilter = MutableStateFlow<Float?>(null)
    val maxPriceFilter = MutableStateFlow<Double?>(null)
    val availableOnlyFilter = MutableStateFlow(false)
    val sortOption = MutableStateFlow(SortOption.RATING_DESC)

    private val _uiState = MutableStateFlow<ProviderListUiState>(ProviderListUiState.Loading)
    val uiState: StateFlow<ProviderListUiState> = _uiState.asStateFlow()

    private val _providersList = MutableStateFlow<List<ServiceProvider>>(emptyList())
    val providersList: StateFlow<List<ServiceProvider>> = _providersList.asStateFlow()

    private val _selectedProvider = MutableStateFlow<ServiceProvider?>(null)
    val selectedProvider: StateFlow<ServiceProvider?> = _selectedProvider.asStateFlow()

    init {
        loadProviders()
    }

    fun loadProviders() {
        viewModelScope.launch {
            _uiState.value = ProviderListUiState.Loading
            val result = serviceRepository.searchProvidersFiltered(
                query = searchQuery.value,
                categoryId = selectedCategory.value,
                minRating = minRatingFilter.value,
                maxPrice = maxPriceFilter.value,
                availableOnly = availableOnlyFilter.value,
                sortOption = sortOption.value
            )
            result.onSuccess { list ->
                _providersList.value = list
                if (list.isEmpty()) {
                    _uiState.value = ProviderListUiState.Empty()
                } else {
                    _uiState.value = ProviderListUiState.Success(list)
                }
            }.onFailure { e ->
                _uiState.value = ProviderListUiState.Error(e.message ?: "Failed to load providers. Please try again.")
            }
        }
    }

    fun search(query: String) {
        searchQuery.value = query
        loadProviders()
    }

    fun filterByCategory(categoryId: String?) {
        selectedCategory.value = categoryId
        loadProviders()
    }

    fun setRatingFilter(minRating: Float?) {
        minRatingFilter.value = minRating
        loadProviders()
    }

    fun setMaxPriceFilter(maxPrice: Double?) {
        maxPriceFilter.value = maxPrice
        loadProviders()
    }

    fun setAvailableOnly(availableOnly: Boolean) {
        availableOnlyFilter.value = availableOnly
        loadProviders()
    }

    fun setSortOption(sort: SortOption) {
        sortOption.value = sort
        loadProviders()
    }

    fun clearFilters() {
        searchQuery.value = ""
        selectedCategory.value = null
        minRatingFilter.value = null
        maxPriceFilter.value = null
        availableOnlyFilter.value = false
        sortOption.value = SortOption.RATING_DESC
        loadProviders()
    }

    fun selectProviderById(providerId: String) {
        viewModelScope.launch {
            _selectedProvider.value = serviceRepository.getProviderById(providerId).getOrNull()
        }
    }
}
