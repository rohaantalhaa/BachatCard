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

    suspend fun clearSyncedDealsCache(): Int = withContext(Dispatchers.IO) {
        assetDataSource.clearSyncedDealsCache()
    }

    suspend fun getWalletCardsOnce(): List<WalletCard> = withContext(Dispatchers.IO) {
        dao.getAllWalletCardsOnce().map { it.toDomain() }
    }

    suspend fun ensureStarterWalletSeeded() {
        if (preferences.hasPurgedLegacyStarterCards()) return
        val existing = dao.getAllWalletCardsOnce()
        val legacyDefaults = setOf(
            listOf(PakistaniBank.MEEZAN.displayName, CardNetwork.MASTERCARD.displayName, CardType.DEBIT.displayName, CardTier.PLATINUM.displayName, "Salary Account"),
            listOf(PakistaniBank.HBL.displayName, CardNetwork.VISA.displayName, CardType.CREDIT.displayName, CardTier.GOLD.displayName, "Everyday Credit"),
            listOf(PakistaniBank.SADAPAY.displayName, CardNetwork.MASTERCARD.displayName, CardType.DEBIT.displayName, CardTier.PLATINUM.displayName, "FX & Travel"),
            listOf(PakistaniBank.NAYAPAY.displayName, CardNetwork.VISA.displayName, CardType.DEBIT.displayName, CardTier.CLASSIC.displayName, "Online & Foodpanda")
        )
        existing.forEach { entity ->
            val signature = listOf(entity.bank, entity.network, entity.type, entity.tier, entity.nickname)
            if (signature in legacyDefaults) {
                dao.deleteCardById(entity.id)
            }
        }
        preferences.markLegacyStarterCardsPurged()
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

    suspend fun updateLoungeVisitsUsed(cardId: Long, used: Int) {
        if (cardId > 0L) {
            dao.updateLoungeVisitsUsed(cardId, used.coerceAtLeast(0))
        }
    }

    suspend fun resetDueCardCycles(today: java.time.LocalDate = java.time.LocalDate.now()): Int = withContext(Dispatchers.IO) {
        val cards = dao.getAllWalletCardsOnce()
        var resetCount = 0
        for (entity in cards) {
            val renewalMonth = com.example.geofence.RenewalReminderWorker.parseMonth(entity.renewalMonth) ?: continue
            if (entity.lastRenewalResetYear == 0) {
                // Initialize baseline year safely without wiping existing spend/lounge counts on upgrade
                val baselineYear = if (today.monthValue >= renewalMonth.value) today.year else today.year - 1
                dao.updateLastRenewalResetYear(entity.id, baselineYear)
            } else if (today.monthValue >= renewalMonth.value && entity.lastRenewalResetYear < today.year) {
                dao.resetCardCycle(entity.id, today.year)
                resetCount++
            }
        }
        resetCount
    }

    suspend fun getSavingsHistoryOnce(): List<SavingsRecord> = withContext(Dispatchers.IO) {
        dao.getAllSavingsOnce().map { it.toDomain() }
    }

    suspend fun replaceFromBackup(cards: List<WalletCard>, history: List<SavingsRecord>) = withContext(Dispatchers.IO) {
        dao.clearWalletCards()
        dao.clearSavingsHistory()
        cards.forEach { dao.insertCard(WalletCardEntity.fromDomain(it)) }
        history.forEach { dao.insertSavingsRecord(SavingsHistoryEntity.fromDomain(it)) }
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
