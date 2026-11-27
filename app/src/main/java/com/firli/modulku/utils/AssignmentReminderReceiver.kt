package com.firli.modulku.utils

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.firli.modulku.MainActivity

class AssignmentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: "task"
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Pengingat Deadline Tugas"
        val course = intent.getStringExtra(EXTRA_COURSE) ?: "ModulKu"
        showDeadlineNotification(context, taskId, title, course)
    }

    companion object {
        const val CHANNEL_ID = "modulku_deadlines"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_COURSE = "extra_course"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Pengingat Deadline Tugas",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Notifikasi pengingat batas waktu pengumpulan tugas kuliah."
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        fun showDeadlineNotification(
            context: Context,
            taskId: String,
            title: String,
            course: String
        ) {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingOpen = PendingIntent.getActivity(
                context,
                taskId.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Deadline: $title")
                .setContentText("Mata Kuliah: $course — segera selesaikan tugas Anda.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingOpen)
                .build()

            NotificationManagerCompat.from(context).notify(taskId.hashCode(), notification)
        }

        fun scheduleReminder(
            context: Context,
            taskId: String,
            title: String,
            course: String,
            deadlineMillis: Long
        ) {
            ensureChannel(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            // Schedule 2 hours before deadline, or 1 minute from now if deadline is near
            val twoHoursBefore = deadlineMillis - 2 * 60 * 60 * 1000L
            val triggerAt = maxOf(System.currentTimeMillis() + 60_000L, twoHoursBefore)

            val pending = buildPendingIntent(context, taskId, title, course)
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }

        fun cancelReminder(context: Context, taskId: String, title: String, course: String) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pending = buildPendingIntent(context, taskId, title, course)
            alarmManager.cancel(pending)
            NotificationManagerCompat.from(context).cancel(taskId.hashCode())
        }

        private fun buildPendingIntent(
            context: Context,
            taskId: String,
            title: String,
            course: String
        ): PendingIntent {
            val intent = Intent(context, AssignmentReminderReceiver::class.java).apply {
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_COURSE, course)
            }
            return PendingIntent.getBroadcast(
                context,
                taskId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
