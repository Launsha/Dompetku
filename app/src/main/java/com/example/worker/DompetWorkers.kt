package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.datastore.SettingsDataStore
import com.example.data.local.DompetDatabase
import com.example.data.repository.DompetRepository
import com.example.util.CurrencyFormatter
import com.example.util.MediaStoreBackupHelper
import com.example.util.RecurringBillHelper
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

object DompetNotificationHelper {
    const val CHANNEL_REMINDERS = "dompetku_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Pengingat Tagihan & Catatan",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat tagihan berulang dan pengingat catat transaksi harian"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(context: Context, id: Int, title: String, message: String) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}

class BillReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = DompetDatabase.getInstance(applicationContext)
            val bills = db.recurringBillDao().getAllOnce()
            val now = System.currentTimeMillis()

            bills.filter { it.isActive && !RecurringBillHelper.isPaidForCurrentPeriod(it, now) }
                .forEach { bill ->
                    val daysLeft = RecurringBillHelper.daysUntilDue(bill, now)
                    if (daysLeft in 0..bill.reminderDaysBefore) {
                        val whenText = when (daysLeft) {
                            0 -> "Jatuh tempo hari ini"
                            1 -> "Jatuh tempo besok"
                            else -> "Jatuh tempo $daysLeft hari lagi"
                        }
                        DompetNotificationHelper.showNotification(
                            context = applicationContext,
                            id = 2000 + bill.id.toInt(),
                            title = "Tagihan: ${bill.name}",
                            message = "$whenText • ${CurrencyFormatter.formatRupiah(bill.amount)}"
                        )
                    }
                }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = DompetDatabase.getInstance(applicationContext)
            val settings = SettingsDataStore(applicationContext)
            val repo = DompetRepository(db, settings)
            val csv = repo.exportCsv()
            MediaStoreBackupHelper.saveBackupAndPrune(applicationContext, csv)
            settings.setLastBackupMillis(System.currentTimeMillis())
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

class DailyNudgeWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val settingsStore = SettingsDataStore(applicationContext)
            val settings = settingsStore.settingsFlow.first()
            if (!settings.dailyNudgeEnabled) {
                return Result.success()
            }

            val db = DompetDatabase.getInstance(applicationContext)
            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endOfDay = startOfDay + 24L * 60L * 60L * 1000L

            val todayCount = db.transactionDao().countInRange(startOfDay, endOfDay)
            if (todayCount == 0) {
                DompetNotificationHelper.showNotification(
                    context = applicationContext,
                    id = 3001,
                    title = "Belum ada catatan hari ini",
                    message = "Catat pemasukan atau pengeluaranmu hari ini agar laporan keuangan tetap rapi."
                )
            }

            // Re-schedule next day's nudge at configured hour/minute
            DompetWorkScheduler.scheduleDailyNudge(
                context = applicationContext,
                enabled = settings.dailyNudgeEnabled,
                hour = settings.dailyNudgeHour,
                minute = settings.dailyNudgeMinute
            )
            Result.success()
        } catch (_: Exception) {
            Result.success()
        }
    }
}

object DompetWorkScheduler {
    private const val WORK_BILL_REMINDER = "dompetku_bill_reminders"
    private const val WORK_AUTO_BACKUP = "dompetku_weekly_auto_backup"
    private const val WORK_DAILY_NUDGE = "dompetku_daily_nudge"

    fun scheduleRecurringTasks(context: Context) {
        val wm = WorkManager.getInstance(context)

        val billRequest = PeriodicWorkRequestBuilder<BillReminderWorker>(24, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_BILL_REMINDER,
            ExistingPeriodicWorkPolicy.KEEP,
            billRequest
        )

        val backupRequest = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_AUTO_BACKUP,
            ExistingPeriodicWorkPolicy.KEEP,
            backupRequest
        )
    }

    fun scheduleDailyNudge(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_DAILY_NUDGE)
            return
        }

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val delayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)

        val nudgeRequest = OneTimeWorkRequestBuilder<DailyNudgeWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        wm.enqueueUniqueWork(
            WORK_DAILY_NUDGE,
            ExistingWorkPolicy.REPLACE,
            nudgeRequest
        )
    }
}
