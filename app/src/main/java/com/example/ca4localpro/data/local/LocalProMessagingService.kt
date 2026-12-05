package com.example.ca4localpro.data.local

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.ca4localpro.MainActivity
import com.example.ca4localpro.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class LocalProMessagingService : FirebaseMessagingService() {

    companion object {
        const val CHANNEL_BOOKINGS = "channel_localpro_bookings"
        const val CHANNEL_EMERGENCY = "channel_localpro_emergency"
        const val CHANNEL_QUOTES = "channel_localpro_quotes"
        const val CHANNEL_PAYMENTS = "channel_localpro_payments"

        fun createNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                val bookingsChannel = NotificationChannel(
                    CHANNEL_BOOKINGS,
                    "Booking & Job Updates",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Updates regarding service booking status changes"
                }

                val emergencyChannel = NotificationChannel(
                    CHANNEL_EMERGENCY,
                    "Emergency Dispatches 🚨",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Urgent emergency service dispatch notifications"
                }

                val quotesChannel = NotificationChannel(
                    CHANNEL_QUOTES,
                    "Custom Quotes & Estimates",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Quotations received from local service professionals"
                }

                val paymentsChannel = NotificationChannel(
                    CHANNEL_PAYMENTS,
                    "Payment Receipts & Verification",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Verified transaction receipts and refund updates"
                }

                notificationManager.createNotificationChannels(
                    listOf(bookingsChannel, emergencyChannel, quotesChannel, paymentsChannel)
                )
            }
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Store FCM token locally or sync with backend
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "LocalPro Alert"
        val body = remoteMessage.notification?.body ?: remoteMessage.data["body"] ?: "New update on your request."
        val category = remoteMessage.data["category"] ?: "BOOKING"
        val targetRoute = remoteMessage.data["targetRoute"] ?: "main?tab=bookings"

        showSystemNotification(title, body, category, targetRoute)
    }

    private fun showSystemNotification(
        title: String,
        body: String,
        category: String,
        targetRoute: String
    ) {
        createNotificationChannels(this)

        val channelId = when (category) {
            "EMERGENCY" -> CHANNEL_EMERGENCY
            "QUOTE" -> CHANNEL_QUOTES
            "PAYMENT" -> CHANNEL_PAYMENTS
            else -> CHANNEL_BOOKINGS
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("targetRoute", targetRoute)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            (0..9999).random(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify((1000..9999).random(), notification)
    }
}
