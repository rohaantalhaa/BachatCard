package com.example.domain

import com.example.data.backup.BackupRestoreManager
import com.example.domain.engine.BankSmsParser
import com.example.domain.engine.SpreadVerdict
import com.example.domain.engine.StatementCheckerEngine
import com.example.domain.model.CardCatalog
import com.example.domain.model.SavingsRecord
import com.example.domain.model.WalletCard
import com.example.geofence.RenewalReminderWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SmartToolsTest {

    @Test
    fun cardCatalog_returnsRealLineupForMajorBanks() {
        val meezan = CardCatalog.forBank("Meezan Bank")
        val hbl = CardCatalog.forBank("HBL")
        val sada = CardCatalog.forBank("SadaPay")

        assertTrue(meezan.isNotEmpty())
        assertTrue(hbl.any { it.cardName.contains("Platinum") && it.loungeTotal > 0 })
        assertTrue(sada.any { it.fxMarkupPercent == 1.0 })
    }

    @Test
    fun bankSmsParser_extractsAmountCurrencyMerchantAndMatchesCard() {
        val cards = listOf(
            WalletCard(id = 1, bank = "Meezan Bank", network = "Mastercard", type = "Debit", tier = "Platinum"),
            WalletCard(id = 2, bank = "SadaPay", network = "Mastercard", type = "Debit", tier = "Platinum")
        )

        val pkSms = "Your Meezan Bank card was charged PKR 4,500 at KFC Gulberg on 19-Dec."
        val parsedPk = BankSmsParser.parse(pkSms, cards)
        assertNotNull(parsedPk)
        assertEquals("PKR", parsedPk!!.currencyCode)
        assertEquals(4500, parsedPk.amountInt)
        assertEquals("KFC Gulberg", parsedPk.merchantName)
        assertEquals(1L, parsedPk.matchedCard?.id)

        val fxSms = "SadaPay: USD 15.00 spent at NETFLIX.COM using your Virtual card."
        val parsedFx = BankSmsParser.parse(fxSms, cards)
        assertNotNull(parsedFx)
        assertEquals("USD", parsedFx!!.currencyCode)
        assertEquals(15, parsedFx.amountInt)
        assertEquals(2L, parsedFx.matchedCard?.id)
    }

    @Test
    fun statementChecker_detectsFairVsHiddenSpread() {
        val fair = StatementCheckerEngine.check(
            foreignAmount = 100.0,
            currencyCode = "USD",
            baseRateToPkr = 278.0,
            cardFxMarkupPercent = 1.5,
            whtPercent = 5.0,
            actualChargedPkr = 29650
        )
        assertNotNull(fair)
        assertEquals(SpreadVerdict.FAIR, fair!!.verdict)

        val high = StatementCheckerEngine.check(
            foreignAmount = 100.0,
            currencyCode = "USD",
            baseRateToPkr = 278.0,
            cardFxMarkupPercent = 1.5,
            whtPercent = 5.0,
            actualChargedPkr = 31500
        )
        assertNotNull(high)
        assertEquals(SpreadVerdict.HIGH, high!!.verdict)
        assertTrue(high.differencePkr > 1500)
    }

    @Test
    fun backupRestore_roundTripsCardsLoungeAndHistory() {
        val cards = listOf(
            WalletCard(
                id = 9,
                bank = "HBL",
                network = "Visa",
                type = "Credit",
                tier = "Platinum",
                annualFeePkr = 14000,
                feeWaiverTargetPkr = 450000,
                currentYearSpendPkr = 210000,
                renewalMonth = "Mar",
                loungeVisitsUsed = 2,
                loungeVisitsTotal = 6
            )
        )
        val history = listOf(
            SavingsRecord(
                id = 4,
                merchantId = "kfc",
                merchantName = "KFC",
                category = "Dining",
                bank = "HBL",
                cardSummary = "HBL Platinum",
                billAmountPkr = 3000,
                savedAmountPkr = 900,
                discountPercent = 30,
                orderType = "Dine-In"
            )
        )

        val json = BackupRestoreManager.exportToJson(cards, history)
        val restored = BackupRestoreManager.parseFromJson(json).getOrThrow()

        assertEquals(1, restored.first.size)
        assertEquals(2, restored.first.first().loungeVisitsUsed)
        assertEquals(6, restored.first.first().loungeVisitsTotal)
        assertEquals(210000, restored.first.first().currentYearSpendPkr)
        assertEquals(1, restored.second.size)
        assertEquals(900, restored.second.first().savedAmountPkr)
    }

    @Test
    fun renewalReminder_calculatesUpcomingDaysCorrectly() {
        val today = LocalDate.of(2026, 12, 19)
        assertEquals(13L, RenewalReminderWorker.daysUntilRenewalMonth("Jan", today))
        assertEquals(347L, RenewalReminderWorker.daysUntilRenewalMonth("Dec", today))
        assertEquals(0L, RenewalReminderWorker.daysUntilRenewalMonth("Dec", LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun renewalReminder_widerWindowsCoverDelayedRuns() {
        assertEquals("30d", RenewalReminderWorker.reminderWindowTag(30))
        assertEquals("30d", RenewalReminderWorker.reminderWindowTag(15))
        assertEquals("30d", RenewalReminderWorker.reminderWindowTag(8))
        assertEquals("7d", RenewalReminderWorker.reminderWindowTag(7))
        assertEquals("7d", RenewalReminderWorker.reminderWindowTag(3))
        assertEquals("7d", RenewalReminderWorker.reminderWindowTag(0))
        assertEquals(null, RenewalReminderWorker.reminderWindowTag(31))
        assertEquals(null, RenewalReminderWorker.reminderWindowTag(-1))
    }

    @Test
    fun liveFxRateManager_invertsPkrRatesAndExtractsDate() {
        val sampleJson = """
            {
              "result": "success",
              "base_code": "PKR",
              "time_last_update_utc": "Sat, 19 Dec 2026 00:02:31 +0000",
              "rates": {
                "USD": 0.00359066,
                "AED": 0.01319261,
                "GBP": 0.00282486,
                "SAR": 0.01347709,
                "BAD": 0.0
              }
            }
        """.trimIndent()

        val parsed = com.example.data.sync.LiveFxRateManager.parseRatesResponse(
            sampleJson,
            setOf("USD", "AED", "GBP", "SAR", "BAD")
        )
        assertNotNull(parsed)
        val (rates, dateLabel) = parsed!!
        assertEquals("Dec 19", dateLabel)
        assertEquals(278.5, rates["USD"]!!, 0.2)
        assertEquals(75.8, rates["AED"]!!, 0.2)
        assertEquals(354.0, rates["GBP"]!!, 0.5)
        assertEquals(74.2, rates["SAR"]!!, 0.2)
        assertTrue(!rates.containsKey("BAD"))
    }
}
