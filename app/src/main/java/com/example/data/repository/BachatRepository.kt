package com.example.data.repository

import com.example.data.local.BachatDao
import com.example.data.local.MerchantCooldownEntity
import com.example.data.local.SavingsHistoryEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.local.WalletCardEntity
import com.example.domain.model.BankDeal
import com.example.domain.model.CardNetwork
import com.example.domain.model.CardTier
import com.example.domain.model.CardType
import com.example.domain.model.MerchantLocation
import com.example.domain.model.PakistaniBank
import com.example.domain.model.SavingsRecord
import com.example.domain.model.WalletCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class BachatRepository(
    private val dao: BachatDao,
    val preferences: UserPreferencesRepository,
    private val assetDataSource: DealsAssetDataSource
) {
    val walletCardsFlow: Flow<List<WalletCard>> =
        dao.observeWalletCards().map { list -> list.map { it.toDomain() } }

    val savingsHistoryFlow: Flow<List<SavingsRecord>> =
        dao.observeSavingsHistory().map { list -> list.map { it.toDomain() } }

    val totalSavedPkrFlow: Flow<Int> = dao.observeTotalSavedPkr()

    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow

    suspend fun getMerchants(): List<MerchantLocation> = withContext(Dispatchers.IO) {
        assetDataSource.loadMerchants()
    }

    suspend fun getDeals(forceReload: Boolean = false): List<BankDeal> = withContext(Dispatchers.IO) {
        assetDataSource.loadDeals(forceReload = forceReload)
    }

    suspend fun getWalletCardsOnce(): List<WalletCard> = withContext(Dispatchers.IO) {
        dao.getAllWalletCardsOnce().map { it.toDomain() }
    }

    suspend fun ensureStarterWalletSeeded() {
        if (preferences.hasSeededWallet()) return
        val existing = dao.getAllWalletCardsOnce()
        if (existing.isEmpty()) {
            val starterCards = listOf(
                WalletCard(
                    bank = PakistaniBank.MEEZAN.displayName,
                    network = CardNetwork.MASTERCARD.displayName,
                    type = CardType.DEBIT.displayName,
                    tier = CardTier.PLATINUM.displayName,
                    nickname = "Salary Account",
                    isEnabled = true,
                    fxMarkupPercent = PakistaniBank.MEEZAN.defaultFxMarkupPercent,
                    rewardRatePercent = PakistaniBank.MEEZAN.defaultRewardRatePercent,
                    loungeAccess = "CIP Lounge PK",
                    travelPerks = PakistaniBank.defaultTravelPerks(
                        PakistaniBank.MEEZAN,
                        CardTier.PLATINUM.displayName,
                        PakistaniBank.MEEZAN.defaultFxMarkupPercent
                    ),
                    annualFeePkr = 3500,
                    feeWaiverTargetPkr = 150000,
                    currentYearSpendPkr = 112000,
                    renewalMonth = "Dec"
                ),
                WalletCard(
                    bank = PakistaniBank.HBL.displayName,
                    network = CardNetwork.VISA.displayName,
                    type = CardType.CREDIT.displayName,
                    tier = CardTier.GOLD.displayName,
                    nickname = "Everyday Credit",
                    isEnabled = true,
                    fxMarkupPercent = PakistaniBank.HBL.defaultFxMarkupPercent,
                    rewardRatePercent = PakistaniBank.HBL.defaultRewardRatePercent,
                    loungeAccess = "",
                    travelPerks = PakistaniBank.defaultTravelPerks(
                        PakistaniBank.HBL,
                        CardTier.GOLD.displayName,
                        PakistaniBank.HBL.defaultFxMarkupPercent
                    ),
                    annualFeePkr = 6000,
                    feeWaiverTargetPkr = 200000,
                    currentYearSpendPkr = 185000,
                    renewalMonth = "Mar"
                ),
                WalletCard(
                    bank = PakistaniBank.SADAPAY.displayName,
                    network = CardNetwork.MASTERCARD.displayName,
                    type = CardType.DEBIT.displayName,
                    tier = CardTier.PLATINUM.displayName,
                    nickname = "FX & Travel",
                    isEnabled = true,
                    fxMarkupPercent = PakistaniBank.SADAPAY.defaultFxMarkupPercent,
                    rewardRatePercent = PakistaniBank.SADAPAY.defaultRewardRatePercent,
                    loungeAccess = "Global Low FX",
                    travelPerks = PakistaniBank.defaultTravelPerks(
                        PakistaniBank.SADAPAY,
                        CardTier.PLATINUM.displayName,
                        PakistaniBank.SADAPAY.defaultFxMarkupPercent
                    )
                ),
                WalletCard(
                    bank = PakistaniBank.NAYAPAY.displayName,
                    network = CardNetwork.VISA.displayName,
                    type = CardType.DEBIT.displayName,
                    tier = CardTier.CLASSIC.displayName,
                    nickname = "Online & Foodpanda",
                    isEnabled = true,
                    fxMarkupPercent = PakistaniBank.NAYAPAY.defaultFxMarkupPercent,
                    rewardRatePercent = PakistaniBank.NAYAPAY.defaultRewardRatePercent,
                    loungeAccess = "",
                    travelPerks = PakistaniBank.defaultTravelPerks(
                        PakistaniBank.NAYAPAY,
                        CardTier.CLASSIC.displayName,
                        PakistaniBank.NAYAPAY.defaultFxMarkupPercent
                    )
                )
            )
            starterCards.forEach { card ->
                dao.insertCard(WalletCardEntity.fromDomain(card))
            }
        }
        preferences.markWalletSeeded()
    }

    suspend fun saveCard(card: WalletCard) {
        if (card.id == 0L) {
            dao.insertCard(WalletCardEntity.fromDomain(card))
        } else {
            dao.updateCard(WalletCardEntity.fromDomain(card))
        }
    }

    suspend fun deleteCard(cardId: Long) {
        dao.deleteCardById(cardId)
    }

    suspend fun setCardEnabled(cardId: Long, enabled: Boolean) {
        dao.setCardEnabled(cardId, enabled)
    }

    suspend fun incrementCardSpend(cardId: Long, spendPkr: Int) {
        if (cardId > 0L && spendPkr > 0) {
            dao.incrementCardSpend(cardId, spendPkr)
        }
    }

    suspend fun logSavings(record: SavingsRecord) {
        dao.insertSavingsRecord(SavingsHistoryEntity.fromDomain(record))
    }

    suspend fun deleteSavingsRecord(recordId: Long) {
        dao.deleteSavingsRecordById(recordId)
    }

    suspend fun isMerchantOnCooldown(
        merchantBrandId: String,
        cooldownMs: Long = COOLDOWN_6_HOURS_MS,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val entry = dao.getCooldown(merchantBrandId) ?: return false
        return (nowMillis - entry.lastNotifiedAtMillis) < cooldownMs
    }

    suspend fun markMerchantNotified(
        merchantBrandId: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        dao.upsertCooldown(MerchantCooldownEntity(merchantBrandId, nowMillis))
    }

    suspend fun clearAllCooldowns() {
        dao.clearAllCooldowns()
    }

    companion object {
        const val COOLDOWN_6_HOURS_MS: Long = 6L * 60L * 60L * 1000L
    }
}
