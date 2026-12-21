package com.example.domain.engine

import com.example.domain.model.BankDeal
import com.example.domain.model.CardTier
import com.example.domain.model.OrderType
import com.example.domain.model.PakistaniBank
import com.example.domain.model.WalletCard
import com.example.domain.model.toShortDayCode
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class WalletCardMatch(
    val card: WalletCard,
    val deal: BankDeal,
    val savedAmount: Int,
    val netPayableAmount: Int,
    val meetsMinSpend: Boolean
) {
    val savedPkr: Int get() = savedAmount
    val netPayablePkr: Int get() = netPayableAmount
}

data class MissedDealOption(
    val deal: BankDeal,
    val recommendedCardTitle: String,
    val savedAmount: Int,
    val extraSavingsOverBestWallet: Int,
    val meetsMinSpend: Boolean
) {
    val savedPkr: Int get() = savedAmount
    val extraSavingsOverBestWalletPkr: Int get() = extraSavingsOverBestWallet
}

data class RecommendationResult(
    val merchantBrandId: String,
    val billAmount: Int,
    val currencyCode: String = "PKR",
    val bestWalletMatch: WalletCardMatch?,
    val otherWalletMatches: List<WalletCardMatch>,
    val betterUnownedOptions: List<MissedDealOption>,
    val activeDealsCount: Int
)

data class FxCardComparison(
    val card: WalletCard,
    val matchedDeal: BankDeal?,
    val basePkr: Int,
    val fxFeePkr: Int,
    val whtPkr: Int,
    val dealOrRewardSavingsPkr: Int,
    val netEffectiveCostPkr: Int
) {
    val effectiveMarkupPercent: Double
        get() = if (basePkr <= 0) 0.0 else ((netEffectiveCostPkr - basePkr).toDouble() / basePkr.toDouble()) * 100.0
}

data class FxRecommendationResult(
    val currencyCode: String,
    val foreignAmount: Double,
    val rateToPkr: Double,
    val basePkr: Int,
    val rankedCards: List<FxCardComparison>,
    val bestCard: FxCardComparison?,
    val worstCard: FxCardComparison?,
    val savingsVsWorstCardPkr: Int,
    val betterUnownedOption: MissedDealOption?
)

data class TravelChecklistSummary(
    val bestLowFxCard: WalletCard?,
    val loungeCards: List<WalletCard>,
    val bestRewardCard: WalletCard?
)

object CardRecommenderEngine {

    fun calculateExactSavingsAmount(billAmount: Int, deal: BankDeal): Int {
        if (billAmount <= 0) return 0
        if (billAmount < deal.minSpendAmount) return 0
        val rawDiscount = ((billAmount.toLong() * deal.discountPercent.toLong()) / 100L).toInt()
        return if (deal.maxCapAmount <= 0) rawDiscount else min(rawDiscount, deal.maxCapAmount)
    }

    fun calculateExactSavingsPkr(billAmountPkr: Int, deal: BankDeal): Int =
        calculateExactSavingsAmount(billAmountPkr, deal)

