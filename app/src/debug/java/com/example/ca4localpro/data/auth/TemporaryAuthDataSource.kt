package com.example.ca4localpro.data.auth

import com.example.ca4localpro.data.model.UserProfile
import com.example.ca4localpro.data.model.UserRole
import kotlinx.coroutines.delay

class TemporaryAuthDataSource : AuthDataSource {

    private data class MockUser(
        val id: String,
        val name: String,
        val phone: String,
        val password: String,
        val role: UserRole
    )

    private val mockUsers = mutableListOf(
        MockUser(
            id = "mock_cust_101",
            name = "Demo Customer",
            phone = "+919876543210",
            password = "Customer@123",
            role = UserRole.CUSTOMER
        ),
        MockUser(
            id = "mock_pro_102",
            name = "Demo Provider",
            phone = "+919876543211",
            password = "Provider@123",
            role = UserRole.PROVIDER
        )
    )

    private fun formatPhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "+91$digits"
            digits.length == 12 && digits.startsWith("91") -> "+$digits"
            else -> "+91${phone.trim()}"
        }
    }

    override suspend fun authenticateWithPhone(phone: String, password: String): Result<UserProfile> {
        delay(400)
        val formattedPhone = formatPhone(phone)
        val matched = mockUsers.find { it.phone == formattedPhone }

        return if (matched != null && matched.password == password) {
            Result.success(
                UserProfile(
                    id = matched.id,
                    name = matched.name,
                    email = "$formattedPhone@localpro.app",
                    phone = matched.phone,
                    role = matched.role,
                    primaryAddress = "42 Park Street, Connaught Place, New Delhi"
                )
            )
        } else if (matched != null) {
            Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        } else {
            Result.failure(IllegalArgumentException("No account registered with $formattedPhone"))
        }
    }

    override suspend fun sendPhoneOtp(phone: String): Result<Unit> {
        delay(300)
        return Result.success(Unit)
    }

    override suspend fun verifyPhoneOtp(phone: String, token: String): Result<Unit> {
        delay(300)
        return if (token.length == 6) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalArgumentException("Invalid OTP code. Please enter 6 digits."))
        }
    }

    override suspend fun registerWithPhone(
        name: String,
        phone: String,
        password: String,
        role: UserRole
    ): Result<UserProfile> {
        delay(400)
        val formattedPhone = formatPhone(phone)
        if (mockUsers.any { it.phone == formattedPhone }) {
            return Result.failure(IllegalArgumentException("An account with this phone number already exists."))
        }

        val newUser = MockUser(
            id = "usr_${System.currentTimeMillis()}",
            name = name,
            phone = formattedPhone,
            password = password,
            role = role
        )
        mockUsers.add(newUser)

        return Result.success(
            UserProfile(
                id = newUser.id,
                name = newUser.name,
                email = "$formattedPhone@localpro.app",
                phone = newUser.phone,
                role = newUser.role,
                primaryAddress = ""
            )
        )
    }

    override suspend fun checkSession(): Result<UserProfile?> {
        return Result.success(null)
    }

    override suspend fun logout(): Result<Unit> {
        delay(200)
        return Result.success(Unit)
    }

    override suspend fun resetPasswordForPhone(phone: String): Result<Unit> {
        delay(300)
        return Result.success(Unit)
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> {
        delay(300)
        return Result.success(Unit)
    }
}
