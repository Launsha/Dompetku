package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.ReceiptScanDraft
import com.example.data.remote.SmartEntryDraft
import com.example.data.repository.DataSection
import com.example.data.repository.DompetRepository
import com.example.data.repository.SplitAllocation
import com.example.util.CategoryIconMapper
import com.example.util.CurrencyFormatter
import com.example.util.ImageCompressionHelper
import com.example.util.MediaStoreBackupHelper
import com.example.util.ParsedCsvData
import com.example.util.RecurringBillHelper
import com.example.widget.DompetGlanceWidget
import com.example.worker.DompetWorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class BudgetAlertLevel {
    SAFE,
    WARNING_80,
    EXCEEDED_100
}

data class BudgetProgressUi(
    val category: CategoryEntity,
    val monthlyLimit: Long,
    val spent: Long,
    val ratio: Float,
    val percent: Int,
    val alertLevel: BudgetAlertLevel
)

data class CategorySlice(
    val category: CategoryEntity,
    val amount: Long,
    val percentage: Float
)

data class MonthlyBarData(
    val year: Int,
    val monthZeroBased: Int,
    val label: String,
    val income: Long,
    val expense: Long
)

data class UpcomingBillUi(
    val bill: RecurringBillEntity,
    val daysUntilDue: Int,
    val dueDateMillis: Long
)

data class TanyaAiMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

