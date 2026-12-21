package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BachatDao {
    @Query("SELECT * FROM wallet_cards ORDER BY isEnabled DESC, createdAt DESC")
    fun observeWalletCards(): Flow<List<WalletCardEntity>>

    @Query("SELECT * FROM wallet_cards")
    suspend fun getAllWalletCardsOnce(): List<WalletCardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: WalletCardEntity): Long

    @Update
    suspend fun updateCard(card: WalletCardEntity)

    @Delete
    suspend fun deleteCard(card: WalletCardEntity)

    @Query("DELETE FROM wallet_cards WHERE id = :cardId")
    suspend fun deleteCardById(cardId: Long)

    @Query("UPDATE wallet_cards SET isEnabled = :enabled WHERE id = :cardId")
    suspend fun setCardEnabled(cardId: Long, enabled: Boolean)

    @Query("UPDATE wallet_cards SET currentYearSpendPkr = currentYearSpendPkr + :deltaPkr WHERE id = :cardId")
    suspend fun incrementCardSpend(cardId: Long, deltaPkr: Int)

    @Query("UPDATE wallet_cards SET loungeVisitsUsed = :used WHERE id = :cardId")
    suspend fun updateLoungeVisitsUsed(cardId: Long, used: Int)

    @Query("UPDATE wallet_cards SET currentYearSpendPkr = 0, loungeVisitsUsed = 0, lastRenewalResetYear = :resetYear WHERE id = :cardId")
    suspend fun resetCardCycle(cardId: Long, resetYear: Int)

    @Query("UPDATE wallet_cards SET lastRenewalResetYear = :resetYear WHERE id = :cardId")
    suspend fun updateLastRenewalResetYear(cardId: Long, resetYear: Int)

    @Query("DELETE FROM wallet_cards")
    suspend fun clearWalletCards()

    @Query("SELECT * FROM savings_history ORDER BY timestamp DESC")
    fun observeSavingsHistory(): Flow<List<SavingsHistoryEntity>>

    @Query("SELECT * FROM savings_history ORDER BY timestamp DESC")
    suspend fun getAllSavingsOnce(): List<SavingsHistoryEntity>

    @Query("SELECT COALESCE(SUM(savedAmountPkr), 0) FROM savings_history")
    fun observeTotalSavedPkr(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsRecord(record: SavingsHistoryEntity): Long

    @Query("DELETE FROM savings_history WHERE id = :recordId")
    suspend fun deleteSavingsRecordById(recordId: Long)

    @Query("DELETE FROM savings_history")
    suspend fun clearSavingsHistory()

    @Query("SELECT * FROM merchant_cooldowns WHERE merchantId = :merchantId LIMIT 1")
    suspend fun getCooldown(merchantId: String): MerchantCooldownEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCooldown(cooldown: MerchantCooldownEntity)

    @Query("DELETE FROM merchant_cooldowns")
    suspend fun clearAllCooldowns()
}
