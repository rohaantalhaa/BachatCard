package com.example

import com.example.domain.model.AppCountry
import com.example.domain.model.WalletCard
import com.example.ocr.ReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `receipt parser extracts merchant, total, and currency while ignoring tax numbers`() {
        val sampleReceipt = """
            KFC PAKISTAN - GULBERG
            NTN: 1234567-8
            Phone: 111-532-532
            Zinger Box x2     2,100.00
            Fries             450.00
            GST 16%           408.00
            Grand Total: PKR 2,958.00
            Thank you for visiting!
        """.trimIndent()

        val parsed = ReceiptParser.parse(sampleReceipt)
        assertEquals("kfc", parsed.merchantBrandId)
        assertEquals("KFC", parsed.merchantName)
        assertEquals(2958, parsed.totalAmount)
        assertEquals("PKR", parsed.currencyCode)
    }

    @Test
    fun `wallet card annual fee waiver progress and remaining spend compute accurately`() {
        val partialCard = WalletCard(
            bank = "Meezan Bank",
            network = "Mastercard",
            type = "Debit",
            tier = "Platinum",
            annualFeePkr = 3500,
            feeWaiverTargetPkr = 150000,
            currentYearSpendPkr = 112000,
            renewalMonth = "Dec"
        )
        assertTrue(partialCard.hasFeeWaiverTracker)
        assertFalse(partialCard.feeWaived)
        assertEquals(38000, partialCard.remainingFeeSpendPkr)
        assertTrue(partialCard.feeWaiverProgress > 0.74f && partialCard.feeWaiverProgress < 0.75f)

        val waivedCard = partialCard.copy(currentYearSpendPkr = 160000)
        assertTrue(waivedCard.feeWaived)
        assertEquals(0, waivedCard.remainingFeeSpendPkr)
        assertEquals(1.0f, waivedCard.feeWaiverProgress, 0.001f)
    }

    @Test
    fun `all 20 tier countries are configured`() {
        assertEquals(20, AppCountry.entries.size)
    }

    @Test
    fun `gps coordinate resolver detects attock and kamra and drops stale city when moved away`() {
        val attockResolved = com.example.geofence.GeoUtils.resolveKnownCityFromCoordinates(33.7660, 72.3609)
        assertEquals("Attock", attockResolved?.first)

        val kamraResolved = com.example.geofence.GeoUtils.resolveKnownCityFromCoordinates(33.8580, 72.4005)
        assertEquals("Attock", kamraResolved?.first)

        val isbResolved = com.example.geofence.GeoUtils.resolveKnownCityFromCoordinates(33.6844, 73.0479)
        assertEquals("Islamabad", isbResolved?.first)

        val lhrResolved = com.example.geofence.GeoUtils.resolveKnownCityFromCoordinates(31.5204, 74.3587)
        assertEquals("Lahore", lhrResolved?.first)
    }

    @Test
    fun `distance guard omits unrealistic distances over 100 km and detects foreign country`() {
        assertEquals("850 m away", com.example.geofence.GeoUtils.formatDistance(850.0, "Islamabad"))
        assertEquals("12.3 km away", com.example.geofence.GeoUtils.formatDistance(12_300.0, "Islamabad"))
        assertEquals("100.0 km away", com.example.geofence.GeoUtils.formatDistance(100_000.0, "Islamabad"))
        // 11,731.5 km must NEVER appear as a nearby distance
        assertEquals("Islamabad", com.example.geofence.GeoUtils.formatDistance(11_731_500.0, "Islamabad"))
        assertEquals("", com.example.geofence.GeoUtils.formatDistance(11_731_500.0))

        assertTrue(com.example.geofence.GeoUtils.isOutsideActiveCountry("US", "PK"))
        assertTrue(com.example.geofence.GeoUtils.isOutsideActiveCountry("ae", "PK"))
        assertFalse(com.example.geofence.GeoUtils.isOutsideActiveCountry("PK", "PK"))
        assertFalse(com.example.geofence.GeoUtils.isOutsideActiveCountry(null, "PK"))
    }

    @Test
    fun `local cdn manifest matches DealsSyncManager schema and every shard sha256 hash`() {
        val manifestFile = java.io.File("../cdn/data/manifest.json")
            .takeIf { it.exists() }
            ?: java.io.File("cdn/data/manifest.json")
        assertTrue("Expected cdn/data/manifest.json to exist at ${manifestFile.absolutePath}", manifestFile.exists())

        val cdnDir = manifestFile.parentFile!!
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val manifest = moshi.adapter(com.example.data.sync.DealsManifest::class.java)
            .fromJson(manifestFile.readText(Charsets.UTF_8))

        assertTrue(manifest != null)
        assertEquals(1, manifest!!.schemaVersion)
        assertTrue(manifest.generatedAt.isNotBlank())
        assertEquals(
            setOf("AE", "GB", "GLOBAL", "MY", "PK", "SA", "SG", "US"),
            manifest.countries.keys
        )

        manifest.countries.forEach { (cc, entry) ->
            assertTrue("Expected version >= 1 for $cc", entry.version >= 1)
            assertTrue("Expected 64-char sha256 for $cc", entry.sha256.matches(Regex("^[0-9a-f]{64}$")))
            assertTrue("Expected non-negative dealCount for $cc", entry.dealCount >= 0)
            assertTrue("Expected non-blank updatedAt for $cc", entry.updatedAt.isNotBlank())
            val shardFile = java.io.File(cdnDir, entry.url)
            assertTrue("Missing shard file ${shardFile.name} for $cc", shardFile.exists())
            val shardText = shardFile.readText(Charsets.UTF_8)
            assertTrue(
                "SHA-256 mismatch for ${shardFile.name}",
                com.example.data.sync.DealsSyncManager.verifySha256(shardText, entry.sha256)
            )
        }
    }
}
