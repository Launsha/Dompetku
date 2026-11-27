package com.example.util

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.entity.WalletEntity
import java.text.SimpleDateFormat
import java.util.Locale

data class CsvBackupBundle(
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val budgets: List<BudgetEntity>,
    val transactions: List<TransactionEntity>
)

data class ParsedCsvData(
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val budgetByCategoryName: Map<String, Long>,
    val rawTransactions: List<RawCsvTransaction>
)

data class RawCsvTransaction(
    val type: TransactionType,
    val amount: Long,
    val categoryName: String,
    val walletName: String,
    val note: String,
    val dateMillis: Long,
    val tags: String = ""
)

object CsvBackupHelper {

    private const val HEADER = "record_type,type,name,amount,category,wallet,note,date,tags"

    val supportedDateFormats = listOf(
        "yyyy-MM-dd HH:mm:ss" to "Standar (2026-11-27 12:00:00)",
        "dd/MM/yyyy" to "Indonesia (27/11/2026)",
        "yyyy-MM-dd" to "ISO (2026-11-27)",
        "dd-MM-yyyy" to "Strip (27-11-2026)",
        "MM/dd/yyyy" to "US (11/27/2026)"
    )

    fun exportToCsv(bundle: CsvBackupBundle): String {
        val categoryMap = bundle.categories.associateBy { it.id }
        val walletMap = bundle.wallets.associateBy { it.id }

        val sb = StringBuilder()
        sb.appendLine(HEADER)

        bundle.wallets.forEach { w ->
            sb.appendLine(
                listOf("WALLET", w.icon, w.name, w.balance.toString(), "", "", "", "", "")
                    .joinToString(",") { escapeCsv(it) }
            )
        }

        bundle.categories.forEach { c ->
            sb.appendLine(
                listOf("CATEGORY", c.type, c.name, if (c.isDefault) "1" else "0", c.icon, "", "", "", "")
                    .joinToString(",") { escapeCsv(it) }
            )
        }

        bundle.budgets.forEach { b ->
            val catName = categoryMap[b.categoryId]?.name ?: "Lainnya"
            sb.appendLine(
                listOf("BUDGET", "", catName, b.monthlyLimit.toString(), catName, "", "", "", "")
                    .joinToString(",") { escapeCsv(it) }
            )
        }

        bundle.transactions.forEach { t ->
            val catName = categoryMap[t.categoryId]?.name ?: "Lainnya"
            val walletName = walletMap[t.walletId]?.name ?: "Tunai"
            sb.appendLine(
                listOf(
                    "TRANSACTION",
                    t.type.name,
                    "",
                    t.amount.toString(),
                    catName,
                    walletName,
                    t.note,
                    CurrencyFormatter.formatCsvDate(t.dateMillis),
                    t.tags
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        return sb.toString()
    }

    fun parseCsv(content: String, customDatePattern: String? = null): ParsedCsvData {
        val lines = parseCsvRows(content)
        if (lines.isEmpty()) {
            throw IllegalArgumentException("File CSV kosong.")
        }

        val wallets = mutableListOf<WalletEntity>()
        val categories = mutableListOf<CategoryEntity>()
        val budgets = mutableMapOf<String, Long>()
        val transactions = mutableListOf<RawCsvTransaction>()

        val firstRowLower = lines.first().map { it.trim().lowercase() }
        val firstCell = firstRowLower.firstOrNull().orEmpty()
        val isDompetFormat = firstCell == "record_type" || firstCell == "type"
        val isGenericFlatHeader = !isDompetFormat && (
            firstRowLower.any { it in setOf("amount", "nominal", "jumlah") } &&
                firstRowLower.any { it in setOf("date", "tanggal", "tgl") }
            )
        val hasHeader = isDompetFormat || isGenericFlatHeader
        val startIndex = if (hasHeader) 1 else 0

        if (isGenericFlatHeader) {
            val dateIdx = firstRowLower.indexOfFirst { it in setOf("date", "tanggal", "tgl") }
            val typeIdx = firstRowLower.indexOfFirst { it in setOf("type", "tipe", "jenis") }
            val amountIdx = firstRowLower.indexOfFirst { it in setOf("amount", "nominal", "jumlah") }
            val catIdx = firstRowLower.indexOfFirst { it in setOf("category", "kategori") }
            val walletIdx = firstRowLower.indexOfFirst { it in setOf("wallet", "dompet", "akun") }
            val noteIdx = firstRowLower.indexOfFirst { it in setOf("note", "catatan", "keterangan", "deskripsi") }
            val tagsIdx = firstRowLower.indexOfFirst { it in setOf("tags", "tag", "label") }

            for (i in startIndex until lines.size) {
                val cols = lines[i]
                if (cols.isEmpty() || cols.all { it.isBlank() }) continue
                val rawAmtStr = cols.getOrNull(amountIdx)?.trim()?.replace(".", "")?.replace(",", "") ?: continue
                val amount = rawAmtStr.toLongOrNull() ?: continue
                if (amount <= 0L) continue
                val rawType = if (typeIdx >= 0) cols.getOrNull(typeIdx)?.trim()?.uppercase().orEmpty() else "EXPENSE"
                val type = when {
                    rawType == "INCOME" || rawType == "PEMASUKAN" || rawType == "MASUK" -> TransactionType.INCOME
                    else -> TransactionType.EXPENSE
                }
                val categoryName = if (catIdx >= 0) cols.getOrNull(catIdx)?.trim().orEmpty().ifEmpty { "Lainnya" } else "Lainnya"
                val walletName = if (walletIdx >= 0) cols.getOrNull(walletIdx)?.trim().orEmpty().ifEmpty { "Tunai" } else "Tunai"
                val note = if (noteIdx >= 0) cols.getOrNull(noteIdx)?.trim().orEmpty() else ""
                val dateRaw = if (dateIdx >= 0) cols.getOrNull(dateIdx)?.trim().orEmpty() else ""
                val tags = if (tagsIdx >= 0) cols.getOrNull(tagsIdx)?.trim().orEmpty() else ""
                val dateMillis = parseFlexibleDate(dateRaw, customDatePattern) ?: System.currentTimeMillis()
                transactions.add(
                    RawCsvTransaction(
                        type = type,
                        amount = amount,
                        categoryName = categoryName,
                        walletName = walletName,
                        note = note,
                        dateMillis = dateMillis,
                        tags = tags
                    )
                )
            }
        } else {
            for (i in startIndex until lines.size) {
                val cols = lines[i]
                if (cols.isEmpty() || cols.all { it.isBlank() }) continue

                val recordType = cols.getOrNull(0)?.trim()?.uppercase() ?: continue
                when (recordType) {
                    "WALLET" -> {
                        val icon = cols.getOrNull(1)?.trim().orEmpty().ifEmpty { "dompet" }
                        val name = cols.getOrNull(2)?.trim().orEmpty()
                        val balance = cols.getOrNull(3)?.trim()?.toLongOrNull() ?: 0L
                        if (name.isNotEmpty()) {
                            wallets.add(WalletEntity(name = name, balance = balance, icon = icon))
                        }
                    }

                    "CATEGORY" -> {
                        val type = cols.getOrNull(1)?.trim()?.uppercase().orEmpty().ifEmpty { "EXPENSE" }
                        val name = cols.getOrNull(2)?.trim().orEmpty()
                        val isDefault = cols.getOrNull(3)?.trim() == "1"
                        val icon = cols.getOrNull(4)?.trim().orEmpty().ifEmpty { "lainnya" }
                        if (name.isNotEmpty()) {
                            categories.add(
                                CategoryEntity(
                                    name = name,
                                    icon = icon,
                                    type = type,
                                    isDefault = isDefault
                                )
                            )
                        }
                    }

                    "BUDGET" -> {
                        val catName = cols.getOrNull(4)?.trim()?.ifEmpty { cols.getOrNull(2)?.trim().orEmpty() }.orEmpty()
                        val limit = cols.getOrNull(3)?.trim()?.toLongOrNull() ?: 0L
                        if (catName.isNotEmpty() && limit > 0L) {
                            budgets[catName] = limit
                        }
                    }

                    "TRANSACTION" -> {
                        val typeStr = cols.getOrNull(1)?.trim()?.uppercase() ?: "EXPENSE"
                        val type = runCatching { TransactionType.valueOf(typeStr) }.getOrDefault(TransactionType.EXPENSE)
                        val amount = cols.getOrNull(3)?.trim()?.toLongOrNull() ?: continue
                        val categoryName = cols.getOrNull(4)?.trim().orEmpty().ifEmpty { "Lainnya" }
                        val walletName = cols.getOrNull(5)?.trim().orEmpty().ifEmpty { "Tunai" }
                        val note = cols.getOrNull(6)?.trim().orEmpty()
                        val dateRaw = cols.getOrNull(7)?.trim().orEmpty()
                        val tags = cols.getOrNull(8)?.trim().orEmpty()
                        val dateMillis = parseFlexibleDate(dateRaw, customDatePattern) ?: System.currentTimeMillis()
                        if (amount > 0L) {
                            transactions.add(
                                RawCsvTransaction(
                                    type = type,
                                    amount = amount,
                                    categoryName = categoryName,
                                    walletName = walletName,
                                    note = note,
                                    dateMillis = dateMillis,
                                    tags = tags
                                )
                            )
                        }
                    }

                    // Support simple flat transaction CSV: INCOME/EXPENSE,amount,category,wallet,note,date
                    "INCOME", "EXPENSE" -> {
                        val type = TransactionType.valueOf(recordType)
                        val amount = cols.getOrNull(1)?.trim()?.toLongOrNull() ?: continue
                        val categoryName = cols.getOrNull(2)?.trim().orEmpty().ifEmpty { "Lainnya" }
                        val walletName = cols.getOrNull(3)?.trim().orEmpty().ifEmpty { "Tunai" }
                        val note = cols.getOrNull(4)?.trim().orEmpty()
                        val dateRaw = cols.getOrNull(5)?.trim().orEmpty()
                        val dateMillis = parseFlexibleDate(dateRaw, customDatePattern) ?: System.currentTimeMillis()
                        if (amount > 0L) {
                            transactions.add(
                                RawCsvTransaction(
                                    type = type,
                                    amount = amount,
                                    categoryName = categoryName,
                                    walletName = walletName,
                                    note = note,
                                    dateMillis = dateMillis
                                )
                            )
                        }
                    }
                }
            }
        }

        if (wallets.isEmpty() && categories.isEmpty() && transactions.isEmpty()) {
            throw IllegalArgumentException("Format CSV tidak dikenali atau tidak berisi data DompetKu.")
        }

        return ParsedCsvData(
            wallets = wallets,
            categories = categories,
            budgetByCategoryName = budgets,
            rawTransactions = transactions
        )
    }

    private fun parseFlexibleDate(raw: String, customPattern: String?): Long? {
        if (raw.isBlank()) return null
        if (!customPattern.isNullOrBlank()) {
            try {
                val sdf = SimpleDateFormat(customPattern, Locale.US).apply { isLenient = false }
                sdf.parse(raw)?.time?.let { return it }
            } catch (_: Exception) {
                // Fall through to standard formats
            }
        }
        return CurrencyFormatter.parseCsvDate(raw)
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    internal fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < input.length && input[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                ch == '\n' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                ch == '\r' -> {}
                else -> currentField.append(ch)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
