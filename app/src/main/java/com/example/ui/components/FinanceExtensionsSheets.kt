package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Savings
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CategoryRuleEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.RecurringBillEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.WalletEntity
import com.example.ui.theme.LocalDompetColors
import com.example.util.CsvBackupHelper
import com.example.util.CurrencyFormatter
import com.example.util.ParsedCsvData
import com.example.util.RecurringBillHelper
import com.example.worker.DompetNotificationHelper
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsSheet(
    goals: List<SavingsGoalEntity>,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onAdjustGoal: (goalId: Long, delta: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semanticColors = LocalDompetColors.current
    val currencySymbol = CurrencyFormatter.activeFormat.symbol
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var monthsText by remember { mutableStateOf("6") }
    var adjustTargetGoal by remember { mutableStateOf<Pair<SavingsGoalEntity, Boolean>?>(null) } // goal, isAdd
    var deleteGoalTarget by remember { mutableStateOf<SavingsGoalEntity?>(null) }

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
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Target Tabungan", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            if (goals.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Savings,
                    title = "Belum Ada Target Tabungan",
                    subtitle = "Tambahkan target tabungan untuk memantau progres secara berkala."
                )
            } else {
                goals.forEach { goal ->
                    SavingsGoalCard(
                        goal = goal,
                        onAddMoney = { adjustTargetGoal = goal to true },
                        onWithdrawMoney = { adjustTargetGoal = goal to false },
                        onDelete = { deleteGoalTarget = goal }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Tambah Target Baru", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Target") },
                        placeholder = { Text("Nama target tabungan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { targetText = it.filter { c -> c.isDigit() } },
                            label = { Text("Target ($currencySymbol)") },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.4f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = monthsText,
                            onValueChange = { monthsText = it.filter { c -> c.isDigit() } },
                            label = { Text("Tenggat (bln)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    Button(
                        onClick = {
                            val target = targetText.toLongOrNull() ?: 0L
                            val months = monthsText.toIntOrNull()
                            val deadline = if (months != null && months > 0) {
                                Calendar.getInstance().apply { add(Calendar.MONTH, months) }.timeInMillis
                            } else null
                            onSaveGoal(
                                SavingsGoalEntity(
                                    name = name.trim(),
                                    targetAmount = target,
                                    savedAmount = 0L,
                                    deadlineMillis = deadline
                                )
                            )
                            name = ""
                            targetText = ""
                        },
                        enabled = name.isNotBlank() && (targetText.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan Target")
                    }
                }
            }
        }
    }

    val pendingAdjust = adjustTargetGoal
    if (pendingAdjust != null) {
        val (goal, isAdd) = pendingAdjust
        var amountStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adjustTargetGoal = null },
            title = { Text(if (isAdd) "Tambah ke ${goal.name}" else "Tarik dari ${goal.name}") },
            text = {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onAdjustGoal(goal.id, if (isAdd) amt else -amt)
                            adjustTargetGoal = null
                        }
                    },
                    enabled = (amountStr.toLongOrNull() ?: 0L) > 0L
                ) {
                    Text(if (isAdd) "Tambah" else "Tarik")
                }
            },
            dismissButton = {
                TextButton(onClick = { adjustTargetGoal = null }) { Text("Batal") }
            }
        )
    }

    val pendingDeleteGoal = deleteGoalTarget
    if (pendingDeleteGoal != null) {
        AlertDialog(
            onDismissRequest = { deleteGoalTarget = null },
            title = { Text("Hapus Target ${pendingDeleteGoal.name}?") },
            text = { Text("Target tabungan ini akan dihapus dari daftar Anda.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGoal(pendingDeleteGoal.id)
                        deleteGoalTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteGoalTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SavingsGoalCard(
    goal: SavingsGoalEntity,
    onAddMoney: () -> Unit,
    onWithdrawMoney: () -> Unit,
    onDelete: () -> Unit
) {
    val semanticColors = LocalDompetColors.current
    val progress = if (goal.targetAmount > 0L) {
        (goal.savedAmount.toFloat() / goal.targetAmount.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val percent = (progress * 100).toInt()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    val monthlyNeededText = remember(goal) {
        val remaining = (goal.targetAmount - goal.savedAmount).coerceAtLeast(0L)
        if (remaining == 0L) {
            "Target tercapai!"
        } else if (goal.deadlineMillis == null) {
            "Kurang ${CurrencyFormatter.formatRupiah(remaining)}"
        } else {
            val diffDays = max(1L, (goal.deadlineMillis - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L))
            val monthsLeft = max(1, ceil(diffDays / 30.0).toInt())
            val perMonth = remaining / monthsLeft
            "Perlu ~${CurrencyFormatter.formatRupiah(perMonth)}/bln ($monthsLeft bln lagi)"
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(58.dp)) {
                    val stroke = 7.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(goal.name, style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus target",
                            tint = semanticColors.expense,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "${CurrencyFormatter.formatRupiah(goal.savedAmount)} / ${CurrencyFormatter.formatRupiah(goal.targetAmount)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = monthlyNeededText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (goal.savedAmount >= goal.targetAmount) semanticColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onAddMoney,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onWithdrawMoney,
                        enabled = goal.savedAmount > 0L,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tarik", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringBillsSheet(
    bills: List<RecurringBillEntity>,
    categories: List<CategoryEntity>,
    wallets: List<WalletEntity>,
    onSaveBill: (RecurringBillEntity) -> Unit,
    onDeleteBill: (Long) -> Unit,
    onPayNow: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val semanticColors = LocalDompetColors.current
    val currencySymbol = CurrencyFormatter.activeFormat.symbol
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasNotifPermission by remember {
        mutableStateOf(DompetNotificationHelper.canPostNotifications(context))
    }
    var showNotifRationale by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        showNotifRationale = false
    }

    val expenseCategories = remember(categories) { categories.filter { it.type != "INCOME" } }
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var dueDayText by remember { mutableStateOf("15") }
    var repeat by remember { mutableStateOf("MONTHLY") }
    var reminderDays by remember { mutableStateOf("3") }
    var selectedCatId by remember(expenseCategories) {
        mutableLongStateOf(expenseCategories.firstOrNull()?.id ?: 0L)
    }
    var selectedWalletId by remember(wallets) {
        mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L)
    }
    var deleteBillTarget by remember { mutableStateOf<RecurringBillEntity?>(null) }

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
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tagihan Berulang", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aktifkan Notifikasi Pengingat", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "Agar kami bisa mengingatkan tagihan sebelum jatuh tempo.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = { showNotifRationale = true }) {
                            Text("Izinkan")
                        }
                    }
                }
            }

            if (bills.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.EventRepeat,
                    title = "Belum Ada Tagihan Berulang",
                    subtitle = "Tambahkan tagihan rutin untuk menerima pengingat sebelum jatuh tempo."
                )
            } else {
                bills.forEach { bill ->
                    val isPaid = RecurringBillHelper.isPaidForCurrentPeriod(bill)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bill.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${CurrencyFormatter.formatRupiah(bill.amount)} • ${RecurringBillHelper.repeatLabelIndo(bill.repeat)} (Tgl/Hari ${bill.dueDay})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = bill.isActive,
                                    onCheckedChange = { active -> onSaveBill(bill.copy(isActive = active)) }
                                )
                                IconButton(onClick = { deleteBillTarget = bill }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus tagihan",
                                        tint = semanticColors.expense
                                    )
                                }
                            }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isPaid) "Sudah dibayar periode ini" else "Jatuh tempo ${RecurringBillHelper.daysUntilDue(bill)} hari lagi",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPaid) semanticColors.income else MaterialTheme.colorScheme.primary
                            )
                            if (!isPaid) {
                                Button(
                                    onClick = { onPayNow(bill.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Bayar sekarang", style = MaterialTheme.typography.labelMedium)
                                }
                                }
                            }
                        }
                    }
                }
            }

            // Add Bill Form
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Tambah Tagihan Baru", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Tagihan") },
                        placeholder = { Text("Nama tagihan berulang") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                            label = { Text("Nominal ($currencySymbol)") },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.4f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = dueDayText,
                            onValueChange = { dueDayText = it.filter { c -> c.isDigit() } },
                            label = { Text(if (repeat == "WEEKLY") "Hari (1-7)" else "Tgl (1-31)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MONTHLY" to "Bulanan", "WEEKLY" to "Mingguan", "YEARLY" to "Tahunan").forEach { (key, label) ->
                            FilterChip(
                                selected = repeat == key,
                                onClick = { repeat = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(expenseCategories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                    if (wallets.isEmpty()) {
                        Text(
                            text = "Buat dompet terlebih dahulu untuk mencatat pembayaran tagihan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = semanticColors.expense
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(wallets, key = { it.id }) { w ->
                                FilterChip(
                                    selected = selectedWalletId == w.id,
                                    onClick = { selectedWalletId = w.id },
                                    label = { Text(w.name) }
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toLongOrNull() ?: 0L
                            val due = (dueDayText.toIntOrNull() ?: 1).coerceIn(1, if (repeat == "WEEKLY") 7 else 31)
                            val rem = (reminderDays.toIntOrNull() ?: 3).coerceIn(0, 14)
                            onSaveBill(
                                RecurringBillEntity(
                                    name = name.trim(),
                                    amount = amt,
                                    categoryId = selectedCatId,
                                    walletId = selectedWalletId,
                                    dueDay = due,
                                    repeat = repeat,
                                    reminderDaysBefore = rem,
                                    isActive = true
                                )
                            )
                            name = ""
                            amountText = ""
                        },
                        enabled = name.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L && selectedCatId > 0L && selectedWalletId > 0L,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Simpan Tagihan")
                    }
                }
            }
        }
    }

    if (showNotifRationale && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AlertDialog(
            onDismissRequest = { showNotifRationale = false },
            title = { Text("Izin Notifikasi") },
            text = { Text("DompetKu memerlukan izin notifikasi hanya untuk mengingatkan tagihan jatuh tempo dan pengingat harian jika diaktifkan.") },
            confirmButton = {
                Button(onClick = {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) {
                    Text("Lanjutkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifRationale = false }) { Text("Nanti Saja") }
            }
        )
    }

    val pendingDeleteBill = deleteBillTarget
    if (pendingDeleteBill != null) {
        AlertDialog(
            onDismissRequest = { deleteBillTarget = null },
            title = { Text("Hapus Tagihan ${pendingDeleteBill.name}?") },
            text = { Text("Tagihan berulang ini tidak akan muncul atau mengingatkan lagi.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBill(pendingDeleteBill.id)
                        deleteBillTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteBillTarget = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsSheet(
    debts: List<DebtEntity>,
    onSaveDebt: (DebtEntity) -> Unit,
    onDeleteDebt: (Long) -> Unit,
    onRecordPayment: (debtId: Long, paymentAmount: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val semanticColors = LocalDompetColors.current
    val currencySymbol = CurrencyFormatter.activeFormat.symbol
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var personName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("OWED_TO_ME") }
    var partialPayTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var deleteDebtTarget by remember { mutableStateOf<DebtEntity?>(null) }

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
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Hutang & Piutang", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            if (debts.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Payments,
                    title = "Belum Ada Catatan",
                    subtitle = "Catat pinjaman atau piutang agar mudah melacak cicilan dan pelunasan."
                )
            } else {
                debts.forEach { debt ->
                    val isOwedToMe = debt.type == "OWED_TO_ME"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = debt.personName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (isOwedToMe) "Piutang (Orang berhutang ke saya)" else "Hutang (Saya berhutang)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOwedToMe) semanticColors.income else semanticColors.expense
                                    )
                                    Text(
                                        text = if (debt.isPaid) {
                                            "Lunas (${CurrencyFormatter.formatRupiah(debt.amount)})"
                                        } else {
                                            "Sisa ${CurrencyFormatter.formatRupiah(debt.remainingAmount)} dari ${CurrencyFormatter.formatRupiah(debt.amount)}"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                IconButton(onClick = { deleteDebtTarget = debt }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus",
                                        tint = semanticColors.expense
                                    )
                                }
                            }
                            if (!debt.isPaid) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { partialPayTarget = debt },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Bayar Sebagian", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Button(
                                        onClick = { onRecordPayment(debt.id, debt.remainingAmount) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Lunasi", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Tambah Hutang / Piutang", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == "OWED_TO_ME",
                            onClick = { type = "OWED_TO_ME" },
                            label = { Text("Piutang (Dipinjam)") }
                        )
                        FilterChip(
                            selected = type == "I_OWE",
                            onClick = { type = "I_OWE" },
                            label = { Text("Hutang Saya") }
                        )
                    }
                    OutlinedTextField(
                        value = personName,
                        onValueChange = { personName = it },
                        label = { Text("Nama Orang") },
                        placeholder = { Text("Masukkan nama") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                        label = { Text("Nominal ($currencySymbol)") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = {
                            val amt = amountText.toLongOrNull() ?: 0L
                            val due = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 14) }.timeInMillis
                            onSaveDebt(
                                DebtEntity(
                                    personName = personName.trim(),
                                    amount = amt,
                                    paidAmount = 0L,
                                    type = type,
                                    dueDateMillis = due,
                                    isPaid = false
                                )
                            )
                            personName = ""
                            amountText = ""
                        },
                        enabled = personName.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Simpan Catatan")
                    }
                }
            }
        }
    }

    val targetDebt = partialPayTarget
    if (targetDebt != null) {
        var payStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { partialPayTarget = null },
            title = { Text("Bayar Sebagian (${targetDebt.personName})") },
            text = {
                Column {
                    Text(
                        "Sisa tagihan: ${CurrencyFormatter.formatRupiah(targetDebt.remainingAmount)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = payStr,
                        onValueChange = { payStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Nominal Pembayaran ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = payStr.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onRecordPayment(targetDebt.id, amt)
                            partialPayTarget = null
                        }
                    },
                    enabled = (payStr.toLongOrNull() ?: 0L) > 0L
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { partialPayTarget = null }) { Text("Batal") }
            }
        )
    }

    val pendingDeleteDebt = deleteDebtTarget
    if (pendingDeleteDebt != null) {
        AlertDialog(
            onDismissRequest = { deleteDebtTarget = null },
            title = { Text("Hapus Catatan ${pendingDeleteDebt.personName}?") },
            text = { Text("Catatan hutang/piutang ini akan dihapus secara permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDebt(pendingDeleteDebt.id)
                        deleteDebtTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteDebtTarget = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryRulesSheet(
    rules: List<CategoryRuleEntity>,
    categories: List<CategoryEntity>,
    onAddRule: (keyword: String, categoryId: Long) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val semanticColors = LocalDompetColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    var keyword by remember { mutableStateOf("") }
    var selectedCategoryId by remember(categories) { mutableLongStateOf(categories.firstOrNull()?.id ?: 0L) }
    var deleteRuleTarget by remember { mutableStateOf<CategoryRuleEntity?>(null) }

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
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Aturan Kategori Otomatis (Offline)", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }
            Text(
                "Jika catatan mengandung kata kunci berikut, DompetKu otomatis memilih kategori tanpa internet sebelum memanggil AI.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("Kata Kunci") },
                    placeholder = { Text("Kata kunci catatan") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                Button(
                    onClick = {
                        onAddRule(keyword, selectedCategoryId)
                        keyword = ""
                    },
                    enabled = keyword.isNotBlank() && selectedCategoryId > 0L,
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Tambah")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name) }
                    )
                }
            }

            if (rules.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Rule,
                    title = "Belum Ada Aturan Lokal",
                    subtitle = "Tambahkan kata kunci untuk mengisi kategori otomatis secara offline."
                )
            } else {
                rules.forEach { rule ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "\"${rule.keyword}\"  →  ${categoryMap[rule.categoryId]?.name ?: "-"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            IconButton(onClick = { deleteRuleTarget = rule }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus aturan",
                                    tint = semanticColors.expense
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingDeleteRule = deleteRuleTarget
    if (pendingDeleteRule != null) {
        AlertDialog(
            onDismissRequest = { deleteRuleTarget = null },
            title = { Text("Hapus Aturan \"${pendingDeleteRule.keyword}\"?") },
            text = { Text("Aturan pencocokan kategori otomatis ini akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRule(pendingDeleteRule.id)
                        deleteRuleTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteRuleTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun CsvImportPreviewDialog(
    csvContent: String,
    onPreviewParse: (String, String?) -> Result<ParsedCsvData>,
    onConfirmImport: (String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDatePattern by remember { mutableStateOf(CsvBackupHelper.supportedDateFormats.first().first) }
    val previewResult = remember(csvContent, selectedDatePattern) {
        onPreviewParse(csvContent, selectedDatePattern)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pratinjau Impor CSV") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Pilih format tanggal pada file CSV Anda:",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CsvBackupHelper.supportedDateFormats, key = { it.first }) { (pattern, label) ->
                        FilterChip(
                            selected = selectedDatePattern == pattern,
                            onClick = { selectedDatePattern = pattern },
                            label = { Text(label) }
                        )
                    }
                }

                previewResult.fold(
                    onSuccess = { parsed ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "Siap dipulihkan: ${parsed.rawTransactions.size} transaksi, ${parsed.wallets.size} dompet, ${parsed.budgetByCategoryName.size} anggaran.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                if (parsed.rawTransactions.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Contoh baris pertama:", style = MaterialTheme.typography.labelSmall)
                                    parsed.rawTransactions.take(4).forEach { tx ->
                                        Text(
                                            text = "• ${tx.categoryName}: ${CurrencyFormatter.formatRupiah(tx.amount)} (${CurrencyFormatter.formatFullDate(tx.dateMillis)})",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    },
                    onFailure = { err ->
                        Text(
                            text = err.message ?: "Format CSV tidak valid.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmImport(csvContent, selectedDatePattern)
                    onDismiss()
                },
                enabled = previewResult.isSuccess,
                modifier = Modifier.testTag("confirm_csv_import_btn")
            ) {
                Text("Konfirmasi Impor")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