    fun recommend(
        merchantBrandId: String,
        ownedCards: List<WalletCard>,
        allDeals: List<BankDeal>,
        billAmountPkr: Int,
        dayOfWeek: DayOfWeek = LocalDate.now().dayOfWeek,
        orderType: OrderType = OrderType.DINE_IN,
        city: String = "All",
        countryCode: String? = null
    ): RecommendationResult {
        val dayCode = dayOfWeek.toShortDayCode()
        val normalizedCity = city.trim()
        val activeCards = ownedCards.filter { it.isEnabled }

        val activeDeals = allDeals.filter { deal ->
            val countryOk = countryCode == null ||
                deal.countryCode.equals(countryCode, ignoreCase = true) ||
                deal.countryCode.equals("GLOBAL", ignoreCase = true)
            deal.merchantId.equals(merchantBrandId, ignoreCase = true) &&
                countryOk &&
                (deal.validDays.isEmpty() || deal.validDays.any { it.equals(dayCode, ignoreCase = true) }) &&
                (deal.orderTypes.isEmpty() || deal.orderTypes.any { it.equals(orderType.displayName, ignoreCase = true) }) &&
                (normalizedCity.equals("All", ignoreCase = true) ||
                    deal.cities.any { it.equals("All", ignoreCase = true) || it.equals(normalizedCity, ignoreCase = true) })
        }

        val walletMatches = mutableListOf<WalletCardMatch>()
        for (card in activeCards) {
            for (deal in activeDeals) {
                if (isCardEligibleForDeal(card, deal)) {
                    val meetsMin = billAmountPkr >= deal.minSpendAmount
                    val saved = calculateExactSavingsAmount(billAmountPkr, deal)
                    walletMatches += WalletCardMatch(
                        card = card,
                        deal = deal,
                        savedAmount = saved,
                        netPayableAmount = (billAmountPkr - saved).coerceAtLeast(0),
                        meetsMinSpend = meetsMin
                    )
                }
            }
        }

        val sortedWalletMatches = walletMatches
            .distinctBy { it.card.id to it.deal.id }
            .sortedWith(
                compareByDescending<WalletCardMatch> { it.savedAmount }
                    .thenByDescending { it.meetsMinSpend }
                    .thenByDescending { !normalizedCity.equals("All", true) && it.deal.cities.any { c -> c.equals(normalizedCity, true) } }
                    .thenByDescending { it.deal.discountPercent }
                    .thenByDescending { if (it.deal.maxCapAmount <= 0) Int.MAX_VALUE else it.deal.maxCapAmount }
            )

        val bestMatch = sortedWalletMatches.firstOrNull { it.savedAmount > 0 }
            ?: sortedWalletMatches.firstOrNull()
        val otherMatches = if (bestMatch != null) {
            sortedWalletMatches.filter { it != bestMatch }
        } else {
            emptyList()
        }

        val bestOwnedSavings = bestMatch?.savedAmount ?: 0
        val ownedBanksSet = activeCards.map { it.bank.lowercase() }.toSet()

        val candidateBetterDeals = activeDeals
            .map { deal ->
                val saved = calculateExactSavingsAmount(billAmountPkr, deal)
                val meetsMin = billAmountPkr >= deal.minSpendAmount
                val cardAlreadyMatches = activeCards.any { isCardEligibleForDeal(it, deal) }
                Triple(deal, saved, cardAlreadyMatches to meetsMin)
            }
            .filter { (deal, saved, flags) ->
                val (cardAlreadyMatches, _) = flags
                !cardAlreadyMatches && saved > bestOwnedSavings && deal.discountPercent > 0
            }
            .sortedWith(
                compareByDescending<Triple<BankDeal, Int, Pair<Boolean, Boolean>>> {
                    !ownedBanksSet.contains(it.first.bank.lowercase())
                }
                    .thenByDescending { it.second }
                    .thenByDescending { it.first.discountPercent }
            )

        val betterOptions = mutableListOf<MissedDealOption>()
        val seenBanks = mutableSetOf<String>()
        for ((deal, saved, flags) in candidateBetterDeals) {
            val bankKey = deal.bank.lowercase()
            if (bankKey in seenBanks) continue
            seenBanks += bankKey
            val preferredTier = pickRepresentativeTier(deal.eligibleTiers)
            val cardTitle = "${deal.bank} $preferredTier".trim()
            betterOptions += MissedDealOption(
                deal = deal,
                recommendedCardTitle = cardTitle,
                savedAmount = saved,
                extraSavingsOverBestWallet = (saved - bestOwnedSavings).coerceAtLeast(0),
                meetsMinSpend = flags.second
            )
            if (betterOptions.size >= 3) break
        }

        val currency = bestMatch?.deal?.currencyCode
            ?: activeDeals.firstOrNull()?.currencyCode
            ?: "PKR"

        return RecommendationResult(
            merchantBrandId = merchantBrandId,
            billAmount = billAmountPkr,
            currencyCode = currency,
            bestWalletMatch = bestMatch,
            otherWalletMatches = otherMatches,
            betterUnownedOptions = betterOptions,
            activeDealsCount = activeDeals.size
        )
    }

