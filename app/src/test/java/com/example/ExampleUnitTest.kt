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
}
