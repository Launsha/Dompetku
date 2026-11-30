package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.datastore.AiSettings
import com.example.data.datastore.ThemeModeOption
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.AccentPresets
import com.example.ui.theme.LocalDompetAppearance
import com.example.ui.theme.LocalDompetColors
import com.example.ui.theme.contrastOnColor
import com.example.util.CategoryIconMapper
import com.example.util.CurrencyFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    settings: AiSettings,
    onSelectThemeMode: (String) -> Unit,
    onSelectAccentColor: (String) -> Unit,
    onFinishOnboarding: (
        walletName: String,
        walletIcon: String,
        openingBalance: Long,
        aiEnabled: Boolean,
        apiKey: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalDompetAppearance.current
    val semanticColors = LocalDompetColors.current

    var step by remember { mutableIntStateOf(0) } // 0, 1, 2
    var walletName by remember { mutableStateOf("") }
    var walletIcon by remember { mutableStateOf("tunai") }
    var openingBalanceText by remember { mutableStateOf("") }
    var walletError by remember { mutableStateOf<String?>(null) }

    var aiEnabled by remember { mutableStateOf(settings.aiEnabled) }
    var apiKey by remember { mutableStateOf(settings.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    BackHandler(enabled = step > 0) {
        step -= 1
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Progress Header
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Langkah ${step + 1} dari 3",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LinearProgressIndicator(
                            progress = { (step + 1) / 3f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }

                    when (step) {
                        0 -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Pilih Tampilan DompetKu",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "Pilih mode tema dan warna aksen favorit Anda. Bisa diubah kapan saja di Pengaturan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Live Preview Card
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(appearance.largeRadius))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(semanticColors.heroStart, semanticColors.heroEnd)
                                        )
                                    )
                                    .padding(appearance.cardPadding)
                            ) {
                                Column {
                                    Text(
                                        text = "DompetKu",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = semanticColors.onHero.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(0L),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = semanticColors.onHero
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Pratinjau tema langsung",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semanticColors.onHero.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            Text("Mode Tema", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeModeOption.entries.forEach { option ->
                                    FilterChip(
                                        selected = settings.themeMode == option.name,
                                        onClick = { onSelectThemeMode(option.name) },
                                        label = { Text(option.label) },
                                        modifier = Modifier.testTag("onboarding_theme_${option.name}")
                                    )
                                }
                            }

                            Text("Warna Aksen", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AccentPresets.forEach { preset ->
                                    val selected = settings.accentColorKey == preset.key
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(preset.primary)
                                            .then(
                                                if (selected) {
                                                    Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                                } else Modifier
                                            )
                                            .pressScaleClickable { onSelectAccentColor(preset.key) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = preset.label,
                                                tint = contrastOnColor(preset.primary)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Buat Dompet Pertama",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "Tambahkan dompet atau rekening pertama Anda beserta saldo awalnya agar pencatatan langsung akurat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("tunai" to "Tunai", "bank" to "Bank", "ewallet" to "E-Wallet").forEach { (key, label) ->
                                    FilterChip(
                                        selected = walletIcon == key,
                                        onClick = { walletIcon = key },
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

                            OutlinedTextField(
                                value = walletName,
                                onValueChange = {
                                    walletName = it
                                    walletError = null
                                },
                                label = { Text("Nama Dompet") },
                                placeholder = { Text("Masukkan nama dompet") },
                                singleLine = true,
                                isError = walletError != null,
                                supportingText = walletError?.let { err -> { Text(err) } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_wallet_name"),
                                shape = RoundedCornerShape(appearance.smallRadius)
                            )

                            OutlinedTextField(
                                value = openingBalanceText,
                                onValueChange = { raw ->
                                    openingBalanceText = raw.filter { it.isDigit() }
                                },
                                label = { Text("Saldo Awal (${CurrencyFormatter.activeFormat.symbol})") },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_wallet_balance"),
                                shape = RoundedCornerShape(appearance.smallRadius)
                            )
                        }

                        else -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Asisten AI (Opsional)",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "DompetKu bekerja 100% offline. Jika ingin memakai Input Cerdas, Scan Struk, dan Tanya AI, aktifkan Gemini API Key di bawah atau atur nanti di Pengaturan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Surface(
                                shape = RoundedCornerShape(appearance.cardRadius),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Aktifkan Fitur AI", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Membutuhkan koneksi internet & API Key pribadi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = aiEnabled,
                                        onCheckedChange = { aiEnabled = it }
                                    )
                                }
                            }

                            if (aiEnabled) {
                                OutlinedTextField(
                                    value = apiKey,
                                    onValueChange = { apiKey = it },
                                    label = { Text("Gemini API Key (opsional)") },
                                    placeholder = { Text("Tempel API Key dari Google AI Studio") },
                                    singleLine = true,
                                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showApiKey = !showApiKey }) {
                                            Icon(
                                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showApiKey) "Sembunyikan" else "Tampilkan"
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_api_key"),
                                    shape = RoundedCornerShape(appearance.smallRadius)
                                )
                            }
                        }
                    }
                }

                // Bottom Navigation Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            modifier = Modifier.height(50.dp),
                            shape = RoundedCornerShape(appearance.smallRadius)
                        ) {
                            Text("Kembali")
                        }
                    }

                    if (step == 1) {
                        TextButton(
                            onClick = {
                                walletError = null
                                step = 2
                            },
                            modifier = Modifier.testTag("onboarding_skip_wallet_btn")
                        ) {
                            Text("Lewati")
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = {
                            when (step) {
                                0 -> step = 1
                                1 -> {
                                    if (walletName.isBlank()) {
                                        walletError = "Masukkan nama dompet atau ketuk Lewati."
                                    } else {
                                        step = 2
                                    }
                                }
                                else -> {
                                    val bal = openingBalanceText.toLongOrNull() ?: 0L
                                    onFinishOnboarding(walletName.trim(), walletIcon, bal, aiEnabled, apiKey.trim())
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("onboarding_next_btn"),
                        shape = RoundedCornerShape(appearance.smallRadius)
                    ) {
                        Text(if (step < 2) "Lanjut" else "Selesai & Mulai")
                    }
                }
            }
        }
    }
}
