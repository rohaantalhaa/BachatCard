package com.example.data.sync

import com.example.data.local.UserPreferencesRepository
import com.example.domain.model.AppCountry
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@JsonClass(generateAdapter = true)
data class OpenExchangeRateResponse(
    val result: String = "",
    @param:Json(name = "base_code")
    val baseCode: String = "",
    @param:Json(name = "time_last_update_utc")
    val timeLastUpdateUtc: String = "",
    val rates: Map<String, Double> = emptyMap()
)

sealed interface FxSyncOutcome {
    data class Updated(
        val rates: Map<String, Double>,
        val message: String
    ) : FxSyncOutcome

    data class OfflineFallback(val reason: String) : FxSyncOutcome
}

/**
 * Fetches live daily exchange rates (USD/AED/GBP/SAR/EUR/... → PKR) from the free,
 * key-free ExchangeRate-API open endpoint and persists them locally for offline FX ranking.
 */
class LiveFxRateManager(
    private val preferences: UserPreferencesRepository,
    private val client: OkHttpClient = defaultHttpClient()
) {
    suspend fun syncLiveRates(force: Boolean = false): FxSyncOutcome = withContext(Dispatchers.IO) {
        val snapshot = preferences.getSettingsSnapshot()
        val ageMillis = System.currentTimeMillis() - snapshot.lastFxSyncMillis
        if (!force && snapshot.lastFxSyncMillis > 0L && ageMillis < TWELVE_HOURS_MILLIS) {
            return@withContext FxSyncOutcome.Updated(
                rates = snapshot.fxRatesToPkr,
                message = snapshot.lastFxSyncStatus
            )
        }

        val rawJson = runCatching {
            val request = Request.Builder()
                .url(DEFAULT_FX_ENDPOINT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull() ?: return@withContext FxSyncOutcome.OfflineFallback("Offline • keeping cached FX rates")

        val parsed = parseRatesResponse(rawJson, trackedCurrencyCodes())
            ?: return@withContext FxSyncOutcome.OfflineFallback("Invalid rate feed • kept cached FX rates")

        val (ratesToPkr, updatedLabel) = parsed
        val todayStamp = SimpleDateFormat("MMM d", Locale.ENGLISH).format(Date())
        val statusLabel = if (updatedLabel.isNotBlank()) "Live • $updatedLabel" else "Live • $todayStamp"

        preferences.updateFxRatesBulk(ratesToPkr, statusLabel)

        val usd = ratesToPkr["USD"]?.let { "USD ${formatCompact(it)}" }
        val aed = ratesToPkr["AED"]?.let { "AED ${formatCompact(it)}" }
        val summary = listOfNotNull(usd, aed).joinToString(" • ")
        FxSyncOutcome.Updated(
            rates = ratesToPkr,
            message = if (summary.isNotBlank()) "Live FX updated • $summary" else "Live FX rates updated"
        )
    }

    companion object {
        const val DEFAULT_FX_ENDPOINT = "https://open.er-api.com/v6/latest/PKR"
        private const val TWELVE_HOURS_MILLIS = 12L * 60L * 60L * 1000L

        private val moshi: Moshi by lazy {
            Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
        }

        fun trackedCurrencyCodes(): Set<String> =
            (AppCountry.entries.map { it.currencyCode.uppercase() }.filter { it != "PKR" } + "EUR").toSet()

        /**
         * Converts PKR-based rates (foreign units per 1 PKR) into PKR-per-1-foreign-unit rates
         * with sanity bounds so corrupted responses cannot corrupt FX card rankings.
         */
        fun parseRatesResponse(
            rawJson: String,
            targetCurrencies: Set<String> = trackedCurrencyCodes()
        ): Pair<Map<String, Double>, String>? {
            val adapter = moshi.adapter(OpenExchangeRateResponse::class.java)
            val parsed = runCatching { adapter.fromJson(rawJson) }.getOrNull() ?: return null
            if (!parsed.result.equals("success", ignoreCase = true)) return null
            if (!parsed.baseCode.equals("PKR", ignoreCase = true)) return null

            val converted = linkedMapOf<String, Double>()
            for (code in targetCurrencies) {
                val foreignPerPkr = parsed.rates[code.uppercase()] ?: continue
                if (!foreignPerPkr.isFinite() || foreignPerPkr <= 0.0) continue
                val pkrPerForeign = 1.0 / foreignPerPkr
                if (!pkrPerForeign.isFinite() || pkrPerForeign !in 0.001..2500.0) continue
                val rounded = if (pkrPerForeign < 1.0) {
                    (pkrPerForeign * 10000.0).roundToInt() / 10000.0
                } else {
                    (pkrPerForeign * 100.0).roundToInt() / 100.0
                }
                converted[code.uppercase()] = rounded
            }
            if (converted.isEmpty()) return null

            val shortDate = extractShortDate(parsed.timeLastUpdateUtc)
            return converted to shortDate
        }

        private fun extractShortDate(utcString: String): String {
            if (utcString.isBlank()) return ""
            // Format example: "Sat, 19 Dec 2026 00:02:31 +0000"
            val parts = utcString.trim().split(Regex("\\s+"))
            return if (parts.size >= 3) "${parts[2]} ${parts[1]}" else ""
        }

        private fun formatCompact(rate: Double): String =
            if (rate % 1.0 == 0.0) rate.toInt().toString() else String.format(Locale.ENGLISH, "%.1f", rate)

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}
