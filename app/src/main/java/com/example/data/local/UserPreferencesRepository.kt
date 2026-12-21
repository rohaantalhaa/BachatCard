package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.domain.model.AppCountry
import com.example.domain.model.MerchantCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.bachatDataStore: DataStore<Preferences> by preferencesDataStore(name = "bachat_prefs")

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class UserSettings(
    val hasSeenDiscaIntro: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val selectedCity: String = "Lahore",
    val useLiveGpsCity: Boolean = true,
    val homeCountryCode: String = "PK",
    val travelModeEnabled: Boolean = false,
    val currentCountryCode: String = "PK",
    val autoDetectLocation: Boolean = true,
    val simulatedGpsPromptCountryCode: String? = null,
    val fxRatesToPkr: Map<String, Double> = AppCountry.defaultFxRatesMap(),
    val lastFxSyncMillis: Long = 0L,
    val lastFxSyncStatus: String = "Offline defaults • tap refresh",
    val withholdingTaxPercent: Double = 5.0,
    val dwellMinutes: Int = 2,
    val notificationsEnabled: Boolean = true,
    val renewalRemindersEnabled: Boolean = true,
    val weekendDigestEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 8,
    val enabledCategories: Set<String> = MerchantCategory.entries.map { it.displayName }.toSet(),
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val lastDetectedMerchantId: String = "",
    val lastGeofenceSyncMillis: Long = 0L,
    val registeredGeofenceCount: Int = 0,
    val syncedCountryVersions: Map<String, Int> = defaultBundledVersions(),
    val lastDealsSyncMillis: Long = 0L,
    val lastDealsSyncStatus: String = "No live offers synced yet",
    val lastDealsVerifiedDate: String = "",
    val cdnBaseUrl: String = BuildConfig.DEALS_CDN_BASE_URL
) {
    val activeCountry: AppCountry
        get() = AppCountry.fromCode(if (travelModeEnabled) currentCountryCode else homeCountryCode)

    val homeCountry: AppCountry
        get() = AppCountry.fromCode(homeCountryCode)

    fun versionForCountry(countryCode: String): Int =
        syncedCountryVersions[countryCode.uppercase()] ?: 0

    fun rateToPkr(currencyCode: String): Double {
        if (currencyCode.equals("PKR", ignoreCase = true)) return 1.0
        return fxRatesToPkr[currencyCode.uppercase()]
            ?: AppCountry.entries.firstOrNull { it.currencyCode.equals(currencyCode, true) }?.defaultRateToPkr
            ?: if (currencyCode.equals("EUR", true)) 302.0 else 278.5
    }

    val dealsVerifiedLabel: String
        get() = when {
            lastDealsVerifiedDate.isNotBlank() -> "Verified $lastDealsVerifiedDate"
            lastDealsSyncMillis > 0L -> {
                val fmt = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.ENGLISH)
                "Checked ${fmt.format(java.util.Date(lastDealsSyncMillis))}"
            }
            else -> "Waiting for live verified sync"
        }

    companion object {
        const val CURRENT_DATA_EPOCH: Int = 2

        fun defaultBundledVersions(): Map<String, Int> = emptyMap()
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAS_SEEDED_WALLET = booleanPreferencesKey("has_seeded_wallet")
        val PURGED_STARTER_CARDS_V1 = booleanPreferencesKey("purged_starter_cards_v1")
        val HAS_SEEN_DISCA_INTRO = booleanPreferencesKey("has_seen_disca_intro")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SELECTED_CITY = stringPreferencesKey("selected_city")
        val USE_LIVE_GPS_CITY = booleanPreferencesKey("use_live_gps_city")
        val HOME_COUNTRY_CODE = stringPreferencesKey("home_country_code")
        val TRAVEL_MODE_ENABLED = booleanPreferencesKey("travel_mode_enabled")
        val CURRENT_COUNTRY_CODE = stringPreferencesKey("current_country_code")
        val AUTO_DETECT_LOCATION = booleanPreferencesKey("auto_detect_location")
        val SIMULATED_GPS_PROMPT_COUNTRY = stringPreferencesKey("simulated_gps_prompt_country")
        val FX_RATES_SERIALIZED = stringPreferencesKey("fx_rates_serialized")
        val LAST_FX_SYNC_MILLIS = longPreferencesKey("last_fx_sync_millis")
        val LAST_FX_SYNC_STATUS = stringPreferencesKey("last_fx_sync_status")
        val WHT_PERCENT = doublePreferencesKey("wht_percent")
        val DWELL_MINUTES = intPreferencesKey("dwell_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val RENEWAL_REMINDERS_ENABLED = booleanPreferencesKey("renewal_reminders_enabled")
        val WEEKEND_DIGEST_ENABLED = booleanPreferencesKey("weekend_digest_enabled")
        val LAST_WEEKEND_DIGEST_KEY = stringPreferencesKey("last_weekend_digest_key")
        val LAST_RENEWAL_REMINDED_KEYS = stringSetPreferencesKey("last_renewal_reminded_keys")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val ENABLED_CATEGORIES = stringSetPreferencesKey("enabled_categories")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_DETECTED_MERCHANT_ID = stringPreferencesKey("last_detected_merchant_id")
        val LAST_GEOFENCE_SYNC_MILLIS = longPreferencesKey("last_geofence_sync_millis")
        val REGISTERED_GEOFENCE_COUNT = intPreferencesKey("registered_geofence_count")
        val SYNCED_COUNTRY_VERSIONS = stringPreferencesKey("synced_country_versions")
        val LAST_DEALS_SYNC_MILLIS = longPreferencesKey("last_deals_sync_millis")
        val LAST_DEALS_SYNC_STATUS = stringPreferencesKey("last_deals_sync_status")
        val LAST_DEALS_VERIFIED_DATE = stringPreferencesKey("last_deals_verified_date")
        val CDN_BASE_URL = stringPreferencesKey("cdn_base_url")
        val LAST_INSTALLED_VERSION_CODE = intPreferencesKey("last_installed_version_code")
        val LAST_CLEANED_DATA_EPOCH = intPreferencesKey("last_cleaned_data_epoch")
    }

    val settingsFlow: Flow<UserSettings> = context.bachatDataStore.data.map { prefs ->
        val defaultCats = MerchantCategory.entries.map { it.displayName }.toSet()
        val parsedRates = parseFxRates(prefs[Keys.FX_RATES_SERIALIZED])
        val parsedVersions = parseCountryVersions(prefs[Keys.SYNCED_COUNTRY_VERSIONS])
        val homeCode = prefs[Keys.HOME_COUNTRY_CODE] ?: "PK"
        val currentCode = prefs[Keys.CURRENT_COUNTRY_CODE] ?: homeCode
        val travelEnabled = prefs[Keys.TRAVEL_MODE_ENABLED] ?: false

        val onboardingDone = prefs[Keys.ONBOARDING_COMPLETED]
            ?: (prefs[Keys.HAS_SEEN_DISCA_INTRO] ?: false)

        UserSettings(
            hasSeenDiscaIntro = onboardingDone,
            onboardingCompleted = onboardingDone,
            selectedCity = prefs[Keys.SELECTED_CITY] ?: "Lahore",
            useLiveGpsCity = prefs[Keys.USE_LIVE_GPS_CITY] ?: true,
            homeCountryCode = homeCode,
            travelModeEnabled = travelEnabled,
            currentCountryCode = currentCode,
            autoDetectLocation = prefs[Keys.AUTO_DETECT_LOCATION] ?: true,
            simulatedGpsPromptCountryCode = prefs[Keys.SIMULATED_GPS_PROMPT_COUNTRY]?.takeIf { it.isNotBlank() },
            fxRatesToPkr = parsedRates,
            lastFxSyncMillis = prefs[Keys.LAST_FX_SYNC_MILLIS] ?: 0L,
            lastFxSyncStatus = prefs[Keys.LAST_FX_SYNC_STATUS] ?: "Offline defaults • tap refresh",
            withholdingTaxPercent = prefs[Keys.WHT_PERCENT] ?: 5.0,
            dwellMinutes = prefs[Keys.DWELL_MINUTES] ?: 2,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            renewalRemindersEnabled = prefs[Keys.RENEWAL_REMINDERS_ENABLED] ?: true,
            weekendDigestEnabled = prefs[Keys.WEEKEND_DIGEST_ENABLED] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietStartHour = prefs[Keys.QUIET_START_HOUR] ?: 23,
            quietEndHour = prefs[Keys.QUIET_END_HOUR] ?: 8,
            enabledCategories = prefs[Keys.ENABLED_CATEGORIES] ?: defaultCats,
            themeMode = runCatching {
                AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.LIGHT.name)
            }.getOrDefault(AppThemeMode.LIGHT),
            lastDetectedMerchantId = prefs[Keys.LAST_DETECTED_MERCHANT_ID] ?: "",
            lastGeofenceSyncMillis = prefs[Keys.LAST_GEOFENCE_SYNC_MILLIS] ?: 0L,
            registeredGeofenceCount = prefs[Keys.REGISTERED_GEOFENCE_COUNT] ?: 0,
            syncedCountryVersions = parsedVersions,
            lastDealsSyncMillis = prefs[Keys.LAST_DEALS_SYNC_MILLIS] ?: 0L,
            lastDealsSyncStatus = prefs[Keys.LAST_DEALS_SYNC_STATUS] ?: "No live offers synced yet",
            lastDealsVerifiedDate = prefs[Keys.LAST_DEALS_VERIFIED_DATE] ?: "",
            cdnBaseUrl = prefs[Keys.CDN_BASE_URL]
                ?.takeIf { it.isNotBlank() && it.startsWith("https://", ignoreCase = true) }
                ?: BuildConfig.DEALS_CDN_BASE_URL
        )
    }

    suspend fun getSettingsSnapshot(): UserSettings = settingsFlow.first()

    suspend fun hasSeededWallet(): Boolean =
        context.bachatDataStore.data.first()[Keys.HAS_SEEDED_WALLET] ?: false

    suspend fun markWalletSeeded() {
        context.bachatDataStore.edit { it[Keys.HAS_SEEDED_WALLET] = true }
    }

    suspend fun hasPurgedLegacyStarterCards(): Boolean =
        context.bachatDataStore.data.first()[Keys.PURGED_STARTER_CARDS_V1] ?: false

    suspend fun markLegacyStarterCardsPurged() {
        context.bachatDataStore.edit {
            it[Keys.PURGED_STARTER_CARDS_V1] = true
            it[Keys.HAS_SEEDED_WALLET] = true
        }
    }

    suspend fun setDiscaIntroSeen(seen: Boolean) {
        setOnboardingCompleted(seen)
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.bachatDataStore.edit {
            it[Keys.ONBOARDING_COMPLETED] = completed
            it[Keys.HAS_SEEN_DISCA_INTRO] = completed
        }
    }

    suspend fun setSelectedCity(city: String, manualOverride: Boolean = false) {
        context.bachatDataStore.edit { prefs ->
            prefs[Keys.SELECTED_CITY] = city
            if (manualOverride) {
                prefs[Keys.USE_LIVE_GPS_CITY] = false
            }
        }
    }

    suspend fun setUseLiveGpsCity(enabled: Boolean) {
        context.bachatDataStore.edit { it[Keys.USE_LIVE_GPS_CITY] = enabled }
    }

    suspend fun setHomeCountry(countryCode: String) {
        val country = AppCountry.fromCode(countryCode)
        context.bachatDataStore.edit { prefs ->
            prefs[Keys.HOME_COUNTRY_CODE] = country.code
            if (!(prefs[Keys.TRAVEL_MODE_ENABLED] ?: false)) {
                prefs[Keys.CURRENT_COUNTRY_CODE] = country.code
                prefs[Keys.SELECTED_CITY] = country.sampleCity
            }
        }
    }

    suspend fun setTravelModeEnabled(enabled: Boolean) {
        context.bachatDataStore.edit { prefs ->
            prefs[Keys.TRAVEL_MODE_ENABLED] = enabled
            val targetCode = if (enabled) {
                prefs[Keys.CURRENT_COUNTRY_CODE] ?: AppCountry.UAE.code
            } else {
                prefs[Keys.HOME_COUNTRY_CODE] ?: AppCountry.PAKISTAN.code
            }
            val country = AppCountry.fromCode(targetCode)
            prefs[Keys.CURRENT_COUNTRY_CODE] = country.code
            prefs[Keys.SELECTED_CITY] = country.sampleCity
            if (!enabled) {
                prefs[Keys.SIMULATED_GPS_PROMPT_COUNTRY] = ""
            }
        }
    }

    suspend fun setCurrentTravelCountry(countryCode: String, enableTravelMode: Boolean = true) {
        val country = AppCountry.fromCode(countryCode)
        context.bachatDataStore.edit { prefs ->
            prefs[Keys.CURRENT_COUNTRY_CODE] = country.code
            val homeCode = prefs[Keys.HOME_COUNTRY_CODE] ?: "PK"
            val shouldEnableTravel = enableTravelMode && !country.code.equals(homeCode, ignoreCase = true)
            prefs[Keys.TRAVEL_MODE_ENABLED] = shouldEnableTravel
            prefs[Keys.SELECTED_CITY] = country.sampleCity
            prefs[Keys.SIMULATED_GPS_PROMPT_COUNTRY] = ""
        }
    }

    suspend fun setAutoDetectLocation(enabled: Boolean) {
        context.bachatDataStore.edit { it[Keys.AUTO_DETECT_LOCATION] = enabled }
    }

    suspend fun setSimulatedGpsPromptCountry(countryCode: String?) {
        context.bachatDataStore.edit {
            it[Keys.SIMULATED_GPS_PROMPT_COUNTRY] = countryCode.orEmpty()
        }
    }

    suspend fun updateFxRate(currencyCode: String, rateToPkr: Double) {
        if (rateToPkr <= 0.0) return
        context.bachatDataStore.edit { prefs ->
            val current = parseFxRates(prefs[Keys.FX_RATES_SERIALIZED]).toMutableMap()
            current[currencyCode.uppercase()] = rateToPkr
            prefs[Keys.FX_RATES_SERIALIZED] = current.entries.joinToString(";") { "${it.key}=${it.value}" }
            prefs[Keys.LAST_FX_SYNC_STATUS] = "Custom manual rate"
        }
    }

    suspend fun updateFxRatesBulk(
        ratesToPkr: Map<String, Double>,
        statusLabel: String,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        if (ratesToPkr.isEmpty()) return
        context.bachatDataStore.edit { prefs ->
            val current = parseFxRates(prefs[Keys.FX_RATES_SERIALIZED]).toMutableMap()
            ratesToPkr.forEach { (code, value) ->
                if (value > 0.0 && value.isFinite()) {
                    current[code.uppercase()] = value
                }
            }
            prefs[Keys.FX_RATES_SERIALIZED] = current.entries.joinToString(";") { "${it.key}=${it.value}" }
            prefs[Keys.LAST_FX_SYNC_MILLIS] = timestampMillis
            prefs[Keys.LAST_FX_SYNC_STATUS] = statusLabel
        }
    }

    suspend fun resetDefaultFxRates() {
        context.bachatDataStore.edit { prefs ->
            prefs.remove(Keys.FX_RATES_SERIALIZED)
            prefs.remove(Keys.LAST_FX_SYNC_MILLIS)
            prefs.remove(Keys.LAST_FX_SYNC_STATUS)
        }
    }

    suspend fun setWithholdingTaxPercent(whtPercent: Double) {
        context.bachatDataStore.edit {
            it[Keys.WHT_PERCENT] = whtPercent.coerceIn(0.0, 15.0)
        }
    }

    suspend fun setDwellMinutes(minutes: Int) {
        context.bachatDataStore.edit { it[Keys.DWELL_MINUTES] = minutes.coerceIn(1, 10) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.bachatDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setRenewalRemindersEnabled(enabled: Boolean) {
        context.bachatDataStore.edit { it[Keys.RENEWAL_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setWeekendDigestEnabled(enabled: Boolean) {
        context.bachatDataStore.edit { it[Keys.WEEKEND_DIGEST_ENABLED] = enabled }
    }

    suspend fun getLastWeekendDigestKey(): String =
        context.bachatDataStore.data.first()[Keys.LAST_WEEKEND_DIGEST_KEY] ?: ""

    suspend fun setLastWeekendDigestKey(weekKey: String) {
        context.bachatDataStore.edit { it[Keys.LAST_WEEKEND_DIGEST_KEY] = weekKey }
    }

    suspend fun getLastRenewalRemindedKeys(): Set<String> =
        context.bachatDataStore.data.first()[Keys.LAST_RENEWAL_REMINDED_KEYS] ?: emptySet()

    suspend fun addRenewalRemindedKey(key: String) {
        context.bachatDataStore.edit { prefs ->
            val current = prefs[Keys.LAST_RENEWAL_REMINDED_KEYS] ?: emptySet()
            prefs[Keys.LAST_RENEWAL_REMINDED_KEYS] = (current + key).toList().takeLast(60).toSet()
        }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.bachatDataStore.edit { it[Keys.QUIET_HOURS_ENABLED] = enabled }
    }

    suspend fun setQuietHours(startHour: Int, endHour: Int) {
        context.bachatDataStore.edit {
            it[Keys.QUIET_START_HOUR] = startHour.coerceIn(0, 23)
            it[Keys.QUIET_END_HOUR] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun toggleCategory(category: String) {
        context.bachatDataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_CATEGORIES]
                ?: MerchantCategory.entries.map { it.displayName }.toSet()
            prefs[Keys.ENABLED_CATEGORIES] = if (category in current) {
                current - category
            } else {
                current + category
            }
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.bachatDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLastDetectedMerchantId(merchantId: String) {
        context.bachatDataStore.edit { it[Keys.LAST_DETECTED_MERCHANT_ID] = merchantId }
    }

    suspend fun updateGeofenceSyncInfo(count: Int, timestampMillis: Long = System.currentTimeMillis()) {
        context.bachatDataStore.edit {
            it[Keys.REGISTERED_GEOFENCE_COUNT] = count
            it[Keys.LAST_GEOFENCE_SYNC_MILLIS] = timestampMillis
        }
    }

    suspend fun updateCountryVersion(countryCode: String, version: Int) {
        context.bachatDataStore.edit { prefs ->
            val current = parseCountryVersions(prefs[Keys.SYNCED_COUNTRY_VERSIONS]).toMutableMap()
            current[countryCode.uppercase()] = version
            prefs[Keys.SYNCED_COUNTRY_VERSIONS] = current.entries.joinToString(";") { "${it.key}=${it.value}" }
        }
    }

    suspend fun updateDealsSyncMetadata(
        status: String,
        timestampMillis: Long = System.currentTimeMillis(),
        verifiedDate: String? = null
    ) {
        context.bachatDataStore.edit {
            it[Keys.LAST_DEALS_SYNC_STATUS] = status
            it[Keys.LAST_DEALS_SYNC_MILLIS] = timestampMillis
            if (!verifiedDate.isNullOrBlank()) {
                it[Keys.LAST_DEALS_VERIFIED_DATE] = verifiedDate
            }
        }
    }

    /**
     * Automatically purges stale cached deals, outdated sync version markers, and orphaned
     * merchant references whenever the app is updated (`versionCode` changed) or moves to
     * a newer data cleanup epoch. Also removes any orphaned `lastDetectedMerchantId` on every launch.
     *
     * @return true if a full upgrade/epoch cleanup was executed.
     */
    suspend fun performUpgradeCleanupIfNeeded(
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        validMerchantIds: Set<String> = emptySet(),
        dataEpoch: Int = UserSettings.CURRENT_DATA_EPOCH,
        clearDealsCache: suspend () -> Unit = {}
    ): Boolean {
        val prefs = context.bachatDataStore.data.first()
        val lastVersion = prefs[Keys.LAST_INSTALLED_VERSION_CODE] ?: 0
        val lastEpoch = prefs[Keys.LAST_CLEANED_DATA_EPOCH] ?: 0
        val needsFullCleanup = lastVersion != currentVersionCode || lastEpoch < dataEpoch

        if (needsFullCleanup) {
            clearDealsCache()
        }

        context.bachatDataStore.edit { editable ->
            val savedMerchantId = editable[Keys.LAST_DETECTED_MERCHANT_ID].orEmpty()
            if (savedMerchantId.isNotBlank() && validMerchantIds.isNotEmpty() && savedMerchantId !in validMerchantIds) {
                editable.remove(Keys.LAST_DETECTED_MERCHANT_ID)
            }
            if (needsFullCleanup) {
                editable.remove(Keys.SYNCED_COUNTRY_VERSIONS)
                editable.remove(Keys.LAST_DEALS_SYNC_MILLIS)
                editable.remove(Keys.LAST_DEALS_VERIFIED_DATE)
                editable[Keys.LAST_DEALS_SYNC_STATUS] = "No live offers synced yet"
                editable.remove(Keys.SIMULATED_GPS_PROMPT_COUNTRY)
                editable.remove(Keys.LAST_GEOFENCE_SYNC_MILLIS)
                editable.remove(Keys.REGISTERED_GEOFENCE_COUNT)
                val existingCdn = editable[Keys.CDN_BASE_URL].orEmpty()
                if (existingCdn.isBlank() || !existingCdn.startsWith("https://", ignoreCase = true)) {
                    editable.remove(Keys.CDN_BASE_URL)
                }
                editable[Keys.LAST_INSTALLED_VERSION_CODE] = currentVersionCode
                editable[Keys.LAST_CLEANED_DATA_EPOCH] = dataEpoch
            }
        }
        return needsFullCleanup
    }

    suspend fun setCdnBaseUrl(url: String): Boolean {
        val cleaned = url.trim().let { if (it.endsWith("/")) it else "$it/" }
        if (!cleaned.startsWith("https://", ignoreCase = true)) {
            return false
        }
        context.bachatDataStore.edit { it[Keys.CDN_BASE_URL] = cleaned }
        return true
    }

    private fun parseFxRates(serialized: String?): Map<String, Double> {
        val base = AppCountry.defaultFxRatesMap().toMutableMap()
        if (serialized.isNullOrBlank()) return base
        serialized.split(";").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val code = parts[0].trim().uppercase()
                val value = parts[1].trim().toDoubleOrNull()
                if (code.isNotEmpty() && value != null && value > 0.0) {
                    base[code] = value
                }
            }
        }
        return base
    }

    private fun parseCountryVersions(serialized: String?): Map<String, Int> {
        val base = UserSettings.defaultBundledVersions().toMutableMap()
        if (serialized.isNullOrBlank()) return base
        serialized.split(";").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val code = parts[0].trim().uppercase()
                val ver = parts[1].trim().toIntOrNull()
                if (code.isNotEmpty() && ver != null && ver >= 0) {
                    base[code] = ver
                }
            }
        }
        return base
    }
}
