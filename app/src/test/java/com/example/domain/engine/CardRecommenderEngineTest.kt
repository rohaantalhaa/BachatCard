package com.example.domain.engine

import com.example.domain.model.BankDeal
import com.example.domain.model.OrderType
import com.example.domain.model.WalletCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class CardRecommenderEngineTest {

    private val sampleDeals = listOf(
        BankDeal(
            id = "kfc_meezan",
            merchantId = "kfc",
            merchantName = "KFC",
            category = "Dining",
            bank = "Meezan Bank",
            countryCode = "PK",
            currencyCode = "PKR",
            eligibleNetworks = listOf("Visa", "Mastercard"),
            eligibleTypes = listOf("Debit"),
            eligibleTiers = listOf("Platinum"),
            discountPercent = 25,
            maxCapAmount = 750,
            minSpendAmount = 500,
            validDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
            orderTypes = listOf("Dine-In", "Takeaway", "Delivery"),
            cities = listOf("All"),
            notes = "25% off"
        ),
        BankDeal(
            id = "kfc_alfalah",
            merchantId = "kfc",
            merchantName = "KFC",
            category = "Dining",
            bank = "Bank Alfalah",
            countryCode = "PK",
            currencyCode = "PKR",
            eligibleNetworks = listOf("Visa", "Mastercard"),
            eligibleTypes = listOf("Credit", "Debit"),
            eligibleTiers = listOf("Platinum", "Signature"),
            discountPercent = 40,
            maxCapAmount = 1500,
            minSpendAmount = 1000,
            validDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
            orderTypes = listOf("Dine-In", "Takeaway"),
            cities = listOf("All"),
            notes = "40% off"
        ),
        BankDeal(
            id = "kfc_sadapay_wknd",
            merchantId = "kfc",
            merchantName = "KFC",
            category = "Dining",
            bank = "SadaPay",
            countryCode = "PK",
            currencyCode = "PKR",
            eligibleNetworks = listOf("Mastercard"),
            eligibleTypes = listOf("Debit"),
            eligibleTiers = listOf("Classic", "Gold"),
            discountPercent = 15,
            maxCapAmount = 500,
            minSpendAmount = 500,
            validDays = listOf("FRI", "SAT", "SUN"),
            orderTypes = listOf("Dine-In", "Takeaway", "Delivery"),
            cities = listOf("All"),
            notes = "Weekend 15% off"
        )
    )

    @Test
    fun `ranks best wallet card and finds strictly better unowned card`() {
        val wallet = listOf(
            WalletCard(
                id = 1,
                bank = "Meezan Bank",
                network = "Mastercard",
                type = "Debit",
                tier = "Platinum",
                isEnabled = true
            )
        )

        val result = CardRecommenderEngine.recommend(
            merchantBrandId = "kfc",
            ownedCards = wallet,
            allDeals = sampleDeals,
            billAmountPkr = 3000,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            orderType = OrderType.DINE_IN,
            city = "Lahore"
        )

        assertNotNull(result.bestWalletMatch)
        assertEquals("Meezan Bank", result.bestWalletMatch?.card?.bank)
        assertEquals(750, result.bestWalletMatch?.savedPkr)
        assertEquals(2250, result.bestWalletMatch?.netPayablePkr)

        assertEquals(1, result.betterUnownedOptions.size)
        assertEquals("Bank Alfalah Platinum", result.betterUnownedOptions.first().recommendedCardTitle)
        assertEquals(1200, result.betterUnownedOptions.first().savedPkr)
        assertEquals(450, result.betterUnownedOptions.first().extraSavingsOverBestWalletPkr)
    }

    @Test
    fun `applies maxCapAmount when bill exceeds cap threshold`() {
        val wallet = listOf(
            WalletCard(
                id = 1,
                bank = "Meezan Bank",
                network = "Visa",
                type = "Debit",
                tier = "Platinum",
                isEnabled = true
            )
        )

        val result = CardRecommenderEngine.recommend(
            merchantBrandId = "kfc",
            ownedCards = wallet,
            allDeals = sampleDeals,
            billAmountPkr = 10000,
            dayOfWeek = DayOfWeek.MONDAY,
            orderType = OrderType.DINE_IN,
            city = "Karachi"
        )

        assertEquals(750, result.bestWalletMatch?.savedPkr)
    }

    @Test
    fun `ignores paused cards and filters by day of week`() {
        val pausedWallet = listOf(
            WalletCard(
                id = 1,
                bank = "Meezan Bank",
                network = "Visa",
                type = "Debit",
                tier = "Platinum",
                isEnabled = false
            ),
            WalletCard(
                id = 2,
                bank = "SadaPay",
                network = "Mastercard",
                type = "Debit",
                tier = "Classic",
                isEnabled = true
            )
        )

        val tuesdayResult = CardRecommenderEngine.recommend(
            merchantBrandId = "kfc",
            ownedCards = pausedWallet,
            allDeals = sampleDeals,
            billAmountPkr = 2000,
            dayOfWeek = DayOfWeek.TUESDAY,
            orderType = OrderType.DELIVERY,
            city = "Islamabad"
        )

        assertNull(tuesdayResult.bestWalletMatch)
        assertTrue(tuesdayResult.betterUnownedOptions.any { it.deal.bank == "Meezan Bank" })

        val saturdayResult = CardRecommenderEngine.recommend(
            merchantBrandId = "kfc",
            ownedCards = pausedWallet,
            allDeals = sampleDeals,
            billAmountPkr = 2000,
            dayOfWeek = DayOfWeek.SATURDAY,
            orderType = OrderType.DELIVERY,
            city = "Islamabad"
        )
        assertEquals("SadaPay", saturdayResult.bestWalletMatch?.card?.bank)
        assertEquals(300, saturdayResult.bestWalletMatch?.savedPkr)
    }

    @Test
    fun `ranks SadaPay lower net effective cost than HBL for foreign USD spend`() {
        val wallet = listOf(
            WalletCard(
                id = 1,
                bank = "HBL",
                network = "Visa",
                type = "Credit",
                tier = "Gold",
                isEnabled = true,
                fxMarkupPercent = 3.5,
                rewardRatePercent = 1.0,
                loungeAccess = ""
            ),
            WalletCard(
                id = 2,
                bank = "SadaPay",
                network = "Mastercard",
                type = "Debit",
                tier = "Platinum",
                isEnabled = true,
                fxMarkupPercent = 1.0,
                rewardRatePercent = 1.5,
                loungeAccess = "Global Low FX"
            )
        )

        val fxResult = CardRecommenderEngine.recommendForForeignOrOnline(
            ownedCards = wallet,
            allDeals = emptyList(),
            merchantBrandId = "netflix",
            foreignAmount = 100.0,
            currencyCode = "USD",
            rateToPkr = 280.0,
            whtPercent = 5.0
        )

        assertEquals(28000, fxResult.basePkr)
        assertEquals("SadaPay", fxResult.bestCard?.card?.bank)
        assertEquals("HBL", fxResult.worstCard?.card?.bank)
        assertTrue(fxResult.savingsVsWorstCardPkr > 0)

        val checklist = CardRecommenderEngine.buildTravelChecklist(wallet)
        assertEquals("SadaPay", checklist.bestLowFxCard?.bank)
        assertEquals(1, checklist.loungeCards.size)
        assertEquals("SadaPay", checklist.bestRewardCard?.bank)
    }
}
