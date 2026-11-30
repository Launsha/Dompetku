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
    version = 3,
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

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN colorHex TEXT NOT NULL DEFAULT '#64748B'")
                db.execSQL("ALTER TABLE categories ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                // Preserve clean visual colors for existing default categories without wiping data
                db.execSQL("UPDATE categories SET colorHex = '#F97316', sortOrder = 0 WHERE LOWER(name) = 'makan'")
                db.execSQL("UPDATE categories SET colorHex = '#0EA5E9', sortOrder = 1 WHERE LOWER(name) = 'transport'")
                db.execSQL("UPDATE categories SET colorHex = '#8B5CF6', sortOrder = 2 WHERE LOWER(name) = 'belanja'")
                db.execSQL("UPDATE categories SET colorHex = '#F59E0B', sortOrder = 3 WHERE LOWER(name) = 'tagihan'")
                db.execSQL("UPDATE categories SET colorHex = '#F43F5E', sortOrder = 4 WHERE LOWER(name) = 'hiburan'")
                db.execSQL("UPDATE categories SET colorHex = '#14B8A6', sortOrder = 5 WHERE LOWER(name) = 'kesehatan'")
                db.execSQL("UPDATE categories SET colorHex = '#10B981', sortOrder = 6 WHERE LOWER(name) = 'gaji'")
                db.execSQL("UPDATE categories SET colorHex = '#64748B', sortOrder = 7 WHERE LOWER(name) = 'lainnya'")
            }
        }

        fun getInstance(context: Context): DompetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DompetDatabase::class.java,
                    "dompetku_database.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
