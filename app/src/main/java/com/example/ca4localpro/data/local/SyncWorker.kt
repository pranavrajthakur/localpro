package com.example.ca4localpro.data.local

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ca4localpro.data.remote.BookingDto
import com.example.ca4localpro.data.remote.SupabaseClientProvider
import io.github.jan.supabase.postgrest.postgrest

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val database = LocalProDatabase.getInstance(applicationContext)
        val bookingDao = database.bookingDao()
        val pendingBookings = bookingDao.getPendingSyncBookings()

        if (pendingBookings.isEmpty()) {
            return Result.success()
        }

        val supabase = SupabaseClientProvider.client

        for (booking in pendingBookings) {
            try {
                val dto = BookingDto(
                    id = booking.id,
                    customer_id = booking.customerId,
                    customer_name = booking.customerName,
                    customer_phone = booking.customerPhone,
                    provider_id = booking.providerId,
                    provider_name = booking.providerName,
                    provider_phone = booking.providerPhone,
                    service_id = booking.serviceId,
                    service_name = booking.serviceName,
                    description = booking.description,
                    service_address = booking.serviceAddress,
                    preferred_date = booking.preferredDate,
                    preferred_time = booking.preferredTime,
                    quoted_price = booking.quotedPrice,
                    status = booking.statusName
                )
                supabase.postgrest["bookings"].upsert(dto)
                bookingDao.markSynced(booking.id)
            } catch (e: Exception) {
                return Result.retry()
            }
        }

        return Result.success()
    }
}
