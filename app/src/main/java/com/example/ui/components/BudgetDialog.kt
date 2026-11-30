package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.ui.theme.LocalDompetColors

@Composable
fun BudgetEditDialog(
    category: CategoryEntity,
    currentLimit: Long,
    onSave: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val semanticColors = LocalDompetColors.current
    val symbol = com.example.util.CurrencyFormatter.activeFormat.symbol
    var limitText by remember(category, currentLimit) {
        mutableStateOf(if (currentLimit > 0L) currentLimit.toString() else "")
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Anggaran ${category.name}")
        },
        text = {
            Column {
                Text(
                    text = "Atur batas pengeluaran bulanan untuk kategori ${category.name}. Pengingat muncul otomatis di 80% dan 100%.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { raw -> limitText = raw.filter { it.isDigit() } },
                    label = { Text("Batas Bulanan ($symbol)") },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(500_000L to "500rb", 1_000_000L to "1jt", 2_000_000L to "2jt").forEach { (preset, label) ->
                        FilterChip(
                            selected = limitText.toLongOrNull() == preset,
                            onClick = { limitText = preset.toString() },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = limitText.toLongOrNull() ?: 0L
                    onSave(value)
                    onDismiss()
                },
                enabled = (limitText.toLongOrNull() ?: 0L) > 0L
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                if (currentLimit > 0L) {
                    TextButton(
                        onClick = { showDeleteConfirm = true }
                    ) {
                        Text("Hapus", color = semanticColors.expense)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        }
    )

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Anggaran ${category.name}?") },
            text = { Text("Batas anggaran bulanan untuk kategori ini akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        onSave(0L)
                        showDeleteConfirm = false
                        onDismiss()
                    }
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
fun AddCategoryDialog(
    onSave: (name: String, type: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("EXPENSE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kategori") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kategori") },
                    placeholder = { Text("Masukkan nama kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "EXPENSE",
                        onClick = { type = "EXPENSE" },
                        label = { Text("Pengeluaran") }
                    )
                    FilterChip(
                        selected = type == "INCOME",
                        onClick = { type = "INCOME" },
                        label = { Text("Pemasukan") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name.trim(), type)
                    onDismiss()
                },
                enabled = name.isNotBlank()
            ) {
                Text("Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
