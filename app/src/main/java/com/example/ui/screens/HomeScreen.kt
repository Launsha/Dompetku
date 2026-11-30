package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.datastore.HomeCardSection
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.ui.BudgetAlertLevel
import com.example.ui.BudgetProgressUi
import com.example.ui.DompetUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.LocalDompetAppearance
import com.example.ui.theme.LocalDompetColors
import com.example.util.CategoryIconMapper
import com.example.util.CurrencyFormatter

@Composable
fun HomeScreen(
    uiState: DompetUiState,
    onOpenAddTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenWallets: (initialTab: Int) -> Unit,
    onOpenSavingsGoals: () -> Unit,
    onOpenRecurringBills: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenTanyaAi: () -> Unit,
    onPayBillNow: (Long) -> Unit,
    onToggleHideBalance: (Boolean) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToBudgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalDompetAppearance.current
    val categoryMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val walletMap = remember(uiState.wallets) { uiState.wallets.associateBy { it.id } }
    val hideBalance = uiState.aiSettings.hideBalanceOnHome
    val homeLayout = remember(uiState.aiSettings.homeLayoutConfig) {
        uiState.aiSettings.parsedHomeLayout()
    }
    val currSymbol = CurrencyFormatter.activeFormat.symbol

    val currentMonthLabel = remember(uiState.aiSettings.monthStartDay) {
        val (y, m) = CurrencyFormatter.activeYearMonthForDay(uiState.aiSettings.monthStartDay)
        CurrencyFormatter.formatPeriodRangeLabel(y, m, uiState.aiSettings.monthStartDay)
    }

    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(appearance.sectionSpacing)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "DompetKu",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = currentMonthLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { onToggleHideBalance(!hideBalance) },
                            modifier = Modifier.testTag("toggle_hide_balance_btn")
                        ) {
                            Icon(
                                imageVector = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (hideBalance) "Tampilkan saldo" else "Sembunyikan saldo"
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenTanyaAi,
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("home_tanya_ai_btn"),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Tanya AI",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tanya AI")
                        }
                        FilledTonalButton(
                            onClick = { onOpenWallets(0) },
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("home_transfer_btn"),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Transfer antar dompet",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Transfer")
                        }
                    }
                }
            }

            // Dynamic Home Sections ordered & filtered by Settings > Tampilan > Tata Letak Beranda
            homeLayout.filter { it.visible }.forEach { layoutItem ->
                when (layoutItem.section) {
                    HomeCardSection.HERO -> {
                        item(key = "section_hero") {
                            HeroBalanceCard(
                                totalBalance = uiState.totalBalance,
                                netWorth = uiState.netWorth,
                                monthIncome = uiState.currentMonthIncome,
                                monthExpense = uiState.currentMonthExpense,
                                hideBalance = hideBalance
                            )
                        }
                    }
                    HomeCardSection.WALLETS -> {
                        item(key = "section_wallets") {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Dompet Saya",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    TextButton(
                                        onClick = { onOpenWallets(1) },
                                        modifier = Modifier.testTag("manage_wallets_btn")
                                    ) {
                                        Text("Kelola")
                                    }
                                }

                                if (uiState.wallets.isEmpty()) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        title = "Belum Ada Dompet",
                                        subtitle = "Tambahkan dompet Tunai, Bank, atau E-Wallet untuk mulai mencatat saldo.",
                                        actionLabel = "Buat Dompet Pertama",
                                        onAction = { onOpenWallets(1) }
                                    )
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(end = 4.dp)
                                    ) {
                                        items(uiState.wallets, key = { it.id }) { wallet ->
                                            WalletMiniCard(
                                                wallet = wallet,
                                                hideBalance = hideBalance,
                                                onClick = { onOpenWallets(1) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HomeCardSection.MODULES -> {
                        item(key = "section_modules") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickModuleCard(
                                    icon = Icons.Rounded.Savings,
                                    title = "Tabungan",
                                    subtitle = "${uiState.savingsGoals.size} Target",
                                    value = if (hideBalance) "$currSymbol ••••••" else CurrencyFormatter.formatCompactWithSymbol(
                                        uiState.savingsGoals.sumOf { it.savedAmount }
                                    ),
                                    onClick = onOpenSavingsGoals,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_goals_card")
                                )
                                QuickModuleCard(
                                    icon = Icons.Rounded.Handshake,
                                    title = "Hutang/Piutang",
                                    subtitle = if (hideBalance) "Tersembunyi" else "+${CurrencyFormatter.formatCompactRupiah(uiState.owedToMeTotal)} / -${CurrencyFormatter.formatCompactRupiah(uiState.iOweTotal)}",
                                    value = "${uiState.debts.count { !it.isPaid }} Aktif",
                                    onClick = onOpenDebts,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_debts_card")
                                )
                                QuickModuleCard(
                                    icon = Icons.Rounded.EventRepeat,
                                    title = "Tagihan",
                                    subtitle = "${uiState.recurringBills.count { it.isActive }} Rutin",
                                    value = "${uiState.upcomingBills.size} Segera",
                                    onClick = onOpenRecurringBills,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_bills_card")
                                )
                            }
                        }
                    }
                    HomeCardSection.BILLS -> {
                        if (uiState.upcomingBills.isNotEmpty()) {
                            item(key = "section_bills") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(appearance.largeRadius),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp
                                ) {
                                    Column(modifier = Modifier.padding(appearance.cardPadding)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Tagihan Mendatang (7 Hari)",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            TextButton(onClick = onOpenRecurringBills) {
                                                Text("Semua")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            uiState.upcomingBills.forEach { item ->
                                                val dueLabel = when (item.daysUntilDue) {
                                                    0 -> "Hari ini"
                                                    1 -> "Besok"
                                                    else -> "${item.daysUntilDue} hari lagi"
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(item.bill.name, style = MaterialTheme.typography.titleSmall)
                                                        Text(
                                                            "$dueLabel • ${CurrencyFormatter.formatRupiah(item.bill.amount)}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Button(
                                                        onClick = { onPayBillNow(item.bill.id) },
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                        shape = RoundedCornerShape(appearance.smallRadius),
                                                        modifier = Modifier.testTag("pay_bill_now_${item.bill.id}")
                                                    ) {
                                                        Text("Bayar sekarang", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HomeCardSection.BUDGETS -> {
                        if (uiState.currentBudgetProgressList.isNotEmpty()) {
                            item(key = "section_budgets") {
                                BudgetHighlightSection(
                                    budgets = uiState.currentBudgetProgressList,
                                    onSeeAll = onNavigateToBudgets
                                )
                            }
                        }
                    }
                    HomeCardSection.RECENT -> {
                        item(key = "section_recent_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "10 Transaksi Terakhir",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                TextButton(
                                    onClick = onNavigateToHistory,
                                    modifier = Modifier.testTag("see_all_history_btn")
                                ) {
                                    Text("Lihat Semua")
                                }
                            }
                        }

                        if (uiState.recentTransactions.isEmpty()) {
                            item(key = "section_recent_empty") {
                                EmptyStateView(
                                    icon = Icons.Rounded.ReceiptLong,
                                    title = "Belum Ada Transaksi",
                                    subtitle = "Catat pemasukan atau pengeluaran pertama Anda sekarang.",
                                    actionLabel = "Tambah transaksi pertama",
                                    onAction = onOpenAddTransaction
                                )
                            }
                        } else {
                            items(
                                items = uiState.recentTransactions,
                                key = { it.id }
                            ) { tx ->
                                val isSplit = (uiState.splitsByTransactionId[tx.id]?.size ?: 0) >= 2
                                TransactionRowCard(
                                    transaction = tx,
                                    category = categoryMap[tx.categoryId],
                                    wallet = walletMap[tx.walletId],
                                    isSplit = isSplit,
                                    onClick = { onEditTransaction(tx) },
                                    modifier = Modifier.testTag("recent_tx_${tx.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    totalBalance: Long,
    netWorth: Long,
    monthIncome: Long,
    monthExpense: Long,
    hideBalance: Boolean
) {
    val semanticColors = LocalDompetColors.current
    val appearance = LocalDompetAppearance.current
    val symbol = CurrencyFormatter.activeFormat.symbol
    val brush = Brush.linearGradient(
        colors = listOf(semanticColors.heroStart, semanticColors.heroEnd)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(appearance.largeRadius))
            .background(brush)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.height * 0.65f,
                center = Offset(size.width * 0.92f, size.height * 0.15f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.height * 0.45f,
                center = Offset(size.width * 0.78f, size.height * 0.95f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding + 4.dp)
        ) {
            Text(
                text = "Total Saldo Semua Dompet",
                style = MaterialTheme.typography.labelLarge,
                color = semanticColors.onHero.copy(alpha = 0.82f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (hideBalance) "$symbol •••••••" else CurrencyFormatter.formatRupiah(totalBalance),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = semanticColors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("total_balance_text")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Kekayaan Bersih: ${if (hideBalance) "$symbol •••••••" else CurrencyFormatter.formatRupiah(netWorth)}",
                style = MaterialTheme.typography.bodySmall,
                color = semanticColors.onHero.copy(alpha = 0.85f),
                modifier = Modifier.testTag("net_worth_text")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroCashflowPill(
                    label = "Pemasukan",
                    amount = if (hideBalance) "$symbol •••••" else CurrencyFormatter.formatRupiah(monthIncome),
                    isIncome = true,
                    modifier = Modifier.weight(1f)
                )
                HeroCashflowPill(
                    label = "Pengeluaran",
                    amount = if (hideBalance) "$symbol •••••" else CurrencyFormatter.formatRupiah(monthExpense),
                    isIncome = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroCashflowPill(
    label: String,
    amount: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalDompetColors.current
    val badgeColor = if (isIncome) semanticColors.income else semanticColors.expense

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = label,
                    tint = if (isIncome) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = semanticColors.onHero.copy(alpha = 0.78f),
                    maxLines = 1
                )
                Text(
                    text = amount,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = semanticColors.onHero,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickModuleCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalDompetAppearance.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(appearance.cardRadius))
            .pressScaleClickable(onClick = onClick),
        shape = RoundedCornerShape(appearance.cardRadius),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding((appearance.cardPadding.value - 2).coerceAtLeast(10f).dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletMiniCard(
    wallet: WalletEntity,
    hideBalance: Boolean,
    onClick: () -> Unit
) {
    val appearance = LocalDompetAppearance.current
    val symbol = CurrencyFormatter.activeFormat.symbol
    Surface(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(appearance.cardRadius))
            .pressScaleClickable(onClick = onClick),
        shape = RoundedCornerShape(appearance.cardRadius),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(appearance.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(appearance.smallRadius))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryIconMapper.iconForKey(wallet.icon),
                        contentDescription = wallet.name,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = wallet.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (hideBalance) "$symbol •••••" else CurrencyFormatter.formatRupiah(wallet.balance),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BudgetHighlightSection(
    budgets: List<BudgetProgressUi>,
    onSeeAll: () -> Unit
) {
    val semanticColors = LocalDompetColors.current
    val appearance = LocalDompetAppearance.current
    val alertCount = budgets.count { it.alertLevel != BudgetAlertLevel.SAFE }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(appearance.largeRadius),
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
                    Text(
                        text = "Anggaran Bulan Ini",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AnimatedVisibility(visible = alertCount > 0) {
                        Surface(
                            modifier = Modifier.padding(start = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = semanticColors.warningContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Peringatan anggaran",
                                    tint = semanticColors.warning,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$alertCount Perlu Perhatian",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semanticColors.warning
                                )
                            }
                        }
                    }
                }
                TextButton(onClick = onSeeAll) {
                    Text("Atur")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                budgets.take(3).forEach { item ->
                    BudgetProgressRow(item = item)
                }
            }
        }
    }
}

@Composable
fun BudgetProgressRow(
    item: BudgetProgressUi,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalDompetColors.current
    val barColor = when (item.alertLevel) {
        BudgetAlertLevel.EXCEEDED_100 -> semanticColors.expense
        BudgetAlertLevel.WARNING_80 -> semanticColors.warning
        BudgetAlertLevel.SAFE -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (item.alertLevel == BudgetAlertLevel.WARNING_80) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• Hampir Penuh (${item.percent}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = semanticColors.warning
                    )
                } else if (item.alertLevel == BudgetAlertLevel.EXCEEDED_100) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• Melebihi Batas (${item.percent}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = semanticColors.expense
                    )
                }
            }
            Text(
                text = "${CurrencyFormatter.formatCompactRupiah(item.spent)} / ${CurrencyFormatter.formatCompactRupiah(item.monthlyLimit)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { item.ratio.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
    }
}
