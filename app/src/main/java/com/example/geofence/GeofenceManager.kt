package com.example.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.repository.BachatRepository
import com.example.domain.model.MerchantLocation
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class ResolvedCityInfo(
    val city: String,
    val areaLabel: String,
    val countryCode: String? = null
)

object GeoUtils {
    const val MAX_NEARBY_DISTANCE_METERS = 100_000.0

    fun isOutsideActiveCountry(resolvedCountryCode: String?, activeCountryCode: String): Boolean {
        val resolved = resolvedCountryCode?.trim()?.uppercase().orEmpty()
        val active = activeCountryCode.trim().uppercase()
        return resolved.isNotEmpty() && active.isNotEmpty() && resolved != active
    }

    private data class CityAnchor(
        val canonicalCity: String,
        val latitude: Double,
        val longitude: Double,
        val matchRadiusMeters: Double,
        val countryCode: String = "PK"
    )

    private val knownCityAnchors = listOf(
        // Attock & Potohar belt (note: Attock -> Islamabad is ~82 km, Kamra is ~10 km from Attock)
        CityAnchor("Attock", 33.7660, 72.3609, 32_000.0, "PK"),
        CityAnchor("Attock", 33.8580, 72.4005, 22_000.0, "PK"), // Kamra / PAC Kamra / Hazro
        CityAnchor("Attock", 33.7640, 72.2480, 22_000.0, "PK"), // Campbellpur / Attock outskirts
        CityAnchor("Wah Cantt", 33.7715, 72.7511, 22_000.0, "PK"),
        CityAnchor("Islamabad", 33.6844, 73.0479, 28_000.0, "PK"),
        CityAnchor("Rawalpindi", 33.5651, 73.0169, 26_000.0, "PK"),
        CityAnchor("Murree", 33.9070, 73.3943, 22_000.0, "PK"),
        CityAnchor("Haripur", 33.9946, 72.9347, 25_000.0, "PK"),
        CityAnchor("Abbottabad", 34.1688, 73.2215, 28_000.0, "PK"),
        CityAnchor("Nowshera", 34.0153, 71.9747, 24_000.0, "PK"),
        CityAnchor("Mardan", 34.1986, 72.0404, 28_000.0, "PK"),
        CityAnchor("Swabi", 34.1202, 72.4698, 22_000.0, "PK"),
        CityAnchor("Peshawar", 34.0151, 71.5249, 36_000.0, "PK"),
        CityAnchor("Jhelum", 32.9425, 73.7257, 28_000.0, "PK"),
        CityAnchor("Chakwal", 32.9328, 72.8630, 32_000.0, "PK"),
        CityAnchor("Gujrat", 32.5731, 74.0750, 28_000.0, "PK"),
        CityAnchor("Sialkot", 32.4945, 74.5229, 28_000.0, "PK"),
        CityAnchor("Gujranwala", 32.1877, 74.1945, 30_000.0, "PK"),
        CityAnchor("Sargodha", 32.0836, 72.6711, 35_000.0, "PK"),
        CityAnchor("Sheikhupura", 31.7131, 73.9783, 28_000.0, "PK"),
        CityAnchor("Lahore", 31.5204, 74.3587, 40_000.0, "PK"),
        CityAnchor("Kasur", 31.1179, 74.4408, 26_000.0, "PK"),
        CityAnchor("Faisalabad", 31.4504, 73.1350, 36_000.0, "PK"),
        CityAnchor("Okara", 30.8138, 73.4534, 28_000.0, "PK"),
        CityAnchor("Sahiwal", 30.6682, 73.1114, 28_000.0, "PK"),
        CityAnchor("Multan", 30.1575, 71.5249, 35_000.0, "PK"),
        CityAnchor("Bahawalpur", 29.3956, 71.6836, 35_000.0, "PK"),
        CityAnchor("Rahim Yar Khan", 28.4212, 70.2989, 35_000.0, "PK"),
        CityAnchor("Sukkur", 27.7052, 68.8574, 32_000.0, "PK"),
        CityAnchor("Hyderabad", 25.3960, 68.3578, 35_000.0, "PK"),
        CityAnchor("Karachi", 24.8607, 67.0011, 50_000.0, "PK"),
        CityAnchor("Quetta", 30.1798, 66.9750, 35_000.0, "PK"),
        CityAnchor("Muzaffarabad", 34.3700, 73.4711, 25_000.0, "PK"),
        CityAnchor("Mirpur", 33.1484, 73.7518, 25_000.0, "PK"),
        // International Travel Anchors
        CityAnchor("Dubai", 25.1972, 55.2796, 50_000.0, "AE"),
        CityAnchor("Abu Dhabi", 24.4539, 54.3773, 50_000.0, "AE"),
        CityAnchor("Riyadh", 24.7136, 46.6753, 50_000.0, "SA"),
        CityAnchor("London", 51.5074, -0.1278, 50_000.0, "GB"),
        CityAnchor("New York", 40.7580, -73.9855, 50_000.0, "US"),
        CityAnchor("Kuala Lumpur", 3.1390, 101.6869, 45_000.0, "MY"),
        CityAnchor("Singapore", 1.3521, 103.8198, 40_000.0, "SG")
    )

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