data class DompetUiState(
    val isLoading: Boolean = true,
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val splitsByTransactionId: Map<Long, List<TransactionSplitEntity>> = emptyMap(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val recurringBills: List<RecurringBillEntity> = emptyList(),
    val upcomingBills: List<UpcomingBillUi> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val owedToMeTotal: Long = 0L,
    val iOweTotal: Long = 0L,
    val netWorth: Long = 0L,
    val quickPresets: List<QuickPresetEntity> = emptyList(),
    val categoryRules: List<CategoryRuleEntity> = emptyList(),
    val allTags: List<String> = emptyList(),
    val totalBalance: Long = 0L,
    val currentMonthIncome: Long = 0L,
    val currentMonthExpense: Long = 0L,
    val currentBudgetProgressList: List<BudgetProgressUi> = emptyList(),
    val selectedMonthBudgetProgressList: List<BudgetProgressUi> = emptyList(),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val selectedMonthIncome: Long = 0L,
    val selectedMonthExpense: Long = 0L,
    val selectedMonthPieSlices: List<CategorySlice> = emptyList(),
    val sixMonthBars: List<MonthlyBarData> = emptyList(),
    val aiSettings: AiSettings = AiSettings(),
    val errorMessage: String? = null
)

sealed interface SmartEntryUiState {
    data object Idle : SmartEntryUiState
    data object Loading : SmartEntryUiState
    data class Confirmation(val draft: SmartEntryDraft) : SmartEntryUiState
    data class Error(val message: String) : SmartEntryUiState
}

sealed interface ReceiptScanUiState {
    data object Idle : ReceiptScanUiState
    data object Loading : ReceiptScanUiState
    data class Confirmation(val draft: ReceiptScanDraft) : ReceiptScanUiState
    data class Error(val message: String) : ReceiptScanUiState
}

sealed interface CategorySuggestionState {
    data object Idle : CategorySuggestionState
    data object Loading : CategorySuggestionState
    data class Suggested(val category: CategoryEntity, val fromLocalRule: Boolean = false) : CategorySuggestionState
}

sealed interface MonthlyInsightUiState {
    data object Idle : MonthlyInsightUiState
    data object Loading : MonthlyInsightUiState
    data class Success(val monthLabel: String, val tips: List<String>) : MonthlyInsightUiState
    data class Error(val message: String) : MonthlyInsightUiState
}

data class SnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val undoTransaction: TransactionEntity? = null,
    val undoSplits: List<TransactionSplitEntity> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = DompetDatabase.getInstance(application)
    private val settingsDataStore = SettingsDataStore(application)
    private val repository = DompetRepository(database, settingsDataStore)
    private val aiRepository = GeminiAiRepository()

    private val selectedYearMonth = MutableStateFlow(
        Calendar.getInstance().let { it.get(Calendar.YEAR) to it.get(Calendar.MONTH) }
    )
    private val isInitialSeeding = MutableStateFlow(true)
    private val loadError = MutableStateFlow<String?>(null)

    private val _smartEntryState = MutableStateFlow<SmartEntryUiState>(SmartEntryUiState.Idle)
    val smartEntryState: StateFlow<SmartEntryUiState> = _smartEntryState.asStateFlow()

    private val _receiptScanState = MutableStateFlow<ReceiptScanUiState>(ReceiptScanUiState.Idle)
    val receiptScanState: StateFlow<ReceiptScanUiState> = _receiptScanState.asStateFlow()

    private val _categorySuggestionState = MutableStateFlow<CategorySuggestionState>(CategorySuggestionState.Idle)
    val categorySuggestionState: StateFlow<CategorySuggestionState> = _categorySuggestionState.asStateFlow()

    private val _monthlyInsightState = MutableStateFlow<MonthlyInsightUiState>(MonthlyInsightUiState.Idle)
    val monthlyInsightState: StateFlow<MonthlyInsightUiState> = _monthlyInsightState.asStateFlow()

    private val _tanyaAiMessages = MutableStateFlow<List<TanyaAiMessage>>(emptyList())
    val tanyaAiMessages: StateFlow<List<TanyaAiMessage>> = _tanyaAiMessages.asStateFlow()

    private val _tanyaAiLoading = MutableStateFlow(false)
    val tanyaAiLoading: StateFlow<Boolean> = _tanyaAiLoading.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 6)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    private var suggestionJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                repository.ensureSeeded()
                val initialSettings = repository.settingsFlow.first()
                CurrencyFormatter.setActiveFormatKey(initialSettings.currencyFormatKey)
                selectedYearMonth.value = CurrencyFormatter.activeYearMonthForDay(initialSettings.monthStartDay)
                DompetWorkScheduler.scheduleRecurringTasks(appContext)
            } catch (e: Exception) {
                loadError.value = e.localizedMessage ?: "Gagal memuat data awal."
            } finally {
                isInitialSeeding.value = false
            }
        }
    }

    private val coreDataFlow = combine(
        repository.walletsFlow,
        repository.categoriesFlow,
        repository.budgetsFlow,
        repository.transactionsFlow,
        repository.recentTransactionsFlow
    ) { wallets, categories, budgets, transactions, recent ->
        CoreDataBundle(wallets, categories, budgets, transactions, recent)
    }

    private val extendedDataFlow = combine(
        repository.splitsFlow,
        repository.savingsGoalsFlow,
        repository.recurringBillsFlow,
        repository.debtsFlow,
        repository.quickPresetsFlow,
        repository.categoryRulesFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        ExtendedDataBundle(
            splits = arr[0] as List<TransactionSplitEntity>,
            goals = arr[1] as List<SavingsGoalEntity>,
            bills = arr[2] as List<RecurringBillEntity>,
            debts = arr[3] as List<DebtEntity>,
            presets = arr[4] as List<QuickPresetEntity>,
            rules = arr[5] as List<CategoryRuleEntity>
        )
    }

    val uiState: StateFlow<DompetUiState> = combine(
        coreDataFlow,
        extendedDataFlow,
        repository.settingsFlow,
        selectedYearMonth,
        isInitialSeeding,
        loadError
    ) { arr ->
        val core = arr[0] as CoreDataBundle
        val ext = arr[1] as ExtendedDataBundle
        val settings = arr[2] as AiSettings
        @Suppress("UNCHECKED_CAST")
        val (selYear, selMonth) = arr[3] as Pair<Int, Int>
        val seeding = arr[4] as Boolean
        val error = arr[5] as String?

        val splitsByTxId = ext.splits.groupBy { it.transactionId }
        CurrencyFormatter.setActiveFormatKey(settings.currencyFormatKey)
        val startDay = settings.monthStartDay
        val (curYear, curMonth) = CurrencyFormatter.activeYearMonthForDay(startDay)
        val (curStart, curEnd) = CurrencyFormatter.monthRangeMillis(curYear, curMonth, startDay)

        var curIncome = 0L
        var curExpense = 0L
        val curExpenseByCategory = mutableMapOf<Long, Long>()

        val (selStart, selEnd) = CurrencyFormatter.monthRangeMillis(selYear, selMonth, startDay)
        var selIncome = 0L
        var selExpense = 0L
        val selExpenseByCategory = mutableMapOf<Long, Long>()

        val tagSet = linkedSetOf<String>()

        for (tx in core.transactions) {
            tx.tagList().forEach { tagSet.add(it) }

            val txSplits = splitsByTxId[tx.id]
            if (tx.dateMillis in curStart until curEnd) {
                if (tx.type == TransactionType.INCOME) {
                    curIncome += tx.amount
                } else {
                    curExpense += tx.amount
                    if (txSplits != null && txSplits.isNotEmpty()) {
                        txSplits.forEach { sp ->
                            curExpenseByCategory[sp.categoryId] = (curExpenseByCategory[sp.categoryId] ?: 0L) + sp.amount
                        }
                    } else {
                        curExpenseByCategory[tx.categoryId] = (curExpenseByCategory[tx.categoryId] ?: 0L) + tx.amount
                    }
                }
            }
            if (tx.dateMillis in selStart until selEnd) {
                if (tx.type == TransactionType.INCOME) {
                    selIncome += tx.amount
                } else {
                    selExpense += tx.amount
                    if (txSplits != null && txSplits.isNotEmpty()) {
                        txSplits.forEach { sp ->
                            selExpenseByCategory[sp.categoryId] = (selExpenseByCategory[sp.categoryId] ?: 0L) + sp.amount
                        }
                    } else {
                        selExpenseByCategory[tx.categoryId] = (selExpenseByCategory[tx.categoryId] ?: 0L) + tx.amount
                    }
                }
            }
        }

        val categoryMap = core.categories.associateBy { it.id }

        fun buildBudgetProgress(expenseMap: Map<Long, Long>): List<BudgetProgressUi> {
            return core.budgets.mapNotNull { budget ->
                val cat = categoryMap[budget.categoryId] ?: return@mapNotNull null
                val spent = expenseMap[budget.categoryId] ?: 0L
                val ratio = if (budget.monthlyLimit > 0L) spent.toFloat() / budget.monthlyLimit.toFloat() else 0f
                val percent = (ratio * 100f).toInt()
                val level = when {
                    percent >= 100 -> BudgetAlertLevel.EXCEEDED_100
                    percent >= 80 -> BudgetAlertLevel.WARNING_80
                    else -> BudgetAlertLevel.SAFE
                }
                BudgetProgressUi(
                    category = cat,
                    monthlyLimit = budget.monthlyLimit,
                    spent = spent,
                    ratio = ratio.coerceAtLeast(0f),
                    percent = percent,
                    alertLevel = level
                )
            }.sortedByDescending { it.percent }
        }

        val slices = selExpenseByCategory.entries
            .mapNotNull { (catId, amount) ->
                val cat = categoryMap[catId] ?: return@mapNotNull null
                val pct = if (selExpense > 0L) (amount.toFloat() / selExpense.toFloat()) * 100f else 0f
                CategorySlice(category = cat, amount = amount, percentage = pct)
            }
            .sortedByDescending { it.amount }

        val bars = (5 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, selYear)
                set(Calendar.MONTH, selMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val (mStart, mEnd) = CurrencyFormatter.monthRangeMillis(y, m, startDay)
            var inc = 0L
            var exp = 0L
            for (tx in core.transactions) {
                if (tx.dateMillis in mStart until mEnd) {
                    if (tx.type == TransactionType.INCOME) inc += tx.amount else exp += tx.amount
                }
            }
            MonthlyBarData(
                year = y,
                monthZeroBased = m,
                label = CurrencyFormatter.shortMonthLabel(m),
                income = inc,
                expense = exp
            )
        }

        val nowMs = System.currentTimeMillis()
        val upcoming = ext.bills
            .filter { it.isActive && !RecurringBillHelper.isPaidForCurrentPeriod(it, nowMs) }
            .mapNotNull { bill ->
                val days = RecurringBillHelper.daysUntilDue(bill, nowMs)
                if (days in 0..7) {
                    UpcomingBillUi(
                        bill = bill,
                        daysUntilDue = days,
                        dueDateMillis = RecurringBillHelper.nextDueDateMillis(bill, nowMs)
                    )
                } else null
            }
            .sortedBy { it.daysUntilDue }

        val owedToMe = ext.debts.filter { !it.isPaid && it.type == "OWED_TO_ME" }.sumOf { it.remainingAmount }
        val iOwe = ext.debts.filter { !it.isPaid && it.type == "I_OWE" }.sumOf { it.remainingAmount }
        val totalWalletBalance = core.wallets.sumOf { it.balance }
        // Net worth: all wallets + money owed to me - money I owe (never double-counts savings goals)
        val netWorth = totalWalletBalance + owedToMe - iOwe

        DompetUiState(
            isLoading = seeding,
            wallets = core.wallets,
            categories = core.categories,
            budgets = core.budgets,
            allTransactions = core.transactions,
            recentTransactions = core.recent,
            splitsByTransactionId = splitsByTxId,
            savingsGoals = ext.goals,
            recurringBills = ext.bills,
            upcomingBills = upcoming,
            debts = ext.debts,
            owedToMeTotal = owedToMe,
            iOweTotal = iOwe,
            netWorth = netWorth,
            quickPresets = ext.presets,
            categoryRules = ext.rules,
            allTags = tagSet.toList().sorted(),
            totalBalance = totalWalletBalance,
            currentMonthIncome = curIncome,
            currentMonthExpense = curExpense,
            currentBudgetProgressList = buildBudgetProgress(curExpenseByCategory),
            selectedMonthBudgetProgressList = buildBudgetProgress(selExpenseByCategory),
            selectedYear = selYear,
            selectedMonth = selMonth,
            selectedMonthIncome = selIncome,
            selectedMonthExpense = selExpense,
            selectedMonthPieSlices = slices,
            sixMonthBars = bars,
            aiSettings = settings,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DompetUiState()
    )

    fun previousMonth() {
        val (y, m) = selectedYearMonth.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            add(Calendar.MONTH, -1)
        }
        selectedYearMonth.value = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
        _monthlyInsightState.value = MonthlyInsightUiState.Idle
    }

    fun nextMonth() {
        val (y, m) = selectedYearMonth.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            add(Calendar.MONTH, 1)
        }
        selectedYearMonth.value = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
        _monthlyInsightState.value = MonthlyInsightUiState.Idle
    }

    fun saveTransaction(
        id: Long,
        type: TransactionType,
        amount: Long,
        categoryId: Long,
        walletId: Long,
        note: String,
        dateMillis: Long,
        tags: String = "",
        receiptPhotoPath: String? = null,
        splits: List<SplitAllocation> = emptyList()
    ) {
        viewModelScope.launch {
            try {
                repository.saveTransaction(
                    transaction = TransactionEntity(
                        id = id,
                        type = type,
                        amount = amount,
                        categoryId = categoryId,
                        walletId = walletId,
                        note = note.trim(),
                        dateMillis = dateMillis,
                        tags = tags.trim(),
                        receiptPhotoPath = receiptPhotoPath
                    ),
                    splits = splits
                )
                DompetGlanceWidget.refreshAll(appContext)
                val msg = if (id == 0L) "Transaksi disimpan" else "Transaksi diperbarui"
                _snackbarEvents.tryEmit(SnackbarEvent(msg))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(
                    SnackbarEvent(e.localizedMessage ?: "Gagal menyimpan transaksi.")
                )
            }
        }
    }

    fun logQuickPreset(preset: QuickPresetEntity) {
        viewModelScope.launch {
            try {
                val type = runCatching { TransactionType.valueOf(preset.type) }.getOrDefault(TransactionType.EXPENSE)
                repository.saveTransaction(
                    TransactionEntity(
                        type = type,
                        amount = preset.amount,
                        categoryId = preset.categoryId,
                        walletId = preset.walletId,
                        note = preset.note,
                        dateMillis = System.currentTimeMillis()
                    )
                )
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Tercatat: ${preset.label}"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal mencatat preset."))
            }
        }
    }

    fun saveQuickPreset(label: String, type: TransactionType, amount: Long, categoryId: Long, walletId: Long, note: String) {
        viewModelScope.launch {
            repository.saveQuickPreset(
                QuickPresetEntity(
                    label = label.trim(),
                    type = type.name,
                    amount = amount,
                    categoryId = categoryId,
                    walletId = walletId,
                    note = note.trim()
                )
            )
            _snackbarEvents.tryEmit(SnackbarEvent("Preset \"$label\" disematkan"))
        }
    }

    fun deleteQuickPreset(id: Long) {
        viewModelScope.launch {
            repository.deleteQuickPreset(id)
        }
    }

    fun deleteTransactionWithUndo(transactionId: Long) {
        viewModelScope.launch {
            try {
                val deleted = repository.deleteTransaction(transactionId)
                if (deleted != null) {
                    DompetGlanceWidget.refreshAll(appContext)
                    _snackbarEvents.tryEmit(
                        SnackbarEvent(
                            message = "Transaksi dihapus",
                            actionLabel = "Urungkan",
                            undoTransaction = deleted.first,
                            undoSplits = deleted.second
                        )
                    )
                }
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(
                    SnackbarEvent(e.localizedMessage ?: "Gagal menghapus transaksi.")
                )
            }
        }
    }

    fun undoDeleteTransaction(transaction: TransactionEntity, splits: List<TransactionSplitEntity> = emptyList()) {
        viewModelScope.launch {
            try {
                repository.restoreTransaction(transaction, splits)
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Transaksi dikembalikan"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(
                    SnackbarEvent(e.localizedMessage ?: "Gagal mengembalikan transaksi.")
                )
            }
        }
    }

    fun batchDeleteTransactions(ids: Set<Long>) {
        viewModelScope.launch {
            val count = repository.batchDeleteTransactions(ids)
            DompetGlanceWidget.refreshAll(appContext)
            _snackbarEvents.tryEmit(SnackbarEvent("$count transaksi dihapus"))
        }
    }

    fun batchMoveTransactions(ids: Set<Long>, newWalletId: Long?, newCategoryId: Long?) {
        viewModelScope.launch {
            val count = repository.batchMoveTransactions(ids, newWalletId, newCategoryId)
            DompetGlanceWidget.refreshAll(appContext)
            _snackbarEvents.tryEmit(SnackbarEvent("$count transaksi diperbarui"))
        }
    }

    fun transferBetweenWallets(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Long,
        note: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.transferBetweenWallets(fromWalletId, toWalletId, amount, note)
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(
                    SnackbarEvent("Transfer ${CurrencyFormatter.formatRupiah(amount)} berhasil")
                )
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Transfer gagal.")
            }
        }
    }

    fun adjustWalletBalance(walletId: Long, realBalance: Long) {
        viewModelScope.launch {
            try {
                repository.adjustWalletBalance(walletId, realBalance)
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Saldo dompet disesuaikan"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menyesuaikan saldo."))
            }
        }
    }

    fun saveWallet(id: Long, name: String, balance: Long, icon: String) {
        viewModelScope.launch {
            try {
                repository.saveWallet(
                    WalletEntity(id = id, name = name.trim(), balance = balance, icon = icon)
                )
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Dompet disimpan"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menyimpan dompet."))
            }
        }
    }

    fun deleteWallet(walletId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteWallet(walletId)
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Dompet dihapus"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menghapus dompet."))
            }
        }
    }

    fun upsertBudget(categoryId: Long, monthlyLimit: Long) {
        viewModelScope.launch {
            try {
                if (monthlyLimit <= 0L) {
                    repository.deleteBudget(categoryId)
                    _snackbarEvents.tryEmit(SnackbarEvent("Anggaran dihapus"))
                } else {
                    repository.upsertBudget(categoryId, monthlyLimit)
                    _snackbarEvents.tryEmit(SnackbarEvent("Anggaran bulanan diperbarui"))
                }
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menyimpan anggaran."))
            }
        }
    }

    fun addCustomCategory(
        name: String,
        type: String,
        icon: String = "lainnya",
        colorHex: String = "#64748B"
    ) {
        viewModelScope.launch {
            try {
                repository.addCustomCategory(name = name, type = type, icon = icon, colorHex = colorHex)
                _snackbarEvents.tryEmit(SnackbarEvent("Kategori \"$name\" ditambahkan"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menambah kategori."))
            }
        }
    }

    fun updateCategory(category: CategoryEntity) {
        viewModelScope.launch {
            try {
                repository.updateCategory(category)
                _snackbarEvents.tryEmit(SnackbarEvent("Kategori \"${category.name}\" diperbarui"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal memperbarui kategori."))
            }
        }
    }

    fun reorderCategories(ordered: List<CategoryEntity>) {
        viewModelScope.launch {
            runCatching { repository.reorderCategories(ordered) }
        }
    }

    fun deleteCategorySafely(categoryId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteCategorySafely(categoryId)
                _snackbarEvents.tryEmit(SnackbarEvent("Kategori dihapus"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menghapus kategori."))
            }
        }
    }

    // Category Rules
    fun saveCategoryRule(keyword: String, categoryId: Long) {
        viewModelScope.launch {
            try {
                repository.saveCategoryRule(keyword, categoryId)
                _snackbarEvents.tryEmit(SnackbarEvent("Aturan \"$keyword\" disimpan"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menyimpan aturan."))
            }
        }
    }

    fun deleteCategoryRule(id: Long) {
        viewModelScope.launch {
            repository.deleteCategoryRule(id)
        }
    }

    // Savings Goals
    fun saveSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            try {
                repository.saveSavingsGoal(goal)
                _snackbarEvents.tryEmit(SnackbarEvent("Target tabungan disimpan"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menyimpan target tabungan."))
            }
        }
    }

    fun deleteSavingsGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goalId)
            _snackbarEvents.tryEmit(SnackbarEvent("Target tabungan dihapus"))
        }
    }

    fun adjustSavingsGoal(goalId: Long, delta: Long) {
        if (delta == 0L) return
        viewModelScope.launch {
            try {
                repository.adjustSavingsGoal(goalId, delta)
                val label = if (delta >= 0) "Tabungan ditambah" else "Tabungan ditarik"
                _snackbarEvents.tryEmit(SnackbarEvent("$label ${CurrencyFormatter.formatRupiah(kotlin.math.abs(delta))}"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal memperbarui tabungan."))
            }
        }
    }

    // Recurring Bills
    fun saveRecurringBill(bill: RecurringBillEntity) {
        viewModelScope.launch {
            try {
                repository.saveRecurringBill(bill)
                DompetWorkScheduler.scheduleRecurringTasks(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Tagihan berulang disimpan"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menyimpan tagihan."))
            }
        }
    }

    fun deleteRecurringBill(billId: Long) {
        viewModelScope.launch {
            repository.deleteRecurringBill(billId)
            _snackbarEvents.tryEmit(SnackbarEvent("Tagihan dihapus"))
        }
    }

    fun payRecurringBillNow(billId: Long) {
        viewModelScope.launch {
            try {
                repository.payRecurringBillNow(billId)
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Tagihan dibayar & dicatat sebagai transaksi"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal membayar tagihan."))
            }
        }
    }

    // Debts
    fun saveDebt(debt: DebtEntity) {
        viewModelScope.launch {
            try {
                repository.saveDebt(debt)
                _snackbarEvents.tryEmit(SnackbarEvent("Catatan hutang/piutang disimpan"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menyimpan catatan."))
            }
        }
    }

    fun deleteDebt(debtId: Long) {
        viewModelScope.launch {
            repository.deleteDebt(debtId)
            _snackbarEvents.tryEmit(SnackbarEvent("Catatan dihapus"))
        }
    }

    fun recordDebtPayment(debtId: Long, paymentAmount: Long) {
        viewModelScope.launch {
            try {
                repository.recordDebtPayment(debtId, paymentAmount)
                _snackbarEvents.tryEmit(SnackbarEvent("Pembayaran ${CurrencyFormatter.formatRupiah(paymentAmount)} dicatat"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal mencatat pembayaran."))
            }
        }
    }

    // AI: Smart Entry
    fun parseSmartEntry(sentence: String) {
        val state = uiState.value
        if (state.aiSettings.apiKey.isBlank()) {
            _smartEntryState.value = SmartEntryUiState.Error("Atur API key di Pengaturan")
            return
        }
        if (!state.aiSettings.aiEnabled) {
            _smartEntryState.value = SmartEntryUiState.Error(
                "Asisten AI sedang nonaktif. Aktifkan di Pengaturan."
            )
            return
        }
        if (sentence.isBlank()) {
            _smartEntryState.value = SmartEntryUiState.Error(
                "Masukkan kalimat transaksi terlebih dahulu."
            )
            return
        }

        viewModelScope.launch {
            _smartEntryState.value = SmartEntryUiState.Loading
            val result = aiRepository.smartParseTransaction(
                sentence = sentence.trim(),
                categories = state.categories,
                apiKey = state.aiSettings.apiKey
            )
            _smartEntryState.value = result.fold(
                onSuccess = { draft -> SmartEntryUiState.Confirmation(draft) },
                onFailure = { err ->
                    SmartEntryUiState.Error(err.message ?: "Gagal memproses Input Cerdas AI.")
                }
            )
        }
    }

    fun clearSmartEntry() {
        _smartEntryState.value = SmartEntryUiState.Idle
    }

    // AI: Receipt Scan (in-memory only, compressed <= 1024px, never stored)
    fun scanReceiptUri(tempUri: Uri, onTempCleanup: () -> Unit) {
        val state = uiState.value
        if (state.aiSettings.apiKey.isBlank()) {
            onTempCleanup()
            _receiptScanState.value = ReceiptScanUiState.Error("Atur API key di Pengaturan")
            return
        }
        if (!state.aiSettings.aiEnabled) {
            onTempCleanup()
            _receiptScanState.value = ReceiptScanUiState.Error(
                "Asisten AI nonaktif. Aktifkan di Pengaturan atau isi manual."
            )
            return
        }

        viewModelScope.launch {
            _receiptScanState.value = ReceiptScanUiState.Loading
            val jpegBytes = withContext(Dispatchers.IO) {
                try {
                    ImageCompressionHelper.compressUriToJpegBytesInMemory(
                        context = appContext,
                        uri = tempUri,
                        maxDim = 1024,
                        quality = 80
                    )
                } finally {
                    onTempCleanup()
                }
            }

            if (jpegBytes == null || jpegBytes.isEmpty()) {
                _receiptScanState.value = ReceiptScanUiState.Error("Tidak terbaca, isi manual")
                return@launch
            }

            val result = aiRepository.scanReceipt(
                jpegBytes = jpegBytes,
                categories = state.categories,
                apiKey = state.aiSettings.apiKey
            )
            _receiptScanState.value = result.fold(
                onSuccess = { draft -> ReceiptScanUiState.Confirmation(draft) },
                onFailure = { err ->
                    ReceiptScanUiState.Error(err.message ?: "Tidak terbaca, isi manual")
                }
            )
        }
    }

    fun clearReceiptScan() {
        _receiptScanState.value = ReceiptScanUiState.Idle
    }

    // Local auto-category rules run FIRST offline before any AI call!
    fun requestCategorySuggestion(note: String, type: TransactionType) {
        suggestionJob?.cancel()
        val state = uiState.value
        val lowerNote = note.trim().lowercase()
        if (lowerNote.length < 2) {
            _categorySuggestionState.value = CategorySuggestionState.Idle
            return
        }

        // 1. Offline local rule check first
        val matchingRule = state.categoryRules.firstOrNull { rule ->
            lowerNote.contains(rule.keyword.lowercase())
        }
        if (matchingRule != null) {
            val matchedCat = state.categories.firstOrNull {
                it.id == matchingRule.categoryId && it.supports(type)
            }
            if (matchedCat != null) {
                _categorySuggestionState.value = CategorySuggestionState.Suggested(
                    category = matchedCat,
                    fromLocalRule = true
                )
                return
            }
        }

        // 2. Fall back to Gemini AI only if enabled and no local rule matched
        if (!state.aiSettings.aiEnabled || state.aiSettings.apiKey.isBlank() || lowerNote.length < 3) {
            _categorySuggestionState.value = CategorySuggestionState.Idle
            return
        }

        suggestionJob = viewModelScope.launch {
            delay(750L)
            _categorySuggestionState.value = CategorySuggestionState.Loading
            val result = aiRepository.suggestCategory(
                note = note.trim(),
                type = type,
                categories = state.categories,
                apiKey = state.aiSettings.apiKey
            )
            _categorySuggestionState.value = result.fold(
                onSuccess = { cat -> CategorySuggestionState.Suggested(cat, fromLocalRule = false) },
                onFailure = { CategorySuggestionState.Idle }
            )
        }
    }

    fun clearCategorySuggestion() {
        suggestionJob?.cancel()
        _categorySuggestionState.value = CategorySuggestionState.Idle
    }

    fun analyzeSelectedMonth() {
        val state = uiState.value
        val monthLabel = CurrencyFormatter.formatPeriodRangeLabel(
            state.selectedYear,
            state.selectedMonth,
            state.aiSettings.monthStartDay
        )
        if (state.aiSettings.apiKey.isBlank()) {
            _monthlyInsightState.value = MonthlyInsightUiState.Error("Atur API key di Pengaturan")
            return
        }
        if (!state.aiSettings.aiEnabled) {
            _monthlyInsightState.value = MonthlyInsightUiState.Error(
                "Asisten AI sedang nonaktif. Aktifkan di Pengaturan untuk melihat analisis."
            )
            return
        }

        viewModelScope.launch {
            _monthlyInsightState.value = MonthlyInsightUiState.Loading
            val categoryTotals = state.selectedMonthPieSlices.map { it.category.name to it.amount }
            val result = aiRepository.generateMonthlyInsight(
                monthLabel = monthLabel,
                totalIncome = state.selectedMonthIncome,
                totalExpense = state.selectedMonthExpense,
                categoryTotals = categoryTotals,
                apiKey = state.aiSettings.apiKey
            )
            _monthlyInsightState.value = result.fold(
                onSuccess = { tips -> MonthlyInsightUiState.Success(monthLabel, tips) },
                onFailure = { err ->
                    MonthlyInsightUiState.Error(err.message ?: "Gagal menganalisis bulan ini.")
                }
            )
        }
    }

    // AI: Tanya AI Finance Chat (aggregated data ONLY, never raw notes)
    fun askTanyaAi(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return

        val state = uiState.value
        val userMsg = TanyaAiMessage(id = System.nanoTime(), isUser = true, text = trimmed)
        _tanyaAiMessages.value = _tanyaAiMessages.value + userMsg

        if (state.aiSettings.apiKey.isBlank()) {
            _tanyaAiMessages.value = _tanyaAiMessages.value + TanyaAiMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Atur API key di Pengaturan",
                isError = true
            )
            return
        }
        if (!state.aiSettings.aiEnabled) {
            _tanyaAiMessages.value = _tanyaAiMessages.value + TanyaAiMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Asisten AI sedang nonaktif. Aktifkan di Pengaturan untuk bertanya.",
                isError = true
            )
            return
        }

        viewModelScope.launch {
            _tanyaAiLoading.value = true
            val aggregatedContext = buildAggregatedContextForAi(state)
            val result = aiRepository.askAboutFinances(
                question = trimmed,
                aggregatedContext = aggregatedContext,
                apiKey = state.aiSettings.apiKey
            )
            _tanyaAiLoading.value = false
            val reply = result.fold(
                onSuccess = { answer ->
                    TanyaAiMessage(id = System.nanoTime(), isUser = false, text = answer)
                },
                onFailure = { err ->
                    TanyaAiMessage(
                        id = System.nanoTime(),
                        isUser = false,
                        text = err.message ?: "Gagal terhubung ke AI. Aplikasi tetap berfungsi penuh offline.",
                        isError = true
                    )
                }
            )
            _tanyaAiMessages.value = _tanyaAiMessages.value + reply
        }
    }

    private fun buildAggregatedContextForAi(state: DompetUiState): String {
        val categoryMap = state.categories.associateBy { it.id }
        val sb = StringBuilder()

        val startDay = state.aiSettings.monthStartDay
        // Monthly totals per category for last 3 months (NO raw notes)
        sb.appendLine("RINGKASAN PER BULAN (Total Agregat Saja, Tanpa Catatan):")
        val (baseYear, baseMonth) = CurrencyFormatter.activeYearMonthForDay(startDay)
        for (offset in 0..2) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, baseYear)
                set(Calendar.MONTH, baseMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val (start, end) = CurrencyFormatter.monthRangeMillis(y, m, startDay)
            val label = CurrencyFormatter.formatPeriodRangeLabel(y, m, startDay)
            var inc = 0L
            var exp = 0L
            val byCat = mutableMapOf<String, Long>()
            state.allTransactions.filter { it.dateMillis in start until end }.forEach { tx ->
                if (tx.type == TransactionType.INCOME) {
                    inc += tx.amount
                } else {
                    exp += tx.amount
                    val catName = categoryMap[tx.categoryId]?.name ?: "Lainnya"
                    byCat[catName] = (byCat[catName] ?: 0L) + tx.amount
                }
            }
            val catDetail = byCat.entries.joinToString(", ") {
                "${it.key}: ${CurrencyFormatter.formatRupiah(it.value)}"
            }.ifEmpty { "-" }
            sb.appendLine(
                "- $label -> Pemasukan: ${CurrencyFormatter.formatRupiah(inc)}, Pengeluaran: ${CurrencyFormatter.formatRupiah(exp)}, Kategori: [$catDetail]"
            )
        }

        sb.appendLine("\nANGGARAN BULAN INI:")
        if (state.currentBudgetProgressList.isEmpty()) {
            sb.appendLine("- Belum ada anggaran")
        } else {
            state.currentBudgetProgressList.forEach { b ->
                sb.appendLine(
                    "- ${b.category.name}: terpakai ${CurrencyFormatter.formatRupiah(b.spent)} dari batas ${CurrencyFormatter.formatRupiah(b.monthlyLimit)} (${b.percent}%)"
                )
            }
        }

        sb.appendLine("\nTARGET TABUNGAN:")
        if (state.savingsGoals.isEmpty()) {
            sb.appendLine("- Belum ada target tabungan")
        } else {
            state.savingsGoals.forEach { g ->
                sb.appendLine(
                    "- ${g.name}: terkumpul ${CurrencyFormatter.formatRupiah(g.savedAmount)} dari target ${CurrencyFormatter.formatRupiah(g.targetAmount)}"
                )
            }
        }
        return sb.toString()
    }

    // Onboarding & Data Management
    fun completeOnboarding(
        walletName: String,
        walletIcon: String,
        openingBalance: Long,
        aiEnabled: Boolean,
        apiKey: String
    ) {
        viewModelScope.launch {
            try {
                if (walletName.isNotBlank()) {
                    repository.saveWallet(
                        WalletEntity(
                            name = walletName.trim(),
                            balance = openingBalance.coerceAtLeast(0L),
                            icon = walletIcon
                        )
                    )
                }
                repository.setAiEnabled(aiEnabled)
                if (apiKey.isNotBlank()) {
                    repository.setGeminiApiKey(apiKey)
                }
                repository.setCompletedOnboarding(true)
                DompetGlanceWidget.refreshAll(appContext)
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menyelesaikan pengaturan awal."))
            }
        }
    }

    fun deleteSectionData(section: DataSection) {
        viewModelScope.launch {
            try {
                repository.deleteSectionData(section, appContext)
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Data ${section.label} berhasil dihapus"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menghapus data."))
            }
        }
    }

    fun deleteAllUserData() {
        viewModelScope.launch {
            try {
                repository.deleteAllUserData(appContext)
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(SnackbarEvent("Semua data telah dihapus"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal menghapus semua data."))
            }
        }
    }

    // Settings & Theme Customization actions
    fun setAiEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAiEnabled(enabled) }
    }

    fun saveGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            repository.setGeminiApiKey(apiKey)
            _snackbarEvents.tryEmit(SnackbarEvent("API Key Gemini disimpan ke perangkat"))
        }
    }

    fun clearGeminiApiKey() {
        viewModelScope.launch {
            repository.clearGeminiApiKey()
            _snackbarEvents.tryEmit(SnackbarEvent("API Key dihapus"))
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAppLockEnabled(enabled) }
    }

    fun setHideBalanceOnHome(hide: Boolean) {
        viewModelScope.launch { repository.setHideBalanceOnHome(hide) }
    }

    fun setBlockScreenshots(block: Boolean) {
        viewModelScope.launch { repository.setBlockScreenshots(block) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAccentColorKey(key: String) {
        viewModelScope.launch { repository.setAccentColorKey(key) }
    }

    fun setCustomAccentHex(hex: String) {
        viewModelScope.launch { repository.setCustomAccentHex(hex) }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColorEnabled(enabled) }
    }

    fun setFontSizeScale(scaleKey: String) {
        viewModelScope.launch { repository.setFontSizeScale(scaleKey) }
    }

    fun setCornerRoundness(roundnessKey: String) {
        viewModelScope.launch { repository.setCornerRoundness(roundnessKey) }
    }

    fun setCardDensity(densityKey: String) {
        viewModelScope.launch { repository.setCardDensity(densityKey) }
    }

    fun setCurrencyFormatKey(formatKey: String) {
        viewModelScope.launch {
            CurrencyFormatter.setActiveFormatKey(formatKey)
            repository.setCurrencyFormatKey(formatKey)
            DompetGlanceWidget.refreshAll(appContext)
        }
    }

    fun setFirstDayOfWeek(dayOfWeek: Int) {
        viewModelScope.launch { repository.setFirstDayOfWeek(dayOfWeek) }
    }

    fun setMonthStartDay(day: Int) {
        viewModelScope.launch {
            repository.setMonthStartDay(day)
            selectedYearMonth.value = CurrencyFormatter.activeYearMonthForDay(day)
            _monthlyInsightState.value = MonthlyInsightUiState.Idle
        }
    }

    fun setHomeLayoutConfig(config: String) {
        viewModelScope.launch { repository.setHomeLayoutConfig(config) }
    }

    fun setDailyNudge(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setDailyNudge(enabled, hour, minute)
            DompetWorkScheduler.scheduleDailyNudge(appContext, enabled, hour, minute)
            val msg = if (enabled) {
                "Pengingat harian aktif pukul ${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
            } else {
                "Pengingat harian dinonaktifkan"
            }
            _snackbarEvents.tryEmit(SnackbarEvent(msg))
        }
    }

    // Backups
    suspend fun exportCsvContent(): String = repository.exportCsv()

    fun performAutoBackupNow() {
        viewModelScope.launch {
            try {
                val path = withContext(Dispatchers.IO) {
                    val csv = repository.exportCsv()
                    MediaStoreBackupHelper.saveBackupAndPrune(appContext, csv)
                }
                repository.setLastBackupMillis(System.currentTimeMillis())
                _snackbarEvents.tryEmit(SnackbarEvent("Cadangan tersimpan di $path"))
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.localizedMessage ?: "Gagal mencadangkan ke Download."))
            }
        }
    }

    fun previewCsv(csvContent: String, customDatePattern: String?): Result<ParsedCsvData> {
        return runCatching { repository.previewCsv(csvContent, customDatePattern) }
    }

    fun notifyCsvExportResult(success: Boolean, error: String? = null) {
        val msg = if (success) "Cadangan CSV berhasil disimpan" else error ?: "Gagal mengekspor CSV"
        _snackbarEvents.tryEmit(SnackbarEvent(msg))
    }

    fun importCsvContent(csvContent: String, customDatePattern: String? = null) {
        viewModelScope.launch {
            try {
                val summary = repository.importCsv(csvContent, customDatePattern)
                DompetGlanceWidget.refreshAll(appContext)
                _snackbarEvents.tryEmit(
                    SnackbarEvent(
                        "Berhasil memulihkan ${summary.transactionCount} transaksi & ${summary.walletCount} dompet"
                    )
                )
            } catch (e: Exception) {
                _snackbarEvents.tryEmit(SnackbarEvent(e.message ?: "Gagal mengimpor file CSV."))
            }
        }
    }

    fun colorForCategory(name: String) = CategoryIconMapper.colorForCategory(name)

    private data class CoreDataBundle(
        val wallets: List<WalletEntity>,
        val categories: List<CategoryEntity>,
        val budgets: List<BudgetEntity>,
        val transactions: List<TransactionEntity>,
        val recent: List<TransactionEntity>
    )

    private data class ExtendedDataBundle(
        val splits: List<TransactionSplitEntity>,
        val goals: List<SavingsGoalEntity>,
        val bills: List<RecurringBillEntity>,
        val debts: List<DebtEntity>,
        val presets: List<QuickPresetEntity>,
        val rules: List<CategoryRuleEntity>
    )
}
