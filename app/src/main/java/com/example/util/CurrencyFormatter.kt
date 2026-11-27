package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    private val indonesiaLocale = Locale("id", "ID")
    private val symbols = DecimalFormatSymbols(indonesiaLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    fun formatRupiah(amount: Long, showPlusSign: Boolean = false): String {
        val formatter = DecimalFormat("#,##0", symbols)
        val formattedNumber = formatter.format(abs(amount))
        return when {
            amount < 0 -> "-Rp $formattedNumber"
            showPlusSign && amount > 0 -> "+Rp $formattedNumber"
            else -> "Rp $formattedNumber"
        }
    }

    fun formatPlainNumber(amount: Long): String {
        val formatter = DecimalFormat("#,##0", symbols)
        return formatter.format(abs(amount))
    }

    fun formatCompactRupiah(amount: Long): String {
        val absVal = abs(amount)
        val prefix = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000L -> {
                val valM = absVal / 1_000_000_000.0
                "${prefix}${trimTrailingZero(valM)}M"
            }
            absVal >= 1_000_000L -> {
                val valJt = absVal / 1_000_000.0
                "${prefix}${trimTrailingZero(valJt)}jt"
            }
            absVal >= 1_000L -> {
                val valRb = absVal / 1_000.0
                "${prefix}${trimTrailingZero(valRb)}rb"
            }
            else -> "${prefix}$absVal"
        }
    }

    private fun trimTrailingZero(value: Double): String {
        val rounded = (value * 10).toLong() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            String.format(indonesiaLocale, "%.1f", rounded)
        }
    }

    private val monthNames = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    private val shortMonthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val safeMonth = monthZeroBased.coerceIn(0, 11)
        return "${monthNames[safeMonth]} $year"
    }

    fun shortMonthLabel(monthZeroBased: Int): String {
        val safeMonth = monthZeroBased.coerceIn(0, 11)
        return shortMonthNames[safeMonth]
    }

    fun formatDateFriendly(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val targetCal = Calendar.getInstance().apply { timeInMillis = millis }
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }

        return when {
            isSameDay(targetCal, todayCal) -> "Hari ini"
            isSameDay(targetCal, yesterdayCal) -> "Kemarin"
            else -> {
                val day = targetCal.get(Calendar.DAY_OF_MONTH)
                val month = shortMonthNames[targetCal.get(Calendar.MONTH)]
                val year = targetCal.get(Calendar.YEAR)
                "$day $month $year"
            }
        }
    }

    fun formatFullDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", indonesiaLocale)
        return sdf.format(Date(millis))
    }

    fun formatCsvDate(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return sdf.format(Date(millis))
    }

    fun parseCsvDate(dateString: String): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            sdf.parse(dateString)?.time
        } catch (_: Exception) {
            dateString.toLongOrNull()
        }
    }

    fun monthRangeMillis(year: Int, monthZeroBased: Int): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }
}
