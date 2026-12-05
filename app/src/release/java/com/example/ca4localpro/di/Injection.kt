package com.example.ca4localpro.di

import com.example.ca4localpro.data.auth.AuthDataSource
import com.example.ca4localpro.data.auth.RemoteAuthDataSource
import com.example.ca4localpro.data.repository.UserRepository
import com.example.ca4localpro.data.remote.RemoteUserRepository
import com.example.ca4localpro.data.repository.ServiceRepository
import com.example.ca4localpro.data.remote.RemoteServiceRepository
import com.example.ca4localpro.data.repository.BookingRepository
import com.example.ca4localpro.data.remote.RemoteBookingRepository
import com.example.ca4localpro.data.repository.EmergencyRepository
import com.example.ca4localpro.data.remote.RemoteEmergencyRepository
import com.example.ca4localpro.data.repository.QuoteRepository
import com.example.ca4localpro.data.remote.RemoteQuoteRepository
import com.example.ca4localpro.data.repository.PaymentRepository
import com.example.ca4localpro.data.remote.RemotePaymentRepository
import com.example.ca4localpro.data.repository.NotificationRepository
import com.example.ca4localpro.data.remote.RemoteNotificationRepository
import com.example.ca4localpro.data.repository.ReviewRepository
import com.example.ca4localpro.data.remote.RemoteReviewRepository
import com.example.ca4localpro.data.repository.AiRepository
import com.example.ca4localpro.data.remote.RemoteAiRepository

object Injection {
    fun provideAuthDataSource(): AuthDataSource {
        return RemoteAuthDataSource()
    }
    
    fun provideUserRepository(): UserRepository {
        return RemoteUserRepository()
    }

    fun provideServiceRepository(): ServiceRepository {
        return RemoteServiceRepository()
    }

    fun provideBookingRepository(): BookingRepository {
        return RemoteBookingRepository()
    }

    fun provideEmergencyRepository(): EmergencyRepository {
        return RemoteEmergencyRepository()
    }

    fun provideQuoteRepository(): QuoteRepository {
        return RemoteQuoteRepository()
    }

    fun providePaymentRepository(): PaymentRepository {
        return RemotePaymentRepository()
    }

    fun provideNotificationRepository(): NotificationRepository {
        return RemoteNotificationRepository()
    }

    fun provideReviewRepository(): ReviewRepository {
        return RemoteReviewRepository()
    }

    fun provideAiRepository(): AiRepository {
        return RemoteAiRepository()
    }
}