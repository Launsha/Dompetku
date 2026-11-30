package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.QuickPresetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionSplitEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.entity.WalletEntity
import com.example.data.repository.SplitAllocation
import com.example.ui.CategorySuggestionState
import com.example.ui.ReceiptScanUiState
import com.example.ui.SmartEntryUiState
import com.example.ui.theme.LocalDompetColors
import com.example.util.CategoryIconMapper
import com.example.util.CurrencyFormatter
import com.example.util.ImageCompressionHelper
import com.example.util.IndonesianAmountParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

private data class SplitRowDraft(
    val categoryId: Long,
    val amountText: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionSheet(
    editingTransaction: TransactionEntity?,
    initialQuickType: TransactionType? = null,
    existingSplits: List<TransactionSplitEntity> = emptyList(),
    categories: List<CategoryEntity>,
    wallets: List<WalletEntity>,
    quickPresets: List<QuickPresetEntity>,
    allTags: List<String>,
    aiEnabled: Boolean,
    hasApiKey: Boolean,
    smartEntryState: SmartEntryUiState,
    receiptScanState: ReceiptScanUiState,
    categorySuggestionState: CategorySuggestionState,
    onSmartParse: (String) -> Unit,
    onClearSmartEntry: () -> Unit,
    onScanReceiptUri: (Uri, () -> Unit) -> Unit,
    onClearReceiptScan: () -> Unit,
    onNoteChangedForSuggestion: (String, TransactionType) -> Unit,
    onLogQuickPreset: (QuickPresetEntity) -> Unit,
    onPinPreset: (label: String, type: TransactionType, amount: Long, categoryId: Long, walletId: Long, note: String) -> Unit,
    onSave: (
        id: Long,
        type: TransactionType,
        amount: Long,
        categoryId: Long,
        walletId: Long,
        note: String,
        dateMillis: Long,
        tags: String,
        receiptPhotoPath: String?,
        splits: List<SplitAllocation>
    ) -> Unit,
    onDelete: ((Long) -> Unit)?,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semanticColors = LocalDompetColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialType = editingTransaction?.type ?: initialQuickType ?: TransactionType.EXPENSE
    var selectedType by remember(editingTransaction, initialQuickType) {
        mutableStateOf(initialType)
    }
    var amountExpression by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.amount?.toString() ?: "")
    }
    var selectedCategoryId by remember(editingTransaction, categories) {
        val defaultCat = categories.firstOrNull { it.supports(initialType) }
        mutableLongStateOf(editingTransaction?.categoryId ?: defaultCat?.id ?: 0L)
    }
    var categoryManuallyPicked by remember(editingTransaction) {
        mutableStateOf(editingTransaction != null)
    }
    var selectedWalletId by remember(editingTransaction, wallets) {
        mutableLongStateOf(editingTransaction?.walletId ?: wallets.firstOrNull()?.id ?: 0L)
    }
    var note by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.note ?: "")
    }
    var selectedDateMillis by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.dateMillis ?: System.currentTimeMillis())
    }

    // Tags state
    val selectedTags = remember(editingTransaction) {
        mutableStateListOf<String>().apply {
            editingTransaction?.tagList()?.let { addAll(it) }
        }
    }
    var tagInput by remember { mutableStateOf("") }

    // Attachment photo state
    var receiptPhotoPath by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.receiptPhotoPath)
    }
    val attachmentBitmap = remember(receiptPhotoPath) {
        receiptPhotoPath?.let { ImageCompressionHelper.decodeThumbnailBitmap(it) }
    }

    // Split transaction state
    var isSplitMode by remember(editingTransaction, existingSplits) {
        mutableStateOf(existingSplits.size >= 2)
    }
    val splitRows = remember(editingTransaction, existingSplits, categories) {
        mutableStateListOf<SplitRowDraft>().apply {
            if (existingSplits.size >= 2) {
                existingSplits.forEach { add(SplitRowDraft(it.categoryId, it.amount.toString())) }
            } else {
                val firstCat = categories.firstOrNull { it.supports(initialType) }?.id ?: 0L
                val secondCat = categories.filter { it.supports(initialType) }.getOrNull(1)?.id ?: firstCat
                add(SplitRowDraft(firstCat, ""))
                add(SplitRowDraft(secondCat, ""))
            }
        }
    }

    var showAiPanel by remember { mutableStateOf(false) }
    var smartInputText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var cameraPermissionError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Temporary camera file for Scan Struk (deleted immediately after reading into memory)
    var pendingTempReceiptFile by remember { mutableStateOf<File?>(null) }
    var pendingTempReceiptUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingTempReceiptFile
        val uri = pendingTempReceiptUri
        if (success && uri != null) {
            onScanReceiptUri(uri) {
                runCatching { file?.delete() }
            }
        } else {
            runCatching { file?.delete() }
        }
        pendingTempReceiptFile = null
        pendingTempReceiptUri = null
    }

    fun launchCameraForReceiptScan() {
        cameraPermissionError = null
        val cacheDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val tempFile = File(cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        pendingTempReceiptFile = tempFile
        pendingTempReceiptUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraForReceiptScan()
        } else {
            cameraPermissionError = "Izin kamera ditolak. Anda tetap bisa mencatat transaksi secara manual."
        }
    }

    // Photo Picker for Receipt Photo Attachment (zero storage permission)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    ImageCompressionHelper.copyAndCompressAttachmentToAppStorage(context, uri)
                }
                if (savedPath != null) {
                    receiptPhotoPath = savedPath
                }
            }
        }
    }

    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.supports(selectedType) }
    }

    LaunchedEffect(selectedType, filteredCategories) {
        if (filteredCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id ?: 0L
        }
    }

    // Automatically apply offline local rule match if user hasn't manually picked a category yet
    LaunchedEffect(categorySuggestionState) {
        if (categorySuggestionState is CategorySuggestionState.Suggested &&
            categorySuggestionState.fromLocalRule &&
            !categoryManuallyPicked
        ) {
            selectedCategoryId = categorySuggestionState.category.id
        }
    }

    val evaluatedAmount = remember(amountExpression) {
        IndonesianAmountParser.evaluateMathExpression(amountExpression) ?: 0L
    }
    val hasOperator = remember(amountExpression) {
        amountExpression.any { it == '+' || it == '-' || it == '*' }
    }

    val splitAllocations = remember(splitRows.toList()) {
        splitRows.mapNotNull { row ->
            val amt = row.amountText.toLongOrNull() ?: 0L
            if (amt > 0L && row.categoryId > 0L) SplitAllocation(row.categoryId, amt) else null
        }
    }
    val splitTotal = splitAllocations.sumOf { it.amount }
    val splitValid = !isSplitMode || (splitAllocations.size >= 2 && splitTotal == evaluatedAmount)

    val canSave = evaluatedAmount > 0L && selectedCategoryId > 0L && selectedWalletId > 0L && splitValid

    ModalBottomSheet(
        onDismissRequest = {
            onClearSmartEntry()
            onClearReceiptScan()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editingTransaction == null) "Catat Transaksi" else "Edit Transaksi",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = {
                    onClearSmartEntry()
                    onClearReceiptScan()
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            // Quick AI & Scan Struk Row (for new transactions)
            if (editingTransaction == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = showAiPanel,
                        onClick = { showAiPanel = !showAiPanel },
                        label = { Text("Input AI") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Input Cerdas AI",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("toggle_ai_smart_entry")
                    )

                    OutlinedButton(
                        onClick = {
                            if (!hasApiKey) {
                                cameraPermissionError = "Atur API key di Pengaturan"
                                return@OutlinedButton
                            }
                            if (!aiEnabled) {
                                cameraPermissionError = "AI sedang nonaktif. Aktifkan di Pengaturan."
                                return@OutlinedButton
                            }
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                launchCameraForReceiptScan()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("scan_struk_btn"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = "Scan Struk",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Struk", style = MaterialTheme.typography.labelLarge)
                    }
                }

                AnimatedVisibility(visible = cameraPermissionError != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = cameraPermissionError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = semanticColors.expense,
                            modifier = Modifier.weight(1f)
                        )
                        if (!hasApiKey || !aiEnabled) {
                            TextButton(onClick = {
                                onDismiss()
                                onOpenSettings()
                            }) {
                                Text("Buka Pengaturan")
                            }
                        }
                    }
                }
            }

            // Receipt Scan Result Card
            AnimatedVisibility(visible = receiptScanState !is ReceiptScanUiState.Idle) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        when (receiptScanState) {
                            is ReceiptScanUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Membaca struk dengan Gemini Vision...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is ReceiptScanUiState.Error -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = receiptScanState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = semanticColors.expense,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onClearReceiptScan) {
                                        Text("Tutup")
                                    }
                                }
                            }
                            is ReceiptScanUiState.Confirmation -> {
                                val draft = receiptScanState.draft
                                Text(
                                    text = "Konfirmasi Hasil Scan Struk",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${draft.merchant} • ${CurrencyFormatter.formatRupiah(draft.total)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = semanticColors.expense
                                )
                                Text(
                                    text = "Kategori: ${draft.categoryName} • ${CurrencyFormatter.formatDateFriendly(draft.dateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedType = TransactionType.EXPENSE
                                            amountExpression = draft.total.toString()
                                            selectedCategoryId = draft.categoryId
                                            categoryManuallyPicked = true
                                            note = draft.merchant
                                            selectedDateMillis = draft.dateMillis
                                            onClearReceiptScan()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Edit Dulu")
                                    }
                                    Button(
                                        onClick = {
                                            onSave(
                                                0L,
                                                TransactionType.EXPENSE,
                                                draft.total,
                                                draft.categoryId,
                                                selectedWalletId,
                                                draft.merchant,
                                                draft.dateMillis,
                                                "",
                                                null,
                                                emptyList()
                                            )
                                            onClearReceiptScan()
                                            onDismiss()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Simpan")
                                    }
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }

            // Optional AI Smart Entry Panel
            AnimatedVisibility(
                visible = showAiPanel && editingTransaction == null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Input Cerdas AI",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                !hasApiKey -> "Atur API key di Pengaturan"
                                !aiEnabled -> "AI sedang nonaktif. Aktifkan di Pengaturan untuk memakai Input Cerdas."
                                else -> "Ketik deskripsi transaksi dalam kalimat bebas."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!hasApiKey) semanticColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!hasApiKey || !aiEnabled) {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenSettings()
                                },
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                            ) {
                                Text("Buka Pengaturan")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = smartInputText,
                                onValueChange = { smartInputText = it },
                                placeholder = { Text("Masukkan kalimat transaksi") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("smart_entry_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onSmartParse(smartInputText) },
                                enabled = smartEntryState !is SmartEntryUiState.Loading && smartInputText.isNotBlank(),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("smart_entry_submit"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (smartEntryState is SmartEntryUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Proses")
                                }
                            }
                        }

                        AnimatedVisibility(visible = smartEntryState is SmartEntryUiState.Error) {
                            val errMsg = (smartEntryState as? SmartEntryUiState.Error)?.message.orEmpty()
                            Text(
                                text = errMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.expense,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        AnimatedVisibility(visible = smartEntryState is SmartEntryUiState.Confirmation) {
                            val draft = (smartEntryState as? SmartEntryUiState.Confirmation)?.draft
                            if (draft != null) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Konfirmasi Hasil AI",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "${if (draft.type == TransactionType.INCOME) "Pemasukan" else "Pengeluaran"} • ${CurrencyFormatter.formatRupiah(draft.amount)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (draft.type == TransactionType.INCOME) semanticColors.income else semanticColors.expense
                                        )
                                        Text(
                                            text = "Kategori: ${draft.categoryName} • ${CurrencyFormatter.formatDateFriendly(draft.dateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Catatan: ${draft.note}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    selectedType = draft.type
                                                    amountExpression = draft.amount.toString()
                                                    selectedCategoryId = draft.categoryId
                                                    categoryManuallyPicked = true
                                                    note = draft.note
                                                    selectedDateMillis = draft.dateMillis
                                                    showAiPanel = false
                                                    onClearSmartEntry()
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Edit Dulu")
                                            }
                                            Button(
                                                onClick = {
                                                    onSave(
                                                        0L,
                                                        draft.type,
                                                        draft.amount,
                                                        draft.categoryId,
                                                        selectedWalletId,
                                                        draft.note,
                                                        draft.dateMillis,
                                                        "",
                                                        null,
                                                        emptyList()
                                                    )
                                                    onClearSmartEntry()
                                                    onDismiss()
                                                },
                                                enabled = selectedWalletId > 0L,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Simpan")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1-Tap Quick Presets Row
            if (editingTransaction == null && quickPresets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Preset Cepat (1-Ketuk Langsung Catat)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(quickPresets, key = { it.id }) { preset ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                onLogQuickPreset(preset)
                                onDismiss()
                            },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("preset_chip_${preset.id}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Type Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TypeSegmentButton(
                    label = "Pengeluaran",
                    selected = selectedType == TransactionType.EXPENSE,
                    activeColor = semanticColors.expense,
                    onClick = { selectedType = TransactionType.EXPENSE },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("type_expense_btn")
                )
                TypeSegmentButton(
                    label = "Pemasukan",
                    selected = selectedType == TransactionType.INCOME,
                    activeColor = semanticColors.income,
                    onClick = { selectedType = TransactionType.INCOME },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("type_income_btn")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live Formatted Amount & Calculator Expression Display
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasOperator) "Kalkulator: $amountExpression" else "Nominal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(evaluatedAmount),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selectedType == TransactionType.INCOME) semanticColors.income else semanticColors.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (amountExpression.isNotEmpty()) {
                        TextButton(
                            onClick = { amountExpression = "" },
                            modifier = Modifier.testTag("keypad_clear_btn")
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Category Header + Split Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CallSplit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bagi (Split)", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = isSplitMode,
                        onCheckedChange = { isSplitMode = it },
                        modifier = Modifier.testTag("split_mode_switch")
                    )
                }
            }

            if (!isSplitMode) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(filteredCategories, key = { it.id }) { category ->
                        val isSelected = category.id == selectedCategoryId
                        val catColor = CategoryIconMapper.colorForCategory(category)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategoryId = category.id
                                categoryManuallyPicked = true
                            },
                            label = { Text(category.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIconMapper.iconForKey(category.icon),
                                    contentDescription = category.name,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else catColor
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("category_chip_${category.name}")
                        )
                    }
                }

                // Local rule or AI Auto-Category suggestion pill
                AnimatedVisibility(visible = categorySuggestionState is CategorySuggestionState.Suggested) {
                    val suggested = categorySuggestionState as? CategorySuggestionState.Suggested
                    if (suggested != null) {
                        val prefix = if (suggested.fromLocalRule) "Aturan lokal" else "Saran AI"
                        Row(modifier = Modifier.padding(top = 6.dp)) {
                            FilterChip(
                                selected = selectedCategoryId == suggested.category.id,
                                onClick = {
                                    selectedCategoryId = suggested.category.id
                                    categoryManuallyPicked = true
                                },
                                label = { Text("$prefix: ${suggested.category.name}") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }
                    }
                }
            } else {
                // Split Transaction Editor
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        splitRows.forEachIndexed { idx, row ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = row.amountText,
                                        onValueChange = { raw ->
                                            splitRows[idx] = row.copy(amountText = raw.filter { it.isDigit() })
                                        },
                                        label = { Text("Bagian ${idx + 1} (${CurrencyFormatter.activeFormat.symbol})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    if (splitRows.size > 2) {
                                        IconButton(onClick = { splitRows.removeAt(idx) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Hapus bagian")
                                        }
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(filteredCategories, key = { it.id }) { cat ->
                                        FilterChip(
                                            selected = row.categoryId == cat.id,
                                            onClick = { splitRows[idx] = row.copy(categoryId = cat.id) },
                                            label = { Text(cat.name) }
                                        )
                                    }
                                }
                            }
                        }

                        val diff = evaluatedAmount - splitTotal
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = {
                                val nextCat = filteredCategories.firstOrNull()?.id ?: 0L
                                splitRows.add(SplitRowDraft(nextCat, ""))
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tambah Bagian")
                            }
                            Text(
                                text = if (diff == 0L && evaluatedAmount > 0L) {
                                    "Total cocok!"
                                } else {
                                    "Sisa: ${CurrencyFormatter.formatRupiah(diff)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (diff == 0L && evaluatedAmount > 0L) semanticColors.income else semanticColors.expense
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Wallet & Date Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dompet",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.testTag("date_picker_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = "Pilih tanggal",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(CurrencyFormatter.formatDateFriendly(selectedDateMillis))
                }
            }

            if (wallets.isEmpty()) {
                Text(
                    text = "Belum ada dompet. Buat dompet terlebih dahulu agar dapat menyimpan transaksi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semanticColors.expense,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(wallets, key = { it.id }) { wallet ->
                        FilterChip(
                            selected = wallet.id == selectedWalletId,
                            onClick = { selectedWalletId = wallet.id },
                            label = { Text("${wallet.name} (${CurrencyFormatter.formatCompactRupiah(wallet.balance)})") },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIconMapper.iconForKey(wallet.icon),
                                    contentDescription = wallet.name,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("wallet_chip_${wallet.name}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Note Field
            OutlinedTextField(
                value = note,
                onValueChange = {
                    note = it
                    onNoteChangedForSuggestion(it, selectedType)
                },
                label = { Text("Catatan (opsional)") },
                placeholder = { Text("Tambahkan catatan (opsional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_note_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tags Section with Autocomplete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("Tag (opsional)") },
                    placeholder = { Text("Tambahkan tag") },
                    leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        val cleaned = tagInput.trim().removePrefix("#")
                        if (cleaned.isNotEmpty() && !selectedTags.contains(cleaned)) {
                            selectedTags.add(cleaned)
                        }
                        tagInput = ""
                    },
                    enabled = tagInput.isNotBlank(),
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("+ Tag")
                }
            }

            if (selectedTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectedTags.forEach { tag ->
                        InputChip(
                            selected = true,
                            onClick = { selectedTags.remove(tag) },
                            label = { Text("#$tag") },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus tag $tag", modifier = Modifier.size(14.dp))
                            }
                        )
                    }
                }
            }

            // Tag autocomplete suggestions from previously used tags
            val tagSuggestions = remember(tagInput, allTags, selectedTags.toList()) {
                val query = tagInput.trim().lowercase()
                allTags.filter {
                    !selectedTags.contains(it) && (query.isEmpty() || it.lowercase().contains(query))
                }.take(6)
            }
            if (tagSuggestions.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    items(tagSuggestions, key = { it }) { suggestion ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                if (!selectedTags.contains(suggestion)) selectedTags.add(suggestion)
                                tagInput = ""
                            },
                            label = { Text("+#$suggestion") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Receipt Photo Attachment via Photo Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (receiptPhotoPath == null) "Lampirkan Foto Struk" else "Ganti Foto")
                }

                if (editingTransaction == null && evaluatedAmount > 0L) {
                    TextButton(
                        onClick = {
                            val labelPrefix = note.trim().ifEmpty {
                                filteredCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: "Cepat"
                            }
                            val presetLabel = "$labelPrefix ${CurrencyFormatter.formatCompactRupiah(evaluatedAmount)}"
                            onPinPreset(
                                presetLabel,
                                selectedType,
                                evaluatedAmount,
                                selectedCategoryId,
                                selectedWalletId,
                                note.trim().ifEmpty { labelPrefix }
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sematkan Preset")
                    }
                }
            }

            if (attachmentBitmap != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = attachmentBitmap.asImageBitmap(),
                        contentDescription = "Lampiran foto struk",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    IconButton(
                        onClick = { receiptPhotoPath = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus foto", tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Big Numeric Keypad with Calculator Operators (+, -, =)
            NumericKeypadCalculator(
                onToken = { token ->
                    when (token) {
                        "=" -> {
                            val res = IndonesianAmountParser.evaluateMathExpression(amountExpression)
                            if (res != null) amountExpression = res.toString()
                        }
                        "+", "-" -> {
                            if (amountExpression.isNotEmpty() && amountExpression.last().isDigit()) {
                                amountExpression += token
                            }
                        }
                        else -> {
                            if (amountExpression.length < 22) {
                                val next = if (amountExpression == "0") token else amountExpression + token
                                amountExpression = next
                            }
                        }
                    }
                },
                onBackspace = {
                    if (amountExpression.isNotEmpty()) {
                        amountExpression = amountExpression.dropLast(1)
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Save / Delete Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingTransaction != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = semanticColors.expense),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("delete_transaction_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hapus")
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            editingTransaction?.id ?: 0L,
                            selectedType,
                            evaluatedAmount,
                            selectedCategoryId,
                            selectedWalletId,
                            note,
                            selectedDateMillis,
                            selectedTags.joinToString(","),
                            receiptPhotoPath,
                            if (isSplitMode) splitAllocations else emptyList()
                        )
                        onClearSmartEntry()
                        onClearReceiptScan()
                        onDismiss()
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_transaction_btn"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = if (editingTransaction == null) "Simpan Transaksi" else "Simpan Perubahan",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { pickedUtc ->
                        val cal = Calendar.getInstance().apply { timeInMillis = pickedUtc }
                        val now = Calendar.getInstance()
                        cal.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
                        cal.set(Calendar.MINUTE, now.get(Calendar.MINUTE))
                        selectedDateMillis = cal.timeInMillis
                    }
                    showDatePicker = false
                }) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && editingTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Transaksi?") },
            text = { Text("Transaksi ini akan dihapus dan saldo dompet akan disesuaikan kembali.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(editingTransaction.id)
                        showDeleteConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun TypeSegmentButton(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .pressScaleClickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NumericKeypadCalculator(
    onToken: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val cleanRows = listOf(
        listOf("1", "2", "3", "+"),
        listOf("4", "5", "6", "-"),
        listOf("7", "8", "9", "="),
        listOf("000", "0", "00", "BACK")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        cleanRows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowKeys.forEach { key ->
                    val isBack = key == "BACK"
                    val isOp = key == "+" || key == "-" || key == "="
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .pressScaleClickable {
                                if (isBack) onBackspace() else onToken(key)
                            }
                            .testTag("keypad_$key"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isOp) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Hapus angka",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isOp) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
