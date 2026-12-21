package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.PakistaniBank
import com.example.domain.model.SavingsRecord
import com.example.domain.model.WalletCard

@Entity(tableName = "wallet_cards")
data class WalletCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bank: String,
    val network: String,
    val type: String,
    val tier: String,
    val nickname: String = "",
    val isEnabled: Boolean = true,
    val fxMarkupPercent: Double = 3.5,
    val rewardRatePercent: Double = 0.5,
    val loungeAccess: String = "",
    val travelPerksSerialized: String = "",
    val annualFeePkr: Int = 0,
    val feeWaiverTargetPkr: Int = 0,
    val currentYearSpendPkr: Int = 0,
    val renewalMonth: String = "",
    val loungeVisitsUsed: Int = 0,
    val loungeVisitsTotal: Int = 0,
    val lastRenewalResetYear: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): WalletCard {
        val parsedPerks = travelPerksSerialized
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty {
                PakistaniBank.defaultTravelPerks(
                    bank = PakistaniBank.fromName(bank),
                    tier = tier,
                    fxMarkup = fxMarkupPercent
                )
            }
        return WalletCard(
            id = id,
            bank = bank,
            network = network,
            type = type,
            tier = tier,
            nickname = nickname,
            isEnabled = isEnabled,
            fxMarkupPercent = fxMarkupPercent,
            rewardRatePercent = rewardRatePercent,
            loungeAccess = loungeAccess,
            travelPerks = parsedPerks,
            annualFeePkr = annualFeePkr,
            feeWaiverTargetPkr = feeWaiverTargetPkr,
            currentYearSpendPkr = currentYearSpendPkr,
            renewalMonth = renewalMonth,
            loungeVisitsUsed = loungeVisitsUsed,
            loungeVisitsTotal = loungeVisitsTotal,
            lastRenewalResetYear = lastRenewalResetYear,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromDomain(card: WalletCard): WalletCardEntity {
            val perks = card.travelPerks.ifEmpty {
                PakistaniBank.defaultTravelPerks(
                    bank = PakistaniBank.fromName(card.bank),
                    tier = card.tier,
                    fxMarkup = card.fxMarkupPercent
                )
            }
            return WalletCardEntity(
                id = card.id,
                bank = card.bank,
                network = card.network,
                type = card.type,
                tier = card.tier,
                nickname = card.nickname,
                isEnabled = card.isEnabled,
                fxMarkupPercent = card.fxMarkupPercent,
                rewardRatePercent = card.rewardRatePercent,
                loungeAccess = card.loungeAccess,
                travelPerksSerialized = perks.joinToString("|"),
                annualFeePkr = card.annualFeePkr,
                feeWaiverTargetPkr = card.feeWaiverTargetPkr,
                currentYearSpendPkr = card.currentYearSpendPkr,
                renewalMonth = card.renewalMonth,
                loungeVisitsUsed = card.loungeVisitsUsed,
                loungeVisitsTotal = card.loungeVisitsTotal,
                lastRenewalResetYear = card.lastRenewalResetYear,
                createdAt = card.createdAt
            )
        }
    }
}

@Entity(tableName = "savings_history")
data class SavingsHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
) {
    fun toDomain(): SavingsRecord = SavingsRecord(
        id = id,
        merchantId = merchantId,
        merchantName = merchantName,
        category = category,
        bank = bank,
        cardSummary = cardSummary,
        billAmountPkr = billAmountPkr,
        savedAmountPkr = savedAmountPkr,
        discountPercent = discountPercent,
        orderType = orderType,
        currencyCode = currencyCode,
        foreignAmount = foreignAmount,
        foreignCurrencyCode = foreignCurrencyCode,
        fxSavingsPkr = fxSavingsPkr,
        isTripExpense = isTripExpense,
        tripLabel = tripLabel,
        timestamp = timestamp
    )

    companion object {
        fun fromDomain(record: SavingsRecord): SavingsHistoryEntity = SavingsHistoryEntity(
            id = record.id,
            merchantId = record.merchantId,
            merchantName = record.merchantName,
            category = record.category,
            bank = record.bank,
            cardSummary = record.cardSummary,
            billAmountPkr = record.billAmountPkr,
            savedAmountPkr = record.savedAmountPkr,
            discountPercent = record.discountPercent,
            orderType = record.orderType,
            currencyCode = record.currencyCode,
            foreignAmount = record.foreignAmount,
            foreignCurrencyCode = record.foreignCurrencyCode,
            fxSavingsPkr = record.fxSavingsPkr,
            isTripExpense = record.isTripExpense,
            tripLabel = record.tripLabel,
            timestamp = record.timestamp
        )
    }
}

@Entity(tableName = "merchant_cooldowns")
data class MerchantCooldownEntity(
    @PrimaryKey val merchantId: String,
    val lastNotifiedAtMillis: Long
)