    fun cityFallbackCoordinates(city: String): Pair<Double, Double> = when (city.trim().lowercase()) {
        "attock", "kamra", "attock city", "hazro" -> 33.7660 to 72.3609
        "wah", "wah cantt", "taxila", "hasan abdal" -> 33.7715 to 72.7511
        "peshawar" -> 34.0151 to 71.5249
        "abbottabad" -> 34.1688 to 73.2215
        "haripur" -> 33.9946 to 72.9347
        "mardan" -> 34.1986 to 72.0404
        "nowshera" -> 34.0153 to 71.9747
        "jhelum" -> 32.9425 to 73.7257
        "chakwal" -> 32.9328 to 72.8630
        "gujrat" -> 32.5731 to 74.0750
        "sargodha" -> 32.0836 to 72.6711
        "karachi" -> 24.8607 to 67.0011
        "hyderabad" -> 25.3960 to 68.3578
        "quetta" -> 30.1798 to 66.9750
        "islamabad" -> 33.6844 to 73.0479
        "rawalpindi" -> 33.5651 to 73.0169
        "multan" -> 30.1575 to 71.5249
        "bahawalpur" -> 29.3956 to 71.6836
        "faisalabad" -> 31.4504 to 73.1350
        "gujranwala" -> 32.1877 to 74.1945
        "sialkot" -> 32.4945 to 74.5229
        "dubai" -> 25.1972 to 55.2796
        "abu dhabi" -> 24.4539 to 54.3773
        "riyadh" -> 24.7136 to 46.6753
        "london" -> 51.5074 to -0.1278
        "new york" -> 40.7580 to -73.9855
        "kuala lumpur" -> 3.1390 to 101.6869
        "singapore" -> 1.3521 to 103.8198
        else -> 31.5204 to 74.3587 // Lahore center
    }

    fun resolveKnownCityFromCoordinates(lat: Double, lon: Double): Pair<String, String>? {
        val exact = knownCityAnchors
            .map { anchor -> anchor to distanceMeters(lat, lon, anchor.latitude, anchor.longitude) }
            .filter { (anchor, dist) -> dist <= anchor.matchRadiusMeters }
            .minByOrNull { it.second }
        if (exact != null) {
            return exact.first.canonicalCity to exact.first.countryCode
        }
        // Fallback when offline/Geocoder unavailable: pick closest known city within 120 km
        val nearestBroad = knownCityAnchors
            .map { anchor -> anchor to distanceMeters(lat, lon, anchor.latitude, anchor.longitude) }
            .filter { (_, dist) -> dist <= 120_000.0 }
            .minByOrNull { it.second }
            ?: return null
        return nearestBroad.first.canonicalCity to nearestBroad.first.countryCode
    }

