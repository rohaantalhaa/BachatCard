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
        assertTrue("Expected zero bundled dummy deals", deals.isEmpty())

        val fixtureDeals = listOf(
            com.example.domain.model.BankDeal(
                id = "kfc_meezan_plat_fixture",
                merchantId = "kfc",
                merchantName = "KFC",
                category = "Dining",
                bank = "Meezan Bank",
                countryCode = "PK",
                currencyCode = "PKR",
                eligibleNetworks = listOf("Mastercard"),
                eligibleTypes = listOf("Debit"),
                eligibleTiers = listOf("Platinum"),
                discountPercent = 25,
                maxCapAmount = 750,
                minSpendAmount = 500,
                validDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
                orderTypes = listOf("Dine-In"),
                cities = listOf("All"),
                notes = "Test fixture"
            ),
            com.example.domain.model.BankDeal(
                id = "kfc_alfalah_plat_fixture",
                merchantId = "kfc",
                merchantName = "KFC",
                category = "Dining",
                bank = "Bank Alfalah",
                countryCode = "PK",
                currencyCode = "PKR",
                eligibleNetworks = listOf("Visa"),
                eligibleTypes = listOf("Credit"),
                eligibleTiers = listOf("Platinum"),
                discountPercent = 40,
                maxCapAmount = 1500,
                minSpendAmount = 1000,
                validDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
                orderTypes = listOf("Dine-In"),
                cities = listOf("All"),
                notes = "Test fixture"
            )
        )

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
            allDeals = fixtureDeals,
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
        val outcome = syncManager.syncRelevantCountries(force = true)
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
    fun `no fabricated attock outlets remain in merchants json`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assetDataSource = DealsAssetDataSource(context)
        val merchants = assetDataSource.loadMerchants()

        val fabricatedIds = setOf(
            "cheezious_fawara_atk",
            "kfc_kamra_atk",
            "gloria_teenmela_atk",
            "alfatah_kamra_atk",
            "pso_fawara_atk",
            "shell_kamra_atk",
            "chughtai_dhq_atk"
        )
        assertTrue(
            "Expected fabricated Attock outlet IDs to be removed",
            merchants.none { it.id in fabricatedIds }
        )
        assertTrue(
            "Expected no fabricated Gloria Jean's or Cheezious outlets in Attock",
            merchants.none {
                it.city.equals("Attock", ignoreCase = true) &&
                    (it.brandId.equals("gloria_jeans", ignoreCase = true) ||
                        it.brandId.equals("cheezious", ignoreCase = true))
            }
        )
        assertTrue(
            "Expected all bundled Attock entries to be absent until verified",
            merchants.none { it.city.equals("Attock", ignoreCase = true) }
        )
    }

    @Test
    fun `attock offers tab never goes empty and falls back to nationwide online and nearest islamabad deals`() {
        val nationwideDeal = com.example.domain.model.BankDeal(
            id = "daraz_hbl_all",
            merchantId = "daraz",
            merchantName = "Daraz",
            category = "Online",
            bank = "HBL",
            countryCode = "PK",
            currencyCode = "PKR",
            eligibleNetworks = listOf("Visa"),
            eligibleTypes = listOf("Credit"),
            eligibleTiers = listOf("Gold"),
            discountPercent = 15,
            maxCapAmount = 1000,
            minSpendAmount = 1000,
            validDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
            orderTypes = listOf("Online"),
            cities = listOf("All"),
            notes = "Nationwide online deal"
        )
        val islamabadMajorDeal = com.example.domain.model.BankDeal(
            id = "cheezious_isb_lhr",
            merchantId = "cheezious",
            merchantName = "Cheezious",
            category = "Dining",
            bank = "Meezan Bank",
            countryCode = "PK",
            currencyCode = "PKR",
            eligibleNetworks = listOf("Mastercard"),
            eligibleTypes = listOf("Debit"),
            eligibleTiers = listOf("Platinum"),
            discountPercent = 25,
            maxCapAmount = 1200,
            minSpendAmount = 500,
            validDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
            orderTypes = listOf("Dine-In"),
            cities = listOf("Islamabad", "Lahore"),
            notes = "Major city deal"
        )
        val karachiOnlyDeal = com.example.domain.model.BankDeal(
            id = "kolachi_khi_only",
            merchantId = "kolachi",
            merchantName = "Kolachi",
            category = "Dining",
            bank = "UBL",
            countryCode = "PK",
            currencyCode = "PKR",
            eligibleNetworks = listOf("Visa"),
            eligibleTypes = listOf("Credit"),
            eligibleTiers = listOf("Signature"),
            discountPercent = 20,
            maxCapAmount = 1500,
            minSpendAmount = 1000,
            validDays = listOf("FRI"),
            orderTypes = listOf("Dine-In"),
            cities = listOf("Karachi"),
            notes = "Karachi only"
        )

        // Case A: Nationwide/online deal + major-city deals in Attock -> never empty, surfaces nationwide/online with badge
        val attockWithNationwide = com.example.ui.BachatViewModel.filterDealsWithFallback(
            deals = listOf(islamabadMajorDeal, karachiOnlyDeal, nationwideDeal),
            filters = com.example.ui.ExplorerFilters(),
            activeWalletCards = emptyList(),
            effectiveCity = "Attock",
            activeCountry = com.example.domain.model.AppCountry.PAKISTAN
        )
        assertEquals(1, attockWithNationwide.size)
        assertEquals("daraz_hbl_all", attockWithNationwide.first().id)
        assertEquals(
            "Nationwide · Online",
            CardRecommenderEngine.offerScopeBadge(attockWithNationwide.first(), "Attock")
        )

        // Case B: Only major-city deals exist (no nationwide/All deal) -> falls back to PK major-city deals, Islamabad first
        val attockMajorFallback = com.example.ui.BachatViewModel.filterDealsWithFallback(
            deals = listOf(karachiOnlyDeal, islamabadMajorDeal),
            filters = com.example.ui.ExplorerFilters(),
            activeWalletCards = emptyList(),
            effectiveCity = "Attock",
            activeCountry = com.example.domain.model.AppCountry.PAKISTAN
        )
        assertEquals(2, attockMajorFallback.size)
        assertEquals("cheezious_isb_lhr", attockMajorFallback.first().id)
        assertEquals(
            "Nearest: Islamabad",
            CardRecommenderEngine.offerScopeBadge(islamabadMajorDeal, "Attock")
        )
        assertEquals(
            "Nearest: Karachi",
            CardRecommenderEngine.offerScopeBadge(karachiOnlyDeal, "Attock")
        )

        // Case C: Explicit city chip filter stays strict when user manually picks a city
        val explicitCityOnly = com.example.ui.BachatViewModel.filterDealsWithFallback(
            deals = listOf(islamabadMajorDeal, karachiOnlyDeal),
            filters = com.example.ui.ExplorerFilters(selectedCity = "Attock"),
            activeWalletCards = emptyList(),
            effectiveCity = "Attock",
            activeCountry = com.example.domain.model.AppCountry.PAKISTAN
        )
        assertTrue(explicitCityOnly.isEmpty())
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

        val mismatchOutcome = DealsSyncManager(context, repo, dataSource, mismatchClient).syncRelevantCountries(force = true)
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

        val missingOutcome = DealsSyncManager(context, repo, dataSource, missingShaClient).syncRelevantCountries(force = true)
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

        val errOutcome = DealsSyncManager(context, repo, dataSource, error500Client).syncRelevantCountries(force = true)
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

    @Test
    fun `deals sync 24h ttl skips network when fresh and fetches when stale or forced`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = BachatDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context)
        val dataSource = DealsAssetDataSource(context)
        val repo = BachatRepository(db.bachatDao(), prefs, dataSource)

        var networkHits = 0
        val countingClient = OkHttpClient.Builder().addInterceptor { chain ->
            networkHits++
            val emptyManifest = """{"schemaVersion":1,"generatedAt":"2026-12-21T00:00:00Z","countries":{}}"""
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(emptyManifest.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()

        val now = 1_766_300_000_000L
        prefs.updateDealsSyncMetadata("Checked", timestampMillis = now - (2L * 60L * 60L * 1000L))
        val manager = DealsSyncManager(context, repo, dataSource, countingClient)

        // Fresh (2h old): must NOT hit network
        val freshOutcome = manager.syncRelevantCountries(force = false, nowMillis = now)
        assertTrue(freshOutcome is DealsSyncOutcome.UpToDate)
        assertEquals(0, networkHits)

        // Stale (25h old): must hit network
        prefs.updateDealsSyncMetadata("Checked", timestampMillis = now - (25L * 60L * 60L * 1000L))
        manager.syncRelevantCountries(force = false, nowMillis = now)
        assertEquals(1, networkHits)

        // Forced when fresh: must still hit network
        prefs.updateDealsSyncMetadata("Checked", timestampMillis = now - 1_000L)
        manager.syncRelevantCountries(force = true, nowMillis = now)
        assertEquals(2, networkHits)
    }

    @Test
    fun `unbundled countries TR and CA rank low FX cards cleanly with zero dummy bundled deals`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataSource = DealsAssetDataSource(context)
        val merchants = dataSource.loadMerchants()
        val wallet = listOf(
            WalletCard(id = 1, bank = "SadaPay", network = "Mastercard", type = "Debit", tier = "Platinum", fxMarkupPercent = 1.0, rewardRatePercent = 1.5),
            WalletCard(id = 2, bank = "HBL", network = "Visa", type = "Credit", tier = "Gold", fxMarkupPercent = 3.5, rewardRatePercent = 1.0)
        )

        for (code in listOf("TR", "CA")) {
            assertTrue("Expected $code to have no local merchants", merchants.none { it.countryCode.equals(code, true) })
            val deals = dataSource.loadDealsForCountry(code)
            val country = com.example.domain.model.AppCountry.fromCode(code)
            val fx = CardRecommenderEngine.recommendForForeignOrOnline(
                ownedCards = wallet,
                allDeals = deals,
                merchantBrandId = "netflix",
                foreignAmount = 50.0,
                currencyCode = country.currencyCode,
                rateToPkr = country.defaultRateToPkr,
                whtPercent = 5.0
            )
            assertEquals("SadaPay", fx.bestCard?.card?.bank)
        }
    }

    @Test
    fun `double tap logging within 3 seconds is debounced`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = BachatDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context)
        val dataSource = DealsAssetDataSource(context)
        val repo = BachatRepository(db.bachatDao(), prefs, dataSource)
        val vm = com.example.ui.BachatViewModel(context, repo, com.example.geofence.GeofenceManager(context, repo))

        val t0 = 1_000_000L
        assertTrue(vm.shouldAllowLogEvent("best_kfc_1_3000_750_PKR", nowMillis = t0))
        assertFalse(vm.shouldAllowLogEvent("best_kfc_1_3000_750_PKR", nowMillis = t0 + 1_500L))
        assertTrue(vm.shouldAllowLogEvent("best_mcd_1_2000_500_PKR", nowMillis = t0 + 1_500L))
        assertTrue(vm.shouldAllowLogEvent("best_mcd_1_2000_500_PKR", nowMillis = t0 + 5_000L))
    }

    @Test
    fun `onboardingCompleted true skips permission screen and opens brand splash then home`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)

        // Fresh install: onboarding not completed -> shows permission screen after load
        prefs.setOnboardingCompleted(false)
        val initial = prefs.getSettingsSnapshot()
        assertFalse(initial.onboardingCompleted)
        assertEquals(
            com.example.ui.screens.AppLaunchDestination.LOADING_SPLASH,
            com.example.ui.screens.resolveLaunchDestination(
                isLoading = true,
                onboardingCompleted = initial.onboardingCompleted,
                brandSplashFinished = false
            )
        )
        assertEquals(
            com.example.ui.screens.AppLaunchDestination.ONBOARDING_PERMISSIONS,
            com.example.ui.screens.resolveLaunchDestination(
                isLoading = false,
                onboardingCompleted = initial.onboardingCompleted,
                brandSplashFinished = false
            )
        )

        // Once completed: permission screen is skipped forever (brand splash -> home)
        prefs.setOnboardingCompleted(true)
        val completed = prefs.getSettingsSnapshot()
        assertTrue(completed.onboardingCompleted)
        assertTrue(completed.hasSeenDiscaIntro)
        assertEquals(
            com.example.ui.screens.AppLaunchDestination.BRAND_SPLASH,
            com.example.ui.screens.resolveLaunchDestination(
                isLoading = false,
                onboardingCompleted = completed.onboardingCompleted,
                brandSplashFinished = false
            )
        )
        assertEquals(
            com.example.ui.screens.AppLaunchDestination.HOME,
            com.example.ui.screens.resolveLaunchDestination(
                isLoading = false,
                onboardingCompleted = completed.onboardingCompleted,
                brandSplashFinished = true
            )
        )
    }

    @Test
    fun `upgrade cleanup purges stale cache sync markers and orphaned attock merchant id`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)
        val dataSource = DealsAssetDataSource(context)

        // Seed stale state simulating an older installed version with cached dummy deals and removed fake merchant ID
        val staleDeal = com.example.domain.model.BankDeal(
            id = "legacy_cached_dummy",
            merchantId = "kfc",
            merchantName = "KFC",
            category = "Dining",
            bank = "HBL",
            countryCode = "PK",
            currencyCode = "PKR",
            eligibleNetworks = listOf("Visa"),
            eligibleTypes = listOf("Credit"),
            eligibleTiers = listOf("Gold"),
            discountPercent = 20,
            maxCapAmount = 1000,
            minSpendAmount = 500,
            validDays = listOf("FRI"),
            orderTypes = listOf("Dine-In"),
            cities = listOf("All"),
            notes = "Stale cached deal"
        )
        assertTrue(dataSource.saveSyncedDeals("PK", listOf(staleDeal)))
        prefs.updateCountryVersion("PK", 7)
        prefs.updateDealsSyncMetadata("Old sync", timestampMillis = 123_456L, verifiedDate = "2026-01-01")
        prefs.setLastDetectedMerchantId("cheezious_fawara_atk")
        prefs.setSimulatedGpsPromptCountry("AE")

        val validIds = dataSource.loadMerchants().map { it.id }.toSet()

        // First launch on updated versionCode / epoch triggers full cleanup
        val cleaned = prefs.performUpgradeCleanupIfNeeded(
            currentVersionCode = 99,
            validMerchantIds = validIds,
            dataEpoch = com.example.data.local.UserSettings.CURRENT_DATA_EPOCH,
            clearDealsCache = { dataSource.clearSyncedDealsCache() }
        )
        assertTrue("Expected upgrade cleanup to run when versionCode changes", cleaned)
        assertTrue("Expected cached stale deals to be purged", dataSource.loadDeals(forceReload = true).isEmpty())

        val afterClean = prefs.getSettingsSnapshot()
        assertEquals(0, afterClean.versionForCountry("PK"))
        assertEquals(0L, afterClean.lastDealsSyncMillis)
        assertEquals("", afterClean.lastDealsVerifiedDate)
        assertEquals("No live offers synced yet", afterClean.lastDealsSyncStatus)
        assertEquals("", afterClean.lastDetectedMerchantId)
        assertEquals(null, afterClean.simulatedGpsPromptCountryCode)

        // Second launch with same versionCode and epoch preserves newly synced live data
        assertTrue(dataSource.saveSyncedDeals("PK", listOf(staleDeal)))
        prefs.updateCountryVersion("PK", 10)
        prefs.setLastDetectedMerchantId("gloria_teenmela_atk") // orphan even without version bump

        val cleanedAgain = prefs.performUpgradeCleanupIfNeeded(
            currentVersionCode = 99,
            validMerchantIds = validIds,
            dataEpoch = com.example.data.local.UserSettings.CURRENT_DATA_EPOCH,
            clearDealsCache = { dataSource.clearSyncedDealsCache() }
        )
        assertFalse("Expected normal same-version launch to skip full wipe", cleanedAgain)
        assertEquals(10, prefs.getSettingsSnapshot().versionForCountry("PK"))
        assertEquals(1, dataSource.loadDeals(forceReload = true).size)
        assertEquals("", prefs.getSettingsSnapshot().lastDetectedMerchantId)

        // Clean up test cache file
        assertEquals(1, dataSource.clearSyncedDealsCache())
    }

    @Test
    fun `cdn base url enforces https only`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)
        assertFalse(prefs.setCdnBaseUrl("http://insecure.example.com/"))
        assertTrue(prefs.setCdnBaseUrl("https://rohaantalhaa.github.io/BachatCard"))
        assertEquals("https://rohaantalhaa.github.io/BachatCard/", prefs.getSettingsSnapshot().cdnBaseUrl)
    }
}
