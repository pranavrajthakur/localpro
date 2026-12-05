package com.example.ca4localpro.di

import com.example.ca4localpro.data.auth.AuthDataSource
import com.example.ca4localpro.data.auth.RemoteAuthDataSource
import com.example.ca4localpro.data.repository.UserRepository
import com.example.ca4localpro.data.remote.RemoteUserRepository
import com.example.ca4localpro.data.repository.ServiceRepository
import com.example.ca4localpro.data.remote.RemoteServiceRepository
import com.example.ca4localpro.data.repository.BookingRepository
import com.example.ca4localpro.data.repository.MockBookingRepository
import com.example.ca4localpro.data.repository.EmergencyRepository
import com.example.ca4localpro.data.repository.MockEmergencyRepository
import com.example.ca4localpro.data.repository.QuoteRepository
import com.example.ca4localpro.data.repository.MockQuoteRepository
import com.example.ca4localpro.data.repository.PaymentRepository
import com.example.ca4localpro.data.repository.MockPaymentRepository
import com.example.ca4localpro.data.repository.NotificationRepository
import com.example.ca4localpro.data.repository.MockNotificationRepository
import com.example.ca4localpro.data.repository.ReviewRepository
import com.example.ca4localpro.data.repository.MockReviewRepository
import com.example.ca4localpro.data.repository.AiRepository
import com.example.ca4localpro.data.repository.MockAiRepository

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
        return MockBookingRepository()
    }

    fun provideEmergencyRepository(): EmergencyRepository {
        return MockEmergencyRepository()
    }

    fun provideQuoteRepository(): QuoteRepository {
        return MockQuoteRepository()
    }

    fun providePaymentRepository(): PaymentRepository {
        return MockPaymentRepository()
    }

    fun provideNotificationRepository(): NotificationRepository {
        return MockNotificationRepository()
    }

    fun provideReviewRepository(): ReviewRepository {
        return MockReviewRepository()
    }

    fun provideAiRepository(): AiRepository {
        return MockAiRepository()
    }
}
