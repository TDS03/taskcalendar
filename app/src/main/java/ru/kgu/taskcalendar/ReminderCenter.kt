package ru.kgu.taskcalendar

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId


object ReminderCenter {

    const val CHANNEL_ID = "task_reminders"
    const val EXTRA_ID = "reminder_task_id"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_TIME = "reminder_time"


    fun prepareChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH
        )
        channel.description = context.getString(R.string.channel_description)
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }


    fun plan(context: Context, task: Task) {
        cancel(context, task.id)

        if (task.isDone || task.time.isEmpty()) return

        val moment = momentOf(task) ?: return
        if (moment <= System.currentTimeMillis()) return

        setAlarm(context, task, moment)
    }


    fun cancel(context: Context, taskId: Int) {
        val pending = PendingIntent.getBroadcast(
            context, taskId, reminderIntent(context, taskId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            context.getSystemService(AlarmManager::class.java).cancel(pending)
            pending.cancel()
        }
    }

    private fun momentOf(task: Task): Long? {
        return try {
            LocalDateTime.of(LocalDate.parse(task.date), LocalTime.parse(task.time))
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        } catch (e: Exception) {
            null
        }
    }

    private fun setAlarm(context: Context, task: Task, moment: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)

        val intent = reminderIntent(context, task.id)
        intent.putExtra(EXTRA_ID, task.id)
        intent.putExtra(EXTRA_TITLE, task.title)
        intent.putExtra(EXTRA_TIME, task.time)

        val pending = PendingIntent.getBroadcast(
            context, task.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()

        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, moment, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, moment, pending)
        }
    }


    private fun reminderIntent(context: Context, taskId: Int): Intent {
        val intent = Intent(context, ReminderReceiver::class.java)
        intent.data = Uri.parse("taskreminder://task/$taskId")
        return intent
    }
}