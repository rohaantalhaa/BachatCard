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
}
