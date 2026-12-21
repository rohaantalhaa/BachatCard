package com.example.data.sync

import android.content.Context
import com.example.data.repository.BachatRepository
import com.example.data.repository.DealsAssetDataSource
import com.example.domain.engine.CardRecommenderEngine
import com.example.geofence.DealNotificationHelper
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class CountryManifestEntry(
    val version: Int = 1,
    val updatedAt: String = "",
    val sha256: String = "",
    val dealCount: Int = 0,
    val url: String = ""
)

@JsonClass(generateAdapter = true)
data class DealsManifest(
    val schemaVersion: Int = 1,
    val generatedAt: String = "",
    val countries: Map<String, CountryManifestEntry> = emptyMap()
)

sealed interface DealsSyncOutcome {
    data class Updated(
        val updatedCountries: List<String>,
        val newWalletOffersCount: Int,
        val message: String
    ) : DealsSyncOutcome

    data class UpToDate(val message: String) : DealsSyncOutcome
    data class OfflineFallback(val reason: String) : DealsSyncOutcome
}

class DealsSyncManager(
    private val context: Context,
    private val repository: BachatRepository,
    private val assetDataSource: DealsAssetDataSource,
    private val client: OkHttpClient = defaultHttpClient()
) {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    suspend fun syncRelevantCountries(
        force: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): DealsSyncOutcome = withContext(Dispatchers.IO) {
        val settings = repository.preferences.getSettingsSnapshot()
        if (!force && isSyncFresh(settings.lastDealsSyncMillis, nowMillis)) {
            return@withContext DealsSyncOutcome.UpToDate("Up to date • synced within 24h")
        }
        val baseUrl = settings.cdnBaseUrl.let { if (it.endsWith("/")) it else "$it/" }
        val manifestJson = fetchUrlText("${baseUrl}manifest.json")
            ?: return@withContext DealsSyncOutcome.OfflineFallback("Offline • using local deals dataset")

        val manifestAdapter = moshi.adapter(DealsManifest::class.java)
        val manifest = runCatching { manifestAdapter.fromJson(manifestJson) }.getOrNull()
            ?: return@withContext DealsSyncOutcome.OfflineFallback("Invalid manifest • kept local dataset")

        val targetCountries = (listOf(settings.homeCountryCode, settings.activeCountry.code) + "GLOBAL")
            .map { it.uppercase() }
            .distinct()

        val previousDealIds = assetDataSource.loadDeals().map { it.id }.toSet()
        val updatedCountries = mutableListOf<String>()
        var newMatchedOffers = 0

        for (cc in targetCountries) {
            val remoteEntry = manifest.countries[cc] ?: continue
            val localVersion = settings.versionForCountry(cc)
            if (remoteEntry.version <= localVersion) continue

            val relativeUrl = remoteEntry.url.ifBlank { "deals_${cc.lowercase()}.json" }.trimStart('/')
            val rawDealsJson = fetchUrlText("$baseUrl$relativeUrl") ?: continue

            val expectedSha = remoteEntry.sha256.trim()
            val isHexSha256 = expectedSha.length == 64 &&
                expectedSha.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
            if (!isHexSha256 || !verifySha256(rawDealsJson, expectedSha)) {
                continue
            }

            val validDeals = assetDataSource.parseAndValidateDeals(rawDealsJson)
            if (validDeals.isEmpty()) {
                // Safety gate: never overwrite valid local deals with 0-deal payload
                continue
            }

            val saved = assetDataSource.saveSyncedDeals(cc, validDeals)
            if (saved) {
                updatedCountries.add(cc)
                repository.preferences.updateCountryVersion(cc, remoteEntry.version)

                val walletCards = repository.getWalletCardsOnce().filter { it.isEnabled }
                val brandNewDeals = validDeals.filter { it.id !in previousDealIds }
                val matchingNew = brandNewDeals.firstOrNull { deal ->
                    walletCards.any { card -> CardRecommenderEngine.isCardEligibleForDeal(card, deal) }
                }
                if (matchingNew != null) {
                    val card = walletCards.first { CardRecommenderEngine.isCardEligibleForDeal(it, matchingNew) }
                    newMatchedOffers += brandNewDeals.count { d ->
                        walletCards.any { c -> CardRecommenderEngine.isCardEligibleForDeal(c, d) }
                    }
                    if (settings.notificationsEnabled) {
                        DealNotificationHelper.showNewOfferNotification(context, card, matchingNew)
                    }
                }
            }
        }

        val verifiedDate = manifest.generatedAt.take(10).takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
        val outcome = if (updatedCountries.isNotEmpty()) {
            val msg = "Synced ${updatedCountries.joinToString(", ")} • $newMatchedOffers new match"
            repository.preferences.updateDealsSyncMetadata(msg, verifiedDate = verifiedDate)
            DealsSyncOutcome.Updated(updatedCountries, newMatchedOffers, msg)
        } else {
            val msg = "Up to date (${targetCountries.joinToString("/")})"
            repository.preferences.updateDealsSyncMetadata(msg, verifiedDate = verifiedDate)
            DealsSyncOutcome.UpToDate(msg)
        }
        outcome
    }

    private fun fetchUrlText(url: String): String? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull()
    }

    companion object {
        const val TWENTY_FOUR_HOURS_MILLIS = 24L * 60L * 60L * 1000L

        fun isSyncFresh(lastSyncMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean =
            lastSyncMillis > 0L && (nowMillis - lastSyncMillis) in 0L until TWENTY_FOUR_HOURS_MILLIS

        fun verifySha256(content: String, expectedHex: String): Boolean {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(content.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            return digest.equals(expectedHex.trim(), ignoreCase = true)
        }

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}
