package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BachatDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.BachatRepository
import com.example.data.repository.DealsAssetDataSource
import com.example.data.sync.DealsSyncManager
import com.example.data.sync.DealsSyncOutcome
import com.example.data.sync.DealsSyncWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.domain.engine.CardRecommenderEngine
import com.example.domain.model.CardNetwork
import com.example.domain.model.CardTier
import com.example.domain.model.CardType
import com.example.domain.model.OrderType
import com.example.domain.model.WalletCard
import com.example.geofence.GeoUtils
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name, disca asset, and sharded country assets load properly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("BachatCard", appName)
        assertNotNull(context.getDrawable(R.drawable.img_disca_bot))

        val assetDataSource = DealsAssetDataSource(context)
        val merchants = assetDataSource.loadMerchants()
        val deals = assetDataSource.loadDeals()

        assertTrue("Expected Pakistan + international merchants", merchants.size >= 40)
        assertTrue("Expected sharded country + global deals", deals.size >= 35)
        assertTrue("Expected UAE deals loaded", assetDataSource.loadDealsForCountry("AE").any { it.countryCode == "AE" })
        assertTrue("Expected Malaysia deals loaded", assetDataSource.loadDealsForCountry("MY").any { it.countryCode == "MY" })
        assertTrue("Expected Singapore deals loaded", assetDataSource.loadDealsForCountry("SG").any { it.countryCode == "SG" })

        val meezanWallet = listOf(
            WalletCard(
                id = 1,
                bank = "Meezan Bank",
                network = CardNetwork.MASTERCARD.displayName,
                type = CardType.DEBIT.displayName,
                tier = CardTier.PLATINUM.displayName,
                isEnabled = true
            )
        )

        val kfcVerdict = CardRecommenderEngine.recommend(
            merchantBrandId = "kfc",
            ownedCards = meezanWallet,
            allDeals = deals,
            billAmountPkr = 3000,
            dayOfWeek = DayOfWeek.FRIDAY,
            orderType = OrderType.DINE_IN,
            city = "Lahore",
            countryCode = "PK"
        )

        assertNotNull(kfcVerdict.bestWalletMatch)
        assertEquals(750, kfcVerdict.bestWalletMatch?.savedPkr)
        assertTrue(kfcVerdict.betterUnownedOptions.any { it.deal.bank == "Bank Alfalah" })
    }

    @Test
    fun `quiet hours wrap around midnight accurately`() {
        assertTrue(GeoUtils.isInsideQuietHours(currentHour = 23, startHour = 23, endHour = 8))
        assertTrue(GeoUtils.isInsideQuietHours(currentHour = 2, startHour = 23, endHour = 8))
        assertFalse(GeoUtils.isInsideQuietHours(currentHour = 14, startHour = 23, endHour = 8))
        assertFalse(GeoUtils.isInsideQuietHours(currentHour = 8, startHour = 23, endHour = 8))
    }

    @Test
    fun `deals asset validator rejects out-of-range discounts and expired deals`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataSource = DealsAssetDataSource(context)
        val raw = """
            [
              {
                "id": "valid_deal",
                "merchantId": "kfc",
                "merchantName": "KFC",
                "category": "Dining",
                "bank": "HBL",
                "countryCode": "PK",
                "currencyCode": "PKR",
                "eligibleNetworks": ["Visa"],
                "eligibleTypes": ["Credit"],
                "eligibleTiers": ["Gold"],
                "discountPercent": 30,
                "maxCapAmount": 1000,
                "minSpendAmount": 500,
                "validDays": ["FRI"],
                "orderTypes": ["Dine-In"],
                "cities": ["All"],
                "notes": "Valid promo",
                "validUntil": "2028-01-01"
              },
              {
                "id": "expired_deal",
                "merchantId": "kfc",
                "merchantName": "KFC",
                "category": "Dining",
                "bank": "HBL",
                "countryCode": "PK",
                "currencyCode": "PKR",
                "eligibleNetworks": ["Visa"],
                "eligibleTypes": ["Credit"],
                "eligibleTiers": ["Gold"],
                "discountPercent": 20,
                "maxCapAmount": 1000,
                "minSpendAmount": 500,
                "validDays": ["FRI"],
                "orderTypes": ["Dine-In"],
                "cities": ["All"],
                "notes": "Expired",
                "validUntil": "2024-01-01"
              },
              {
                "id": "bad_discount_deal",
                "merchantId": "kfc",
                "merchantName": "KFC",
                "category": "Dining",
                "bank": "HBL",
                "countryCode": "PK",
                "currencyCode": "PKR",
                "eligibleNetworks": ["Visa"],
                "eligibleTypes": ["Credit"],
                "eligibleTiers": ["Gold"],
                "discountPercent": 99,
                "maxCapAmount": 1000,
                "minSpendAmount": 500,
                "validDays": ["FRI"],
                "orderTypes": ["Dine-In"],
                "cities": ["All"],
                "notes": "Invalid 99%",
                "validUntil": "2028-01-01"
              }
            ]
        """.trimIndent()

        val valid = dataSource.parseAndValidateDeals(raw, today = LocalDate.of(2026, 12, 17))
        assertEquals(1, valid.size)
        assertEquals("valid_deal", valid.first().id)
    }

    @Test
    fun `cdn sync manager downloads newer country shard with sha256 verification and caches locally`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = BachatDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context)
        val dataSource = DealsAssetDataSource(context)
        val repo = BachatRepository(db.bachatDao(), prefs, dataSource)

        val remotePkJson = """
            [
              {
                "id": "cdn_synced_kfc_meezan",
                "merchantId": "kfc",
                "merchantName": "KFC",
                "category": "Dining",
                "bank": "Meezan Bank",
                "countryCode": "PK",
                "currencyCode": "PKR",
                "eligibleNetworks": ["Mastercard"],
                "eligibleTypes": ["Debit"],
                "eligibleTiers": ["Platinum"],
                "discountPercent": 35,
                "maxCapAmount": 1200,
                "minSpendAmount": 500,
                "validDays": ["MON","TUE","WED","THU","FRI","SAT","SUN"],
                "orderTypes": ["Dine-In"],
                "cities": ["All"],
                "notes": "Synced CDN 35% promo",
                "isNew": true,
                "validUntil": "2028-12-31"
              }
            ]
        """.trimIndent()

        val sha = MessageDigest.getInstance("SHA-256")
            .digest(remotePkJson.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        val manifestJson = """
            {
              "schemaVersion": 1,
              "generatedAt": "2026-12-17T20:00:00Z",
              "countries": {
                "PK": {
                  "version": 99,
                  "updatedAt": "2026-12-17T20:00:00Z",
                  "sha256": "$sha",
                  "dealCount": 1,
                  "url": "deals_pk.json"
                }
              }
            }
        """.trimIndent()

        val fakeClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val url = chain.request().url.toString()
                val body = if (url.endsWith("manifest.json")) manifestJson else remotePkJson
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val syncManager = DealsSyncManager(context, repo, dataSource, fakeClient)
        val outcome = syncManager.syncRelevantCountries()
        assertTrue(outcome is DealsSyncOutcome.Updated)
        assertEquals(99, prefs.getSettingsSnapshot().versionForCountry("PK"))
        val reloaded = dataSource.loadDeals(forceReload = true)
        assertTrue(reloaded.any { it.id == "cdn_synced_kfc_meezan" })
    }

    @Test
    fun `workmanager schedules 24h periodic cdn sync work cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        DealsSyncWorker.schedulePeriodicSync(context)
        val workInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(DealsSyncWorker.UNIQUE_WORK_NAME)
            .get()
        assertEquals(1, workInfos.size)
        assertEquals(WorkInfo.State.ENQUEUED, workInfos.first().state)
    }

    @Test
    fun `attock merchants load and attock exclusive bank offers hide when moved to another city`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assetDataSource = DealsAssetDataSource(context)
        val merchants = assetDataSource.loadMerchants()
        val deals = assetDataSource.loadDealsForCountry("PK")

        val attockMerchants = merchants.filter { it.city.equals("Attock", ignoreCase = true) }
        assertTrue("Expected Attock merchants in merchants.json", attockMerchants.size >= 5)

        val hblCard = listOf(
            WalletCard(
                id = 10,
                bank = "HBL",
                network = CardNetwork.VISA.displayName,
                type = CardType.CREDIT.displayName,
                tier = CardTier.GOLD.displayName,
                isEnabled = true
            )
        )

        val attockCheezious = CardRecommenderEngine.recommend(
            merchantBrandId = "cheezious",
            ownedCards = hblCard,
            allDeals = deals,
            billAmountPkr = 3000,
            dayOfWeek = DayOfWeek.FRIDAY,
            orderType = OrderType.DINE_IN,
            city = "Attock",
            countryCode = "PK"
        )
        assertEquals("cheezious_hbl_attock", attockCheezious.bestWalletMatch?.deal?.id)

        val attockOnlyDealsInAttock = deals.filter {
            it.cities.any { c -> c.equals("Attock", true) } &&
                CardRecommenderEngine.isDealValidInCity(it, "Attock")
        }
        assertTrue("Expected Attock-exclusive offers when city is Attock", attockOnlyDealsInAttock.size >= 4)

        val attockOnlyDealsInLahore = deals.filter {
            it.cities.any { c -> c.equals("Attock", true) } &&
                CardRecommenderEngine.isDealValidInCity(it, "Lahore")
        }
        assertTrue("Expected Attock-exclusive offers to disappear when moved to Lahore", attockOnlyDealsInLahore.isEmpty())
    }

    @Test
    fun `cdn sync rejects sha256 mismatch, missing sha256, and handles http 500 offline fallback`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = BachatDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context)
        val dataSource = DealsAssetDataSource(context)
        val repo = BachatRepository(db.bachatDao(), prefs, dataSource)

        val remotePkJson = """
            [
              {
                "id": "bad_sha_deal",
                "merchantId": "kfc",
                "merchantName": "KFC",
                "category": "Dining",
                "bank": "Meezan Bank",
                "countryCode": "PK",
                "currencyCode": "PKR",
                "eligibleNetworks": ["Mastercard"],
                "eligibleTypes": ["Debit"],
                "eligibleTiers": ["Platinum"],
                "discountPercent": 45,
                "maxCapAmount": 2000,
                "minSpendAmount": 500,
                "validDays": ["FRI"],
                "orderTypes": ["Dine-In"],
                "cities": ["All"],
                "notes": "Should not save",
                "validUntil": "2028-12-31"
              }
            ]
        """.trimIndent()

        // 1. Mismatched 64-char SHA-256
        val mismatchManifest = """
            {
              "schemaVersion": 1,
              "generatedAt": "2026-12-20T00:00:00Z",
              "countries": {
                "PK": { "version": 150, "sha256": "${"a".repeat(64)}", "url": "deals_pk.json" }
              }
            }
        """.trimIndent()

        val mismatchClient = OkHttpClient.Builder().addInterceptor { chain ->
            val body = if (chain.request().url.toString().endsWith("manifest.json")) mismatchManifest else remotePkJson
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()

        val mismatchOutcome = DealsSyncManager(context, repo, dataSource, mismatchClient).syncRelevantCountries()
        assertTrue(mismatchOutcome is DealsSyncOutcome.UpToDate)
        assertFalse(dataSource.loadDeals(forceReload = true).any { it.id == "bad_sha_deal" })

        // 2. Missing SHA-256 (fail-closed)
        val missingShaManifest = """
            {
              "schemaVersion": 1,
              "generatedAt": "2026-12-20T00:00:00Z",
              "countries": {
                "PK": { "version": 151, "sha256": "", "url": "deals_pk.json" }
              }
            }
        """.trimIndent()

        val missingShaClient = OkHttpClient.Builder().addInterceptor { chain ->
            val body = if (chain.request().url.toString().endsWith("manifest.json")) missingShaManifest else remotePkJson
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()

        val missingOutcome = DealsSyncManager(context, repo, dataSource, missingShaClient).syncRelevantCountries()
        assertTrue(missingOutcome is DealsSyncOutcome.UpToDate)
        assertFalse(dataSource.loadDeals(forceReload = true).any { it.id == "bad_sha_deal" })

        // 3. HTTP 500 server failure -> OfflineFallback
        val error500Client = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(500)
                .message("Internal Server Error")
                .body("error".toResponseBody("text/plain".toMediaType()))
                .build()
        }.build()

        val errOutcome = DealsSyncManager(context, repo, dataSource, error500Client).syncRelevantCountries()
        assertTrue(errOutcome is DealsSyncOutcome.OfflineFallback)
    }

    @Test
    fun `live fx rate manager retains cached rates on invalid json or http failure`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)
        prefs.updateFxRatesBulk(mapOf("USD" to 281.25), "Cached • Dec 18")

        val invalidJsonClient = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("{not valid json".toResponseBody("application/json".toMediaType()))
                .build()
        }.build()

        val invalidOutcome = com.example.data.sync.LiveFxRateManager(prefs, invalidJsonClient).syncLiveRates(force = true)
        assertTrue(invalidOutcome is com.example.data.sync.FxSyncOutcome.OfflineFallback)
        assertEquals(281.25, prefs.getSettingsSnapshot().rateToPkr("USD"), 0.001)

        val http500Client = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(500)
                .message("Server Error")
                .body("".toResponseBody("text/plain".toMediaType()))
                .build()
        }.build()

        val offlineOutcome = com.example.data.sync.LiveFxRateManager(prefs, http500Client).syncLiveRates(force = true)
        assertTrue(offlineOutcome is com.example.data.sync.FxSyncOutcome.OfflineFallback)
        assertEquals(281.25, prefs.getSettingsSnapshot().rateToPkr("USD"), 0.001)
    }

    @Test
    fun `foreign gps city ukiah us does not overwrite lahore pk and triggers travel mode prompt`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = BachatDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context)
        val dataSource = DealsAssetDataSource(context)
        val repo = BachatRepository(db.bachatDao(), prefs, dataSource)
        val geofenceManager = com.example.geofence.GeofenceManager(context, repo)

        prefs.setHomeCountry("PK")
        prefs.setTravelModeEnabled(false)
        prefs.setSelectedCity("Lahore", manualOverride = false)
        prefs.setAutoDetectLocation(true)
        prefs.setSimulatedGpsPromptCountry(null)

        val vm = com.example.ui.BachatViewModel(context, repo, geofenceManager)
        val accepted = vm.handleResolvedCityWithCountryGuard(
            lat = 39.1502,
            lon = -123.2078,
            resolved = com.example.geofence.ResolvedCityInfo(
                city = "Ukiah",
                areaLabel = "Ukiah",
                countryCode = "US"
            ),
            explicitRequest = true
        )

        assertFalse("Foreign US coordinates must not be accepted while active country is PK", accepted)
        val updatedSettings = prefs.getSettingsSnapshot()
        assertEquals("Lahore", updatedSettings.selectedCity)
        assertEquals("US", updatedSettings.simulatedGpsPromptCountryCode)
    }
}
