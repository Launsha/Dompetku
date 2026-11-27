package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.datastore.AiSettings
import com.example.data.datastore.SettingsDataStore
import com.example.data.local.DompetDatabase
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CategoryRuleEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.QuickPresetEntity
import com.example.data.local.entity.RecurringBillEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionSplitEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.entity.WalletEntity
import com.example.util.CsvBackupBundle
import com.example.util.CsvBackupHelper
import com.example.util.ParsedCsvData
import com.example.util.RecurringBillHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.abs

data class CsvImportSummary(
    val transactionCount: Int,
    val walletCount: Int,
    val budgetCount: Int
)

data class SplitAllocation(
    val categoryId: Long,
    val amount: Long
)

class DompetRepository(
    private val database: DompetDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    private val transactionDao = database.transactionDao()
    private val splitDao = database.transactionSplitDao()
    private val categoryDao = database.categoryDao()
    private val budgetDao = database.budgetDao()
    private val walletDao = database.walletDao()
    private val savingsGoalDao = database.savingsGoalDao()
    private val recurringBillDao = database.recurringBillDao()
    private val debtDao = database.debtDao()
    private val quickPresetDao = database.quickPresetDao()
    private val categoryRuleDao = database.categoryRuleDao()

    private val seedMutex = Mutex()

    val transactionsFlow: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val recentTransactionsFlow: Flow<List<TransactionEntity>> = transactionDao.observeRecent(10)
    val splitsFlow: Flow<List<TransactionSplitEntity>> = splitDao.observeAll()
    val categoriesFlow: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val budgetsFlow: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val walletsFlow: Flow<List<WalletEntity>> = walletDao.observeAll()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAll()
    val recurringBillsFlow: Flow<List<RecurringBillEntity>> = recurringBillDao.observeAll()
    val debtsFlow: Flow<List<DebtEntity>> = debtDao.observeAll()
    val quickPresetsFlow: Flow<List<QuickPresetEntity>> = quickPresetDao.observeAll()
    val categoryRulesFlow: Flow<List<CategoryRuleEntity>> = categoryRuleDao.observeAll()
    val settingsFlow: Flow<AiSettings> = settingsDataStore.settingsFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            val isFreshInstall = categoryDao.count() == 0 && walletDao.count() == 0

            if (isFreshInstall) {
                database.withTransaction {
                    val defaultCategories = listOf(
                        CategoryEntity(name = "Makan", icon = "makan", type = "EXPENSE", isDefault = true),
                        CategoryEntity(name = "Transport", icon = "transport", type = "EXPENSE", isDefault = true),
                        CategoryEntity(name = "Belanja", icon = "belanja", type = "EXPENSE", isDefault = true),
                        CategoryEntity(name = "Tagihan", icon = "tagihan", type = "EXPENSE", isDefault = true),
                        CategoryEntity(name = "Hiburan", icon = "hiburan", type = "EXPENSE", isDefault = true),
                        CategoryEntity(name = "Kesehatan", icon = "kesehatan", type = "EXPENSE", isDefault = true),
                        CategoryEntity(name = "Gaji", icon = "gaji", type = "INCOME", isDefault = true),
                        CategoryEntity(name = "Lainnya", icon = "lainnya", type = "BOTH", isDefault = true)
                    )
                    val catIds = categoryDao.insertAll(defaultCategories)
                    val catByName = defaultCategories.mapIndexed { idx, c -> c.name to catIds[idx] }.toMap()

                    val defaultWallets = listOf(
                        WalletEntity(name = "Tunai", balance = 720_000L, icon = "tunai"),
                        WalletEntity(name = "Bank", balance = 6_850_000L, icon = "bank"),
                        WalletEntity(name = "E-Wallet", balance = 1_180_000L, icon = "ewallet")
                    )
                    val walletIds = walletDao.insertAll(defaultWallets)
                    val tunaiId = walletIds[0]
                    val bankId = walletIds[1]
                    val ewalletId = walletIds[2]

                    val sampleBudgets = listOf(
                        BudgetEntity(categoryId = catByName.getValue("Makan"), monthlyLimit = 1_500_000L),
                        BudgetEntity(categoryId = catByName.getValue("Transport"), monthlyLimit = 600_000L),
                        BudgetEntity(categoryId = catByName.getValue("Belanja"), monthlyLimit = 1_000_000L),
                        BudgetEntity(categoryId = catByName.getValue("Tagihan"), monthlyLimit = 900_000L)
                    )
                    budgetDao.insertAll(sampleBudgets)

                    fun daysAgo(days: Int, hour: Int = 12): Long {
                        return Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, -days)
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, 15)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                    }

                    fun monthsAgo(months: Int, dayOfMonth: Int): Long {
                        return Calendar.getInstance().apply {
                            add(Calendar.MONTH, -months)
                            set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
                            set(Calendar.HOUR_OF_DAY, 10)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                    }

                    val sampleTransactions = listOf(
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = 8_500_000L,
                            categoryId = catByName.getValue("Gaji"),
                            walletId = bankId,
                            note = "Gaji bulanan kantor",
                            dateMillis = daysAgo(20, 9),
                            tags = "gaji,rutin"
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 850_000L,
                            categoryId = catByName.getValue("Tagihan"),
                            walletId = bankId,
                            note = "Listrik PLN & WiFi rumah",
                            dateMillis = daysAgo(14, 10),
                            tags = "rumah,bulanan"
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 540_000L,
                            categoryId = catByName.getValue("Belanja"),
                            walletId = bankId,
                            note = "Belanja kebutuhan rumah bulanan",
                            dateMillis = daysAgo(10, 16),
                            tags = "rumah"
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 380_000L,
                            categoryId = catByName.getValue("Makan"),
                            walletId = ewalletId,
                            note = "Stok lauk & makan minggu lalu",
                            dateMillis = daysAgo(7, 19),
                            tags = "makan"
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 185_000L,
                            categoryId = catByName.getValue("Kesehatan"),
                            walletId = bankId,
                            note = "Vitamin & cek kesehatan rutin",
                            dateMillis = daysAgo(5, 11)
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 290_000L,
                            categoryId = catByName.getValue("Transport"),
                            walletId = ewalletId,
                            note = "Isi BBM & tol dalam kota",
                            dateMillis = daysAgo(3, 8),
                            tags = "kerja"
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 145_000L,
                            categoryId = catByName.getValue("Hiburan"),
                            walletId = ewalletId,
                            note = "Nonton bioskop akhir pekan",
                            dateMillis = daysAgo(2, 20),
                            tags = "weekend"
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 215_000L,
                            categoryId = catByName.getValue("Transport"),
                            walletId = tunaiId,
                            note = "Ojek online & parkir mingguan",
                            dateMillis = daysAgo(1, 18),
                            tags = "kerja"
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 42_000L,
                            categoryId = catByName.getValue("Makan"),
                            walletId = tunaiId,
                            note = "Makan siang nasi padang & es teh",
                            dateMillis = daysAgo(0, 12),
                            tags = "siang,kerja"
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 28_000L,
                            categoryId = catByName.getValue("Makan"),
                            walletId = ewalletId,
                            note = "Kopi susu gula aren pagi",
                            dateMillis = daysAgo(0, 9),
                            tags = "kopi"
                        ),
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = 8_200_000L,
                            categoryId = catByName.getValue("Gaji"),
                            walletId = bankId,
                            note = "Gaji bulan lalu",
                            dateMillis = monthsAgo(1, 2)
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 4_150_000L,
                            categoryId = catByName.getValue("Belanja"),
                            walletId = bankId,
                            note = "Pengeluaran rutin bulan lalu",
                            dateMillis = monthsAgo(1, 15)
                        ),
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = 7_900_000L,
                            categoryId = catByName.getValue("Gaji"),
                            walletId = bankId,
                            note = "Gaji 2 bulan lalu",
                            dateMillis = monthsAgo(2, 2)
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 3_680_000L,
                            categoryId = catByName.getValue("Makan"),
                            walletId = ewalletId,
                            note = "Pengeluaran 2 bulan lalu",
                            dateMillis = monthsAgo(2, 18)
                        ),
                        TransactionEntity(
                            type = TransactionType.INCOME,
                            amount = 8_000_000L,
                            categoryId = catByName.getValue("Gaji"),
                            walletId = bankId,
                            note = "Gaji 3 bulan lalu",
                            dateMillis = monthsAgo(3, 2)
                        ),
                        TransactionEntity(
                            type = TransactionType.EXPENSE,
                            amount = 4_400_000L,
                            categoryId = catByName.getValue("Tagihan"),
                            walletId = bankId,
                            note = "Pengeluaran 3 bulan lalu",
                            dateMillis = monthsAgo(3, 14)
                        )
                    )
                    transactionDao.insertAll(sampleTransactions)

                    // Seed initial Savings Goals
                    val sixMonthsAhead = Calendar.getInstance().apply { add(Calendar.MONTH, 6) }.timeInMillis
                    val threeMonthsAhead = Calendar.getInstance().apply { add(Calendar.MONTH, 3) }.timeInMillis
                    savingsGoalDao.insertAll(
                        listOf(
                            SavingsGoalEntity(
                                name = "Dana Darurat",
                                targetAmount = 15_000_000L,
                                savedAmount = 6_500_000L,
                                deadlineMillis = sixMonthsAhead,
                                icon = "bank"
                            ),
                            SavingsGoalEntity(
                                name = "Liburan Keluarga",
                                targetAmount = 5_000_000L,
                                savedAmount = 1_800_000L,
                                deadlineMillis = threeMonthsAhead,
                                icon = "hiburan"
                            )
                        )
                    )

                    // Seed Recurring Bills (one due in 2 days so it appears on Home)
                    val dueSoonDay = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 2) }
                        .get(Calendar.DAY_OF_MONTH)
                    recurringBillDao.insertAll(
                        listOf(
                            RecurringBillEntity(
                                name = "Internet WiFi Rumah",
                                amount = 350_000L,
                                categoryId = catByName.getValue("Tagihan"),
                                walletId = bankId,
                                dueDay = dueSoonDay,
                                repeat = "MONTHLY",
                                reminderDaysBefore = 3,
                                isActive = true
                            ),
                            RecurringBillEntity(
                                name = "Langganan Musik & Video",
                                amount = 89_000L,
                                categoryId = catByName.getValue("Hiburan"),
                                walletId = ewalletId,
                                dueDay = ((dueSoonDay + 10 - 1) % 28) + 1,
                                repeat = "MONTHLY",
                                reminderDaysBefore = 2,
                                isActive = true
                            )
                        )
                    )

                    // Seed Debts
                    val nextWeek = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 7) }.timeInMillis
                    debtDao.insertAll(
                        listOf(
                            DebtEntity(
                                personName = "Budi (Talangan Makan)",
                                amount = 250_000L,
                                paidAmount = 0L,
                                type = "OWED_TO_ME",
                                dueDateMillis = nextWeek,
                                isPaid = false
                            ),
                            DebtEntity(
                                personName = "Rina (Patungan Kado)",
                                amount = 150_000L,
                                paidAmount = 50_000L,
                                type = "I_OWE",
                                dueDateMillis = nextWeek,
                                isPaid = false
                            )
                        )
                    )
                }
                settingsDataStore.markSeeded()
            }

            // Seed default presets & rules if missing (supports migrated v1->v2 DBs seamlessly)
            if (quickPresetDao.count() == 0 || categoryRuleDao.count() == 0) {
                val categories = categoryDao.getAllOnce()
                val wallets = walletDao.getAllOnce()
                if (categories.isNotEmpty() && wallets.isNotEmpty()) {
                    val catByName = categories.associateBy { it.name.lowercase() }
                    val fallbackCatId = categories.first().id
                    val tunaiId = wallets.firstOrNull { it.name.equals("Tunai", ignoreCase = true) }?.id ?: wallets.first().id
                    val ewalletId = wallets.firstOrNull { it.name.equals("E-Wallet", ignoreCase = true) }?.id ?: wallets.first().id

                    if (quickPresetDao.count() == 0) {
                        quickPresetDao.insertAll(
                            listOf(
                                QuickPresetEntity(
                                    label = "Kopi 15.000",
                                    type = TransactionType.EXPENSE.name,
                                    amount = 15_000L,
                                    categoryId = catByName["makan"]?.id ?: fallbackCatId,
                                    walletId = ewalletId,
                                    note = "Kopi harian"
                                ),
                                QuickPresetEntity(
                                    label = "Makan 25.000",
                                    type = TransactionType.EXPENSE.name,
                                    amount = 25_000L,
                                    categoryId = catByName["makan"]?.id ?: fallbackCatId,
                                    walletId = tunaiId,
                                    note = "Makan siang"
                                ),
                                QuickPresetEntity(
                                    label = "Parkir 5.000",
                                    type = TransactionType.EXPENSE.name,
                                    amount = 5_000L,
                                    categoryId = catByName["transport"]?.id ?: fallbackCatId,
                                    walletId = tunaiId,
                                    note = "Parkir"
                                )
                            )
                        )
                    }

                    if (categoryRuleDao.count() == 0) {
                        val rules = buildList {
                            catByName["transport"]?.id?.let { id ->
                                add(CategoryRuleEntity(keyword = "gojek", categoryId = id))
                                add(CategoryRuleEntity(keyword = "grab", categoryId = id))
                                add(CategoryRuleEntity(keyword = "bensin", categoryId = id))
                                add(CategoryRuleEntity(keyword = "parkir", categoryId = id))
                            }
                            catByName["makan"]?.id?.let { id ->
                                add(CategoryRuleEntity(keyword = "kopi", categoryId = id))
                                add(CategoryRuleEntity(keyword = "warteg", categoryId = id))
                                add(CategoryRuleEntity(keyword = "makan", categoryId = id))
                            }
                            catByName["belanja"]?.id?.let { id ->
                                add(CategoryRuleEntity(keyword = "indomaret", categoryId = id))
                                add(CategoryRuleEntity(keyword = "alfamart", categoryId = id))
                            }
                            catByName["tagihan"]?.id?.let { id ->
                                add(CategoryRuleEntity(keyword = "pln", categoryId = id))
                                add(CategoryRuleEntity(keyword = "listrik", categoryId = id))
                                add(CategoryRuleEntity(keyword = "wifi", categoryId = id))
                            }
                            catByName["kesehatan"]?.id?.let { id ->
                                add(CategoryRuleEntity(keyword = "apotek", categoryId = id))
                                add(CategoryRuleEntity(keyword = "dokter", categoryId = id))
                            }
                        }
                        if (rules.isNotEmpty()) {
                            categoryRuleDao.insertAll(rules)
                        }
                    }
                }
            }
        }
    }

    suspend fun saveTransaction(
        transaction: TransactionEntity,
        splits: List<SplitAllocation> = emptyList()
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val savedId: Long
            if (transaction.id == 0L) {
                savedId = transactionDao.insert(transaction)
                val delta = if (transaction.type == TransactionType.INCOME) transaction.amount else -transaction.amount
                walletDao.adjustBalance(transaction.walletId, delta)
            } else {
                val existing = transactionDao.getById(transaction.id)
                if (existing != null) {
                    val revertDelta = if (existing.type == TransactionType.INCOME) -existing.amount else existing.amount
                    walletDao.adjustBalance(existing.walletId, revertDelta)
                }
                transactionDao.update(transaction)
                savedId = transaction.id
                val applyDelta = if (transaction.type == TransactionType.INCOME) transaction.amount else -transaction.amount
                walletDao.adjustBalance(transaction.walletId, applyDelta)
            }

            splitDao.deleteByTransactionId(savedId)
            if (splits.size >= 2) {
                splitDao.insertAll(
                    splits.map {
                        TransactionSplitEntity(
                            transactionId = savedId,
                            categoryId = it.categoryId,
                            amount = it.amount
                        )
                    }
                )
            }
        }
    }

    suspend fun deleteTransaction(transactionId: Long): Pair<TransactionEntity, List<TransactionSplitEntity>>? =
        withContext(Dispatchers.IO) {
            var deleted: Pair<TransactionEntity, List<TransactionSplitEntity>>? = null
            database.withTransaction {
                val existing = transactionDao.getById(transactionId)
                if (existing != null) {
                    val existingSplits = splitDao.getByTransactionId(transactionId)
                    deleted = existing to existingSplits
                    splitDao.deleteByTransactionId(transactionId)
                    transactionDao.deleteById(transactionId)
                    val revertDelta = if (existing.type == TransactionType.INCOME) -existing.amount else existing.amount
                    walletDao.adjustBalance(existing.walletId, revertDelta)
                }
            }
            deleted
        }

    suspend fun restoreTransaction(
        transaction: TransactionEntity,
        splits: List<TransactionSplitEntity> = emptyList()
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val id = transactionDao.insert(transaction)
            val applyDelta = if (transaction.type == TransactionType.INCOME) transaction.amount else -transaction.amount
            walletDao.adjustBalance(transaction.walletId, applyDelta)
            if (splits.isNotEmpty()) {
                splitDao.insertAll(splits.map { it.copy(id = 0L, transactionId = id) })
            }
        }
    }

    suspend fun batchDeleteTransactions(ids: Set<Long>): Int = withContext(Dispatchers.IO) {
        var count = 0
        database.withTransaction {
            for (id in ids) {
                val existing = transactionDao.getById(id) ?: continue
                splitDao.deleteByTransactionId(id)
                transactionDao.deleteById(id)
                val revertDelta = if (existing.type == TransactionType.INCOME) -existing.amount else existing.amount
                walletDao.adjustBalance(existing.walletId, revertDelta)
                count++
            }
        }
        count
    }

    suspend fun batchMoveTransactions(
        ids: Set<Long>,
        newWalletId: Long?,
        newCategoryId: Long?
    ): Int = withContext(Dispatchers.IO) {
        var count = 0
        database.withTransaction {
            for (id in ids) {
                val existing = transactionDao.getById(id) ?: continue
                var updated = existing
                if (newWalletId != null && newWalletId != existing.walletId) {
                    val revertOld = if (existing.type == TransactionType.INCOME) -existing.amount else existing.amount
                    val applyNew = if (existing.type == TransactionType.INCOME) existing.amount else -existing.amount
                    walletDao.adjustBalance(existing.walletId, revertOld)
                    walletDao.adjustBalance(newWalletId, applyNew)
                    updated = updated.copy(walletId = newWalletId)
                }
                if (newCategoryId != null && newCategoryId != existing.categoryId) {
                    updated = updated.copy(categoryId = newCategoryId)
                    splitDao.deleteByTransactionId(id)
                }
                transactionDao.update(updated)
                count++
            }
        }
        count
    }

    suspend fun transferBetweenWallets(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Long,
        note: String
    ) = withContext(Dispatchers.IO) {
        require(fromWalletId != toWalletId) { "Dompet asal dan tujuan tidak boleh sama." }
        require(amount > 0L) { "Nominal transfer harus lebih dari Rp 0." }

        database.withTransaction {
            val fromWallet = walletDao.getById(fromWalletId) ?: error("Dompet asal tidak ditemukan.")
            walletDao.getById(toWalletId) ?: error("Dompet tujuan tidak ditemukan.")
            require(fromWallet.balance >= amount) { "Saldo ${fromWallet.name} tidak mencukupi." }

            walletDao.adjustBalance(fromWalletId, -amount)
            walletDao.adjustBalance(toWalletId, amount)
        }
    }

    /**
     * Balance Adjustment: user enters real wallet balance, app records the difference as an Adjustment transaction.
     */
    suspend fun adjustWalletBalance(walletId: Long, realBalance: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val wallet = walletDao.getById(walletId) ?: error("Dompet tidak ditemukan.")
            val diff = realBalance - wallet.balance
            if (diff == 0L) return@withTransaction

            val categories = categoryDao.getAllOnce()
            val lainnyaCat = categories.firstOrNull { it.name.equals("Lainnya", ignoreCase = true) }
                ?: categories.first()

            val txType = if (diff > 0L) TransactionType.INCOME else TransactionType.EXPENSE
            transactionDao.insert(
                TransactionEntity(
                    type = txType,
                    amount = abs(diff),
                    categoryId = lainnyaCat.id,
                    walletId = walletId,
                    note = "Penyesuaian Saldo (${wallet.name})",
                    dateMillis = System.currentTimeMillis(),
                    tags = "adjustment"
                )
            )
            walletDao.update(wallet.copy(balance = realBalance))
        }
    }

    suspend fun saveWallet(wallet: WalletEntity) = withContext(Dispatchers.IO) {
        if (wallet.id == 0L) {
            walletDao.insert(wallet)
        } else {
            walletDao.update(wallet)
        }
    }

    suspend fun deleteWallet(walletId: Long) = withContext(Dispatchers.IO) {
        walletDao.deleteById(walletId)
    }

    suspend fun upsertBudget(categoryId: Long, monthlyLimit: Long) = withContext(Dispatchers.IO) {
        val existing = budgetDao.getByCategoryId(categoryId)
        if (existing != null) {
            budgetDao.upsert(existing.copy(monthlyLimit = monthlyLimit))
        } else {
            budgetDao.upsert(BudgetEntity(categoryId = categoryId, monthlyLimit = monthlyLimit))
        }
    }

    suspend fun deleteBudget(categoryId: Long) = withContext(Dispatchers.IO) {
        budgetDao.deleteByCategoryId(categoryId)
    }

    suspend fun addCustomCategory(name: String, type: String, icon: String = "lainnya") = withContext(Dispatchers.IO) {
        categoryDao.insert(
            CategoryEntity(
                name = name.trim(),
                icon = icon,
                type = type,
                isDefault = false
            )
        )
    }

    // Savings Goals
    suspend fun saveSavingsGoal(goal: SavingsGoalEntity) = withContext(Dispatchers.IO) {
        if (goal.id == 0L) savingsGoalDao.insert(goal) else savingsGoalDao.update(goal)
    }

    suspend fun deleteSavingsGoal(goalId: Long) = withContext(Dispatchers.IO) {
        savingsGoalDao.deleteById(goalId)
    }

    suspend fun adjustSavingsGoal(goalId: Long, delta: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existing = savingsGoalDao.getAllOnce().firstOrNull { it.id == goalId } ?: return@withTransaction
            val nextSaved = (existing.savedAmount + delta).coerceAtLeast(0L)
            savingsGoalDao.update(existing.copy(savedAmount = nextSaved))
        }
    }

    // Recurring Bills
    suspend fun saveRecurringBill(bill: RecurringBillEntity) = withContext(Dispatchers.IO) {
        if (bill.id == 0L) recurringBillDao.insert(bill) else recurringBillDao.update(bill)
    }

    suspend fun deleteRecurringBill(billId: Long) = withContext(Dispatchers.IO) {
        recurringBillDao.deleteById(billId)
    }

    suspend fun payRecurringBillNow(billId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val bill = recurringBillDao.getById(billId) ?: return@withTransaction
            val periodKey = RecurringBillHelper.currentPeriodKey(bill.repeat)
            transactionDao.insert(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = bill.amount,
                    categoryId = bill.categoryId,
                    walletId = bill.walletId,
                    note = "Bayar tagihan: ${bill.name}",
                    dateMillis = System.currentTimeMillis(),
                    tags = "tagihan"
                )
            )
            walletDao.adjustBalance(bill.walletId, -bill.amount)
            recurringBillDao.update(bill.copy(lastPaidPeriodKey = periodKey))
        }
    }

    // Debts
    suspend fun saveDebt(debt: DebtEntity) = withContext(Dispatchers.IO) {
        if (debt.id == 0L) debtDao.insert(debt) else debtDao.update(debt)
    }

    suspend fun deleteDebt(debtId: Long) = withContext(Dispatchers.IO) {
        debtDao.deleteById(debtId)
    }

    suspend fun recordDebtPayment(debtId: Long, paymentAmount: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val debt = debtDao.getById(debtId) ?: return@withTransaction
            val nextPaid = (debt.paidAmount + paymentAmount).coerceIn(0L, debt.amount)
            debtDao.update(
                debt.copy(
                    paidAmount = nextPaid,
                    isPaid = nextPaid >= debt.amount
                )
            )
        }
    }

    // Quick Presets & Category Rules
    suspend fun saveQuickPreset(preset: QuickPresetEntity) = withContext(Dispatchers.IO) {
        quickPresetDao.insert(preset)
    }

    suspend fun deleteQuickPreset(id: Long) = withContext(Dispatchers.IO) {
        quickPresetDao.deleteById(id)
    }

    suspend fun saveCategoryRule(keyword: String, categoryId: Long) = withContext(Dispatchers.IO) {
        val normalized = keyword.trim().lowercase()
        if (normalized.isNotEmpty()) {
            categoryRuleDao.insert(CategoryRuleEntity(keyword = normalized, categoryId = categoryId))
        }
    }

    suspend fun deleteCategoryRule(id: Long) = withContext(Dispatchers.IO) {
        categoryRuleDao.deleteById(id)
    }

    // Settings
    suspend fun setAiEnabled(enabled: Boolean) = settingsDataStore.setAiEnabled(enabled)
    suspend fun setGeminiApiKey(apiKey: String) = settingsDataStore.setGeminiApiKey(apiKey)
    suspend fun clearGeminiApiKey() = settingsDataStore.clearGeminiApiKey()
    suspend fun setAppLockEnabled(enabled: Boolean) = settingsDataStore.setAppLockEnabled(enabled)
    suspend fun setHideBalanceOnHome(hide: Boolean) = settingsDataStore.setHideBalanceOnHome(hide)
    suspend fun setBlockScreenshots(block: Boolean) = settingsDataStore.setBlockScreenshots(block)
    suspend fun setAccentColorKey(key: String) = settingsDataStore.setAccentColorKey(key)
    suspend fun setLastBackupMillis(millis: Long) = settingsDataStore.setLastBackupMillis(millis)
    suspend fun setDailyNudge(enabled: Boolean, hour: Int, minute: Int) =
        settingsDataStore.setDailyNudge(enabled, hour, minute)

    suspend fun exportCsv(): String = withContext(Dispatchers.IO) {
        val bundle = CsvBackupBundle(
            wallets = walletDao.getAllOnce(),
            categories = categoryDao.getAllOnce(),
            budgets = budgetDao.getAllOnce(),
            transactions = transactionDao.getAllOnce()
        )
        CsvBackupHelper.exportToCsv(bundle)
    }

    fun previewCsv(csvContent: String, customDatePattern: String?): ParsedCsvData {
        return CsvBackupHelper.parseCsv(csvContent, customDatePattern)
    }

    suspend fun importCsv(csvContent: String, customDatePattern: String? = null): CsvImportSummary =
        withContext(Dispatchers.IO) {
            val parsed = CsvBackupHelper.parseCsv(csvContent, customDatePattern)

            database.withTransaction {
                val existingCategories = categoryDao.getAllOnce().associateBy { it.name.lowercase() }.toMutableMap()
                for (cat in parsed.categories) {
                    if (!existingCategories.containsKey(cat.name.lowercase())) {
                        val id = categoryDao.insert(cat.copy(id = 0))
                        existingCategories[cat.name.lowercase()] = cat.copy(id = id)
                    }
                }

                val existingWallets = walletDao.getAllOnce().associateBy { it.name.lowercase() }.toMutableMap()
                for (w in parsed.wallets) {
                    val found = existingWallets[w.name.lowercase()]
                    if (found == null) {
                        val id = walletDao.insert(w.copy(id = 0))
                        existingWallets[w.name.lowercase()] = w.copy(id = id)
                    } else {
                        val updated = found.copy(balance = w.balance, icon = w.icon)
                        walletDao.update(updated)
                        existingWallets[w.name.lowercase()] = updated
                    }
                }

                val fallbackCategory = existingCategories["lainnya"] ?: run {
                    val cat = CategoryEntity(name = "Lainnya", icon = "lainnya", type = "BOTH", isDefault = true)
                    val id = categoryDao.insert(cat)
                    cat.copy(id = id).also { existingCategories["lainnya"] = it }
                }
                val fallbackWallet = existingWallets["tunai"] ?: existingWallets.values.firstOrNull() ?: run {
                    val w = WalletEntity(name = "Tunai", balance = 0L, icon = "tunai")
                    val id = walletDao.insert(w)
                    w.copy(id = id).also { existingWallets["tunai"] = it }
                }

                var budgetCount = 0
                for ((catName, limit) in parsed.budgetByCategoryName) {
                    val cat = existingCategories[catName.lowercase()] ?: fallbackCategory
                    val existingBudget = budgetDao.getByCategoryId(cat.id)
                    budgetDao.upsert(
                        BudgetEntity(
                            id = existingBudget?.id ?: 0L,
                            categoryId = cat.id,
                            monthlyLimit = limit
                        )
                    )
                    budgetCount++
                }

                if (parsed.rawTransactions.isNotEmpty()) {
                    if (parsed.wallets.isNotEmpty()) {
                        transactionDao.deleteAll()
                    }
                    val entities = parsed.rawTransactions.map { raw ->
                        val cat = existingCategories[raw.categoryName.lowercase()] ?: run {
                            val newCat = CategoryEntity(
                                name = raw.categoryName,
                                icon = raw.categoryName.lowercase(),
                                type = raw.type.name,
                                isDefault = false
                            )
                            val id = categoryDao.insert(newCat)
                            newCat.copy(id = id).also { existingCategories[raw.categoryName.lowercase()] = it }
                        }
                        val wallet = existingWallets[raw.walletName.lowercase()] ?: fallbackWallet
                        if (parsed.wallets.isEmpty()) {
                            val delta = if (raw.type == TransactionType.INCOME) raw.amount else -raw.amount
                            walletDao.adjustBalance(wallet.id, delta)
                        }
                        TransactionEntity(
                            type = raw.type,
                            amount = raw.amount,
                            categoryId = cat.id,
                            walletId = wallet.id,
                            note = raw.note,
                            dateMillis = raw.dateMillis,
                            tags = raw.tags
                        )
                    }
                    transactionDao.insertAll(entities)
                }

                CsvImportSummary(
                    transactionCount = parsed.rawTransactions.size,
                    walletCount = parsed.wallets.size,
                    budgetCount = budgetCount
                )
            }
        }
}
