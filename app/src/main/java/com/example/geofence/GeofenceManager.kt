package com.example.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.repository.BachatRepository
import com.example.domain.model.MerchantLocation
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusMeters = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusMeters * c
    }

    fun cityFallbackCoordinates(city: String): Pair<Double, Double> = when (city.lowercase()) {
        "karachi" -> 24.8607 to 67.0011
        "islamabad" -> 33.6844 to 73.0479
        "rawalpindi" -> 33.5651 to 73.0169
        "multan" -> 30.1575 to 71.5249
        "faisalabad" -> 31.4504 to 73.1350
        "dubai" -> 25.1972 to 55.2796
        "abu dhabi" -> 24.4539 to 54.3773
        "riyadh" -> 24.7136 to 46.6753
        "london" -> 51.5074 to -0.1278
        "new york" -> 40.7580 to -73.9855
        "kuala lumpur" -> 3.1390 to 101.6869
        "singapore" -> 1.3521 to 103.8198
        else -> 31.5204 to 74.3587 // Lahore center
    }

    fun formatDistance(meters: Double): String = if (meters < 1000.0) {
        "${meters.toInt()} m away"
    } else {
        String.format(java.util.Locale.US, "%.1f km away", meters / 1000.0)
    }

    fun isInsideQuietHours(currentHour: Int, startHour: Int, endHour: Int): Boolean {
        return if (startHour <= endHour) {
            currentHour in startHour until endHour
        } else {
            currentHour >= startHour || currentHour < endHour
        }
    }
}

class GeofenceManager(
    private val context: Context,
    private val repository: BachatRepository
) {
    private val geofencingClient: GeofencingClient = LocationServices.getGeofencingClient(context)
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        PendingIntent.getBroadcast(context, 4041, intent, flags)
    }

    fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun hasBackgroundLocationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getLastKnownCoordinatesOrFallback(fallbackCity: String): Pair<Double, Double> {
        if (!hasFineLocationPermission()) {
            return GeoUtils.cityFallbackCoordinates(fallbackCity)
        }
        val location: Location? = suspendCancellableCoroutine { cont ->
            fusedLocationClient.lastLocation
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }
        return if (location != null) {
            location.latitude to location.longitude
        } else {
            GeoUtils.cityFallbackCoordinates(fallbackCity)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun syncRollingWindowGeofences(): Result<Int> {
        if (!hasFineLocationPermission()) {
            return Result.failure(IllegalStateException("Fine location permission required"))
        }
        val settings = repository.preferences.getSettingsSnapshot()
        val (lat, lon) = getLastKnownCoordinatesOrFallback(settings.selectedCity)
        val allMerchants = repository.getMerchants()
        val nearestWindow: List<MerchantLocation> = allMerchants
            .sortedBy { GeoUtils.distanceMeters(lat, lon, it.latitude, it.longitude) }
            .take(MAX_ROLLING_GEOFENCES)

        if (nearestWindow.isEmpty()) {
            repository.preferences.updateGeofenceSyncInfo(0)
            return Result.success(0)
        }

        val dwellMillis = (settings.dwellMinutes.coerceIn(1, 10) * 60_000)
        val geofences = nearestWindow.map { merchant ->
            Geofence.Builder()
                .setRequestId(merchant.id)
                .setCircularRegion(merchant.latitude, merchant.longitude, merchant.radiusMeters)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_DWELL)
                .setLoiteringDelay(dwellMillis)
                .build()
        }

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_DWELL)
            .addGeofences(geofences)
            .build()

        // Remove previous window first, then register nearest 80
        suspendCancellableCoroutine { cont ->
            geofencingClient.removeGeofences(geofencePendingIntent)
                .addOnCompleteListener { cont.resume(Unit) }
        }

        return suspendCancellableCoroutine { cont ->
            geofencingClient.addGeofences(request, geofencePendingIntent)
                .addOnSuccessListener {
                    cont.resume(Result.success(nearestWindow.size))
                }
                .addOnFailureListener { ex ->
                    cont.resume(Result.failure(ex))
                }
        }.also { result ->
            result.onSuccess { count ->
                repository.preferences.updateGeofenceSyncInfo(count)
            }
        }
    }

    companion object {
        const val MAX_ROLLING_GEOFENCES = 80
    }
}
