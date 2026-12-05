package com.example.ca4localpro.data.auth

import com.example.ca4localpro.data.model.UserProfile
import com.example.ca4localpro.data.model.UserRole

interface AuthDataSource {
    suspend fun authenticateWithPhone(phone: String, password: String): Result<UserProfile>
    suspend fun sendPhoneOtp(phone: String): Result<Unit>
    suspend fun verifyPhoneOtp(phone: String, token: String): Result<Unit>
    suspend fun registerWithPhone(name: String, phone: String, password: String, role: UserRole): Result<UserProfile>
    suspend fun checkSession(): Result<UserProfile?>
    suspend fun logout(): Result<Unit>
    suspend fun resetPasswordForPhone(phone: String): Result<Unit>
    suspend fun updatePassword(newPassword: String): Result<Unit>
}
