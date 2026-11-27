package com.example.data.remote

import android.util.Base64
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionType
import com.example.util.IndonesianAmountParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class SmartEntryDraft(
    val type: TransactionType,
    val amount: Long,
    val categoryId: Long,
    val categoryName: String,
    val note: String,
    val dateMillis: Long
)

data class ReceiptScanDraft(
    val merchant: String,
    val total: Long,
    val dateMillis: Long,
    val categoryId: Long,
    val categoryName: String
)

class GeminiAiRepository(
    private val apiService: GeminiApiService = GeminiApiService.create()
) {

    suspend fun smartParseTransaction(
        sentence: String,
        categories: List<CategoryEntity>,
        apiKey: String
    ): Result<SmartEntryDraft> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("API Key Gemini belum diisi. Atur terlebih dahulu di Pengaturan.")
            )
        }

        val localAmount = IndonesianAmountParser.extractAmount(sentence)
        val localDaysAgo = IndonesianAmountParser.extractRelativeDaysAgo(sentence)

        val categoryListText = categories.joinToString(", ") { "${it.name} (${it.type})" }
        val amountHint = localAmount.amount?.let { "Nominal hasil parser lokal: $it." }
            ?: "Nominal belum terdeteksi lokal, ekstrak angka Rupiah dari kalimat."

        val prompt = """
            Kamu adalah asisten pencatat keuangan pribadi DompetKu (Bahasa Indonesia).
            Ekstrak satu transaksi dari kalimat berikut menjadi JSON murni tanpa penjelasan.
            Kalimat: "$sentence"
            $amountHint
            Daftar kategori tersedia: [$categoryListText]
            Format JSON wajib:
            {
              "type": "EXPENSE" atau "INCOME",
              "amount": integer positif dalam Rupiah (gunakan nominal parser lokal jika cocok),
              "category": "nama kategori paling cocok persis dari daftar di atas",
              "note": "catatan ringkas dan rapi dalam Bahasa Indonesia",
              "daysAgo": integer (0 = hari ini, 1 = kemarin, 2 = lusa lalu, dst)
            }
        """.trimIndent()

        try {
            val responseText = callGemini(apiKey = apiKey, prompt = prompt, responseMimeType = "application/json")
            val json = JSONObject(stripCodeFence(responseText))

            val typeStr = json.optString("type", "EXPENSE").uppercase()
            val type = if (typeStr == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE

            val aiAmount = json.optLong("amount", 0L)
            val finalAmount = when {
                localAmount.amount != null && localAmount.amount > 0L -> localAmount.amount
                aiAmount > 0L -> aiAmount
                else -> 0L
            }
            if (finalAmount <= 0L) {
                return@withContext Result.failure(
                    IllegalArgumentException("Nominal tidak ditemukan. Coba sertakan angka seperti 25rb atau 1,5jt.")
                )
            }

            val aiCategory = json.optString("category", "Lainnya")
            val matchedCategory = matchCategory(aiCategory, type, categories)

            val note = json.optString("note", sentence.trim()).ifBlank { sentence.trim() }
            val daysAgo = json.optInt("daysAgo", localDaysAgo).coerceIn(0, 365)
            val dateMillis = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }.timeInMillis

            Result.success(
                SmartEntryDraft(
                    type = type,
                    amount = finalAmount,
                    categoryId = matchedCategory.id,
                    categoryName = matchedCategory.name,
                    note = note,
                    dateMillis = dateMillis
                )
            )
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Result.failure(Exception("Waktu permintaan AI habis. Coba lagi atau catat secara manual."))
            } else {
                throw e
            }
        } catch (e: Exception) {
            Result.failure(Exception(mapFriendlyError(e)))
        }
    }

    /**
     * Scans a receipt photo (already compressed <= 1024px in memory) using Gemini Vision.
     * On failure or low confidence, returns "Tidak terbaca, isi manual".
     */
    suspend fun scanReceipt(
        jpegBytes: ByteArray,
        categories: List<CategoryEntity>,
        apiKey: String
    ): Result<ReceiptScanDraft> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("API Key Gemini belum diisi. Atur di Pengaturan atau isi manual.")
            )
        }

        val expenseCats = categories.filter { it.supports(TransactionType.EXPENSE) }
        val categoryNames = expenseCats.joinToString(", ") { it.name }
        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val prompt = """
            Baca foto struk belanja ini. Kembalikan JSON SAJA tanpa penjelasan atau markdown:
            {
              "merchant": "nama toko/restoran singkat",
              "total": integer total bayar dalam Rupiah (0 jika tidak terbaca),
              "date": "YYYY-MM-DD" (kosong jika tidak terbaca),
              "suggestedCategory": "pilih satu dari [$categoryNames]",
              "confidence": "HIGH" atau "LOW"
            }
            Jika gambar buram, bukan struk, atau total tidak yakin, isi confidence = "LOW" dan total = 0.
        """.trimIndent()

        try {
            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(
                            GeminiPart(
                                inlineData = GeminiInlineData(
                                    mimeType = "image/jpeg",
                                    data = base64Image
                                )
                            ),
                            GeminiPart(text = prompt)
                        )
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    temperature = 0.1,
                    responseMimeType = "application/json"
                )
            )

            val responseText = withTimeout(40_000L) {
                val res = apiService.generateContent(apiKey = apiKey.trim(), request = request)
                res.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Empty vision response")
            }

            val json = JSONObject(stripCodeFence(responseText))
            val confidence = json.optString("confidence", "LOW").uppercase()
            val total = json.optLong("total", 0L)
            if (confidence == "LOW" || total <= 0L) {
                return@withContext Result.failure(IllegalArgumentException("Tidak terbaca, isi manual"))
            }

            val merchant = json.optString("merchant", "Belanja Struk").ifBlank { "Belanja Struk" }
            val dateStr = json.optString("date", "")
            val parsedDate = parseReceiptDate(dateStr) ?: System.currentTimeMillis()
            val suggestedCatName = json.optString("suggestedCategory", "Lainnya")
            val matchedCategory = matchCategory(suggestedCatName, TransactionType.EXPENSE, categories)

            Result.success(
                ReceiptScanDraft(
                    merchant = merchant,
                    total = total,
                    dateMillis = parsedDate,
                    categoryId = matchedCategory.id,
                    categoryName = matchedCategory.name
                )
            )
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Result.failure(Exception("Tidak terbaca, isi manual"))
            } else {
                throw e
            }
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403 || e.code() == 429) {
                Result.failure(Exception(mapFriendlyError(e)))
            } else {
                Result.failure(Exception("Tidak terbaca, isi manual"))
            }
        } catch (e: IOException) {
            Result.failure(Exception("Tidak ada koneksi internet. Tidak terbaca, isi manual."))
        } catch (_: Exception) {
            Result.failure(Exception("Tidak terbaca, isi manual"))
        }
    }

    suspend fun suggestCategory(
        note: String,
        type: TransactionType,
        categories: List<CategoryEntity>,
        apiKey: String
    ): Result<CategoryEntity> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("API Key kosong"))
        }
        val validCategories = categories.filter { it.supports(type) }
        if (validCategories.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Tidak ada kategori"))
        }

        val names = validCategories.joinToString(", ") { it.name }
        val prompt = """
            Pilih tepat 1 nama kategori paling cocok untuk catatan transaksi "$note" (tipe: ${type.name}) dari daftar: [$names].
            Kembalikan JSON: {"category": "nama kategori"}
        """.trimIndent()

        try {
            val responseText = callGemini(apiKey = apiKey, prompt = prompt, timeoutMs = 15_000L, responseMimeType = "application/json")
            val json = JSONObject(stripCodeFence(responseText))
            val suggestedName = json.optString("category", "")
            val matched = validCategories.firstOrNull {
                it.name.equals(suggestedName, ignoreCase = true)
            } ?: return@withContext Result.failure(IllegalStateException("Kategori tidak cocok"))

            Result.success(matched)
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Result.failure(Exception("Waktu saran kategori habis."))
            } else {
                throw e
            }
        } catch (e: Exception) {
            Result.failure(Exception(mapFriendlyError(e)))
        }
    }

    /**
     * Sends ONLY aggregated category totals (never individual transaction notes).
     */
    suspend fun generateMonthlyInsight(
        monthLabel: String,
        totalIncome: Long,
        totalExpense: Long,
        categoryTotals: List<Pair<String, Long>>,
        apiKey: String
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("API Key Gemini belum diisi. Masukkan API Key di menu Pengaturan.")
            )
        }
        if (totalIncome == 0L && totalExpense == 0L) {
            return@withContext Result.failure(
                IllegalStateException("Belum ada data transaksi pada bulan $monthLabel untuk dianalisis.")
            )
        }

        val categorySummary = if (categoryTotals.isEmpty()) {
            "Tidak ada pengeluaran"
        } else {
            categoryTotals.joinToString("; ") { (name, total) -> "$name: Rp $total" }
        }

        val prompt = """
            Kamu adalah penasihat keuangan pribadi yang ramah dan praktis di Indonesia.
            Berikut ringkasan agregat bulan $monthLabel (tanpa catatan transaksi pribadi):
            - Total Pemasukan: Rp $totalIncome
            - Total Pengeluaran: Rp $totalExpense
            - Total Pengeluaran per Kategori: $categorySummary

            Berikan 3 sampai 5 tips keuangan singkat, konkret, dan relevan dalam Bahasa Indonesia.
            Jangan merekomendasikan produk keuangan, bank, atau aplikasi investasi apa pun.
            Kembalikan JSON valid: {"tips": ["tip 1", "tip 2", "tip 3"]}
        """.trimIndent()

        try {
            val responseText = callGemini(apiKey = apiKey, prompt = prompt, responseMimeType = "application/json")
            val json = JSONObject(stripCodeFence(responseText))
            val arr = json.optJSONArray("tips")
            val tips = mutableListOf<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) tips.add(item)
                }
            }
            if (tips.isEmpty()) {
                Result.failure(Exception("AI tidak menghasilkan tips. Coba beberapa saat lagi."))
            } else {
                Result.success(tips.take(5))
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Result.failure(Exception("Analisis AI melebihi batas waktu. Periksa koneksi internet Anda."))
            } else {
                throw e
            }
        } catch (e: Exception) {
            Result.failure(Exception(mapFriendlyError(e)))
        }
    }

    /**
     * Tanya AI chat: sends ONLY aggregated monthly totals, budgets, and savings goals (never raw notes).
     * Short Indonesian answers, no financial product recommendations.
     */
    suspend fun askAboutFinances(
        question: String,
        aggregatedContext: String,
        apiKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("API Key Gemini belum diisi. Atur API Key Anda di Pengaturan.")
            )
        }

        val prompt = """
            Kamu adalah asisten keuangan pribadi DompetKu yang menjawab dalam Bahasa Indonesia yang singkat, jelas, dan ramah (maksimal 4 kalimat atau 3 poin singkat).
            ATURAN KETAT:
            1. Gunakan HANYA data agregat berikut (tidak ada catatan transaksi mentah).
            2. DILARANG merekomendasikan produk keuangan apa pun (reksa dana, saham, kripto, kartu kredit, pinjaman, asuransi, atau bank tertentu).
            3. Fokus pada kebiasaan pengeluaran, anggaran, dan target tabungan pengguna.

            DATA AGREGAT PENGGUNA:
            $aggregatedContext

            PERTANYAAN PENGGUNA:
            "$question"
        """.trimIndent()

        try {
            val answer = callGemini(
                apiKey = apiKey,
                prompt = prompt,
                timeoutMs = 35_000L,
                responseMimeType = null
            )
            Result.success(answer.trim())
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Result.failure(Exception("Koneksi AI timeout. Coba lagi saat jaringan stabil."))
            } else {
                throw e
            }
        } catch (e: Exception) {
            Result.failure(Exception(mapFriendlyError(e)))
        }
    }

    private fun matchCategory(
        name: String,
        type: TransactionType,
        categories: List<CategoryEntity>
    ): CategoryEntity {
        return categories.firstOrNull {
            it.name.equals(name, ignoreCase = true) && it.supports(type)
        } ?: categories.firstOrNull {
            it.name.equals(name, ignoreCase = true)
        } ?: categories.firstOrNull {
            it.name.equals("Lainnya", ignoreCase = true)
        } ?: categories.first()
    }

    private fun parseReceiptDate(raw: String): Long? {
        if (raw.isBlank()) return null
        return try {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(raw)?.time
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun callGemini(
        apiKey: String,
        prompt: String,
        timeoutMs: Long = 35_000L,
        responseMimeType: String? = "application/json"
    ): String = withTimeout(timeoutMs) {
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.2,
                responseMimeType = responseMimeType
            )
        )
        val response = apiService.generateContent(apiKey = apiKey.trim(), request = request)
        response.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull()
            ?.text
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Respons AI kosong.")
    }

    private fun stripCodeFence(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("```")) {
            trimmed
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        } else {
            trimmed
        }
    }

    private fun mapFriendlyError(e: Exception): String {
        return when (e) {
            is UnknownHostException -> "Tidak ada koneksi internet. Aplikasi tetap bisa digunakan penuh secara offline."
            is SocketTimeoutException -> "Koneksi ke layanan AI timeout. Coba lagi nanti."
            is HttpException -> when (e.code()) {
                400 -> "Permintaan AI tidak valid. Periksa format API Key Anda."
                401, 403 -> "API Key Gemini tidak valid atau ditolak. Periksa API Key di Pengaturan."
                429 -> "Kuota API Gemini terlampaui untuk saat ini. Coba lagi nanti atau catat secara manual."
                in 500..599 -> "Server Gemini sedang sibuk. Silakan coba lagi nanti."
                else -> "Layanan AI gagal merespons (kode ${e.code()})."
            }
            is IOException -> "Gagal terhubung ke internet. Pastikan jaringan aktif."
            else -> e.localizedMessage ?: "Gagal memproses permintaan AI. Coba lagi nanti."
        }
    }
}
