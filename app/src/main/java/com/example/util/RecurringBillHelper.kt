package com.example.util

import com.example.data.local.entity.RecurringBillEntity
import java.util.Calendar

object RecurringBillHelper {

    fun currentPeriodKey(repeat: String, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        return when (repeat.uppercase()) {
            "WEEKLY" -> {
                val week = cal.get(Calendar.WEEK_OF_YEAR)
                "$year-W${week.toString().padStart(2, '0')}"
            }
            "YEARLY" -> "$year"
            else -> {
                val month = cal.get(Calendar.MONTH) + 1
                "$year-${month.toString().padStart(2, '0')}"
            }
        }
    }

    fun isPaidForCurrentPeriod(bill: RecurringBillEntity, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return bill.lastPaidPeriodKey == currentPeriodKey(bill.repeat, nowMillis)
    }

    /**
     * Computes the next due date millis (at 09:00 local) for the bill relative to today.
     * Returns null if already paid for the current period and not yet in the next window,
     * or returns the exact upcoming due timestamp for display.
     */
    fun nextDueDateMillis(bill: RecurringBillEntity, nowMillis: Long = System.currentTimeMillis()): Long {
        val today = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val due = (today.clone() as Calendar)
        when (bill.repeat.uppercase()) {
            "WEEKLY" -> {
                val targetDow = bill.dueDay.coerceIn(Calendar.SUNDAY, Calendar.SATURDAY)
                val currentDow = due.get(Calendar.DAY_OF_WEEK)
                var diff = targetDow - currentDow
                if (diff < 0) diff += 7
                due.add(Calendar.DAY_OF_YEAR, diff)
                if (isPaidForCurrentPeriod(bill, nowMillis)) {
                    due.add(Calendar.WEEK_OF_YEAR, 1)
                }
            }
            "YEARLY" -> {
                val maxDay = due.getActualMaximum(Calendar.DAY_OF_MONTH)
                due.set(Calendar.DAY_OF_MONTH, bill.dueDay.coerceIn(1, maxDay))
                if (due.timeInMillis < today.timeInMillis || isPaidForCurrentPeriod(bill, nowMillis)) {
                    due.add(Calendar.YEAR, 1)
                }
            }
            else -> { // MONTHLY
                val maxDay = due.getActualMaximum(Calendar.DAY_OF_MONTH)
                due.set(Calendar.DAY_OF_MONTH, bill.dueDay.coerceIn(1, maxDay))
                if (due.timeInMillis < today.timeInMillis || isPaidForCurrentPeriod(bill, nowMillis)) {
                    due.add(Calendar.MONTH, 1)
                    val nextMax = due.getActualMaximum(Calendar.DAY_OF_MONTH)
                    due.set(Calendar.DAY_OF_MONTH, bill.dueDay.coerceIn(1, nextMax))
                }
            }
        }
        return due.timeInMillis
    }

    fun daysUntilDue(bill: RecurringBillEntity, nowMillis: Long = System.currentTimeMillis()): Int {
        val todayStart = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dueMillis = nextDueDateMillis(bill, nowMillis)
        val diffMillis = dueMillis - todayStart
        return (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun repeatLabelIndo(repeat: String): String {
        return when (repeat.uppercase()) {
            "WEEKLY" -> "Mingguan"
            "YEARLY" -> "Tahunan"
            else -> "Bulanan"
        }
    }
}
