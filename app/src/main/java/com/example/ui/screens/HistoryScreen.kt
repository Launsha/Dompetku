package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ButtonDefaults
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.ui.DompetUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.LocalDompetAppearance
import com.example.ui.theme.LocalDompetColors
import com.example.util.CurrencyFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: DompetUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenAddTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteWithUndo: (Long) -> Unit,
    onBatchDelete: (Set<Long>) -> Unit,
    onBatchMove: (Set<Long>, Long?, Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalDompetColors.current
    val appearance = LocalDompetAppearance.current
    var searchQuery by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf<TransactionType?>(null) }
    var filterCategoryId by remember { mutableStateOf<Long?>(null) }
    var filterTag by remember { mutableStateOf<String?>(null) }

    var isCalendarView by remember { mutableStateOf(false) }
    var selectedCalendarDay by remember(uiState.selectedYear, uiState.selectedMonth) {
        mutableStateOf<Int?>(null)
    }

    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBatchMoveDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    val categoryMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val walletMap = remember(uiState.wallets) { uiState.wallets.associateBy { it.id } }

    val (monthStart, monthEnd) = remember(uiState.selectedYear, uiState.selectedMonth, uiState.aiSettings.monthStartDay) {
        CurrencyFormatter.monthRangeMillis(uiState.selectedYear, uiState.selectedMonth, uiState.aiSettings.monthStartDay)
    }

    val monthTransactions = remember(
        uiState.allTransactions,
        monthStart,
        monthEnd,
        searchQuery,
        filterType,
        filterCategoryId,
        filterTag
    ) {
        val query = searchQuery.trim().lowercase()
        uiState.allTransactions.filter { tx ->
            val inMonth = tx.dateMillis in monthStart until monthEnd
            val matchesType = filterType == null || tx.type == filterType
            val matchesCategory = filterCategoryId == null || tx.categoryId == filterCategoryId
            val matchesTag = filterTag == null || tx.tagList().any { it.equals(filterTag, ignoreCase = true) }
            val matchesNote = query.isEmpty() ||
                tx.note.lowercase().contains(query) ||
                tx.tags.lowercase().contains(query) ||
                (categoryMap[tx.categoryId]?.name?.lowercase()?.contains(query) == true)
            inMonth && matchesType && matchesCategory && matchesTag && matchesNote
        }
    }

    val displayedTransactions = remember(monthTransactions, isCalendarView, selectedCalendarDay) {
        if (!isCalendarView || selectedCalendarDay == null) {
            monthTransactions
        } else {
            monthTransactions.filter { tx ->
                val cal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                cal.get(Calendar.DAY_OF_MONTH) == selectedCalendarDay
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Title + Calendar toggle + Multi-select toggle + Month Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isMultiSelectMode) "${selectedIds.size} Dipilih" else "Riwayat",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { isCalendarView = !isCalendarView },
                        modifier = Modifier.testTag("toggle_calendar_view_btn")
                    ) {
                        Icon(
                            imageVector = if (isCalendarView) Icons.Rounded.List else Icons.Rounded.CalendarMonth,
                            contentDescription = if (isCalendarView) "Tampilan daftar" else "Tampilan kalender"
                        )
                    }
                    IconButton(
                        onClick = {
                            isMultiSelectMode = !isMultiSelectMode
                            selectedIds = emptySet()
                        },
                        modifier = Modifier.testTag("toggle_multiselect_btn")
                    ) {
                        Icon(
                            imageVector = if (isMultiSelectMode) Icons.Rounded.Close else Icons.Rounded.CheckBox,
                            contentDescription = "Pilih beberapa transaksi"
                        )
                    }
                }

                MonthSelectorPill(
                    year = uiState.selectedYear,
                    monthZeroBased = uiState.selectedMonth,
                    monthStartDay = uiState.aiSettings.monthStartDay,
                    onPrev = onPreviousMonth,
                    onNext = onNextMonth
                )
            }

            // Multi-Select Action Bar
            AnimatedVisibility(visible = isMultiSelectMode && selectedIds.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(appearance.smallRadius),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showBatchMoveDialog = true }) {
                            Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pindah / Ubah")
                        }
                        TextButton(onClick = { showBatchDeleteConfirm = true }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = semanticColors.expense,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hapus (${selectedIds.size})", color = semanticColors.expense)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari catatan atau #tag...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari") },
                trailingIcon = {
                    AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input"),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Type, Category, and Tag Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("Semua Tipe") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterType == TransactionType.EXPENSE,
                        onClick = {
                            filterType = if (filterType == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                        },
                        label = { Text("Pengeluaran") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterType == TransactionType.INCOME,
                        onClick = {
                            filterType = if (filterType == TransactionType.INCOME) null else TransactionType.INCOME
                        },
                        label = { Text("Pemasukan") }
                    )
                }
                items(uiState.categories, key = { "cat_${it.id}" }) { cat ->
                    FilterChip(
                        selected = filterCategoryId == cat.id,
                        onClick = { filterCategoryId = if (filterCategoryId == cat.id) null else cat.id },
                        label = { Text(cat.name) }
                    )
                }
                items(uiState.allTags, key = { "tag_$it" }) { tag ->
                    FilterChip(
                        selected = filterTag == tag,
                        onClick = { filterTag = if (filterTag == tag) null else tag },
                        label = { Text("#$tag") }
                    )
                }
            }

            // Optional Calendar Grid View
            AnimatedVisibility(visible = isCalendarView) {
                MonthCalendarGrid(
                    year = uiState.selectedYear,
                    monthZeroBased = uiState.selectedMonth,
                    firstDayOfWeek = uiState.aiSettings.firstDayOfWeek,
                    transactions = monthTransactions,
                    selectedDay = selectedCalendarDay,
                    onSelectDay = { day ->
                        selectedCalendarDay = if (selectedCalendarDay == day) null else day
                    },
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val hasActiveFilters = searchQuery.isNotBlank() ||
                filterType != null ||
                filterCategoryId != null ||
                filterTag != null ||
                selectedCalendarDay != null

            if (displayedTransactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                ) {
                    EmptyStateView(
                        icon = Icons.Rounded.SearchOff,
                        title = "Tidak Ada Transaksi",
                        subtitle = if (selectedCalendarDay != null) {
                            "Tidak ada transaksi pada tanggal $selectedCalendarDay."
                        } else if (hasActiveFilters) {
                            "Belum ada catatan yang cocok dengan filter pencarian ini."
                        } else {
                            "Belum ada transaksi tercatat pada periode ini."
                        },
                        actionLabel = if (hasActiveFilters) "Reset Filter" else "Tambah transaksi pertama",
                        onAction = {
                            if (hasActiveFilters) {
                                searchQuery = ""
                                filterType = null
                                filterCategoryId = null
                                filterTag = null
                                selectedCalendarDay = null
                            } else {
                                onOpenAddTransaction()
                            }
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.sectionSpacing - 2.dp)
                ) {
                    items(
                        items = displayedTransactions,
                        key = { it.id }
                    ) { tx ->
                        val isSplit = (uiState.splitsByTransactionId[tx.id]?.size ?: 0) >= 2
                        val isSelected = selectedIds.contains(tx.id)

                        if (isMultiSelectMode) {
                            TransactionRowCard(
                                transaction = tx,
                                category = categoryMap[tx.categoryId],
                                wallet = walletMap[tx.walletId],
                                isSelected = isSelected,
                                isSplit = isSplit,
                                onClick = {
                                    selectedIds = if (isSelected) selectedIds - tx.id else selectedIds + tx.id
                                },
                                onLongClick = {
                                    selectedIds = if (isSelected) selectedIds - tx.id else selectedIds + tx.id
                                }
                            )
                        } else {
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.StartToEnd ||
                                        value == SwipeToDismissBoxValue.EndToStart
                                    ) {
                                        onDeleteWithUndo(tx.id)
                                        true
                                    } else {
                                        false
                                    }
                                }
                            )

                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {
                                    val alignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                        Alignment.CenterStart
                                    } else {
                                        Alignment.CenterEnd
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(semanticColors.expenseContainer)
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = alignment
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus transaksi",
                                                tint = semanticColors.expense
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Hapus",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = semanticColors.expense
                                            )
                                        }
                                    }
                                }
                            ) {
                                TransactionRowCard(
                                    transaction = tx,
                                    category = categoryMap[tx.categoryId],
                                    wallet = walletMap[tx.walletId],
                                    isSplit = isSplit,
                                    onClick = { onEditTransaction(tx) },
                                    onLongClick = {
                                        isMultiSelectMode = true
                                        selectedIds = setOf(tx.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBatchMoveDialog) {
        var targetWalletId by remember { mutableStateOf<Long?>(null) }
        var targetCategoryId by remember { mutableStateOf<Long?>(null) }

        AlertDialog(
            onDismissRequest = { showBatchMoveDialog = false },
            title = { Text("Pindah / Ubah (${selectedIds.size} Transaksi)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pindah ke Dompet (opsional):", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(uiState.wallets, key = { it.id }) { w ->
                            FilterChip(
                                selected = targetWalletId == w.id,
                                onClick = { targetWalletId = if (targetWalletId == w.id) null else w.id },
                                label = { Text(w.name) }
                            )
                        }
                    }
                    Text("Ubah ke Kategori (opsional):", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(uiState.categories, key = { it.id }) { c ->
                            FilterChip(
                                selected = targetCategoryId == c.id,
                                onClick = { targetCategoryId = if (targetCategoryId == c.id) null else c.id },
                                label = { Text(c.name) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBatchMove(selectedIds, targetWalletId, targetCategoryId)
                        showBatchMoveDialog = false
                        selectedIds = emptySet()
                        isMultiSelectMode = false
                    },
                    enabled = targetWalletId != null || targetCategoryId != null
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchMoveDialog = false }) { Text("Batal") }
            }
        )
    }
    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Hapus ${selectedIds.size} Transaksi?") },
            text = { Text("Transaksi yang dipilih akan dihapus dan saldo dompet dikembalikan.") },
            confirmButton = {
                Button(
                    onClick = {
                        onBatchDelete(selectedIds)
                        selectedIds = emptySet()
                        isMultiSelectMode = false
                        showBatchDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun MonthCalendarGrid(
    year: Int,
    monthZeroBased: Int,
    firstDayOfWeek: Int,
    transactions: List<TransactionEntity>,
    selectedDay: Int?,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalDompetColors.current
    val appearance = LocalDompetAppearance.current
    val daysWithTx = remember(transactions) {
        transactions.groupBy { tx ->
            Calendar.getInstance().apply { timeInMillis = tx.dateMillis }.get(Calendar.DAY_OF_MONTH)
        }
    }

    val dayHeaders = remember(firstDayOfWeek) {
        val base = listOf(
            Calendar.SUNDAY to "Min",
            Calendar.MONDAY to "Sen",
            Calendar.TUESDAY to "Sel",
            Calendar.WEDNESDAY to "Rab",
            Calendar.THURSDAY to "Kam",
            Calendar.FRIDAY to "Jum",
            Calendar.SATURDAY to "Sab"
        )
        val startIdx = base.indexOfFirst { it.first == firstDayOfWeek }.coerceAtLeast(0)
        (0 until 7).map { offset -> base[(startIdx + offset) % 7].second }
    }

    val (firstDayOffset, maxDays) = remember(year, monthZeroBased, firstDayOfWeek) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun .. 7=Sat
        val offset = ((dayOfWeek - firstDayOfWeek) + 7) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        offset to daysInMonth
    }

    val totalCells = firstDayOffset + maxDays
    val rows = (totalCells + 6) / 7

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(appearance.cardRadius),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - firstDayOffset + 1
                        if (dayNum in 1..maxDays) {
                            val dayTxs = daysWithTx[dayNum].orEmpty()
                            val hasIncome = dayTxs.any { it.type == TransactionType.INCOME }
                            val hasExpense = dayTxs.any { it.type == TransactionType.EXPENSE }
                            val isSelected = selectedDay == dayNum

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(appearance.smallRadius))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                    )
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(appearance.smallRadius))
                                        } else Modifier
                                    )
                                    .pressScaleClickable { onSelectDay(dayNum) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (hasIncome || hasExpense) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (hasIncome) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(semanticColors.income)
                                                )
                                            }
                                            if (hasExpense) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(semanticColors.expense)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(40.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthSelectorPill(
    year: Int,
    monthZeroBased: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    monthStartDay: Int = 1
) {
    val appearance = LocalDompetAppearance.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(appearance.smallRadius),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Bulan sebelumnya"
                )
            }
            Text(
                text = CurrencyFormatter.formatPeriodRangeLabel(year, monthZeroBased, monthStartDay),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Bulan berikutnya"
                )
            }
        }
    }
}
