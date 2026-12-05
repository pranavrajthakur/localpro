package com.example.ca4localpro

import android.app.Application
import com.example.ca4localpro.data.auth.AuthRepository
import com.example.ca4localpro.data.model.AuthState
import com.example.ca4localpro.data.model.UserProfile
import com.example.ca4localpro.data.model.UserRole
import com.example.ca4localpro.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeAuthRepository : AuthRepository {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    override val authState: StateFlow<AuthState> = _authState

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    override val currentUser: Flow<UserProfile?> = _currentUser

    var shouldReturnError = false
    var errorMessage = "Authentication failed"
    var checkSessionCalled = false
    var logoutCalled = false
    var switchRoleCalled = false
    var sendOtpCalled = false
    var verifyOtpCalled = false
    var resetPasswordCalled = false
    var updatePasswordCalled = false

    override suspend fun loginWithPhone(phone: String, password: String): Result<UserProfile> {
        return if (shouldReturnError) {
            Result.failure(Exception(errorMessage))
        } else {
            val user = UserProfile("1", "Test User", "test@localpro.app", phone, UserRole.CUSTOMER, "")
            _currentUser.value = user
            _authState.value = AuthState.Authenticated(user)
            Result.success(user)
        }
    }

    override suspend fun sendPhoneOtp(phone: String): Result<Unit> {
        sendOtpCalled = true
        return if (shouldReturnError) Result.failure(Exception(errorMessage)) else Result.success(Unit)
    }

    override suspend fun verifyPhoneOtp(phone: String, token: String): Result<Unit> {
        verifyOtpCalled = true
        return if (shouldReturnError || token.length < 6) Result.failure(Exception(errorMessage)) else Result.success(Unit)
    }

    override suspend fun registerWithPhone(
        name: String,
        phone: String,
        password: String,
        role: UserRole
    ): Result<UserProfile> {
        return if (shouldReturnError) {
            Result.failure(Exception(errorMessage))
        } else {
            val user = UserProfile("1", name, "$phone@localpro.app", phone, role, "")
            _currentUser.value = user
            _authState.value = AuthState.Authenticated(user)
            Result.success(user)
        }
    }

    override suspend fun checkSession(): AuthState {
        checkSessionCalled = true
        return authState.value
    }

    override suspend fun logout() {
        logoutCalled = true
        _currentUser.value = null
        _authState.value = AuthState.Unauthenticated
    }

    override fun switchRole() {
        switchRoleCalled = true
    }

    override suspend fun resetPasswordForPhone(phone: String): Result<Unit> {
        resetPasswordCalled = true
        return if (shouldReturnError) Result.failure(Exception(errorMessage)) else Result.success(Unit)
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> {
        updatePasswordCalled = true
        return if (shouldReturnError) Result.failure(Exception(errorMessage)) else Result.success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = FakeAuthRepository()
        viewModel = AuthViewModel(application = Application(), authRepository = authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loginWithPhone_withShortPhone_setsError() {
        viewModel.loginPhone.value = "123"
        viewModel.loginPassword.value = "password123"

        viewModel.loginWithPhone { }

        assertEquals("Please enter a valid 10-digit phone number", viewModel.authError.value)
    }

    @Test
    fun loginWithPhone_withShortPassword_setsError() {
        viewModel.loginPhone.value = "9876543210"
        viewModel.loginPassword.value = "123"

        viewModel.loginWithPhone { }

        assertEquals("Password must be at least 6 characters", viewModel.authError.value)
    }

    @Test
    fun loginWithPhone_withValidCredentials_callsOnSuccess() = runTest {
        viewModel.loginPhone.value = "9876543210"
        viewModel.loginPassword.value = "password123"

        var successCalled = false
        viewModel.loginWithPhone { successCalled = true }

        assertTrue(successCalled)
        assertNull(viewModel.authError.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun sendRegistrationOtp_withEmptyName_setsError() {
        viewModel.registerName.value = ""
        viewModel.registerPhone.value = "9876543210"
        viewModel.registerPassword.value = "password123"
        viewModel.registerConfirmPassword.value = "password123"

        viewModel.sendRegistrationOtp { }

        assertEquals("Please enter your full name", viewModel.authError.value)
    }

    @Test
    fun sendRegistrationOtp_withInvalidPhone_setsError() {
        viewModel.registerName.value = "Rahul Sharma"
        viewModel.registerPhone.value = "123"
        viewModel.registerPassword.value = "password123"
        viewModel.registerConfirmPassword.value = "password123"

        viewModel.sendRegistrationOtp { }

        assertEquals("Please enter a valid 10-digit phone number", viewModel.authError.value)
    }

    @Test
    fun sendRegistrationOtp_withValidData_navigatesToVerifyOtp() = runTest {
        viewModel.registerName.value = "Rahul Sharma"
        viewModel.registerPhone.value = "9876543210"
        viewModel.registerPassword.value = "password123"
        viewModel.registerConfirmPassword.value = "password123"

        var navigated = false
        viewModel.sendRegistrationOtp { navigated = true }

        assertTrue(navigated)
        assertTrue(authRepository.sendOtpCalled)
        assertNull(viewModel.authError.value)
    }

    @Test
    fun verifyOtpAndCompleteRegistration_withValidOtp_callsOnSuccess() = runTest {
        viewModel.registerName.value = "Rahul Sharma"
        viewModel.registerPhone.value = "9876543210"
        viewModel.registerPassword.value = "password123"
        viewModel.otpToken.value = "123456"

        var successCalled = false
        viewModel.verifyOtpAndCompleteRegistration { successCalled = true }

        assertTrue(successCalled)
        assertTrue(authRepository.verifyOtpCalled)
        assertNull(viewModel.authError.value)
    }

    @Test
    fun sendPasswordResetOtp_withValidPhone_navigatesToVerifyOtp() = runTest {
        viewModel.forgotPasswordPhone.value = "9876543210"

        var navigated = false
        viewModel.sendPasswordResetOtp { navigated = true }

        assertTrue(navigated)
        assertTrue(authRepository.resetPasswordCalled)
        assertNull(viewModel.authError.value)
    }

    @Test
    fun updatePassword_withValidPassword_updatesPassword() = runTest {
        viewModel.resetNewPassword.value = "newpassword123"
        viewModel.resetConfirmPassword.value = "newpassword123"

        var successCalled = false
        viewModel.updatePassword { successCalled = true }

        assertTrue(successCalled)
        assertTrue(authRepository.updatePasswordCalled)
        assertNull(viewModel.authError.value)
    }

    @Test
    fun logout_clearsFieldsAndState() = runTest {
        viewModel.loginPhone.value = "9876543210"
        viewModel.loginPassword.value = "password123"

        var callbackCalled = false
        viewModel.logout { callbackCalled = true }

        assertTrue(callbackCalled)
        assertTrue(authRepository.logoutCalled)
        assertEquals("", viewModel.loginPhone.value)
        assertEquals("", viewModel.loginPassword.value)
    }
}
