package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.WalletEntity
import com.example.ui.theme.LocalDompetColors
import com.example.util.CategoryIconMapper
import com.example.util.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletTransferSheet(
    wallets: List<WalletEntity>,
    initialTab: Int = 0, // 0 = Transfer, 1 = Daftar Dompet
    onTransfer: (
        fromWalletId: Long,
        toWalletId: Long,
        amount: Long,
        note: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onAdjustBalance: (walletId: Long, realBalance: Long) -> Unit,
    onSaveWallet: (id: Long, name: String, balance: Long, icon: String) -> Unit,
    onDeleteWallet: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val semanticColors = LocalDompetColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    // Transfer state
    var fromWalletId by remember(wallets) { mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L) }
    var toWalletId by remember(wallets) {
        mutableLongStateOf(wallets.getOrNull(1)?.id ?: wallets.firstOrNull()?.id ?: 0L)
    }
    var transferAmountText by remember { mutableStateOf("") }
    var transferNote by remember { mutableStateOf("") }
    var transferError by remember { mutableStateOf<String?>(null) }

    // New wallet state
    var newWalletName by remember { mutableStateOf("") }
    var newWalletBalanceText by remember { mutableStateOf("") }
    var newWalletIcon by remember { mutableStateOf("bank") }

    // Balance adjustment & wallet delete confirmation
    var adjustingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var deletingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    val currencySymbol = CurrencyFormatter.activeFormat.symbol

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Dompet & Transfer",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Transfer Saldo") }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Daftar Dompet") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (activeTab == 0) {
                if (wallets.size < 2) {
                    EmptyStateView(
                        icon = Icons.Rounded.SwapHoriz,
                        title = "Butuh Minimal 2 Dompet",
                        subtitle = "Tambahkan satu dompet lagi di tab Daftar Dompet untuk melakukan transfer.",
                        actionLabel = "Tambah Dompet",
                        onAction = { activeTab = 1 }
                    )
                } else {
                    Text(text = "Dari Dompet", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(wallets, key = { it.id }) { wallet ->
                            FilterChip(
                                selected = wallet.id == fromWalletId,
                                onClick = {
                                    fromWalletId = wallet.id
                                    transferError = null
                                },
                                label = {
                                    Text("${wallet.name} (${CurrencyFormatter.formatRupiah(wallet.balance)})")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIconMapper.iconForKey(wallet.icon),
                                        contentDescription = wallet.name,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Ke Dompet", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(wallets, key = { it.id }) { wallet ->
                            FilterChip(
                                selected = wallet.id == toWalletId,
                                onClick = {
                                    toWalletId = wallet.id
                                    transferError = null
                                },
                                label = {
                                    Text("${wallet.name} (${CurrencyFormatter.formatRupiah(wallet.balance)})")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIconMapper.iconForKey(wallet.icon),
                                        contentDescription = wallet.name,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = transferAmountText,
                        onValueChange = { raw ->
                            transferAmountText = raw.filter { it.isDigit() }
                            transferError = null
                        },
                        label = { Text("Nominal Transfer ($currencySymbol)") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transfer_amount_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50_000L to "50rb", 100_000L to "100rb", 250_000L to "250rb", 500_000L to "500rb").forEach { (preset, label) ->
                            FilterChip(
                                selected = transferAmountText.toLongOrNull() == preset,
                                onClick = { transferAmountText = preset.toString() },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = transferNote,
                        onValueChange = { transferNote = it },
                        label = { Text("Catatan (opsional)") },
                        placeholder = { Text("Catatan transfer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    AnimatedVisibility(visible = transferError != null) {
                        Text(
                            text = transferError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = semanticColors.expense,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val amount = transferAmountText.toLongOrNull() ?: 0L
                            onTransfer(
                                fromWalletId,
                                toWalletId,
                                amount,
                                transferNote,
                                { onDismiss() },
                                { err -> transferError = err }
                            )
                        },
                        enabled = (transferAmountText.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_transfer_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kirim Transfer")
                    }
                }
            } else {
                // Manage Wallets + Balance Adjustment
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    wallets.forEach { wallet ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = CategoryIconMapper.iconForKey(wallet.icon),
                                    contentDescription = wallet.name,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = wallet.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(wallet.balance),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { adjustingWallet = wallet },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("adjust_wallet_${wallet.name}")
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sesuaikan", style = MaterialTheme.typography.labelMedium)
                                }
                                if (wallets.size > 1) {
                                    IconButton(onClick = { deletingWallet = wallet }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus dompet ${wallet.name}",
                                            tint = semanticColors.expense
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(text = "Tambah Dompet Baru", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("tunai" to "Tunai", "bank" to "Bank", "ewallet" to "E-Wallet").forEach { (key, label) ->
                        FilterChip(
                            selected = newWalletIcon == key,
                            onClick = { newWalletIcon = key },
                            label = { Text(label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryIconMapper.iconForKey(key),
                                    contentDescription = label,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = newWalletName,
                    onValueChange = { newWalletName = it },
                    label = { Text("Nama Dompet") },
                    placeholder = { Text("Masukkan nama dompet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = newWalletBalanceText,
                    onValueChange = { newWalletBalanceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Saldo Awal ($currencySymbol)") },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (newWalletName.isNotBlank()) {
                            onSaveWallet(
                                0L,
                                newWalletName.trim(),
                                newWalletBalanceText.toLongOrNull() ?: 0L,
                                newWalletIcon
                            )
                            newWalletName = ""
                            newWalletBalanceText = ""
                        }
                    },
                    enabled = newWalletName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tambah Dompet")
                }
            }
        }
    }

    val targetWallet = adjustingWallet
    if (targetWallet != null) {
        var realBalanceText by remember(targetWallet) { mutableStateOf(targetWallet.balance.toString()) }
        val realVal = realBalanceText.toLongOrNull()
        val diff = if (realVal != null) realVal - targetWallet.balance else 0L

        AlertDialog(
            onDismissRequest = { adjustingWallet = null },
            title = { Text("Sesuaikan Saldo ${targetWallet.name}") },
            text = {
                Column {
                    Text(
                        text = "Saldo tercatat: ${CurrencyFormatter.formatRupiah(targetWallet.balance)}. Masukkan saldo nyata saat ini; selisihnya akan dicatat sebagai transaksi Penyesuaian.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = realBalanceText,
                        onValueChange = { realBalanceText = it.filter { c -> c.isDigit() } },
                        label = { Text("Saldo Sebenarnya ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (realVal != null && diff != 0L) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Selisih dicatat: ${CurrencyFormatter.formatRupiah(diff, showPlusSign = true)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (diff > 0) semanticColors.income else semanticColors.expense
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (realVal != null) {
                            onAdjustBalance(targetWallet.id, realVal)
                            adjustingWallet = null
                        }
                    },
                    enabled = realVal != null
                ) {
                    Text("Simpan Penyesuaian")
                }
            },
            dismissButton = {
                TextButton(onClick = { adjustingWallet = null }) {
                    Text("Batal")
                }
            }
        )
    }

    val pendingDeleteWallet = deletingWallet
    if (pendingDeleteWallet != null) {
        AlertDialog(
            onDismissRequest = { deletingWallet = null },
            title = { Text("Hapus Dompet ${pendingDeleteWallet.name}?") },
            text = { Text("Dompet akan dihapus jika tidak memiliki transaksi terkait. Pastikan saldo telah dipindahkan.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWallet(pendingDeleteWallet.id)
                        deletingWallet = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingWallet = null }) { Text("Batal") }
            }
        )
    }
}
