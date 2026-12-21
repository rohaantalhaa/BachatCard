package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MerchantLocation(
    val id: String,
    val brandId: String,
    val brandName: String,
    val branchName: String,
    val category: String,
    val city: String,
    val countryCode: String = "PK",
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
    val address: String,
    val isMallAnchor: Boolean = false,
    val isVerifiedOutlet: Boolean = true
)

@JsonClass(generateAdapter = true)
data class BankDeal(
    val id: String,
    val merchantId: String,
    val merchantName: String,
    val category: String,
    val bank: String,
    val countryCode: String = "PK",
    val currencyCode: String = "PKR",
    val eligibleNetworks: List<String>,
    val eligibleTypes: List<String>,
    val eligibleTiers: List<String>,
    val discountPercent: Int,
    val maxCapAmount: Int,
    val minSpendAmount: Int,
    val validDays: List<String>,
    val orderTypes: List<String>,
    val cities: List<String>,
    val notes: String,
    val isNew: Boolean = false,
    val endsInDays: Int? = null,
    val validUntil: String? = null,
    val stacksWithRewards: Boolean = false
)

data class WalletCard(
    val id: Long = 0L,
    val bank: String,
    val network: String,
    val type: String,
    val tier: String,
    val nickname: String = "",
    val isEnabled: Boolean = true,
    val fxMarkupPercent: Double = 3.5,
    val rewardRatePercent: Double = 0.5,
    val loungeAccess: String = "",
    val travelPerks: List<String> = emptyList(),
    val annualFeePkr: Int = 0,
    val feeWaiverTargetPkr: Int = 0,
    val currentYearSpendPkr: Int = 0,
    val renewalMonth: String = "",
    val loungeVisitsUsed: Int = 0,
    val loungeVisitsTotal: Int = 0,
    val lastRenewalResetYear: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val shortTitle: String
        get() = "$bank $tier"

    val fullDescriptor: String
        get() = "$bank $tier • $network $type"

    val hasFeeWaiverTracker: Boolean
        get() = feeWaiverTargetPkr > 0

    val feeWaived: Boolean
        get() = feeWaiverTargetPkr > 0 && currentYearSpendPkr >= feeWaiverTargetPkr

    val remainingFeeSpendPkr: Int
        get() = (feeWaiverTargetPkr - currentYearSpendPkr).coerceAtLeast(0)

    val feeWaiverProgress: Float
        get() = if (feeWaiverTargetPkr <= 0) 0f
        else (currentYearSpendPkr.toFloat() / feeWaiverTargetPkr.toFloat()).coerceIn(0f, 1f)

    val hasLoungeCounter: Boolean
        get() = loungeVisitsTotal > 0

    val loungeVisitsRemaining: Int
        get() = (loungeVisitsTotal - loungeVisitsUsed).coerceAtLeast(0)
}

data class SavingsRecord(
    val id: Long = 0L,
    val merchantId: String,
    val merchantName: String,
    val category: String,
    val bank: String,
    val cardSummary: String,
    val billAmountPkr: Int,
    val savedAmountPkr: Int,
    val discountPercent: Int,
    val orderType: String,
    val currencyCode: String = "PKR",
    val foreignAmount: Double = 0.0,
    val foreignCurrencyCode: String = "",
    val fxSavingsPkr: Int = 0,
    val isTripExpense: Boolean = false,
    val tripLabel: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
