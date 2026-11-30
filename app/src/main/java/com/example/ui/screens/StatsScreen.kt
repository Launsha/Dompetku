package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.ui.DompetUiState
import com.example.ui.MonthlyInsightUiState
import com.example.ui.components.BudgetEditDialog
import com.example.ui.components.CategoryPieChart
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonthlyBarChart
import com.example.ui.theme.LocalDompetAppearance
import com.example.ui.theme.LocalDompetColors
import com.example.util.CategoryIconMapper
import com.example.util.CurrencyFormatter

@Composable
fun StatsScreen(
    uiState: DompetUiState,
    monthlyInsightState: MonthlyInsightUiState,
    initialTab: Int = 0, // 0 = Grafik, 1 = Anggaran
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAnalyzeMonth: () -> Unit,
    onOpenTanyaAi: () -> Unit,
    onOpenAddTransaction: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpsertBudget: (categoryId: Long, monthlyLimit: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalDompetColors.current
    val appearance = LocalDompetAppearance.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var editingBudgetCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val expenseCategories = remember(uiState.categories) {
        uiState.categories.filter { it.type == "EXPENSE" || it.type == "BOTH" }
    }
    val budgetMap = remember(uiState.budgets) { uiState.budgets.associateBy { it.categoryId } }
    val progressMap = remember(uiState.selectedMonthBudgetProgressList) {
        uiState.selectedMonthBudgetProgressList.associateBy { it.category.id }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Statistik",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                MonthSelectorPill(
                    year = uiState.selectedYear,
                    monthZeroBased = uiState.selectedMonth,
                    monthStartDay = uiState.aiSettings.monthStartDay,
                    onPrev = onPreviousMonth,
                    onNext = onNextMonth
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Grafik & Analisis") },
                    modifier = Modifier.testTag("stats_tab_charts")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Riwayat Anggaran") },
                    modifier = Modifier.testTag("stats_tab_budgets")
                )
            }

            if (activeTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryMiniStat(
                                title = "Pemasukan",
                                value = CurrencyFormatter.formatRupiah(uiState.selectedMonthIncome),
                                accentColor = semanticColors.income,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMiniStat(
                                title = "Pengeluaran",
                                value = CurrencyFormatter.formatRupiah(uiState.selectedMonthExpense),
                                accentColor = semanticColors.expense,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(appearance.largeRadius),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.padding(appearance.cardPadding)) {
                                Text(
                                    text = "Pengeluaran per Kategori",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (uiState.selectedMonthPieSlices.isEmpty()) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.PieChart,
                                        title = "Belum Ada Pengeluaran",
                                        subtitle = "Belum ada pengeluaran tercatat pada periode ini.",
                                        actionLabel = "Tambah transaksi pertama",
                                        onAction = onOpenAddTransaction
                                    )
                                } else {
                                    CategoryPieChart(
                                        slices = uiState.selectedMonthPieSlices,
                                        totalExpense = uiState.selectedMonthExpense
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(appearance.largeRadius),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.padding(appearance.cardPadding)) {
                                Text(
                                    text = "Pemasukan vs Pengeluaran (6 Bulan)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (uiState.sixMonthBars.all { it.income == 0L && it.expense == 0L }) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.BarChart,
                                        title = "Belum Ada Data Grafik",
                                        subtitle = "Catat transaksi untuk melihat tren 6 bulan.",
                                        actionLabel = "Tambah transaksi pertama",
                                        onAction = onOpenAddTransaction
                                    )
                                } else {
                                    MonthlyBarChart(bars = uiState.sixMonthBars)
                                }
                            }
                        }
                    }

                    item {
                        val hasKey = uiState.aiSettings.apiKey.isNotBlank()
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(appearance.largeRadius),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ) {
                            Column(modifier = Modifier.padding(appearance.cardPadding)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Wawasan AI",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Wawasan Keuangan AI",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (!hasKey) {
                                        "Atur API key di Pengaturan untuk mengaktifkan analisis keuangan berbasis AI."
                                    } else {
                                        "Privasi terjaga: hanya total agregat per kategori yang dikirim, tanpa catatan pribadi."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                if (!hasKey) {
                                    OutlinedButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.fillMaxWidth().height(46.dp),
                                        shape = RoundedCornerShape(appearance.smallRadius)
                                    ) {
                                        Text("Atur API key di Pengaturan")
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onAnalyzeMonth,
                                            enabled = monthlyInsightState !is MonthlyInsightUiState.Loading,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("analyze_month_btn"),
                                            shape = RoundedCornerShape(appearance.smallRadius)
                                        ) {
                                            if (monthlyInsightState is MonthlyInsightUiState.Loading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Menganalisis...")
                                            } else {
                                                Text("Analisis bulan ini")
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = onOpenTanyaAi,
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(appearance.smallRadius)
                                        ) {
                                            Text("Tanya AI")
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = monthlyInsightState is MonthlyInsightUiState.Error) {
                                    val errMsg = (monthlyInsightState as? MonthlyInsightUiState.Error)?.message.orEmpty()
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = semanticColors.expenseContainer
                                    ) {
                                        Text(
                                            text = errMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semanticColors.expense,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = monthlyInsightState is MonthlyInsightUiState.Success) {
                                    val success = monthlyInsightState as? MonthlyInsightUiState.Success
                                    if (success != null) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 12.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "Tips untuk ${success.monthLabel}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                success.tips.forEachIndexed { index, tip ->
                                                    Row(verticalAlignment = Alignment.Top) {
                                                        Box(
                                                            modifier = Modifier
                                                                .padding(top = 2.dp)
                                                                .size(20.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = "${index + 1}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = tip,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Past & Current Budget History Tab
                val selMonthLabel = CurrencyFormatter.formatPeriodRangeLabel(
                    uiState.selectedYear,
                    uiState.selectedMonth,
                    uiState.aiSettings.monthStartDay
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.sectionSpacing)
                ) {
                    item {
                        Text(
                            text = "Perbandingan Pengeluaran vs Batas ($selMonthLabel)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    items(expenseCategories, key = { it.id }) { category ->
                        val budget = budgetMap[category.id]
                        val progress = progressMap[category.id]
                        val catColor = CategoryIconMapper.colorForCategory(category)

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(appearance.cardRadius),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.padding(appearance.cardPadding)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(catColor.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = CategoryIconMapper.iconForKey(category.icon),
                                                contentDescription = category.name,
                                                tint = catColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = category.name,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = if (budget != null) {
                                                    "Batas: ${CurrencyFormatter.formatRupiah(budget.monthlyLimit)}"
                                                } else {
                                                    "Belum ada batas anggaran"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { editingBudgetCategory = category },
                                        modifier = Modifier.height(42.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Atur anggaran ${category.name}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (budget == null) "Atur" else "Ubah")
                                    }
                                }

                                if (progress != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    BudgetProgressRow(item = progress)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val targetCategory = editingBudgetCategory
    if (targetCategory != null) {
        BudgetEditDialog(
            category = targetCategory,
            currentLimit = budgetMap[targetCategory.id]?.monthlyLimit ?: 0L,
            onSave = { limit -> onUpsertBudget(targetCategory.id, limit) },
            onDismiss = { editingBudgetCategory = null }
        )
    }
}

@Composable
private fun SummaryMiniStat(
    title: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val appearance = LocalDompetAppearance.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(appearance.cardRadius),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}