    fun normalizeCityName(raw: String?): String? {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()
        return when {
            lower.contains("attock") || lower.contains("kamra") || lower.contains("campbellpur") || lower.contains("hazro") || lower.contains("fateh jang") || lower.contains("pindigheb") -> "Attock"
            lower.contains("wah") || lower.contains("taxila") || lower.contains("hasan abdal") || lower.contains("hassan abdal") -> "Wah Cantt"
            lower.contains("islamabad") -> "Islamabad"
            lower.contains("rawalpindi") -> "Rawalpindi"
            lower.contains("lahore") -> "Lahore"
            lower.contains("karachi") -> "Karachi"
            lower.contains("peshawar") -> "Peshawar"
            lower.contains("multan") -> "Multan"
            lower.contains("faisalabad") -> "Faisalabad"
            lower.contains("gujranwala") -> "Gujranwala"
            lower.contains("sialkot") -> "Sialkot"
            lower.contains("abbottabad") -> "Abbottabad"
            lower.contains("haripur") -> "Haripur"
            lower.contains("mardan") -> "Mardan"
            lower.contains("nowshera") -> "Nowshera"
            lower.contains("jhelum") -> "Jhelum"
            lower.contains("chakwal") -> "Chakwal"
            lower.contains("sargodha") -> "Sargodha"
            lower.contains("gujrat") -> "Gujrat"
            lower.contains("bahawalpur") -> "Bahawalpur"
            lower.contains("hyderabad") -> "Hyderabad"
            lower.contains("quetta") -> "Quetta"
            else -> cleaned.removeSuffix(" City").removeSuffix(" District").trim()
        }
    }

    fun formatDistance(meters: Double, fallbackCity: String = ""): String = when {
        !meters.isFinite() || meters < 0.0 || meters > MAX_NEARBY_DISTANCE_METERS -> fallbackCity.trim()
        meters < 1000.0 -> "${meters.toInt()} m away"
        else -> String.format(Locale.US, "%.1f km away", meters / 1000.0)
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

    fun hasAnyLocationPermission(): Boolean =
        hasFineLocationPermission() ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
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

    fun isDeviceLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { lm.isLocationEnabled }.getOrDefault(false)
        } else {
            runCatching {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(false)
        }
    }

