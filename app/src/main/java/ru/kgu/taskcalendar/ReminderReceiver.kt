package ru.kgu.taskcalendar

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat


class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra(ReminderCenter.EXTRA_ID, 0)
        val title = intent.getStringExtra(ReminderCenter.EXTRA_TITLE) ?: return
        val timeText = intent.getStringExtra(ReminderCenter.EXTRA_TIME) ?: ""


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val notification = NotificationCompat.Builder(context, ReminderCenter.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.reminder_text, timeText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()


        NotificationManagerCompat.from(context).notify(taskId, notification)
    }
}