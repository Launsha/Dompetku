package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.datastore.SettingsDataStore
import com.example.data.local.DompetDatabase
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.entity.WalletEntity
import com.example.data.repository.DataSection
import com.example.data.repository.DompetRepository
import com.example.util.CsvBackupBundle
import com.example.util.CsvBackupHelper
import com.example.util.CurrencyFormatter
import com.example.util.IndonesianAmountParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DompetKu", appName)
    }

    @Test
    fun `format Rupiah uses dot grouping and Rp prefix`() {
        assertEquals("Rp 1.250.000", CurrencyFormatter.formatRupiah(1_250_000L))
        assertEquals("-Rp 25.000", CurrencyFormatter.formatRupiah(-25_000L))
        assertEquals("+Rp 500.000", CurrencyFormatter.formatRupiah(500_000L, showPlusSign = true))
    }

    @Test
    fun `indonesian amount parser extracts rb jt and juta locally`() {
        assertEquals(25_000L, IndonesianAmountParser.extractAmount("makan siang 25rb di warteg kemarin").amount)
        assertEquals(1_500_000L, IndonesianAmountParser.extractAmount("beli sepatu 1,5jt").amount)
        assertEquals(2_000_000L, IndonesianAmountParser.extractAmount("bonus proyek 2 juta").amount)
        assertEquals(500_000L, IndonesianAmountParser.extractAmount("servis motor 500k").amount)
        assertEquals(1, IndonesianAmountParser.extractRelativeDaysAgo("makan siang 25rb kemarin"))
    }

    @Test
    fun `keypad math expression evaluates addition and subtraction`() {
        assertEquals(16_500L, IndonesianAmountParser.evaluateMathExpression("12000+4500"))
        assertEquals(15_000L, IndonesianAmountParser.evaluateMathExpression("25000-10000"))
        assertEquals(20_000L, IndonesianAmountParser.evaluateMathExpression("10000+15000-5000"))
    }

    @Test
    fun `csv backup helper round trip preserves data including tags`() {
        val bundle = CsvBackupBundle(
            wallets = listOf(WalletEntity(id = 1L, name = "Tunai", balance = 500_000L, icon = "tunai")),
            categories = listOf(CategoryEntity(id = 1L, name = "Makan", icon = "makan", type = "EXPENSE", isDefault = true)),
            budgets = listOf(BudgetEntity(id = 1L, categoryId = 1L, monthlyLimit = 1_500_000L)),
            transactions = listOf(
                TransactionEntity(
                    id = 1L,
                    type = TransactionType.EXPENSE,
                    amount = 35_000L,
                    categoryId = 1L,
                    walletId = 1L,
                    note = "Soto ayam, es teh \"manis\"",
                    dateMillis = 1_700_000_000_000L,
                    tags = "kuliner,siang"
                )
            )
        )

        val csv = CsvBackupHelper.exportToCsv(bundle)
        assertTrue(csv.contains("Soto ayam"))
        assertTrue(csv.contains("kuliner,siang"))

        val parsed = CsvBackupHelper.parseCsv(csv)
        assertEquals(1, parsed.wallets.size)
        assertEquals("Tunai", parsed.wallets.first().name)
        assertEquals(1, parsed.categories.size)
        assertEquals(1_500_000L, parsed.budgetByCategoryName["Makan"])
        assertEquals(1, parsed.rawTransactions.size)
        val tx = parsed.rawTransactions.first()
        assertNotNull(tx)
        assertEquals(35_000L, tx.amount)
        assertEquals("Soto ayam, es teh \"manis\"", tx.note)
        assertEquals("kuliner,siang", tx.tags)
    }

    @Test
    fun `csv parser supports custom dd_MM_yyyy date format`() {
        val flatCsv = """
            date,type,amount,category,wallet,note
            15/03/2026,EXPENSE,45000,Makan,Tunai,Nasi Padang
        """.trimIndent()

        val parsed = CsvBackupHelper.parseCsv(flatCsv, customDatePattern = "dd/MM/yyyy")
        assertEquals(1, parsed.rawTransactions.size)
        assertEquals(45_000L, parsed.rawTransactions.first().amount)
        assertEquals("Nasi Padang", parsed.rawTransactions.first().note)
    }

    @Test
    fun `room migration 1 to 2 preserves v1 transactions and creates new tables`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_v2.db"
        context.deleteDatabase(dbName)

        // Create v1 schema manually and insert a v1 row
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS wallets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, balance INTEGER NOT NULL, icon TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS categories (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, icon TEXT NOT NULL, type TEXT NOT NULL, isDefault INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS budgets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, categoryId INTEGER NOT NULL, monthlyLimit INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, amount INTEGER NOT NULL, categoryId INTEGER NOT NULL, walletId INTEGER NOT NULL, note TEXT NOT NULL, dateMillis INTEGER NOT NULL)")
                    db.execSQL("INSERT INTO wallets (id, name, balance, icon) VALUES (1, 'Tunai', 250000, 'tunai')")
                    db.execSQL("INSERT INTO categories (id, name, icon, type, isDefault) VALUES (1, 'Makan', 'makan', 'EXPENSE', 1)")
                    db.execSQL("INSERT INTO transactions (id, type, amount, categoryId, walletId, note, dateMillis) VALUES (1, 'EXPENSE', 25000, 1, 1, 'Bakso', 1700000000000)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val v1Db = helper.writableDatabase
        DompetDatabase.MIGRATION_1_2.migrate(v1Db)

        DompetDatabase.MIGRATION_2_3.migrate(v1Db)

        // Verify v1 row preserved and new columns have defaults
        v1Db.query("SELECT note, amount, tags FROM transactions WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Bakso", cursor.getString(0))
            assertEquals(25_000L, cursor.getLong(1))
            assertEquals("", cursor.getString(2))
        }

        // Verify v3 category customization columns preserved & defaulted
        v1Db.query("SELECT name, colorHex, sortOrder FROM categories WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Makan", cursor.getString(0))
            assertEquals("#F97316", cursor.getString(1))
            assertEquals(0, cursor.getInt(2))
        }

        // Verify new tables exist
        v1Db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='savings_goals'").use { cursor ->
            assertTrue(cursor.moveToFirst())
        }
        v1Db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='category_rules'").use { cursor ->
            assertTrue(cursor.moveToFirst())
        }

        v1Db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `fresh install seeds only 8 default categories and zero dummy data`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, DompetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settings = SettingsDataStore(context)
        val repo = DompetRepository(db, settings)

        repo.ensureSeeded()

        val categories = db.categoryDao().getAllOnce()
        assertEquals(8, categories.size)
        assertEquals(0, db.walletDao().count())
        assertTrue(db.transactionDao().getAllOnce().isEmpty())
        assertTrue(db.budgetDao().getAllOnce().isEmpty())
        assertTrue(db.savingsGoalDao().getAllOnce().isEmpty())
        assertTrue(db.recurringBillDao().getAllOnce().isEmpty())
        assertTrue(db.debtDao().getAllOnce().isEmpty())
        assertEquals(0, db.quickPresetDao().count())
        assertEquals(0, db.categoryRuleDao().count())

        // Create a wallet + transaction, then verify selective & full clear
        val walletId = db.walletDao().insert(WalletEntity(name = "Tunai", balance = 100_000L, icon = "tunai"))
        repo.saveTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 20_000L,
                categoryId = categories.first().id,
                walletId = walletId,
                note = "Catatan uji",
                dateMillis = System.currentTimeMillis()
            )
        )
        assertEquals(1, db.transactionDao().getAllOnce().size)

        repo.deleteSectionData(DataSection.TRANSACTIONS, context)
        assertTrue(db.transactionDao().getAllOnce().isEmpty())
        assertEquals(1, db.walletDao().count())

        repo.deleteAllUserData(context)
        assertEquals(0, db.walletDao().count())
        assertEquals(8, db.categoryDao().count())

        db.close()
    }
}
