package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.datastore.AiSettings
import com.example.data.datastore.CardDensityOption
import com.example.data.datastore.CornerRoundnessOption
import com.example.data.datastore.FontSizeOption
import com.example.data.datastore.HomeSectionItem
import com.example.data.datastore.ThemeModeOption
import com.example.data.local.entity.CategoryEntity
import com.example.data.repository.DataSection
import com.example.ui.theme.AccentPresets
import com.example.ui.theme.LocalDompetAppearance
import com.example.ui.theme.LocalDompetColors
import com.example.ui.theme.colorToHex
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.parseHexColorOrDefault
import com.example.util.CategoryIconMapper
import com.example.util.CurrencyFormatter
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceCustomizationSheet(
    settings: AiSettings,
    onSelectThemeMode: (String) -> Unit,
    onSelectAccentColor: (String) -> Unit,
    onSelectCustomAccentHex: (String) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectFontSize: (String) -> Unit,
    onSelectCornerRoundness: (String) -> Unit,
    onSelectCardDensity: (String) -> Unit,
    onSelectCurrencyFormat: (String) -> Unit,
    onSelectFirstDayOfWeek: (Int) -> Unit,
    onSelectMonthStartDay: (Int) -> Unit,
    onUpdateHomeLayout: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appearance = LocalDompetAppearance.current
    val semanticColors = LocalDompetColors.current

    var showCustomPicker by remember { mutableStateOf(settings.accentColorKey == "custom") }
    val initialCustomColor = remember(settings.customAccentHex) {
        parseHexColorOrDefault(settings.customAccentHex)
    }
    var redInt by remember(settings.customAccentHex) { mutableIntStateOf((initialCustomColor.red * 255).roundToInt()) }
    var greenInt by remember(settings.customAccentHex) { mutableIntStateOf((initialCustomColor.green * 255).roundToInt()) }
    var blueInt by remember(settings.customAccentHex) { mutableIntStateOf((initialCustomColor.blue * 255).roundToInt()) }
    var hexInput by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex) }

    val homeItems = remember(settings.homeLayoutConfig) { settings.parsedHomeLayout() }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tampilan & Personalisasi", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            // 10. Live Preview Card at the top
            Surface(
                shape = RoundedCornerShape(appearance.largeRadius),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(appearance.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(appearance.sectionSpacing)
                ) {
                    Text(
                        text = "Pratinjau Langsung",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(appearance.cardRadius))
                            .background(Brush.linearGradient(listOf(semanticColors.heroStart, semanticColors.heroEnd)))
                            .padding(appearance.cardPadding)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Format Nominal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semanticColors.onHero.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = CurrencyFormatter.formatRupiah(1_250_000L),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = semanticColors.onHero
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(appearance.smallRadius),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Contoh",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 1. Theme Mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mode Tema", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeModeOption.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode.name,
                            onClick = { onSelectThemeMode(mode.name) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_mode_${mode.name}")
                        )
                    }
                }
            }

            // 3. Dynamic Color (Android 12+ only)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Surface(
                    shape = RoundedCornerShape(appearance.cardRadius),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Warna Dinamis (Material You)", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Ikuti palet wallpaper perangkat (Android 12+)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.dynamicColorEnabled,
                            onCheckedChange = onToggleDynamicColor,
                            modifier = Modifier.testTag("dynamic_color_toggle")
                        )
                    }
                }
            }

            // 2. Accent Color: 10 presets + custom picker (hex + sliders)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Warna Aksen", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentPresets.forEach { preset ->
                        val selected = settings.accentColorKey == preset.key && !settings.dynamicColorEnabled
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(preset.primary)
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else Modifier
                                    )
                                    .pressScaleClickable {
                                        showCustomPicker = false
                                        onToggleDynamicColor(false)
                                        onSelectAccentColor(preset.key)
                                    }
                                    .testTag("accent_${preset.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = contrastOnColor(preset.primary))
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(preset.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    val isCustom = settings.accentColorKey == "custom" && !settings.dynamicColorEnabled
                    val customPreviewColor = Color(redInt, greenInt, blueInt)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(customPreviewColor)
                                .then(
                                    if (isCustom || showCustomPicker) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else Modifier
                                )
                                .pressScaleClickable {
                                    showCustomPicker = !showCustomPicker
                                    onToggleDynamicColor(false)
                                    onSelectCustomAccentHex(colorToHex(customPreviewColor))
                                }
                                .testTag("accent_custom"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Colorize,
                                contentDescription = "Warna kustom",
                                tint = contrastOnColor(customPreviewColor),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Kustom", style = MaterialTheme.typography.labelSmall)
                    }
                }

                AnimatedVisibility(visible = showCustomPicker) {
                    Surface(
                        shape = RoundedCornerShape(appearance.cardRadius),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Pemilih Warna Kustom", style = MaterialTheme.typography.labelLarge)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = hexInput,
                                    onValueChange = { raw ->
                                        hexInput = raw.take(7)
                                        val clean = raw.trim().removePrefix("#")
                                        if (clean.length == 6 && clean.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                                            val parsed = parseHexColorOrDefault("#$clean")
                                            redInt = (parsed.red * 255).roundToInt()
                                            greenInt = (parsed.green * 255).roundToInt()
                                            blueInt = (parsed.blue * 255).roundToInt()
                                            onSelectCustomAccentHex("#${clean.uppercase()}")
                                        }
                                    },
                                    label = { Text("Kode Hex (#RRGGBB)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(appearance.smallRadius)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(appearance.smallRadius))
                                        .background(Color(redInt, greenInt, blueInt))
                                )
                            }

                            RgbSliderRow("Merah (R)", redInt, Color(0xFFEF4444)) { v ->
                                redInt = v
                                val hex = colorToHex(Color(redInt, greenInt, blueInt))
                                hexInput = hex
                                onSelectCustomAccentHex(hex)
                            }
                            RgbSliderRow("Hijau (G)", greenInt, Color(0xFF22C55E)) { v ->
                                greenInt = v
                                val hex = colorToHex(Color(redInt, greenInt, blueInt))
                                hexInput = hex
                                onSelectCustomAccentHex(hex)
                            }
                            RgbSliderRow("Biru (B)", blueInt, Color(0xFF3B82F6)) { v ->
                                blueInt = v
                                val hex = colorToHex(Color(redInt, greenInt, blueInt))
                                hexInput = hex
                                onSelectCustomAccentHex(hex)
                            }
                        }
                    }
                }
            }

            // 4. Font Size
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Ukuran Teks", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FontSizeOption.entries.forEach { opt ->
                        FilterChip(
                            selected = settings.fontSizeScale == opt.name,
                            onClick = { onSelectFontSize(opt.name) },
                            label = { Text(opt.label) }
                        )
                    }
                }
            }

            // 5. Corner Roundness
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Kelengkungan Sudut", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CornerRoundnessOption.entries.forEach { opt ->
                        FilterChip(
                            selected = settings.cornerRoundness == opt.name,
                            onClick = { onSelectCornerRoundness(opt.name) },
                            label = { Text(opt.label) }
                        )
                    }
                }
            }

            // 6. Card Density
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Kepadatan Kartu", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardDensityOption.entries.forEach { opt ->
                        FilterChip(
                            selected = settings.cardDensity == opt.name,
                            onClick = { onSelectCardDensity(opt.name) },
                            label = { Text(opt.label) }
                        )
                    }
                }
            }

            // 7. Currency Format, First Day of Week, Month Start Day (Payday)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Format Mata Uang", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CurrencyFormatter.supportedFormats.forEach { fmt ->
                        FilterChip(
                            selected = settings.currencyFormatKey == fmt.key,
                            onClick = { onSelectCurrencyFormat(fmt.key) },
                            label = { Text(fmt.label) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Hari Pertama Minggu (Kalender)", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Calendar.MONDAY to "Senin",
                        Calendar.SUNDAY to "Minggu",
                        Calendar.SATURDAY to "Sabtu"
                    ).forEach { (dayConst, label) ->
                        FilterChip(
                            selected = settings.firstDayOfWeek == dayConst,
                            onClick = { onSelectFirstDayOfWeek(dayConst) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(appearance.cardRadius),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tanggal Awal Bulan (Siklus Gajian)", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Laporan & anggaran dihitung mulai tgl ${settings.monthStartDay} tiap bulan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (settings.monthStartDay > 1) onSelectMonthStartDay(settings.monthStartDay - 1) },
                            enabled = settings.monthStartDay > 1
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi tanggal")
                        }
                        Text(
                            text = "${settings.monthStartDay}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(
                            onClick = { if (settings.monthStartDay < 28) onSelectMonthStartDay(settings.monthStartDay + 1) },
                            enabled = settings.monthStartDay < 28
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah tanggal")
                        }
                    }
                }
            }

            // 8. Home Layout (show/hide and reorder cards)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tata Letak Beranda", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { onUpdateHomeLayout(AiSettings.DEFAULT_HOME_LAYOUT) }) {
                        Text("Reset")
                    }
                }
                homeItems.forEachIndexed { index, item ->
                    Surface(
                        shape = RoundedCornerShape(appearance.smallRadius),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.section.title, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutable = homeItems.toMutableList()
                                        val moved = mutable.removeAt(index)
                                        mutable.add(index - 1, moved)
                                        onUpdateHomeLayout(AiSettings.serializeHomeLayout(mutable))
                                    }
                                },
                                enabled = index > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Naikkan", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (index < homeItems.lastIndex) {
                                        val mutable = homeItems.toMutableList()
                                        val moved = mutable.removeAt(index)
                                        mutable.add(index + 1, moved)
                                        onUpdateHomeLayout(AiSettings.serializeHomeLayout(mutable))
                                    }
                                },
                                enabled = index < homeItems.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Turunkan", modifier = Modifier.size(18.dp))
                            }
                            Switch(
                                checked = item.visible,
                                onCheckedChange = { checked ->
                                    val mutable = homeItems.mapIndexed { i, itItem ->
                                        if (i == index) HomeSectionItem(itItem.section, checked) else itItem
                                    }
                                    onUpdateHomeLayout(AiSettings.serializeHomeLayout(mutable))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RgbSliderRow(
    label: String,
    value: Int,
    accent: Color,
    onChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text("$value", style = MaterialTheme.typography.labelSmall)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryManagerSheet(
    categories: List<CategoryEntity>,
    onAddCategory: (name: String, type: String, icon: String, colorHex: String) -> Unit,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appearance = LocalDompetAppearance.current
    val semanticColors = LocalDompetColors.current

    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("EXPENSE") }
    var iconKey by remember { mutableStateOf("lainnya") }
    var colorHex by remember { mutableStateOf("#10B981") }
    var deleteTarget by remember { mutableStateOf<CategoryEntity?>(null) }

    fun openEditor(existing: CategoryEntity?) {
        editingCategory = existing
        name = existing?.name ?: ""
        type = existing?.type ?: "EXPENSE"
        iconKey = existing?.icon ?: "lainnya"
        colorHex = existing?.colorHex ?: CategoryIconMapper.availableCategoryHexColors.first()
        showForm = true
    }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Kelola Kategori", style = MaterialTheme.typography.titleLarge)
                Row {
                    Button(
                        onClick = { openEditor(null) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(appearance.smallRadius)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }
            }

            AnimatedVisibility(visible = showForm) {
                Surface(
                    shape = RoundedCornerShape(appearance.cardRadius),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (editingCategory == null) "Kategori Baru" else "Edit ${editingCategory?.name}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nama Kategori") },
                            placeholder = { Text("Masukkan nama kategori") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(appearance.smallRadius)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("EXPENSE" to "Pengeluaran", "INCOME" to "Pemasukan", "BOTH" to "Keduanya").forEach { (k, lbl) ->
                                FilterChip(
                                    selected = type == k,
                                    onClick = { type = k },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        Text("Ikon", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryIconMapper.availableCategoryIcons.forEach { (key, label) ->
                                val selected = iconKey == key
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(appearance.smallRadius))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface
                                        )
                                        .then(
                                            if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(appearance.smallRadius))
                                            else Modifier
                                        )
                                        .pressScaleClickable { iconKey = key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryIconMapper.iconForKey(key),
                                        contentDescription = label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Text("Warna", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryIconMapper.availableCategoryHexColors.forEach { hex ->
                                val col = parseHexColorOrDefault(hex)
                                val selected = colorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .then(
                                            if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else Modifier
                                        )
                                        .pressScaleClickable { colorHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = hex,
                                            tint = contrastOnColor(col),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showForm = false },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(appearance.smallRadius)
                            ) {
                                Text("Batal")
                            }
                            Button(
                                onClick = {
                                    val target = editingCategory
                                    if (target == null) {
                                        onAddCategory(name.trim(), type, iconKey, colorHex)
                                    } else {
                                        onUpdateCategory(
                                            target.copy(
                                                name = name.trim(),
                                                type = type,
                                                icon = iconKey,
                                                colorHex = colorHex
                                            )
                                        )
                                    }
                                    showForm = false
                                },
                                enabled = name.isNotBlank(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(appearance.smallRadius)
                            ) {
                                Text("Simpan")
                            }
                        }
                    }
                }
            }

            categories.forEachIndexed { index, cat ->
                val catColor = CategoryIconMapper.colorForCategory(cat)
                Surface(
                    shape = RoundedCornerShape(appearance.cardRadius),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(appearance.smallRadius))
                                .background(catColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconMapper.iconForKey(cat.icon),
                                contentDescription = cat.name,
                                tint = catColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = when (cat.type) {
                                    "INCOME" -> "Pemasukan"
                                    "BOTH" -> "Semua Tipe"
                                    else -> "Pengeluaran"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val reordered = categories.toMutableList()
                                    val item = reordered.removeAt(index)
                                    reordered.add(index - 1, item)
                                    onReorderCategories(reordered)
                                }
                            },
                            enabled = index > 0
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Naikkan", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (index < categories.lastIndex) {
                                    val reordered = categories.toMutableList()
                                    val item = reordered.removeAt(index)
                                    reordered.add(index + 1, item)
                                    onReorderCategories(reordered)
                                }
                            },
                            enabled = index < categories.lastIndex
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Turunkan", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { openEditor(cat) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${cat.name}", modifier = Modifier.size(18.dp))
                        }
                        if (categories.size > 1) {
                            IconButton(onClick = { deleteTarget = cat }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus ${cat.name}",
                                    tint = semanticColors.expense,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = deleteTarget
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus Kategori ${pendingDelete.name}?") },
            text = {
                Text("Transaksi yang sudah memakai kategori ini akan dipindahkan otomatis ke kategori cadangan agar riwayat tetap aman.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(pendingDelete.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun DeleteSectionDataDialog(
    txCount: Int,
    budgetCount: Int,
    goalCount: Int,
    debtCount: Int,
    billCount: Int,
    onDeleteSection: (DataSection) -> Unit,
    onDismiss: () -> Unit
) {
    val semanticColors = LocalDompetColors.current
    var confirmTarget by remember { mutableStateOf<DataSection?>(null) }

    val items = listOf(
        DataSection.TRANSACTIONS to txCount,
        DataSection.BUDGETS to budgetCount,
        DataSection.GOALS to goalCount,
        DataSection.DEBTS to debtCount,
        DataSection.BILLS to billCount
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hapus Data per Bagian") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Pilih bagian data yang ingin dikosongkan. Tindakan ini tidak dapat dibatalkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                items.forEach { (section, count) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(section.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "$count item",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { confirmTarget = section },
                                enabled = count > 0
                            ) {
                                Text("Hapus", color = if (count > 0) semanticColors.expense else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )

    val target = confirmTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { confirmTarget = null },
            title = { Text("Hapus ${target.label}?") },
            text = { Text("Semua data pada bagian ${target.label} akan dihapus permanen dari perangkat.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSection(target)
                        confirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense)
                ) {
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun DeleteAllDataDialog(
    onConfirmDeleteAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val semanticColors = LocalDompetColors.current
    var confirmationText by remember { mutableStateOf("") }
    val isValid = confirmationText.trim() == "HAPUS"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hapus Semua Data?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Semua dompet, transaksi, anggaran, target tabungan, tagihan, hutang/piutang, preset, aturan, dan lampiran foto akan dihapus permanen (hanya kategori bawaan yang dipertahankan).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Ketik HAPUS untuk mengonfirmasi:",
                    style = MaterialTheme.typography.labelLarge
                )
                OutlinedTextField(
                    value = confirmationText,
                    onValueChange = { confirmationText = it },
                    placeholder = { Text("HAPUS") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_delete_all_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmDeleteAll()
                    onDismiss()
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = semanticColors.expense),
                modifier = Modifier.testTag("confirm_delete_all_btn")
            ) {
                Text("Hapus Semua Data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
