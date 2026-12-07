package com.example.lumi.alarms

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.lumi.CHANNEL_ID
import com.example.lumi.MainActivity
import com.example.lumi.season.ExamSeason
import com.example.lumi.season.Milestone
import com.example.lumi.season.SeasonReminder
import com.example.lumi.season.nextOccurrenceMillis
import java.util.Calendar

private const val EXTRA_KIND = "kind"
private const val EXTRA_ID = "id"
private const val EXTRA_WHEN = "when"
private const val KIND_RECURRING = "recurring"
private const val KIND_SNOOZED = "snoozed"
private const val KIND_MILESTONE = "milestone"
private const val ACTION_SNOOZE = "com.example.lumi.ACTION_SEASON_SNOOZE"
private const val GENTLE_CHANNEL_ID = "gentle"
private const val SEASON_SNOOZE_MILLIS = 30 * 60 * 1000L

private fun recurringCode(id: Int) = 700_000 + id
private fun milestoneCode(id: Int, part: Int) = 710_000 + id * 2 + part
private fun snoozedCode(id: Int) = 720_000 + id
private fun snoozeActionCode(id: Int) = 730_000 + id

private fun alarmManager(context: Context) =
    context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

class SeasonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_ID, -1)

        // The "Later" button: hide the notification and remind again in 30 minutes, once
        if (intent.action == ACTION_SNOOZE) {
            NotificationManagerCompat.from(context).cancel(recurringCode(id))
            scheduleSnoozed(context, id)
            return
        }

        when (intent.getStringExtra(EXTRA_KIND)) {
            KIND_RECURRING -> {
                // A reminder removed from ExamSeason.kt simply stops here
                val reminder = ExamSeason.reminders.firstOrNull { it.id == id } ?: return
                showSeasonNotification(
                    context, recurringCode(id), reminder.message, reminder.gentle, snoozeId = id
                )
                scheduleRecurring(context, reminder)
            }
            KIND_SNOOZED -> {
                val reminder = ExamSeason.reminders.firstOrNull { it.id == id } ?: return
                showSeasonNotification(
                    context, recurringCode(id), reminder.message, reminder.gentle, snoozeId = null
                )
            }
            KIND_MILESTONE -> {
                val milestone = ExamSeason.milestones.firstOrNull { it.id == id } ?: return
                val morning = intent.getStringExtra(EXTRA_WHEN) == "morning"
                val text = if (morning) {
                    "Today: ${milestone.title} 🍀 You've got this."
                } else {
                    "Tomorrow: ${milestone.title} 📚 Get your things ready tonight."
                }
                showSeasonNotification(
                    context, milestoneCode(id, if (morning) 1 else 0), text,
                    gentle = false, snoozeId = null
                )
            }
        }
    }
}

private fun showSeasonNotification(
    context: Context,
    notificationId: Int,
    text: String,
    gentle: Boolean,
    snoozeId: Int?
) {
    if (gentle) {
        val channel = NotificationChannel(
            GENTLE_CHANNEL_ID, "Gentle reminders", NotificationManager.IMPORTANCE_DEFAULT
        )
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }
    val open = PendingIntent.getActivity(
        context, notificationId,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val builder = NotificationCompat.Builder(context, if (gentle) GENTLE_CHANNEL_ID else CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Lumi")
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setPriority(
            if (gentle) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH
        )
        .setContentIntent(open)
        .setAutoCancel(true)
    if (snoozeId != null) {
        val snooze = PendingIntent.getBroadcast(
            context, snoozeActionCode(snoozeId),
            Intent(context, SeasonReceiver::class.java)
                .setAction(ACTION_SNOOZE)
                .putExtra(EXTRA_ID, snoozeId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, "Later", snooze)
    }
    try {
        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    } catch (e: SecurityException) {
        // notification permission missing
    }
}

private fun scheduleRecurring(context: Context, reminder: SeasonReminder) {
    val at = nextOccurrenceMillis(
        reminder.hour, reminder.minute, reminder.days, System.currentTimeMillis()
    )
    val intent = Intent(context, SeasonReceiver::class.java)
        .putExtra(EXTRA_KIND, KIND_RECURRING)
        .putExtra(EXTRA_ID, reminder.id)
    val pending = PendingIntent.getBroadcast(
        context, recurringCode(reminder.id), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager(context).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
}

private fun scheduleSnoozed(context: Context, id: Int) {
    val intent = Intent(context, SeasonReceiver::class.java)
        .putExtra(EXTRA_KIND, KIND_SNOOZED)
        .putExtra(EXTRA_ID, id)
    val pending = PendingIntent.getBroadcast(
        context, snoozedCode(id), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager(context).setExactAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + SEASON_SNOOZE_MILLIS, pending
    )
}

// One reminder the evening before and one the morning of. Past times are skipped.
private fun scheduleMilestone(context: Context, milestone: Milestone) {
    val now = System.currentTimeMillis()
    val day = milestone.startMillis()

    val eve = Calendar.getInstance().apply {
        timeInMillis = day
        add(Calendar.DAY_OF_YEAR, -1)
        set(Calendar.HOUR_OF_DAY, ExamSeason.MILESTONE_EVE_HOUR)
        set(Calendar.MINUTE, ExamSeason.MILESTONE_EVE_MINUTE)
    }.timeInMillis
    val morning = Calendar.getInstance().apply {
        timeInMillis = day
        set(Calendar.HOUR_OF_DAY, ExamSeason.MILESTONE_MORNING_HOUR)
        set(Calendar.MINUTE, ExamSeason.MILESTONE_MORNING_MINUTE)
    }.timeInMillis

    listOf(0 to eve, 1 to morning).forEach { (part, at) ->
        if (at > now + 60_000) {
            val intent = Intent(context, SeasonReceiver::class.java)
                .putExtra(EXTRA_KIND, KIND_MILESTONE)
                .putExtra(EXTRA_ID, milestone.id)
                .putExtra(EXTRA_WHEN, if (part == 1) "morning" else "evening")
            val pending = PendingIntent.getBroadcast(
                context, milestoneCode(milestone.id, part), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager(context).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }
}

// Called every time the app opens, after a reboot and after a reinstall.
// Scheduling the same alarm again replaces it, so nothing is ever duplicated.
fun scheduleSeasonReminders(context: Context) {
    ExamSeason.reminders.forEach { scheduleRecurring(context, it) }
    ExamSeason.milestones.forEach { scheduleMilestone(context, it) }
}