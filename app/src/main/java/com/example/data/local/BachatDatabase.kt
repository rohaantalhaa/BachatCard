package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WalletCardEntity::class,
        SavingsHistoryEntity::class,
        MerchantCooldownEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class BachatDatabase : RoomDatabase() {
    abstract fun bachatDao(): BachatDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wallet_cards ADD COLUMN annualFeePkr INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wallet_cards ADD COLUMN feeWaiverTargetPkr INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wallet_cards ADD COLUMN currentYearSpendPkr INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wallet_cards ADD COLUMN renewalMonth TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE savings_history ADD COLUMN foreignAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE savings_history ADD COLUMN foreignCurrencyCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE savings_history ADD COLUMN fxSavingsPkr INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE savings_history ADD COLUMN isTripExpense INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE savings_history ADD COLUMN tripLabel TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wallet_cards ADD COLUMN loungeVisitsUsed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wallet_cards ADD COLUMN loungeVisitsTotal INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wallet_cards ADD COLUMN lastRenewalResetYear INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: BachatDatabase? = null

        fun getInstance(context: Context): BachatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BachatDatabase::class.java,
                    "bachat_card.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
