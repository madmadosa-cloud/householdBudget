package com.household.budget.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
object BudgetNotificationHelper {
    private const val CHANNEL_ID = "budget_alerts"
    private const val NOTIFICATION_ID = 1001

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "예산 알림",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "월 예산 초과 시 알림을 보냅니다"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    fun showOverBudgetNotification(context: Context, expense: Long, budget: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        createChannel(context)

        val overAmount = expense - budget
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("예산 초과 알림")
            .setContentText(
                "이번 달 지출 ${FormatUtils.formatCurrency(expense)} — 예산 대비 ${FormatUtils.formatCurrency(overAmount)} 초과"
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "설정한 월 예산 ${FormatUtils.formatCurrency(budget)}을 초과했습니다.\n" +
                        "현재 지출: ${FormatUtils.formatCurrency(expense)}"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
