package com.example.ca4localpro.data.local

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Immutable
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Immutable
data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val addressName: String = ""
)

object LocationUtils {
    val DEFAULT_LOCATION = LocationData(
        latitude = 28.6315,
        longitude = 77.2167,
        addressName = "42 Park Street, Connaught Place"
    )

    fun calculateDistanceKm(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val r = 6371.0 // Earth's radius in kilometers
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        val distance = r * c
        return String.format(Locale.US, "%.1f", distance).toDoubleOrNull() ?: distance
    }
}

class LocationService(private val context: Context) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): LocationData? {
        return try {
            val location = fusedLocationClient.lastLocation.await()
            if (location != null) {
                LocationData(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    addressName = "Current Location (${String.format(Locale.US, "%.4f", location.latitude)}, ${String.format(Locale.US, "%.4f", location.longitude)})"
                )
            } else null
        } catch (e: Exception) {
            null
        }
    }
}