    @SuppressLint("MissingPermission")
    private fun getBestNativeLastLocation(): Location? {
        if (!hasAnyLocationPermission()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    /**
     * Fetches the device's real GPS/network location using FusedLocationProviderClient
     * with automatic fallback to native Android LocationManager (reliable indoors and on
     * devices where Play Services location cold-starts or times out).
     */
    @SuppressLint("MissingPermission")
    suspend fun getFreshCoordinatesOrNull(): Pair<Double, Double>? {
        if (!hasAnyLocationPermission()) return null

        val fusedLast: Location? = withTimeoutOrNull(2_000L) {
            suspendCancellableCoroutine { cont ->
                fusedLocationClient.lastLocation
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }
        val nativeLast: Location? = getBestNativeLastLocation()
        val bestCached = listOfNotNull(fusedLast, nativeLast).maxByOrNull { it.time }

        val fiveMinutesAgo = System.currentTimeMillis() - 300_000L
        if (bestCached != null && bestCached.time >= fiveMinutesAgo) {
            return bestCached.latitude to bestCached.longitude
        }

        if (isDeviceLocationEnabled()) {
            // Try high-accuracy first (if permitted), then balanced power (cell/Wi-Fi fast indoor lock)
            val primaryPriority = if (hasFineLocationPermission()) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }
            val highFix = requestFusedCurrentLocation(primaryPriority, 6_000L)
            if (highFix != null) return highFix.latitude to highFix.longitude

            if (primaryPriority == Priority.PRIORITY_HIGH_ACCURACY) {
                val balancedFix = requestFusedCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 4_500L)
                if (balancedFix != null) return balancedFix.latitude to balancedFix.longitude
            }

            // Final fallback: native Android LocationManager.getCurrentLocation (API 30+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                if (lm != null) {
                    val provider = when {
                        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                        hasFineLocationPermission() && lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                        else -> null
                    }
                    if (provider != null) {
                        val nativeFix = withTimeoutOrNull(4_500L) {
                            suspendCancellableCoroutine<Location?> { cont ->
                                val signal = CancellationSignal()
                                cont.invokeOnCancellation { signal.cancel() }
                                runCatching {
                                    lm.getCurrentLocation(
                                        provider,
                                        signal,
                                        ContextCompat.getMainExecutor(context)
                                    ) { loc ->
                                        if (cont.isActive) cont.resume(loc)
                                    }
                                }.onFailure {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        }
                        if (nativeFix != null) return nativeFix.latitude to nativeFix.longitude
                    }
                }
            }
        }

        // Return older real cached fix if we got one (far better than falling back to Lahore!)
        return bestCached?.let { it.latitude to it.longitude }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFusedCurrentLocation(priority: Int, timeoutMs: Long): Location? {
        val cts = CancellationTokenSource()
        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                cont.invokeOnCancellation { cts.cancel() }
                runCatching {
                    fusedLocationClient.getCurrentLocation(priority, cts.token)
                        .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getLastKnownCoordinatesOrFallback(fallbackCity: String): Pair<Double, Double> {
        return getFreshCoordinatesOrNull() ?: GeoUtils.cityFallbackCoordinates(fallbackCity)
    }

    suspend fun resolveCityFromCoordinates(lat: Double, lon: Double): ResolvedCityInfo? {
        val anchorMatch = GeoUtils.resolveKnownCityFromCoordinates(lat, lon)
        val geocoded = reverseGeocodeAddress(lat, lon)

        if (geocoded != null) {
            val rawPlace = geocoded.locality
                ?: geocoded.subAdminArea
                ?: geocoded.adminArea
            val normalizedCity = GeoUtils.normalizeCityName(rawPlace) ?: anchorMatch?.first
            val areaLabel = listOfNotNull(
                geocoded.subLocality?.takeIf { it.isNotBlank() && !it.equals(normalizedCity, true) },
                normalizedCity
            ).distinct().joinToString(", ")

            if (!normalizedCity.isNullOrBlank()) {
                return ResolvedCityInfo(
                    city = normalizedCity,
                    areaLabel = areaLabel.ifBlank { normalizedCity },
                    countryCode = geocoded.countryCode ?: anchorMatch?.second
                )
            }
        }

        return anchorMatch?.let { (city, country) ->
            ResolvedCityInfo(city = city, areaLabel = city, countryCode = country)
        }
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(minDistanceMeters: Float = 250f): Flow<Location> = callbackFlow {
        if (!hasAnyLocationPermission()) {
            close()
            return@callbackFlow
        }

        val priority = if (hasFineLocationPermission()) {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        } else {
            Priority.PRIORITY_LOW_POWER
        }

        val request = LocationRequest.Builder(priority, 15_000L)
            .setMinUpdateIntervalMillis(8_000L)
            .setMinUpdateDistanceMeters(minDistanceMeters)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it) }
            }
        }

        runCatching {
            fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }.onFailure {
            close()
        }

        awaitClose {
            runCatching { fusedLocationClient.removeLocationUpdates(callback) }
        }
    }

    private suspend fun reverseGeocodeAddress(lat: Double, lon: Double): Address? =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale.US)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(5_000L) {
                    suspendCancellableCoroutine { cont ->
                        runCatching {
                            geocoder.getFromLocation(lat, lon, 1) { addresses ->
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull()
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

        suspendCancellableCoroutine { cont ->
            geofencingClient.removeGeofences(geofencePendingIntent)
                .addOnCompleteListener { if (cont.isActive) cont.resume(Unit) }
        }

        return suspendCancellableCoroutine { cont ->
            geofencingClient.addGeofences(request, geofencePendingIntent)
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(Result.success(nearestWindow.size))
                }
                .addOnFailureListener { ex ->
                    if (cont.isActive) cont.resume(Result.failure(ex))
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
