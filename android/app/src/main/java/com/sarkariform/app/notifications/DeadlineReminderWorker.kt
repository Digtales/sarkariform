package com.sarkariform.app.notifications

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
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.sarkariform.app.MainActivity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class DeadlineReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    override fun doWork(): Result {
        val noticeId = inputData.getString(KEY_NOTICE_ID) ?: return Result.failure()
        val title = inputData.getString(KEY_TITLE) ?: "Exam Form Deadline"
        val applyEnd = inputData.getString(KEY_APPLY_END) ?: ""
        val daysLeft = inputData.getInt(KEY_DAYS_BEFORE, 1)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ensureChannel(applicationContext)

        val tapIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            noticeId.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val heading = if (daysLeft <= 1) {
            "Last Day Tomorrow: $title"
        } else {
            "$daysLeft Days Left: $title"
        }
        val body = "Apply before $applyEnd on the official portal. Open SarkariForm to track or resize photo/signature."

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(heading)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify((noticeId + "_$daysLeft").hashCode(), notification)

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "sarkari_deadlines"
        const val KEY_NOTICE_ID = "notice_id"
        const val KEY_TITLE = "title"
        const val KEY_APPLY_END = "apply_end"
        const val KEY_DAYS_BEFORE = "days_before"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Exam Last Date Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Offline reminders 3 days and 1 day before saved exam form deadlines."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}

data class ReminderScheduleItem(
    val daysBefore: Int,
    val delayMillis: Long
)

object DeadlineReminderScheduler {
    /**
     * Pure JVM-testable helper calculating 3-day and 1-day notification delays (at 9:00 AM local time).
     */
    fun computeReminderSchedules(
        applyEndIso: String?,
        now: LocalDateTime = LocalDateTime.now()
    ): List<ReminderScheduleItem> {
        if (applyEndIso.isNullOrBlank()) return emptyList()
        val deadlineDate = runCatching { LocalDate.parse(applyEndIso.trim()) }.getOrNull()
            ?: return emptyList()

        return listOf(3, 1).mapNotNull { daysBefore ->
            val targetDate = deadlineDate.minusDays(daysBefore.toLong())
            val triggerAt = targetDate.atTime(9, 0)
            val delayMs = Duration.between(now, triggerAt).toMillis()
            when {
                delayMs > 0 -> ReminderScheduleItem(daysBefore, delayMs)
                // If target reminder day is today after 9 AM and deadline is still ahead, fire shortly.
                targetDate == now.toLocalDate() && !deadlineDate.isBefore(now.toLocalDate()) ->
                    ReminderScheduleItem(daysBefore, TimeUnit.MINUTES.toMillis(5))
                else -> null
            }
        }
    }

    fun scheduleForSavedExam(
        context: Context,
        noticeId: String,
        title: String,
        applyEndIso: String?
    ) {
        val schedules = computeReminderSchedules(applyEndIso)
        if (schedules.isEmpty()) return
        val wm = WorkManager.getInstance(context.applicationContext)

        schedules.forEach { item ->
            val data = Data.Builder()
                .putString(DeadlineReminderWorker.KEY_NOTICE_ID, noticeId)
                .putString(DeadlineReminderWorker.KEY_TITLE, title)
                .putString(DeadlineReminderWorker.KEY_APPLY_END, applyEndIso)
                .putInt(DeadlineReminderWorker.KEY_DAYS_BEFORE, item.daysBefore)
                .build()

            val request = OneTimeWorkRequestBuilder<DeadlineReminderWorker>()
                .setInitialDelay(item.delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .addTag("deadline_$noticeId")
                .build()

            wm.enqueueUniqueWork(
                "deadline_${noticeId}_${item.daysBefore}d",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    fun cancelForExam(context: Context, noticeId: String) {
        WorkManager.getInstance(context.applicationContext)
            .cancelAllWorkByTag("deadline_$noticeId")
    }
}
