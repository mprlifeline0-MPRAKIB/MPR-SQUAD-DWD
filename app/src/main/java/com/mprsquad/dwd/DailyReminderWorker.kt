package com.mprsquad.dwd

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Data
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private const val REMINDER_WORK = "mpr_squad_daily_work_reminder"
private const val CHANNEL_ID = "dwd_daily_reminders"

class DailyReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Daily work reminder", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val notification = android.app.Notification.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("MPR SQUAD DWD")
            .setContentText("আজকের ডিউটি, বিল ও খরচের হিসাব আপডেট করুন।")
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(7310, notification) }
        return Result.success()
    }
}

fun scheduleDailyReminder(context: Context, time: String) {
    val parsed = LocalTime.parse(time)
    val now = ZonedDateTime.now()
    var next = now.withHour(parsed.hour).withMinute(parsed.minute).withSecond(0).withNano(0)
    if (!next.isAfter(now)) next = next.plusDays(1)
    val delay = Duration.between(now, next).toMinutes().coerceAtLeast(1)
    val first = OneTimeWorkRequestBuilder<DailyReminderWorker>()
        .setInitialDelay(delay, TimeUnit.MINUTES).build()
    val periodic = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS).build()
    WorkManager.getInstance(context).enqueue(first)
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(REMINDER_WORK, ExistingPeriodicWorkPolicy.UPDATE, periodic)
}

fun cancelDailyReminder(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(REMINDER_WORK)
}