    fun recommendForForeignOrOnline(
        ownedCards: List<WalletCard>,
        allDeals: List<BankDeal>,
        merchantBrandId: String?,
        foreignAmount: Double,
        currencyCode: String,
        rateToPkr: Double,
        whtPercent: Double = 5.0,
        dayOfWeek: DayOfWeek = LocalDate.now().dayOfWeek,
        city: String = "All",
        fxRatesToPkr: Map<String, Double> = emptyMap()
    ): FxRecommendationResult {
        val safeAmount = foreignAmount.coerceAtLeast(0.0)
        val safeRate = rateToPkr.coerceAtLeast(1.0)
        val basePkr = (safeAmount * safeRate).roundToInt()
        val isForeign = !currencyCode.equals("PKR", ignoreCase = true)
        val dayCode = dayOfWeek.toShortDayCode()
        val activeCards = ownedCards.filter { it.isEnabled }

        val matchingDeals = if (merchantBrandId.isNullOrBlank()) {
            emptyList()
        } else {
            allDeals.filter { deal ->
                deal.merchantId.equals(merchantBrandId, ignoreCase = true) &&
                    (deal.validDays.isEmpty() || deal.validDays.any { it.equals(dayCode, ignoreCase = true) }) &&
                    (city.equals("All", ignoreCase = true) ||
                        deal.cities.any { it.equals("All", ignoreCase = true) || it.equals(city, ignoreCase = true) })
            }
        }

        val comparisons = activeCards.map { card ->
            val bestCardDeal = matchingDeals
                .filter { isCardEligibleForDeal(card, it) }
                .maxByOrNull { d ->
                    computeDealSavingsInPkr(d, safeAmount, currencyCode, safeRate, basePkr, fxRatesToPkr).first
                }

            val dealSavingsPkr = bestCardDeal?.let { d ->
                computeDealSavingsInPkr(d, safeAmount, currencyCode, safeRate, basePkr, fxRatesToPkr).first
            } ?: 0

            val rewardSavingsPkr = (basePkr * (card.rewardRatePercent / 100.0)).roundToInt()
            val combinedSavings = if (bestCardDeal?.stacksWithRewards == true) {
                dealSavingsPkr + rewardSavingsPkr
            } else {
                max(dealSavingsPkr, rewardSavingsPkr)
            }

            val fxFeePkr = if (isForeign) {
                (basePkr * (card.fxMarkupPercent / 100.0)).roundToInt()
            } else {
                0
            }

            val bankInfo = PakistaniBank.fromName(card.bank)
            val appliesPkWht = isForeign && bankInfo.regionCode.equals("PK", ignoreCase = true)
            val whtPkr = if (appliesPkWht) {
                (basePkr * (whtPercent / 100.0)).roundToInt()
            } else {
                0
            }

            val netEffectiveCost = (basePkr + fxFeePkr + whtPkr - combinedSavings).coerceAtLeast(0)

            FxCardComparison(
                card = card,
                matchedDeal = bestCardDeal,
                basePkr = basePkr,
                fxFeePkr = fxFeePkr,
                whtPkr = whtPkr,
                dealOrRewardSavingsPkr = combinedSavings,
                netEffectiveCostPkr = netEffectiveCost
            )
        }.sortedWith(
            compareBy<FxCardComparison> { it.netEffectiveCostPkr }
                .thenBy { it.fxFeePkr }
                .thenBy { it.card.fxMarkupPercent }
        )

        val best = comparisons.firstOrNull()
        val worst = comparisons.lastOrNull()
        val diff = if (best != null && worst != null) {
            (worst.netEffectiveCostPkr - best.netEffectiveCostPkr).coerceAtLeast(0)
        } else {
            0
        }

        val unownedBetterDeal = matchingDeals
            .filter { deal -> activeCards.none { isCardEligibleForDeal(it, deal) } && deal.discountPercent > 0 }
            .map { deal ->
                val (savedPkr, meetsMin) = computeDealSavingsInPkr(deal, safeAmount, currencyCode, safeRate, basePkr, fxRatesToPkr)
                Triple(deal, savedPkr, meetsMin)
            }
            .maxByOrNull { it.second }
            ?.let { (deal, savedPkr, meetsMin) ->
                MissedDealOption(
                    deal = deal,
                    recommendedCardTitle = "${deal.bank} ${pickRepresentativeTier(deal.eligibleTiers)}".trim(),
                    savedAmount = savedPkr,
                    extraSavingsOverBestWallet = (savedPkr - (best?.dealOrRewardSavingsPkr ?: 0)).coerceAtLeast(0),
                    meetsMinSpend = meetsMin
                )
            }

        return FxRecommendationResult(
            currencyCode = currencyCode,
            foreignAmount = safeAmount,
            rateToPkr = safeRate,
            basePkr = basePkr,
            rankedCards = comparisons,
            bestCard = best,
            worstCard = worst,
            savingsVsWorstCardPkr = diff,
            betterUnownedOption = unownedBetterDeal
        )
    }

    fun buildTravelChecklist(ownedCards: List<WalletCard>): TravelChecklistSummary {
        val active = ownedCards.filter { it.isEnabled }
        val bestLowFx = active.minByOrNull { it.fxMarkupPercent }
        val loungeCards = active.filter { card ->
            card.loungeAccess.isNotBlank() ||
                card.travelPerks.any { it.contains("Lounge", ignoreCase = true) }
        }
        val bestReward = active.maxByOrNull { it.rewardRatePercent }
        return TravelChecklistSummary(
            bestLowFxCard = bestLowFx,
            loungeCards = loungeCards,
            bestRewardCard = bestReward
        )
    }

    fun isDealValidInCity(deal: BankDeal, city: String): Boolean {
        val normalizedCity = city.trim()
        if (normalizedCity.isEmpty() || normalizedCity.equals("All", ignoreCase = true)) return true
        if (deal.cities.isEmpty()) return true
        return deal.cities.any {
            it.equals("All", ignoreCase = true) ||
                it.equals("Online", ignoreCase = true) ||
                it.equals("Nationwide", ignoreCase = true) ||
                it.equals(normalizedCity, ignoreCase = true)
        }
    }

