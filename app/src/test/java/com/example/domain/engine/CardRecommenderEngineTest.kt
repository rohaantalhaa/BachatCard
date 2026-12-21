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

    @Test
    fun `handles empty wallet gracefully across recommend, FX, and travel checklist`() {
        val rec = CardRecommenderEngine.recommend(
            merchantBrandId = "kfc",
            ownedCards = emptyList(),
            allDeals = sampleDeals,
            billAmountPkr = 3000,
            dayOfWeek = DayOfWeek.FRIDAY,
            orderType = OrderType.DINE_IN,
            city = "Lahore",
            countryCode = "PK"
        )
        assertNull(rec.bestWalletMatch)
        assertTrue(rec.otherWalletMatches.isEmpty())
        assertTrue(rec.betterUnownedOptions.isNotEmpty())

        val fx = CardRecommenderEngine.recommendForForeignOrOnline(
            ownedCards = emptyList(),
            allDeals = sampleDeals,
            merchantBrandId = "kfc",
            foreignAmount = 100.0,
            currencyCode = "USD",
            rateToPkr = 278.5
        )
        assertTrue(fx.rankedCards.isEmpty())
        assertNull(fx.bestCard)
        assertNull(fx.worstCard)
        assertEquals(0, fx.savingsVsWorstCardPkr)

        val checklist = CardRecommenderEngine.buildTravelChecklist(emptyList())
        assertNull(checklist.bestLowFxCard)
        assertTrue(checklist.loungeCards.isEmpty())
        assertNull(checklist.bestRewardCard)
    }

    @Test
    fun `enforces minSpendAmount boundaries and treats maxCapAmount 0 as uncapped`() {
        val deal = sampleDeals.first().copy(
            id = "uncapped_deal",
            discountPercent = 20,
            minSpendAmount = 1000,
            maxCapAmount = 0
        )

        assertEquals(0, CardRecommenderEngine.calculateExactSavingsAmount(999, deal))
        assertEquals(200, CardRecommenderEngine.calculateExactSavingsAmount(1000, deal))
        assertEquals(10000, CardRecommenderEngine.calculateExactSavingsAmount(50000, deal))
    }

    @Test
    fun `prefers higher PKR savings over higher raw discount percent with small cap`() {
        val highPercentLowCap = BankDeal(
            id = "small_cap",
            merchantId = "kfc",
            merchantName = "KFC",
            category = "Dining",
            bank = "HBL",
            countryCode = "PK",
            currencyCode = "PKR",
            eligibleNetworks = listOf("Visa"),
            eligibleTypes = listOf("Credit"),
            eligibleTiers = listOf("Gold"),
            discountPercent = 50,
            maxCapAmount = 600,
            minSpendAmount = 500,
            validDays = emptyList(),
            orderTypes = emptyList(),
            cities = listOf("All"),
            notes = "50% capped at 600"
        )
        val lowerPercentBigCap = highPercentLowCap.copy(
            id = "big_cap",
            bank = "Meezan Bank",
            eligibleNetworks = listOf("Mastercard"),
            eligibleTypes = listOf("Debit"),
            eligibleTiers = listOf("Platinum"),
            discountPercent = 25,
            maxCapAmount = 3000,
            notes = "25% capped at 3000"
        )
        val wallet = listOf(
            WalletCard(id = 1, bank = "HBL", network = "Visa", type = "Credit", tier = "Gold", isEnabled = true),
            WalletCard(id = 2, bank = "Meezan Bank", network = "Mastercard", type = "Debit", tier = "Platinum", isEnabled = true)
        )

        val result = CardRecommenderEngine.recommend(
            merchantBrandId = "kfc",
            ownedCards = wallet,
            allDeals = listOf(highPercentLowCap, lowerPercentBigCap),
            billAmountPkr = 5000,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            orderType = OrderType.DINE_IN,
            city = "Lahore"
        )

        assertEquals("Meezan Bank", result.bestWalletMatch?.card?.bank)
        assertEquals(1250, result.bestWalletMatch?.savedAmount)
    }

    @Test
    fun `unknown foreign bank does not get falsely charged 5 percent PK WHT`() {
        val wallet = listOf(
            WalletCard(
                id = 1,
                bank = "HSBC UK",
                network = "Visa",
                type = "Debit",
                tier = "Platinum",
                isEnabled = true,
                fxMarkupPercent = 0.0,
                rewardRatePercent = 0.0
            ),
            WalletCard(
                id = 2,
                bank = "HBL",
                network = "Visa",
                type = "Credit",
                tier = "Gold",
                isEnabled = true,
                fxMarkupPercent = 0.0,
                rewardRatePercent = 0.0
            )
        )

        val fx = CardRecommenderEngine.recommendForForeignOrOnline(
            ownedCards = wallet,
            allDeals = emptyList(),
            merchantBrandId = "amazon",
            foreignAmount = 100.0,
            currencyCode = "USD",
            rateToPkr = 280.0,
            whtPercent = 5.0
        )

        val hsbc = fx.rankedCards.first { it.card.bank == "HSBC UK" }
        val hbl = fx.rankedCards.first { it.card.bank == "HBL" }
        assertEquals(0, hsbc.whtPkr)
        assertEquals(1400, hbl.whtPkr)
        assertEquals("HSBC UK", fx.bestCard?.card?.bank)
    }

    @Test
    fun `travel mode mixed currency FX enforces caps, min spend, and ranks unowned deal by PKR saved`() {
        val mixedDeals = listOf(
            BankDeal(
                id = "gbp_high_pct_tiny_cap",
                merchantId = "harrods",
                merchantName = "Harrods",
                category = "Shopping",
                bank = "Monzo",
                countryCode = "GB",
                currencyCode = "GBP",
                eligibleNetworks = listOf("Mastercard"),
                eligibleTypes = listOf("Debit"),
                eligibleTiers = listOf("Classic"),
                discountPercent = 50,
                maxCapAmount = 5, // 5 GBP = ~1770 PKR
                minSpendAmount = 10,
                validDays = emptyList(),
                orderTypes = emptyList(),
                cities = listOf("London"),
                notes = "50% up to GBP 5"
            ),
            BankDeal(
                id = "aed_third_currency_capped",
                merchantId = "harrods",
                merchantName = "Harrods",
                category = "Shopping",
                bank = "Emirates NBD",
                countryCode = "AE",
                currencyCode = "AED",
                eligibleNetworks = listOf("Visa"),
                eligibleTypes = listOf("Credit"),
                eligibleTiers = listOf("Platinum"),
                discountPercent = 20,
                maxCapAmount = 100, // 100 AED = ~7580 PKR (capped!)
                minSpendAmount = 200,
                validDays = emptyList(),
                orderTypes = emptyList(),
                cities = listOf("All"),
                notes = "20% up to AED 100"
            ),
            BankDeal(
                id = "pkr_high_min_unmet",
                merchantId = "harrods",
                merchantName = "Harrods",
                category = "Shopping",
                bank = "FAB",
                countryCode = "PK",
                currencyCode = "PKR",
                eligibleNetworks = listOf("Visa"),
                eligibleTypes = listOf("Credit"),
                eligibleTiers = listOf("Platinum"),
                discountPercent = 40,
                maxCapAmount = 50000,
                minSpendAmount = 100000, // ~282 GBP, unmet for 200 GBP
                validDays = emptyList(),
                orderTypes = emptyList(),
                cities = listOf("All"),
                notes = "Unmet min spend"
            )
        )

        val rates = mapOf("GBP" to 354.0, "AED" to 75.8, "USD" to 278.5)
        val result = CardRecommenderEngine.recommendForForeignOrOnline(
            ownedCards = listOf(
                WalletCard(id = 1, bank = "SadaPay", network = "Mastercard", type = "Debit", tier = "Platinum", fxMarkupPercent = 1.0)
            ),
            allDeals = mixedDeals,
            merchantBrandId = "harrods",
            foreignAmount = 200.0, // 70,800 PKR (~934 AED)
            currencyCode = "GBP",
            rateToPkr = 354.0,
            whtPercent = 5.0,
            fxRatesToPkr = rates
        )

        assertNotNull(result.betterUnownedOption)
        // Emirates NBD AED deal caps at 100 AED = 7,580 PKR, beating Monzo 5 GBP = 1,770 PKR and FAB unmet PKR min spend
        assertEquals("aed_third_currency_capped", result.betterUnownedOption?.deal?.id)
        assertEquals(7580, result.betterUnownedOption?.savedAmount)
        assertTrue(result.betterUnownedOption?.meetsMinSpend == true)
    }

    @Test
    fun `stacksWithRewards adds deal and reward savings instead of taking max`() {
        val card = WalletCard(
            id = 1,
            bank = "SadaPay",
            network = "Mastercard",
            type = "Debit",
            tier = "Platinum",
            fxMarkupPercent = 1.0,
            rewardRatePercent = 2.0, // 2% of 28,000 = 560 PKR
            isEnabled = true
        )
        val nonStackingDeal = BankDeal(
            id = "fx_no_stack",
            merchantId = "netflix",
            merchantName = "Netflix",
            category = "Online",
            bank = "SadaPay",
            countryCode = "GLOBAL",
            currencyCode = "USD",
            eligibleNetworks = listOf("Mastercard"),
            eligibleTypes = listOf("Debit"),
            eligibleTiers = listOf("Platinum"),
            discountPercent = 5, // 5% of $100 = $5 = 1,400 PKR
            maxCapAmount = 10,
            minSpendAmount = 5,
            validDays = emptyList(),
            orderTypes = emptyList(),
            cities = listOf("All"),
            notes = "Non-stacking 5%",
            stacksWithRewards = false
        )
        val stackingDeal = nonStackingDeal.copy(
            id = "fx_stack",
            stacksWithRewards = true
        )

        val nonStackResult = CardRecommenderEngine.recommendForForeignOrOnline(
            ownedCards = listOf(card),
            allDeals = listOf(nonStackingDeal),
            merchantBrandId = "netflix",
            foreignAmount = 100.0,
            currencyCode = "USD",
            rateToPkr = 280.0,
            whtPercent = 5.0
        )
        val stackResult = CardRecommenderEngine.recommendForForeignOrOnline(
            ownedCards = listOf(card),
            allDeals = listOf(stackingDeal),
            merchantBrandId = "netflix",
            foreignAmount = 100.0,
            currencyCode = "USD",
            rateToPkr = 280.0,
            whtPercent = 5.0
        )

        assertEquals(1400, nonStackResult.bestCard?.dealOrRewardSavingsPkr)
        assertEquals(1960, stackResult.bestCard?.dealOrRewardSavingsPkr)
        assertEquals(560, nonStackResult.bestCard!!.netEffectiveCostPkr - stackResult.bestCard!!.netEffectiveCostPkr)
    }
}
