package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.components.AppearanceCustomizationSheet
import com.example.ui.components.CategoryManagerSheet
import com.example.ui.components.CategoryRulesSheet
import com.example.ui.components.CsvImportPreviewDialog
import com.example.ui.components.DebtsSheet
import com.example.ui.components.DeleteAllDataDialog
import com.example.ui.components.DeleteSectionDataDialog
import com.example.ui.components.RecurringBillsSheet
import com.example.ui.components.SavingsGoalsSheet
import com.example.ui.components.TransactionSheet
import com.example.ui.components.WalletTransferSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TanyaAiScreen
import com.example.ui.theme.DompetKuTheme
import com.example.widget.DompetGlanceWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ROUTE_HOME = "home"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_STATS = "stats"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_TANYA_AI = "tanya_ai"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavDestinationItem(ROUTE_HOME, "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestinationItem(ROUTE_HISTORY, "Riwayat", Icons.Rounded.History, Icons.Outlined.History),
    NavDestinationItem(ROUTE_STATS, "Statistik", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    NavDestinationItem(ROUTE_SETTINGS, "Pengaturan", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

class MainActivity : FragmentActivity() {

    private var pendingQuickTxType by mutableStateOf<TransactionType?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingQuickTxType = extractQuickTxType(intent)
        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.aiSettings.blockScreenshots) {
                if (uiState.aiSettings.blockScreenshots) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            DompetKuTheme(settings = uiState.aiSettings) {
                DompetKuApp(
                    viewModel = viewModel,
                    activity = this,
                    quickLaunchTxType = pendingQuickTxType,
                    onConsumeQuickLaunchTxType = { pendingQuickTxType = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractQuickTxType(intent)?.let { pendingQuickTxType = it }
    }

    private fun extractQuickTxType(intent: Intent?): TransactionType? {
        val raw = intent?.getStringExtra(DompetGlanceWidget.EXTRA_QUICK_TX_TYPE) ?: return null
        intent.removeExtra(DompetGlanceWidget.EXTRA_QUICK_TX_TYPE)
        return runCatching { TransactionType.valueOf(raw) }.getOrNull()
    }
}

@Composable
fun DompetKuApp(
    viewModel: MainViewModel = viewModel(),
    activity: FragmentActivity? = null,
    quickLaunchTxType: TransactionType? = null,
    onConsumeQuickLaunchTxType: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val smartEntryState by viewModel.smartEntryState.collectAsStateWithLifecycle()
    val receiptScanState by viewModel.receiptScanState.collectAsStateWithLifecycle()
    val categorySuggestionState by viewModel.categorySuggestionState.collectAsStateWithLifecycle()
    val monthlyInsightState by viewModel.monthlyInsightState.collectAsStateWithLifecycle()
    val tanyaAiMessages by viewModel.tanyaAiMessages.collectAsStateWithLifecycle()
    val tanyaAiLoading by viewModel.tanyaAiLoading.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var quickSheetType by remember { mutableStateOf<TransactionType?>(null) }
    var showWalletSheet by remember { mutableStateOf(false) }
    var walletSheetInitialTab by remember { mutableIntStateOf(0) }
    var statsInitialTab by remember { mutableIntStateOf(0) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showCategoryManagerSheet by remember { mutableStateOf(false) }
    var showDeleteSectionDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showSavingsGoalsSheet by remember { mutableStateOf(false) }
    var showRecurringBillsSheet by remember { mutableStateOf(false) }
    var showDebtsSheet by remember { mutableStateOf(false) }
    var showCategoryRulesSheet by remember { mutableStateOf(false) }
    var pendingImportCsvContent by remember { mutableStateOf<String?>(null) }

    // Biometric App Lock state
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val canAuthenticateOnDevice = remember(context) {
        BiometricManager.from(context).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }
    var isAppUnlocked by remember { mutableStateOf(false) }
    var biometricPromptAttempted by remember { mutableStateOf(false) }

    fun launchBiometricPrompt() {
        val hostActivity = activity ?: return
        if (!canAuthenticateOnDevice) {
            isAppUnlocked = true
            return
        }
        val executor = ContextCompat.getMainExecutor(hostActivity)
        val prompt = BiometricPrompt(
            hostActivity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isAppUnlocked = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS ||
                        errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT ||
                        errorCode == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL
                    ) {
                        isAppUnlocked = true
                    }
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka Kunci DompetKu")
            .setSubtitle("Gunakan sidik jari atau kunci perangkat")
            .setAllowedAuthenticators(authenticators)
            .build()
        runCatching { prompt.authenticate(promptInfo) }.onFailure { isAppUnlocked = true }
    }

    LaunchedEffect(uiState.isLoading, uiState.aiSettings.appLockEnabled, canAuthenticateOnDevice) {
        if (!uiState.isLoading) {
            if (!uiState.aiSettings.appLockEnabled || !canAuthenticateOnDevice) {
                isAppUnlocked = true
            } else if (!isAppUnlocked && !biometricPromptAttempted) {
                biometricPromptAttempted = true
                launchBiometricPrompt()
            }
        }
    }

    // Handle Home Screen Glance Widget quick launch
    LaunchedEffect(quickLaunchTxType) {
        if (quickLaunchTxType != null) {
            editingTransaction = null
            quickSheetType = quickLaunchTxType
            viewModel.clearSmartEntry()
            viewModel.clearReceiptScan()
            viewModel.clearCategorySuggestion()
            showTransactionSheet = true
            onConsumeQuickLaunchTxType()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = if (event.undoTransaction != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.undoTransaction != null) {
                viewModel.undoDeleteTransaction(event.undoTransaction, event.undoSplits)
            }
        }
    }

    // System File Picker for CSV Export (CreateDocument)
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val csv = viewModel.exportCsvContent()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Tidak dapat menulis ke file tujuan.")
                    }
                    viewModel.notifyCsvExportResult(success = true)
                } catch (e: Exception) {
                    viewModel.notifyCsvExportResult(success = false, error = e.localizedMessage)
                }
            }
        }
    }

    // System File Picker for CSV Restore (OpenDocument -> opens preview dialog first)
    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: ""
                    }
                    if (content.isBlank()) {
                        viewModel.notifyCsvExportResult(
                            success = false,
                            error = "File CSV kosong."
                        )
                    } else {
                        pendingImportCsvContent = content
                    }
                } catch (e: Exception) {
                    viewModel.notifyCsvExportResult(
                        success = false,
                        error = e.localizedMessage ?: "Gagal membaca file CSV."
                    )
                }
            }
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openNewTransaction(type: TransactionType? = null) {
        editingTransaction = null
        quickSheetType = type
        viewModel.clearSmartEntry()
        viewModel.clearReceiptScan()
        viewModel.clearCategorySuggestion()
        showTransactionSheet = true
    }

    val needsLockOverlay = !uiState.isLoading && uiState.aiSettings.appLockEnabled && canAuthenticateOnDevice && !isAppUnlocked
    val needsOnboarding = !uiState.isLoading && !uiState.aiSettings.hasCompletedOnboarding

    Box(modifier = Modifier.fillMaxSize()) {
        if (needsLockOverlay) {
            AppLockScreen(
                onUnlockClick = { launchBiometricPrompt() }
            )
        } else if (needsOnboarding) {
            OnboardingScreen(
                settings = uiState.aiSettings,
                onSelectThemeMode = viewModel::setThemeMode,
                onSelectAccentColor = viewModel::setAccentColorKey,
                onFinishOnboarding = viewModel::completeOnboarding
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp
                val isTanyaAiRoute = currentRoute == ROUTE_TANYA_AI

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        if (!isTanyaAiRoute) {
                            FloatingActionButton(
                                onClick = { openNewTransaction(null) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_transaction")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Catat transaksi baru"
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useNavRail && !isTanyaAiRoute) {
                            NavigationBar {
                                navItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (item.route == ROUTE_STATS) statsInitialTab = 0
                                            navigateTo(item.route)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag("nav_${item.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail && !isTanyaAiRoute) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                navItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            if (item.route == ROUTE_STATS) statsInitialTab = 0
                                            navigateTo(item.route)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag("rail_${item.route}")
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    uiState = uiState,
                                    onOpenAddTransaction = { openNewTransaction(null) },
                                    onEditTransaction = { tx ->
                                        editingTransaction = tx
                                        quickSheetType = null
                                        viewModel.clearSmartEntry()
                                        viewModel.clearReceiptScan()
                                        viewModel.clearCategorySuggestion()
                                        showTransactionSheet = true
                                    },
                                    onOpenWallets = { tab ->
                                        walletSheetInitialTab = tab
                                        showWalletSheet = true
                                    },
                                    onOpenSavingsGoals = { showSavingsGoalsSheet = true },
                                    onOpenRecurringBills = { showRecurringBillsSheet = true },
                                    onOpenDebts = { showDebtsSheet = true },
                                    onOpenTanyaAi = { navController.navigate(ROUTE_TANYA_AI) },
                                    onPayBillNow = viewModel::payRecurringBillNow,
                                    onToggleHideBalance = viewModel::setHideBalanceOnHome,
                                    onNavigateToHistory = { navigateTo(ROUTE_HISTORY) },
                                    onNavigateToBudgets = {
                                        statsInitialTab = 1
                                        navigateTo(ROUTE_STATS)
                                    }
                                )
                            }

                            composable(ROUTE_HISTORY) {
                                HistoryScreen(
                                    uiState = uiState,
                                    onPreviousMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onOpenAddTransaction = { openNewTransaction(null) },
                                    onEditTransaction = { tx ->
                                        editingTransaction = tx
                                        quickSheetType = null
                                        viewModel.clearSmartEntry()
                                        viewModel.clearReceiptScan()
                                        viewModel.clearCategorySuggestion()
                                        showTransactionSheet = true
                                    },
                                    onDeleteWithUndo = viewModel::deleteTransactionWithUndo,
                                    onBatchDelete = viewModel::batchDeleteTransactions,
                                    onBatchMove = viewModel::batchMoveTransactions
                                )
                            }

                            composable(ROUTE_STATS) {
                                StatsScreen(
                                    uiState = uiState,
                                    monthlyInsightState = monthlyInsightState,
                                    initialTab = statsInitialTab,
                                    onPreviousMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onAnalyzeMonth = viewModel::analyzeSelectedMonth,
                                    onOpenTanyaAi = { navController.navigate(ROUTE_TANYA_AI) },
                                    onOpenAddTransaction = { openNewTransaction(null) },
                                    onOpenSettings = { navigateTo(ROUTE_SETTINGS) },
                                    onUpsertBudget = viewModel::upsertBudget
                                )
                            }

                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    uiState = uiState,
                                    onToggleAi = viewModel::setAiEnabled,
                                    onSaveApiKey = viewModel::saveGeminiApiKey,
                                    onClearApiKey = viewModel::clearGeminiApiKey,
                                    onToggleAppLock = viewModel::setAppLockEnabled,
                                    onToggleHideBalance = viewModel::setHideBalanceOnHome,
                                    onToggleBlockScreenshots = viewModel::setBlockScreenshots,
                                    onSetDailyNudge = viewModel::setDailyNudge,
                                    onBackupNowToDownloads = viewModel::performAutoBackupNow,
                                    onExportCsv = {
                                        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                        exportCsvLauncher.launch("dompetku_backup_$stamp.csv")
                                    },
                                    onImportCsv = {
                                        importCsvLauncher.launch(
                                            arrayOf("text/csv", "text/comma-separated-values", "application/csv", "*/*")
                                        )
                                    },
                                    onOpenAppearance = { showAppearanceSheet = true },
                                    onOpenWallets = {
                                        walletSheetInitialTab = 1
                                        showWalletSheet = true
                                    },
                                    onOpenCategoryManager = { showCategoryManagerSheet = true },
                                    onOpenCategoryRules = { showCategoryRulesSheet = true },
                                    onOpenRecurringBills = { showRecurringBillsSheet = true },
                                    onOpenTanyaAi = { navController.navigate(ROUTE_TANYA_AI) },
                                    onOpenDeleteSectionData = { showDeleteSectionDialog = true },
                                    onOpenDeleteAllData = { showDeleteAllDialog = true }
                                )
                            }

                            composable(ROUTE_TANYA_AI) {
                                TanyaAiScreen(
                                    messages = tanyaAiMessages,
                                    isLoading = tanyaAiLoading,
                                    aiEnabled = uiState.aiSettings.aiEnabled,
                                    hasApiKey = uiState.aiSettings.apiKey.isNotBlank(),
                                    onAskQuestion = viewModel::askTanyaAi,
                                    onOpenSettings = { navigateTo(ROUTE_SETTINGS) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTransactionSheet) {
        val txSplits = editingTransaction?.let { uiState.splitsByTransactionId[it.id] }.orEmpty()
        TransactionSheet(
            editingTransaction = editingTransaction,
            initialQuickType = quickSheetType,
            existingSplits = txSplits,
            categories = uiState.categories,
            wallets = uiState.wallets,
            quickPresets = uiState.quickPresets,
            allTags = uiState.allTags,
            aiEnabled = uiState.aiSettings.aiEnabled,
            hasApiKey = uiState.aiSettings.apiKey.isNotBlank(),
            smartEntryState = smartEntryState,
            receiptScanState = receiptScanState,
            categorySuggestionState = categorySuggestionState,
            onSmartParse = viewModel::parseSmartEntry,
            onClearSmartEntry = viewModel::clearSmartEntry,
            onScanReceiptUri = viewModel::scanReceiptUri,
            onClearReceiptScan = viewModel::clearReceiptScan,
            onNoteChangedForSuggestion = viewModel::requestCategorySuggestion,
            onLogQuickPreset = { preset ->
                viewModel.logQuickPreset(preset)
                showTransactionSheet = false
            },
            onPinPreset = viewModel::saveQuickPreset,
            onSave = viewModel::saveTransaction,
            onDelete = if (editingTransaction != null) {
                { id -> viewModel.deleteTransactionWithUndo(id) }
            } else {
                null
            },
            onOpenSettings = { navigateTo(ROUTE_SETTINGS) },
            onDismiss = {
                showTransactionSheet = false
                editingTransaction = null
                quickSheetType = null
            }
        )
    }

    if (showWalletSheet) {
        WalletTransferSheet(
            wallets = uiState.wallets,
            initialTab = walletSheetInitialTab,
            onTransfer = viewModel::transferBetweenWallets,
            onAdjustBalance = viewModel::adjustWalletBalance,
            onSaveWallet = viewModel::saveWallet,
            onDeleteWallet = viewModel::deleteWallet,
            onDismiss = { showWalletSheet = false }
        )
    }

    if (showAppearanceSheet) {
        AppearanceCustomizationSheet(
            settings = uiState.aiSettings,
            onSelectThemeMode = viewModel::setThemeMode,
            onSelectAccentColor = viewModel::setAccentColorKey,
            onSelectCustomAccentHex = viewModel::setCustomAccentHex,
            onToggleDynamicColor = viewModel::setDynamicColorEnabled,
            onSelectFontSize = viewModel::setFontSizeScale,
            onSelectCornerRoundness = viewModel::setCornerRoundness,
            onSelectCardDensity = viewModel::setCardDensity,
            onSelectCurrencyFormat = viewModel::setCurrencyFormatKey,
            onSelectFirstDayOfWeek = viewModel::setFirstDayOfWeek,
            onSelectMonthStartDay = viewModel::setMonthStartDay,
            onUpdateHomeLayout = viewModel::setHomeLayoutConfig,
            onDismiss = { showAppearanceSheet = false }
        )
    }

    if (showCategoryManagerSheet) {
        CategoryManagerSheet(
            categories = uiState.categories,
            onAddCategory = viewModel::addCustomCategory,
            onUpdateCategory = viewModel::updateCategory,
            onReorderCategories = viewModel::reorderCategories,
            onDeleteCategory = viewModel::deleteCategorySafely,
            onDismiss = { showCategoryManagerSheet = false }
        )
    }

    if (showDeleteSectionDialog) {
        DeleteSectionDataDialog(
            txCount = uiState.allTransactions.size,
            budgetCount = uiState.budgets.size,
            goalCount = uiState.savingsGoals.size,
            debtCount = uiState.debts.size,
            billCount = uiState.recurringBills.size,
            onDeleteSection = viewModel::deleteSectionData,
            onDismiss = { showDeleteSectionDialog = false }
        )
    }

    if (showDeleteAllDialog) {
        DeleteAllDataDialog(
            onConfirmDeleteAll = viewModel::deleteAllUserData,
            onDismiss = { showDeleteAllDialog = false }
        )
    }

    if (showSavingsGoalsSheet) {
        SavingsGoalsSheet(
            goals = uiState.savingsGoals,
            onSaveGoal = viewModel::saveSavingsGoal,
            onDeleteGoal = viewModel::deleteSavingsGoal,
            onAdjustGoal = viewModel::adjustSavingsGoal,
            onDismiss = { showSavingsGoalsSheet = false }
        )
    }

    if (showRecurringBillsSheet) {
        RecurringBillsSheet(
            bills = uiState.recurringBills,
            categories = uiState.categories,
            wallets = uiState.wallets,
            onSaveBill = viewModel::saveRecurringBill,
            onDeleteBill = viewModel::deleteRecurringBill,
            onPayNow = viewModel::payRecurringBillNow,
            onDismiss = { showRecurringBillsSheet = false }
        )
    }

    if (showDebtsSheet) {
        DebtsSheet(
            debts = uiState.debts,
            onSaveDebt = viewModel::saveDebt,
            onDeleteDebt = viewModel::deleteDebt,
            onRecordPayment = viewModel::recordDebtPayment,
            onDismiss = { showDebtsSheet = false }
        )
    }

    if (showCategoryRulesSheet) {
        CategoryRulesSheet(
            rules = uiState.categoryRules,
            categories = uiState.categories,
            onAddRule = viewModel::saveCategoryRule,
            onDeleteRule = viewModel::deleteCategoryRule,
            onDismiss = { showCategoryRulesSheet = false }
        )
    }

    val pendingCsv = pendingImportCsvContent
    if (pendingCsv != null) {
        CsvImportPreviewDialog(
            csvContent = pendingCsv,
            onPreviewParse = viewModel::previewCsv,
            onConfirmImport = viewModel::importCsvContent,
            onDismiss = { pendingImportCsvContent = null }
        )
    }
}

@Composable
private fun AppLockScreen(
    onUnlockClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Terkunci",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "DompetKu Terkunci",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Verifikasi biometrik atau kunci layar perangkat untuk melihat catatan keuangan Anda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onUnlockClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("unlock_app_btn")
                ) {
                    Text("Buka Kunci")
                }
            }
        }
    }
}
