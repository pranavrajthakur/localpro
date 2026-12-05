package com.example.ca4localpro.data.auth

import com.example.ca4localpro.data.local.AuthSessionManager
import com.example.ca4localpro.data.model.AuthState
import com.example.ca4localpro.data.model.UserProfile
import com.example.ca4localpro.data.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

interface AuthRepository {
    val authState: StateFlow<AuthState>
    val currentUser: Flow<UserProfile?>
    suspend fun loginWithPhone(phone: String, password: String): Result<UserProfile>
    suspend fun sendPhoneOtp(phone: String): Result<Unit>
    suspend fun verifyPhoneOtp(phone: String, token: String): Result<Unit>
    suspend fun registerWithPhone(name: String, phone: String, password: String, role: UserRole): Result<UserProfile>
    suspend fun checkSession(): AuthState
    suspend fun logout()
    fun switchRole()
    suspend fun resetPasswordForPhone(phone: String): Result<Unit>
    suspend fun updatePassword(newPassword: String): Result<Unit>
}

class DefaultAuthRepository(
    private val authDataSource: AuthDataSource,
    private val sessionManager: AuthSessionManager
) : AuthRepository {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    override val currentUser: Flow<UserProfile?> = _authState.map { state ->
        if (state is AuthState.Authenticated) state.user else null
    }

    init {
        val user = sessionManager.getSessionUser()
        if (user != null) {
            _authState.value = AuthState.Authenticated(user)
        }
    }

    override suspend fun checkSession(): AuthState {
        _authState.value = AuthState.CheckingSession
        val user = sessionManager.getSessionUser()
        val state = if (user != null) {
            AuthState.Authenticated(user)
        } else {
            AuthState.Unauthenticated
        }
        _authState.value = state
        return state
    }

    override suspend fun loginWithPhone(phone: String, password: String): Result<UserProfile> {
        _authState.value = AuthState.Authenticating

        val result = authDataSource.authenticateWithPhone(phone, password)
        return result.onSuccess { user ->
            sessionManager.saveSession(user)
            _authState.value = AuthState.Authenticated(user)
        }.onFailure { exception ->
            _authState.value = AuthState.AuthenticationError(exception.message ?: "Phone authentication failed.")
        }
    }

    override suspend fun sendPhoneOtp(phone: String): Result<Unit> {
        return authDataSource.sendPhoneOtp(phone)
    }

    override suspend fun verifyPhoneOtp(phone: String, token: String): Result<Unit> {
        return authDataSource.verifyPhoneOtp(phone, token)
    }

    override suspend fun registerWithPhone(
        name: String,
        phone: String,
        password: String,
        role: UserRole
    ): Result<UserProfile> {
        _authState.value = AuthState.Authenticating

        val result = authDataSource.registerWithPhone(name, phone, password, role)
        return result.onSuccess { user ->
            sessionManager.saveSession(user)
            _authState.value = AuthState.Authenticated(user)
        }.onFailure { exception ->
            _authState.value = AuthState.AuthenticationError(exception.message ?: "Phone registration failed.")
        }
    }

    override suspend fun logout() {
        sessionManager.clearSession()
        authDataSource.logout()
        _authState.value = AuthState.Unauthenticated
    }

    override fun switchRole() {
        val currentState = _authState.value
        if (currentState is AuthState.Authenticated) {
            val current = currentState.user
            val newRole = if (current.role == UserRole.CUSTOMER) UserRole.PROVIDER else UserRole.CUSTOMER
            val updated = current.copy(role = newRole)
            sessionManager.saveSession(updated)
            _authState.value = AuthState.Authenticated(updated)
        }
    }

    override suspend fun resetPasswordForPhone(phone: String): Result<Unit> {
        return authDataSource.resetPasswordForPhone(phone)
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> {
        return authDataSource.updatePassword(newPassword)
    }
}