    fun isNationwideOrOnlineDeal(deal: BankDeal): Boolean {
        if (deal.countryCode.equals("GLOBAL", ignoreCase = true)) return true
        if (deal.category.equals("Online", ignoreCase = true)) return true
        if (deal.cities.isEmpty()) return true
        return deal.cities.any {
            it.equals("All", ignoreCase = true) ||
                it.equals("Online", ignoreCase = true) ||
                it.equals("Nationwide", ignoreCase = true)
        }
    }

    private val POTOHAR_ISLAMABAD_BELT = setOf(
        "attock", "kamra", "taxila", "wah cantt", "haripur",
        "fateh jang", "pindigheb", "hazro", "rawalpindi", "chakwal", "jhelum", "abbottabad"
    )

    /**
     * Returns a concise scope label when a deal is not explicitly listed for [effectiveCity],
     * or null when the deal explicitly targets [effectiveCity].
     */
    fun offerScopeBadge(deal: BankDeal, effectiveCity: String): String? {
        val normalizedCity = effectiveCity.trim()
        if (normalizedCity.isEmpty() || normalizedCity.equals("All", ignoreCase = true)) return null
        if (deal.cities.any { it.equals(normalizedCity, ignoreCase = true) }) return null
        if (isNationwideOrOnlineDeal(deal)) return "Nationwide · Online"
        val lowerCity = normalizedCity.lowercase()
        val preferredCity = if (lowerCity in POTOHAR_ISLAMABAD_BELT) {
            deal.cities.firstOrNull { it.equals("Islamabad", ignoreCase = true) }
                ?: deal.cities.firstOrNull { it.equals("Rawalpindi", ignoreCase = true) }
                ?: deal.cities.firstOrNull { it.isNotBlank() }
        } else {
            deal.cities.firstOrNull { it.isNotBlank() }
        }
        return preferredCity?.trim()?.takeIf { it.isNotEmpty() }?.let { "Nearest: $it" }
    }

    fun isCardEligibleForDeal(card: WalletCard, deal: BankDeal): Boolean {
        if (!card.bank.equals(deal.bank, ignoreCase = true)) return false
        val networkOk = deal.eligibleNetworks.isEmpty() ||
            deal.eligibleNetworks.any { it.equals(card.network, ignoreCase = true) }
        val typeOk = deal.eligibleTypes.isEmpty() ||
            deal.eligibleTypes.any { it.equals(card.type, ignoreCase = true) }
        val tierOk = deal.eligibleTiers.isEmpty() ||
            deal.eligibleTiers.any { it.equals(card.tier, ignoreCase = true) }
        return networkOk && typeOk && tierOk
    }

    private fun computeDealSavingsInPkr(
        deal: BankDeal,
        foreignAmount: Double,
        transactionCurrency: String,
        transactionRateToPkr: Double,
        basePkr: Int,
        fxRatesToPkr: Map<String, Double>
    ): Pair<Int, Boolean> {
        return when {
            deal.currencyCode.equals(transactionCurrency, ignoreCase = true) -> {
                val txAmt = foreignAmount.roundToInt()
                val meetsMin = txAmt >= deal.minSpendAmount
                val savedPkr = (calculateExactSavingsAmount(txAmt, deal) * transactionRateToPkr).roundToInt()
                savedPkr to meetsMin
            }
            deal.currencyCode.equals("PKR", ignoreCase = true) -> {
                val meetsMin = basePkr >= deal.minSpendAmount
                val savedPkr = calculateExactSavingsAmount(basePkr, deal)
                savedPkr to meetsMin
            }
            else -> {
                val dealRateToPkr = fxRatesToPkr[deal.currencyCode.uppercase()]
                    ?.takeIf { it > 0.0 && it.isFinite() }
                    ?: transactionRateToPkr
                val dealBillAmount = (basePkr / dealRateToPkr).roundToInt()
                val meetsMin = dealBillAmount >= deal.minSpendAmount
                val savedInDealCurrency = calculateExactSavingsAmount(dealBillAmount, deal)
                val savedPkr = (savedInDealCurrency * dealRateToPkr).roundToInt()
                savedPkr to meetsMin
            }
        }
    }

    private fun pickRepresentativeTier(tiers: List<String>): String {
        if (tiers.isEmpty()) return ""
        val preferredOrder = listOf(
            CardTier.PLATINUM.displayName,
            CardTier.TITANIUM.displayName,
            CardTier.GOLD.displayName,
            CardTier.SIGNATURE.displayName,
            CardTier.INFINITE.displayName,
            CardTier.WORLD.displayName,
            CardTier.CLASSIC.displayName
        )
        return preferredOrder.firstOrNull { pref ->
            tiers.any { it.equals(pref, ignoreCase = true) }
        } ?: tiers.first()
    }
}
