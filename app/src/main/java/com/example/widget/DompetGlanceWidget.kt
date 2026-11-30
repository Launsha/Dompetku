package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.datastore.SettingsDataStore
import com.example.data.local.DompetDatabase
import com.example.data.local.entity.TransactionType
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar

class DompetGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (totalBalance, todayExpense) = withContext(Dispatchers.IO) {
            val settings = SettingsDataStore(context).settingsFlow.first()
            CurrencyFormatter.setActiveFormatKey(settings.currencyFormatKey)
            val db = DompetDatabase.getInstance(context)
            val wallets = db.walletDao().getAllOnce()
            val balance = wallets.sumOf { it.balance }

            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endOfDay = startOfDay + 24L * 60L * 60L * 1000L
            val txs = db.transactionDao().getAllOnce()
            val spentToday = txs
                .filter { it.type == TransactionType.EXPENSE && it.dateMillis in startOfDay until endOfDay }
                .sumOf { it.amount }
            balance to spentToday
        }

        provideContent {
            GlanceTheme {
                WidgetContent(
                    context = context,
                    totalBalance = totalBalance,
                    todayExpense = todayExpense
                )
            }
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        totalBalance: Long,
        todayExpense: Long
    ) {
        val expenseIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_QUICK_TX_TYPE, TransactionType.EXPENSE.name)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val incomeIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_QUICK_TX_TYPE, TransactionType.INCOME.name)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF0F2E22))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "DompetKu • Saldo",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFA7F3D0)),
                            fontSize = 11.sp
                        )
                    )
                    Text(
                        text = CurrencyFormatter.formatRupiah(totalBalance),
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Keluar Hari Ini",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFFCA5A5)),
                            fontSize = 11.sp
                        )
                    )
                    Text(
                        text = CurrencyFormatter.formatRupiah(todayExpense),
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFFECACA)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Button(
                    text = "+ Pengeluaran",
                    onClick = actionStartActivity(expenseIntent),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = ColorProvider(Color(0xFFEF4444)),
                        contentColor = ColorProvider(Color.White)
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Button(
                    text = "+ Pemasukan",
                    onClick = actionStartActivity(incomeIntent),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = ColorProvider(Color(0xFF10B981)),
                        contentColor = ColorProvider(Color.White)
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }

    companion object {
        const val EXTRA_QUICK_TX_TYPE = "extra_quick_tx_type"

        suspend fun refreshAll(context: Context) {
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(DompetGlanceWidget::class.java)
                ids.forEach { id ->
                    DompetGlanceWidget().update(context, id)
                }
            }
        }
    }
}

class DompetGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DompetGlanceWidget()
}
