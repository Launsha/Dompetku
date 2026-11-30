package com.example

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.RecurringBillEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.entity.WalletEntity
import com.example.util.CsvBackupBundle
import com.example.util.CsvBackupHelper
import com.example.util.CurrencyFormatter
import com.example.util.IndonesianAmountParser
import com.example.util.RecurringBillHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun formatRupiah_usesDotGroupingAndRpPrefix() {
        assertEquals("Rp 1.250.000", CurrencyFormatter.formatRupiah(1_250_000L))
        assertEquals("-Rp 25.000", CurrencyFormatter.formatRupiah(-25_000L))
        assertEquals("+Rp 500.000", CurrencyFormatter.formatRupiah(500_000L, showPlusSign = true))
    }

    @Test
    fun indonesianAmountParser_extractsRbJtAndJutaLocally() {
        assertEquals(25_000L, IndonesianAmountParser.extractAmount("makan siang 25rb di warteg kemarin").amount)
        assertEquals(1_500_000L, IndonesianAmountParser.extractAmount("beli sepatu 1,5jt").amount)
        assertEquals(2_000_000L, IndonesianAmountParser.extractAmount("bonus proyek 2 juta").amount)
        assertEquals(500_000L, IndonesianAmountParser.extractAmount("servis motor 500k").amount)
        assertEquals(1, IndonesianAmountParser.extractRelativeDaysAgo("makan siang 25rb kemarin"))
    }

    @Test
    fun keypadMathExpression_evaluatesAdditionAndSubtraction() {
        assertEquals(16_500L, IndonesianAmountParser.evaluateMathExpression("12000+4500"))
        assertEquals(15_000L, IndonesianAmountParser.evaluateMathExpression("25000-10000"))
        assertEquals(20_000L, IndonesianAmountParser.evaluateMathExpression("10000+15000-5000"))
    }

    @Test
    fun csvBackupHelper_roundTripPreservesDataAndTags() {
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
    fun csvParser_supportsCustomDateFormat() {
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
    fun recurringBillHelper_checksCurrentPeriodPaid() {
        val nowCal = Calendar.getInstance()
        val nowMs = nowCal.timeInMillis
        val currentKey = RecurringBillHelper.currentPeriodKey("MONTHLY", nowMs)

        val paidBill = RecurringBillEntity(
            id = 1L,
            name = "Internet",
            amount = 350_000L,
            categoryId = 4L,
            walletId = 2L,
            dueDay = 15,
            repeat = "MONTHLY",
            reminderDaysBefore = 3,
            isActive = true,
            lastPaidPeriodKey = currentKey
        )
        assertTrue(RecurringBillHelper.isPaidForCurrentPeriod(paidBill, nowMs))
        assertFalse(RecurringBillHelper.isPaidForCurrentPeriod(paidBill.copy(lastPaidPeriodKey = "2020-01"), nowMs))
    }

    @Test
    fun currencyFormatter_supportsCustomFormatsAndRestoresDefault() {
        val prevKey = CurrencyFormatter.activeFormat.key
        try {
            CurrencyFormatter.setActiveFormatKey("USD_COMMA")
            assertEquals("$ 1,250,000", CurrencyFormatter.formatRupiah(1_250_000L))
            CurrencyFormatter.setActiveFormatKey("RP_COMMA")
            assertEquals("Rp 1,250,000", CurrencyFormatter.formatRupiah(1_250_000L))
        } finally {
            CurrencyFormatter.setActiveFormatKey(prevKey)
        }
    }

    @Test
    fun paydayMonthRange_andActiveYearMonth_computeBillingCycleCorrectly() {
        val (startMs, endMs) = CurrencyFormatter.monthRangeMillis(2026, Calendar.FEBRUARY, monthStartDay = 25)
        val startCal = Calendar.getInstance().apply { timeInMillis = startMs }
        val endCal = Calendar.getInstance().apply { timeInMillis = endMs }

        assertEquals(2026, startCal.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, startCal.get(Calendar.MONTH))
        assertEquals(25, startCal.get(Calendar.DAY_OF_MONTH))

        assertEquals(2026, endCal.get(Calendar.YEAR))
        assertEquals(Calendar.MARCH, endCal.get(Calendar.MONTH))
        assertEquals(25, endCal.get(Calendar.DAY_OF_MONTH))

        // On March 10 with payday 25th, active period belongs to February cycle (25 Feb - 24 Mar)
        val mar10 = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 10, 12, 0, 0)
        }.timeInMillis
        val (activeY, activeM) = CurrencyFormatter.activeYearMonthForDay(25, mar10)
        assertEquals(2026, activeY)
        assertEquals(Calendar.FEBRUARY, activeM)
    }
}
