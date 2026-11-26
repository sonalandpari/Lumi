package com.example.lumi.alarms

import android.R
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.lumi.CHANNEL_ID
import com.example.lumi.todo.openAppIntent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class Reminder(val id: Int, val dayOfWeek: Int, val hour: Int, val message: String)

val REMINDERS = listOf(
    Reminder(1, Calendar.WEDNESDAY, 21, "Change your towel"),
    Reminder(2, Calendar.SATURDAY, 21, "Wash your towel")
)

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("id", -1)
        val message = intent.getStringExtra("message") ?: "Reminder"
        showNotification(context, message, 10 + id)
        // Relay: schedule the same reminder for next week
        REMINDERS.find { it.id == id }?.let { scheduleReminder(context, it) }
    }
}

fun showNotification(context: Context, text: String, notificationId: Int) {
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_dialog_info)
        .setContentTitle("Lumi")
        .setContentText(text)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(openAppIntent(context, 29999, false))
        .setAutoCancel(true)
        .build()
    try {
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    } catch (e: SecurityException) {
        // notification permission missing
    }
}

fun nextOccurrence(dayOfWeek: Int, hour: Int): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    while (cal.get(Calendar.DAY_OF_WEEK) != dayOfWeek ||
        cal.timeInMillis <= System.currentTimeMillis() + 60_000
    ) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
}

fun scheduleReminder(context: Context, r: Reminder): Long {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, ReminderReceiver::class.java)
        .putExtra("id", r.id)
        .putExtra("message", r.message)
    val pending = PendingIntent.getBroadcast(
        context, r.id, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val triggerAt = nextOccurrence(r.dayOfWeek, r.hour)
    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    return triggerAt
}

fun scheduleAll(context: Context): String {
    val format = SimpleDateFormat("EEE d MMM, h:mm a", Locale.getDefault())
    val scheduled = REMINDERS.map { r -> r to scheduleReminder(context, r) }
    val (next, time) = scheduled.minBy { it.second }
    return "Next: ${next.message} on ${format.format(time)}"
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

fun scheduleTestAt(context: Context, hour: Int, minute: Int): String {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
    val intent = Intent(context, ReminderReceiver::class.java)
        .putExtra("message", "Testing alarmed Notification")
    val pending = PendingIntent.getBroadcast(
        context, 101, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
    val format = SimpleDateFormat("EEE d MMM, h:mm a", Locale.getDefault())
    return "Test set for ${format.format(cal.timeInMillis)}"
}