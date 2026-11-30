package com.example.data.repository

import android.content.Context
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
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

enum class DataSection(val label: String) {
    TRANSACTIONS("Transaksi"),
    BUDGETS("Anggaran"),
    GOALS("Target Tabungan"),
    DEBTS("Hutang & Piutang"),
    BILLS("Tagihan Berulang")
}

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

    /**
     * Fresh install opens with EMPTY data (no dummy wallets, transactions, budgets, goals, bills, debts, presets, or rules).
     * Keeps ONLY the 8 default categories.
     */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            if (categoryDao.count() == 0) {
                insertDefaultCategories()
                settingsDataStore.markSeeded()
            }
            // Existing upgrades that already have user wallets/transactions skip onboarding automatically
            val currentSettings = settingsDataStore.settingsFlow.first()
            if (!currentSettings.hasCompletedOnboarding && walletDao.count() > 0) {
                settingsDataStore.setCompletedOnboarding(true)
            }
        }
    }

    private suspend fun insertDefaultCategories() {
        val defaultCategories = listOf(
            CategoryEntity(name = "Makan", icon = "makan", type = "EXPENSE", isDefault = true, colorHex = "#F97316", sortOrder = 0),
            CategoryEntity(name = "Transport", icon = "transport", type = "EXPENSE", isDefault = true, colorHex = "#0EA5E9", sortOrder = 1),
            CategoryEntity(name = "Belanja", icon = "belanja", type = "EXPENSE", isDefault = true, colorHex = "#8B5CF6", sortOrder = 2),
            CategoryEntity(name = "Tagihan", icon = "tagihan", type = "EXPENSE", isDefault = true, colorHex = "#F59E0B", sortOrder = 3),
            CategoryEntity(name = "Hiburan", icon = "hiburan", type = "EXPENSE", isDefault = true, colorHex = "#F43F5E", sortOrder = 4),
            CategoryEntity(name = "Kesehatan", icon = "kesehatan", type = "EXPENSE", isDefault = true, colorHex = "#14B8A6", sortOrder = 5),
            CategoryEntity(name = "Gaji", icon = "gaji", type = "INCOME", isDefault = true, colorHex = "#10B981", sortOrder = 6),
            CategoryEntity(name = "Lainnya", icon = "lainnya", type = "BOTH", isDefault = true, colorHex = "#64748B", sortOrder = 7)
        )
        categoryDao.insertAll(defaultCategories)
    }

    suspend fun saveTransaction(
        transaction: TransactionEntity,
        splits: List<SplitAllocation> = emptyList()
    ) = withContext(Dispatchers.IO) {
        require(transaction.amount > 0L) { "Nominal transaksi harus lebih dari 0." }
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
        require(amount > 0L) { "Nominal transfer harus lebih dari 0." }

        database.withTransaction {
            val fromWallet = walletDao.getById(fromWalletId) ?: error("Dompet asal tidak ditemukan.")
            walletDao.getById(toWalletId) ?: error("Dompet tujuan tidak ditemukan.")
            require(fromWallet.balance >= amount) { "Saldo ${fromWallet.name} tidak mencukupi." }

            walletDao.adjustBalance(fromWalletId, -amount)
            walletDao.adjustBalance(toWalletId, amount)
        }
    }

    suspend fun adjustWalletBalance(walletId: Long, realBalance: Long) = withContext(Dispatchers.IO) {
        require(realBalance >= 0L) { "Saldo tidak boleh bernilai negatif." }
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
        require(wallet.name.isNotBlank()) { "Nama dompet wajib diisi." }
        require(wallet.balance >= 0L) { "Saldo awal tidak boleh negatif." }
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
        require(monthlyLimit > 0L) { "Batas anggaran harus lebih dari 0." }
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

    // Categories: add, edit, delete safely, reorder
    suspend fun addCustomCategory(
        name: String,
        type: String,
        icon: String = "lainnya",
        colorHex: String = "#64748B"
    ) = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Nama kategori wajib diisi." }
        val maxSort = categoryDao.getAllOnce().maxOfOrNull { it.sortOrder } ?: -1
        categoryDao.insert(
            CategoryEntity(
                name = name.trim(),
                icon = icon,
                type = type,
                isDefault = false,
                colorHex = colorHex,
                sortOrder = maxSort + 1
            )
        )
    }

    suspend fun updateCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        require(category.name.isNotBlank()) { "Nama kategori wajib diisi." }
        categoryDao.update(category.copy(name = category.name.trim()))
    }

    suspend fun reorderCategories(ordered: List<CategoryEntity>) = withContext(Dispatchers.IO) {
        val updated = ordered.mapIndexed { index, cat -> cat.copy(sortOrder = index) }
        categoryDao.updateAll(updated)
    }

    suspend fun deleteCategorySafely(categoryId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val all = categoryDao.getAllOnce()
            if (all.size <= 1) return@withTransaction
            val target = all.firstOrNull { it.id == categoryId } ?: return@withTransaction
            val fallback = all.firstOrNull { it.id != categoryId && it.name.equals("Lainnya", ignoreCase = true) }
                ?: all.firstOrNull { it.id != categoryId } ?: return@withTransaction

            transactionDao.reassignCategory(target.id, fallback.id)
            splitDao.reassignCategory(target.id, fallback.id)
            budgetDao.deleteByCategoryId(target.id)
            categoryRuleDao.deleteByCategoryId(target.id)
            categoryDao.deleteById(target.id)
        }
    }

    // Savings Goals
    suspend fun saveSavingsGoal(goal: SavingsGoalEntity) = withContext(Dispatchers.IO) {
        require(goal.name.isNotBlank()) { "Nama target tabungan wajib diisi." }
        require(goal.targetAmount > 0L) { "Target tabungan harus lebih dari 0." }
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
        require(bill.name.isNotBlank()) { "Nama tagihan wajib diisi." }
        require(bill.amount > 0L) { "Nominal tagihan harus lebih dari 0." }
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
        require(debt.personName.isNotBlank()) { "Nama orang wajib diisi." }
        require(debt.amount > 0L) { "Nominal harus lebih dari 0." }
        if (debt.id == 0L) debtDao.insert(debt) else debtDao.update(debt)
    }

    suspend fun deleteDebt(debtId: Long) = withContext(Dispatchers.IO) {
        debtDao.deleteById(debtId)
    }

    suspend fun recordDebtPayment(debtId: Long, paymentAmount: Long) = withContext(Dispatchers.IO) {
        require(paymentAmount > 0L) { "Nominal pembayaran harus lebih dari 0." }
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
        require(preset.amount > 0L) { "Nominal preset harus lebih dari 0." }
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

    // Data Management (Settings > Data)
    suspend fun deleteSectionData(section: DataSection, appContext: Context) = withContext(Dispatchers.IO) {
        database.withTransaction {
            when (section) {
                DataSection.TRANSACTIONS -> {
                    splitDao.deleteAll()
                    transactionDao.deleteAll()
                }
                DataSection.BUDGETS -> budgetDao.deleteAll()
                DataSection.GOALS -> savingsGoalDao.deleteAll()
                DataSection.DEBTS -> debtDao.deleteAll()
                DataSection.BILLS -> recurringBillDao.deleteAll()
            }
        }
        if (section == DataSection.TRANSACTIONS) {
            runCatching {
                File(appContext.filesDir, "receipt_attachments").deleteRecursively()
            }
        }
    }

    suspend fun deleteAllUserData(appContext: Context) = withContext(Dispatchers.IO) {
        database.withTransaction {
            splitDao.deleteAll()
            transactionDao.deleteAll()
            budgetDao.deleteAll()
            savingsGoalDao.deleteAll()
            recurringBillDao.deleteAll()
            debtDao.deleteAll()
            quickPresetDao.deleteAll()
            categoryRuleDao.deleteAll()
            walletDao.deleteAll()
            categoryDao.deleteAll()
            insertDefaultCategories()
        }
        runCatching {
            File(appContext.filesDir, "receipt_attachments").deleteRecursively()
            File(appContext.cacheDir, "receipts").deleteRecursively()
        }
    }

    // Settings
    suspend fun setCompletedOnboarding(completed: Boolean) = settingsDataStore.setCompletedOnboarding(completed)
    suspend fun setAiEnabled(enabled: Boolean) = settingsDataStore.setAiEnabled(enabled)
    suspend fun setGeminiApiKey(apiKey: String) = settingsDataStore.setGeminiApiKey(apiKey)
    suspend fun clearGeminiApiKey() = settingsDataStore.clearGeminiApiKey()
    suspend fun setAppLockEnabled(enabled: Boolean) = settingsDataStore.setAppLockEnabled(enabled)
    suspend fun setHideBalanceOnHome(hide: Boolean) = settingsDataStore.setHideBalanceOnHome(hide)
    suspend fun setBlockScreenshots(block: Boolean) = settingsDataStore.setBlockScreenshots(block)
    suspend fun setThemeMode(mode: String) = settingsDataStore.setThemeMode(mode)
    suspend fun setAccentColorKey(key: String) = settingsDataStore.setAccentColorKey(key)
    suspend fun setCustomAccentHex(hex: String) = settingsDataStore.setCustomAccentHex(hex)
    suspend fun setDynamicColorEnabled(enabled: Boolean) = settingsDataStore.setDynamicColorEnabled(enabled)
    suspend fun setFontSizeScale(scaleKey: String) = settingsDataStore.setFontSizeScale(scaleKey)
    suspend fun setCornerRoundness(roundnessKey: String) = settingsDataStore.setCornerRoundness(roundnessKey)
    suspend fun setCardDensity(densityKey: String) = settingsDataStore.setCardDensity(densityKey)
    suspend fun setCurrencyFormatKey(formatKey: String) = settingsDataStore.setCurrencyFormatKey(formatKey)
    suspend fun setFirstDayOfWeek(dayOfWeek: Int) = settingsDataStore.setFirstDayOfWeek(dayOfWeek)
    suspend fun setMonthStartDay(day: Int) = settingsDataStore.setMonthStartDay(day)
    suspend fun setHomeLayoutConfig(config: String) = settingsDataStore.setHomeLayoutConfig(config)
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
                    val cat = CategoryEntity(name = "Lainnya", icon = "lainnya", type = "BOTH", isDefault = true, colorHex = "#64748B", sortOrder = 7)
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
                        splitDao.deleteAll()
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
