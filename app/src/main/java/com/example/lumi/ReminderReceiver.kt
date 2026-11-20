package com.example.lumi

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val message = intent.getStringExtra("message") ?: "Reminder"
        showNotification(context, message)
    }
}

fun showNotification(context: Context, text: String) {
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Lumi")
        .setContentText(text)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .build()
    try {
        NotificationManagerCompat.from(context).notify(2, notification)
    } catch (e: SecurityException) {
        // notification permission missing
    }
}

fun scheduleTestAlarm(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, ReminderReceiver::class.java)
        .putExtra("message", "Alarm test worked!")
    val pending = PendingIntent.getBroadcast(
        context, 100, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val triggerAt = System.currentTimeMillis() + 60_000
    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
}