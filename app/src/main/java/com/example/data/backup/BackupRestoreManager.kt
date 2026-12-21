package com.example.data.backup

import com.example.domain.model.SavingsRecord
import com.example.domain.model.WalletCard
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class BackupCardDto(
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
)

@JsonClass(generateAdapter = true)
data class BackupSavingDto(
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

@JsonClass(generateAdapter = true)
data class BachatBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val cards: List<BackupCardDto> = emptyList(),
    val savingsHistory: List<BackupSavingDto> = emptyList()
)

object BackupRestoreManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(BachatBackupPayload::class.java).indent("  ")

    fun exportToJson(
        cards: List<WalletCard>,
        savingsHistory: List<SavingsRecord>
    ): String {
        val payload = BachatBackupPayload(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            cards = cards.map { c ->
                BackupCardDto(
                    bank = c.bank,
                    network = c.network,
                    type = c.type,
                    tier = c.tier,
                    nickname = c.nickname,
                    isEnabled = c.isEnabled,
                    fxMarkupPercent = c.fxMarkupPercent,
                    rewardRatePercent = c.rewardRatePercent,
                    loungeAccess = c.loungeAccess,
                    travelPerks = c.travelPerks,
                    annualFeePkr = c.annualFeePkr,
                    feeWaiverTargetPkr = c.feeWaiverTargetPkr,
                    currentYearSpendPkr = c.currentYearSpendPkr,
                    renewalMonth = c.renewalMonth,
                    loungeVisitsUsed = c.loungeVisitsUsed,
                    loungeVisitsTotal = c.loungeVisitsTotal,
                    lastRenewalResetYear = c.lastRenewalResetYear,
                    createdAt = c.createdAt
                )
            },
            savingsHistory = savingsHistory.map { s ->
                BackupSavingDto(
                    merchantId = s.merchantId,
                    merchantName = s.merchantName,
                    category = s.category,
                    bank = s.bank,
                    cardSummary = s.cardSummary,
                    billAmountPkr = s.billAmountPkr,
                    savedAmountPkr = s.savedAmountPkr,
                    discountPercent = s.discountPercent,
                    orderType = s.orderType,
                    currencyCode = s.currencyCode,
                    foreignAmount = s.foreignAmount,
                    foreignCurrencyCode = s.foreignCurrencyCode,
                    fxSavingsPkr = s.fxSavingsPkr,
                    isTripExpense = s.isTripExpense,
                    tripLabel = s.tripLabel,
                    timestamp = s.timestamp
                )
            }
        )
        return adapter.toJson(payload)
    }

    fun parseFromJson(json: String): Result<Pair<List<WalletCard>, List<SavingsRecord>>> =
        runCatching {
            val payload = adapter.fromJson(json)
                ?: error("Invalid backup file format")
            val cards = payload.cards.map { dto ->
                WalletCard(
                    id = 0L,
                    bank = dto.bank,
                    network = dto.network,
                    type = dto.type,
                    tier = dto.tier,
                    nickname = dto.nickname,
                    isEnabled = dto.isEnabled,
                    fxMarkupPercent = dto.fxMarkupPercent,
                    rewardRatePercent = dto.rewardRatePercent,
                    loungeAccess = dto.loungeAccess,
                    travelPerks = dto.travelPerks,
                    annualFeePkr = dto.annualFeePkr,
                    feeWaiverTargetPkr = dto.feeWaiverTargetPkr,
                    currentYearSpendPkr = dto.currentYearSpendPkr,
                    renewalMonth = dto.renewalMonth,
                    loungeVisitsUsed = dto.loungeVisitsUsed.coerceAtLeast(0),
                    loungeVisitsTotal = dto.loungeVisitsTotal.coerceAtLeast(0),
                    lastRenewalResetYear = dto.lastRenewalResetYear,
                    createdAt = dto.createdAt
                )
            }
            val history = payload.savingsHistory.map { dto ->
                SavingsRecord(
                    id = 0L,
                    merchantId = dto.merchantId,
                    merchantName = dto.merchantName,
                    category = dto.category,
                    bank = dto.bank,
                    cardSummary = dto.cardSummary,
                    billAmountPkr = dto.billAmountPkr,
                    savedAmountPkr = dto.savedAmountPkr,
                    discountPercent = dto.discountPercent,
                    orderType = dto.orderType,
                    currencyCode = dto.currencyCode,
                    foreignAmount = dto.foreignAmount,
                    foreignCurrencyCode = dto.foreignCurrencyCode,
                    fxSavingsPkr = dto.fxSavingsPkr,
                    isTripExpense = dto.isTripExpense,
                    tripLabel = dto.tripLabel,
                    timestamp = dto.timestamp
                )
            }
            cards to history
        }
}
