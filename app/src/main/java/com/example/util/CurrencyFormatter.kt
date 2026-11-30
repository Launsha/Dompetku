package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class CurrencyFormatOption(
    val key: String,
    val label: String,
    val symbol: String,
    val groupingSep: Char,
    val decimalSep: Char
)

object CurrencyFormatter {
    private val indonesiaLocale = Locale("id", "ID")

    val supportedFormats = listOf(
        CurrencyFormatOption("RP_DOT", "Rp 1.250.000", "Rp", '.', ','),
        CurrencyFormatOption("RP_COMMA", "Rp 1,250,000", "Rp", ',', '.'),
        CurrencyFormatOption("IDR_DOT", "IDR 1.250.000", "IDR", '.', ','),
        CurrencyFormatOption("USD_COMMA", "$ 1,250,000", "$", ',', '.'),
        CurrencyFormatOption("SGD_COMMA", "S$ 1,250,000", "S$", ',', '.'),
        CurrencyFormatOption("MYR_COMMA", "RM 1,250,000", "RM", ',', '.'),
        CurrencyFormatOption("EUR_DOT", "€ 1.250.000", "€", '.', ',')
    )

    @Volatile
    var activeFormat: CurrencyFormatOption = supportedFormats.first()
        private set

    fun setActiveFormatKey(key: String) {
        activeFormat = supportedFormats.firstOrNull { it.key == key } ?: supportedFormats.first()
    }

    fun formatOptionForKey(key: String): CurrencyFormatOption {
        return supportedFormats.firstOrNull { it.key == key } ?: supportedFormats.first()
    }

    private fun activeSymbols(opt: CurrencyFormatOption = activeFormat): DecimalFormatSymbols {
        return DecimalFormatSymbols(indonesiaLocale).apply {
            groupingSeparator = opt.groupingSep
            decimalSeparator = opt.decimalSep
        }
    }

    fun formatRupiah(
        amount: Long,
        showPlusSign: Boolean = false,
        formatOption: CurrencyFormatOption = activeFormat
    ): String {
        val formatter = DecimalFormat("#,##0", activeSymbols(formatOption))
        val formattedNumber = formatter.format(abs(amount))
        val sym = formatOption.symbol
        return when {
            amount < 0 -> "-$sym $formattedNumber"
            showPlusSign && amount > 0 -> "+$sym $formattedNumber"
            else -> "$sym $formattedNumber"
        }
    }

    fun formatPlainNumber(amount: Long, formatOption: CurrencyFormatOption = activeFormat): String {
        val formatter = DecimalFormat("#,##0", activeSymbols(formatOption))
        return formatter.format(abs(amount))
    }

    fun formatCompactWithSymbol(amount: Long, formatOption: CurrencyFormatOption = activeFormat): String {
        return "${formatOption.symbol} ${formatCompactRupiah(amount)}"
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

    fun formatPeriodRangeLabel(year: Int, monthZeroBased: Int, monthStartDay: Int): String {
        if (monthStartDay <= 1) return formatMonthYear(year, monthZeroBased)
        val (startMs, endExclusiveMs) = monthRangeMillis(year, monthZeroBased, monthStartDay)
        val startCal = Calendar.getInstance().apply { timeInMillis = startMs }
        val endCal = Calendar.getInstance().apply { timeInMillis = endExclusiveMs - 1L }
        val sDay = startCal.get(Calendar.DAY_OF_MONTH)
        val sMon = shortMonthNames[startCal.get(Calendar.MONTH)]
        val eDay = endCal.get(Calendar.DAY_OF_MONTH)
        val eMon = shortMonthNames[endCal.get(Calendar.MONTH)]
        val eYear = endCal.get(Calendar.YEAR)
        return "$sDay $sMon - $eDay $eMon $eYear"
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

    /**
     * Returns [startMillis, endExclusiveMillis) for a billing/payday month.
     * If monthStartDay == 1: standard calendar month 1st..end.
     * If monthStartDay > 1 (e.g. 25): from 25th of selected month to 25th of next month.
     */
    fun monthRangeMillis(year: Int, monthZeroBased: Int, monthStartDay: Int = 1): Pair<Long, Long> {
        val safeDay = monthStartDay.coerceIn(1, 28)
        val startCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, safeDay.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
            set(Calendar.DAY_OF_MONTH, safeDay.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }

    /**
     * Computes which (year, monthZeroBased) period contains 'nowMillis' given monthStartDay.
     */
    fun activeYearMonthForDay(monthStartDay: Int, nowMillis: Long = System.currentTimeMillis()): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val safeDay = monthStartDay.coerceIn(1, 28)
        if (safeDay > 1 && cal.get(Calendar.DAY_OF_MONTH) < safeDay) {
            cal.add(Calendar.MONTH, -1)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }
}
