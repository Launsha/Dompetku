package com.example.util

import kotlin.math.roundToLong

data class ParsedAmountResult(
    val amount: Long?,
    val matchedToken: String?
)

/**
 * Parses Indonesian shorthand currency expressions locally before calling AI,
 * and evaluates simple keypad arithmetic expressions like "12000+4500".
 */
object IndonesianAmountParser {

    private val unitPattern = Regex(
        """(?i)(?:rp\.?\s*)?(\d+(?:[.,]\d+)?)\s*(juta|jt|ribu|rb|k)\b"""
    )

    private val groupedRupiahPattern = Regex(
        """(?i)(?:rp\.?\s*)?(\d{1,3}(?:\.\d{3})+)(?!\d)"""
    )

    private val plainNumberPattern = Regex(
        """(?i)(?:rp\.?\s*)?(\d{3,12})\b"""
    )

    fun extractAmount(input: String): ParsedAmountResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ParsedAmountResult(null, null)

        val unitMatch = unitPattern.find(trimmed)
        if (unitMatch != null) {
            val rawNumber = unitMatch.groupValues[1].replace(",", ".")
            val unit = unitMatch.groupValues[2].lowercase()
            val multiplier = when (unit) {
                "jt", "juta" -> 1_000_000.0
                "rb", "ribu", "k" -> 1_000.0
                else -> 1.0
            }
            val parsed = rawNumber.toDoubleOrNull()?.let { (it * multiplier).roundToLong() }
            if (parsed != null && parsed > 0) {
                return ParsedAmountResult(parsed, unitMatch.value)
            }
        }

        val groupedMatch = groupedRupiahPattern.find(trimmed)
        if (groupedMatch != null) {
            val digitsOnly = groupedMatch.groupValues[1].replace(".", "")
            val parsed = digitsOnly.toLongOrNull()
            if (parsed != null && parsed > 0) {
                return ParsedAmountResult(parsed, groupedMatch.value)
            }
        }

        val plainMatch = plainNumberPattern.find(trimmed)
        if (plainMatch != null) {
            val parsed = plainMatch.groupValues[1].toLongOrNull()
            if (parsed != null && parsed > 0) {
                return ParsedAmountResult(parsed, plainMatch.value)
            }
        }

        return ParsedAmountResult(null, null)
    }

    fun extractRelativeDaysAgo(input: String): Int {
        val lower = input.lowercase()
        return when {
            lower.contains("kemarin lusa") -> 2
            lower.contains("kemarin") -> 1
            else -> 0
        }
    }

    /**
     * Evaluates keypad calculator expressions such as "12000+4500", "50000-12500", or "15000*2".
     * Respects multiplication precedence before addition/subtraction.
     */
    fun evaluateMathExpression(expr: String): Long? {
        val clean = expr.replace(" ", "").trim()
        if (clean.isEmpty()) return null

        // Fast path for plain number
        clean.toLongOrNull()?.let { return it.coerceAtLeast(0L) }

        return try {
            val addTokens = mutableListOf<Long>()
            val signs = mutableListOf<Int>()
            var index = 0
            var currentSign = 1

            while (index < clean.length) {
                if (clean[index] == '+' || clean[index] == '-') {
                    currentSign = if (clean[index] == '-') -1 else 1
                    index++
                    if (index >= clean.length) break
                }

                // Parse multiplication chain
                var termValue = 1L
                var hasTerm = false
                while (index < clean.length && clean[index] != '+' && clean[index] != '-') {
                    if (clean[index] == '*' || clean[index] == 'x' || clean[index] == 'X') {
                        index++
                        continue
                    }
                    val start = index
                    while (index < clean.length && clean[index].isDigit()) {
                        index++
                    }
                    if (start == index) return null
                    val num = clean.substring(start, index).toLongOrNull() ?: return null
                    termValue = if (!hasTerm) num else termValue * num
                    hasTerm = true
                }

                if (hasTerm) {
                    addTokens.add(termValue)
                    signs.add(currentSign)
                }
                currentSign = 1
            }

            if (addTokens.isEmpty()) return null
            var sum = 0L
            for (i in addTokens.indices) {
                sum += addTokens[i] * signs[i]
            }
            sum.coerceAtLeast(0L)
        } catch (_: Exception) {
            null
        }
    }
}
