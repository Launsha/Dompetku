package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.BudgetDao
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.CategoryRuleDao
import com.example.data.local.dao.DebtDao
import com.example.data.local.dao.QuickPresetDao
import com.example.data.local.dao.RecurringBillDao
import com.example.data.local.dao.SavingsGoalDao
import com.example.data.local.dao.TransactionDao
import com.example.data.local.dao.TransactionSplitDao
import com.example.data.local.dao.WalletDao
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CategoryRuleEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.QuickPresetEntity
import com.example.data.local.entity.RecurringBillEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionSplitEntity
import com.example.data.local.entity.WalletEntity

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        WalletEntity::class,
        SavingsGoalEntity::class,
        RecurringBillEntity::class,
        DebtEntity::class,
        TransactionSplitEntity::class,
        QuickPresetEntity::class,
        CategoryRuleEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(DompetTypeConverters::class)
abstract class DompetDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionSplitDao(): TransactionSplitDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun walletDao(): WalletDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun recurringBillDao(): RecurringBillDao
    abstract fun debtDao(): DebtDao
    abstract fun quickPresetDao(): QuickPresetDao
    abstract fun categoryRuleDao(): CategoryRuleDao

    companion object {
        @Volatile
        private var INSTANCE: DompetDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN receiptPhotoPath TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS savings_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        targetAmount INTEGER NOT NULL,
                        savedAmount INTEGER NOT NULL,
                        deadlineMillis INTEGER,
                        icon TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recurring_bills (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        amount INTEGER NOT NULL,
                        categoryId INTEGER NOT NULL,
                        walletId INTEGER NOT NULL,
                        dueDay INTEGER NOT NULL,
                        repeat TEXT NOT NULL,
                        reminderDaysBefore INTEGER NOT NULL,
                        isActive INTEGER NOT NULL,
                        lastPaidPeriodKey TEXT
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS debts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        personName TEXT NOT NULL,
                        amount INTEGER NOT NULL,
                        paidAmount INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        dueDateMillis INTEGER NOT NULL,
                        isPaid INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transaction_splits (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        transactionId INTEGER NOT NULL,
                        categoryId INTEGER NOT NULL,
                        amount INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_transaction_splits_transactionId ON transaction_splits (transactionId)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS quick_presets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        label TEXT NOT NULL,
                        type TEXT NOT NULL,
                        amount INTEGER NOT NULL,
                        categoryId INTEGER NOT NULL,
                        walletId INTEGER NOT NULL,
                        note TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS category_rules (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        keyword TEXT NOT NULL,
                        categoryId INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): DompetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DompetDatabase::class.java,
                    "dompetku_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
