package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.datastore.CornerRoundnessOption
import com.example.data.datastore.FontSizeOption
import com.example.data.datastore.ThemeModeOption
import com.example.ui.DompetUiState
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.LocalDompetAppearance
import com.example.ui.theme.LocalDompetColors
import com.example.ui.theme.accentPresetForSettings
import com.example.util.CurrencyFormatter
import com.example.worker.DompetNotificationHelper

@Composable
fun SettingsScreen(
    uiState: DompetUiState,
    onToggleAi: (Boolean) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleHideBalance: (Boolean) -> Unit,
    onToggleBlockScreenshots: (Boolean) -> Unit,
    onSetDailyNudge: (Boolean, Int, Int) -> Unit,
    onBackupNowToDownloads: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenCategoryManager: () -> Unit,
    onOpenCategoryRules: () -> Unit,
    onOpenRecurringBills: () -> Unit,
    onOpenTanyaAi: () -> Unit,
    onOpenDeleteSectionData: () -> Unit,
    onOpenDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semanticColors = LocalDompetColors.current
    val appearance = LocalDompetAppearance.current
    var apiKeyInput by remember { mutableStateOf(uiState.aiSettings.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    val biometricSupported = remember(context) {
        val bm = BiometricManager.from(context)
        bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetDailyNudge(true, uiState.aiSettings.dailyNudgeHour, uiState.aiSettings.dailyNudgeMinute)
        }
    }

    LaunchedEffect(uiState.aiSettings.apiKey) {
        apiKeyInput = uiState.aiSettings.apiKey
    }

    val aiStatusText = when {
        uiState.aiSettings.apiKey.isBlank() -> "Atur API key di Pengaturan"
        !uiState.aiSettings.aiEnabled -> "AI Nonaktif (Mode 100% Offline)"
        else -> "AI Siap Digunakan"
    }
    val aiStatusColor = when {
        uiState.aiSettings.apiKey.isBlank() -> semanticColors.warning
        !uiState.aiSettings.aiEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> semanticColors.income
    }

    val themeLabel = remember(uiState.aiSettings.themeMode) {
        ThemeModeOption.entries.firstOrNull { it.name == uiState.aiSettings.themeMode }?.label ?: "Ikuti sistem"
    }
    val fontLabel = remember(uiState.aiSettings.fontSizeScale) {
        FontSizeOption.entries.firstOrNull { it.name == uiState.aiSettings.fontSizeScale }?.label ?: "Normal"
    }
    val roundLabel = remember(uiState.aiSettings.cornerRoundness) {
        CornerRoundnessOption.entries.firstOrNull { it.name == uiState.aiSettings.cornerRoundness }?.label ?: "Sedang"
    }
    val currentAccent = remember(uiState.aiSettings.accentColorKey, uiState.aiSettings.customAccentHex) {
        accentPresetForSettings(uiState.aiSettings.accentColorKey, uiState.aiSettings.customAccentHex)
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
            item {
                Text(
                    text = "Pengaturan",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Tampilan & Deep Customization Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(appearance.cardRadius))
                        .pressScaleClickable(onClick = onOpenAppearance)
                        .testTag("settings_open_appearance_card"),
                    shape = RoundedCornerShape(appearance.cardRadius),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(appearance.cardPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(currentAccent.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Tampilan",
                                tint = currentAccent.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tampilan & Personalisasi", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$themeLabel • ${currentAccent.label} • Teks $fontLabel • Sudut $roundLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Format ${CurrencyFormatter.activeFormat.label} • Awal bulan tgl ${uiState.aiSettings.monthStartDay} • Tata letak Beranda",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Buka pengaturan tampilan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Security & Privacy Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(appearance.cardRadius),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(appearance.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Keamanan & Privasi", style = MaterialTheme.typography.titleMedium)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Kunci Aplikasi (Biometrik / PIN)", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = if (biometricSupported) {
                                            "Minta sidik jari / PIN perangkat saat dibuka"
                                        } else {
                                            "Perangkat belum mengatur kunci layar (dilewati)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.aiSettings.appLockEnabled && biometricSupported,
                                onCheckedChange = onToggleAppLock,
                                enabled = biometricSupported,
                                modifier = Modifier.testTag("settings_app_lock_toggle")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Sembunyikan Saldo di Beranda", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Samarkan nominal saldo pada kartu utama",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.aiSettings.hideBalanceOnHome,
                                onCheckedChange = onToggleHideBalance,
                                modifier = Modifier.testTag("settings_hide_balance_toggle")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.ScreenshotMonitor, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Blokir Screenshot (FLAG_SECURE)", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Cegah tangkapan layar & sembunyikan pratinjau Recent Apps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.aiSettings.blockScreenshots,
                                onCheckedChange = onToggleBlockScreenshots,
                                modifier = Modifier.testTag("settings_block_screenshots_toggle")
                            )
                        }
                    }
                }
            }

            // Daily Nudge & Automation Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Pengingat & Aturan Lokal", style = MaterialTheme.typography.titleMedium)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Pengingat Catat Harian", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Notifikasi jika belum ada transaksi hari ini",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.aiSettings.dailyNudgeEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !DompetNotificationHelper.canPostNotifications(context)
                                    ) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetDailyNudge(enabled, uiState.aiSettings.dailyNudgeHour, uiState.aiSettings.dailyNudgeMinute)
                                    }
                                }
                            )
                        }

                        if (uiState.aiSettings.dailyNudgeEnabled) {
                            val timeLabel = "${uiState.aiSettings.dailyNudgeHour.toString().padStart(2, '0')}:${uiState.aiSettings.dailyNudgeMinute.toString().padStart(2, '0')}"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Waktu pengingat: $timeLabel", style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m -> onSetDailyNudge(true, h, m) },
                                        uiState.aiSettings.dailyNudgeHour,
                                        uiState.aiSettings.dailyNudgeMinute,
                                        true
                                    ).show()
                                }) {
                                    Text("Ubah Jam")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Rule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("${uiState.categoryRules.size} Aturan Auto-Kategori Lokal", style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(onClick = onOpenCategoryRules) { Text("Kelola") }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EventRepeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("${uiState.recurringBills.size} Tagihan Berulang", style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(onClick = onOpenRecurringBills) { Text("Kelola") }
                        }
                    }
                }
            }

            // AI Settings Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Asisten AI", tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Asisten AI (Gemini)", style = MaterialTheme.typography.titleMedium)
                                    Text(aiStatusText, style = MaterialTheme.typography.labelMedium, color = aiStatusColor)
                                }
                            }
                            Switch(
                                checked = uiState.aiSettings.aiEnabled,
                                onCheckedChange = onToggleAi,
                                modifier = Modifier.testTag("settings_ai_toggle")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Opsional dan membutuhkan internet. API Key disimpan secara lokal di perangkat Anda via DataStore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("Gemini API Key Anda") },
                            placeholder = { Text("Tempel API Key dari Google AI Studio") },
                            singleLine = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showApiKey) "Sembunyikan API Key" else "Tampilkan API Key"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_api_key_input"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveApiKey(apiKeyInput) },
                                enabled = apiKeyInput.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_save_api_key_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Simpan Key")
                            }
                            OutlinedButton(
                                onClick = onOpenTanyaAi,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Tanya AI")
                            }
                            if (uiState.aiSettings.apiKey.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        apiKeyInput = ""
                                        onClearApiKey()
                                    },
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Hapus")
                                }
                            }
                        }
                    }
                }
            }

            // Data: Backup, Restore & Delete Card
            item {
                val lastBackupLabel = if (uiState.aiSettings.lastBackupMillis > 0L) {
                    "Cadangan terakhir: ${CurrencyFormatter.formatFullDate(uiState.aiSettings.lastBackupMillis)}"
                } else {
                    "Belum pernah dicadangkan otomatis"
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(appearance.cardRadius),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(appearance.cardPadding)) {
                        Text("Data: Cadangkan, Pulihkan & Hapus", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Cadangan otomatis mingguan menyimpan hingga 5 file terakhir di Download/DompetKu-Backup tanpa izin penyimpanan. $lastBackupLabel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onBackupNowToDownloads,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auto_backup_now_btn"),
                            shape = RoundedCornerShape(appearance.smallRadius)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cadangkan ke Download/DompetKu-Backup")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportCsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_csv_btn"),
                                shape = RoundedCornerShape(appearance.smallRadius)
                            ) {
                                Text("Ekspor Pilih Folder")
                            }
                            OutlinedButton(
                                onClick = onImportCsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("import_csv_btn"),
                                shape = RoundedCornerShape(appearance.smallRadius)
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Impor CSV")
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenDeleteSectionData,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("delete_section_data_btn"),
                                shape = RoundedCornerShape(appearance.smallRadius)
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hapus per bagian")
                            }
                            OutlinedButton(
                                onClick = onOpenDeleteAllData,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = semanticColors.expense),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("delete_all_data_btn"),
                                shape = RoundedCornerShape(appearance.smallRadius)
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hapus semua data")
                            }
                        }
                    }
                }
            }

            // Dompet & Kategori Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(appearance.cardRadius),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(appearance.cardPadding)) {
                        Text("Dompet & Kategori", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("${uiState.wallets.size} Dompet aktif", style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(onClick = onOpenWallets) { Text("Kelola & Transfer") }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("${uiState.categories.size} Kategori tersedia", style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(
                                onClick = onOpenCategoryManager,
                                modifier = Modifier.testTag("open_category_manager_btn")
                            ) {
                                Text("Kelola Kategori")
                            }
                        }
                    }
                }
            }

            // Privacy & Offline Info Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = "Privasi & Offline",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("DompetKu • 100% Offline-First", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Semua data keuangan tersimpan lokal di Room Database. Fitur AI bersifat opsional dan hanya mengirim ringkasan agregat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
