package com.example.lumi

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("taskId", -1L)
        val title = intent.getStringExtra("title") ?: "your task"
        showNotification(context, "Hey! Don't forget: $title", 5000 + taskId.toInt())
    }
}

private fun requestCode(taskId: Long): Int = 1000 + taskId.toInt()

fun scheduleTaskReminder(context: Context, task: Task) {
    val at = task.reminderAt ?: return
    if (task.done || at <= System.currentTimeMillis()) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, TaskReminderReceiver::class.java)
        .putExtra("taskId", task.id)
        .putExtra("title", task.title)
    val pending = PendingIntent.getBroadcast(
        context, requestCode(task.id), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
}

fun cancelTaskReminder(context: Context, taskId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, TaskReminderReceiver::class.java)
    val pending = PendingIntent.getBroadcast(
        context, requestCode(taskId), intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pending != null) {
        alarmManager.cancel(pending)
        pending.cancel()
    }
}

fun pickDateTime(context: Context, initial: Long?, onPicked: (Long) -> Unit) {
    val start = Calendar.getInstance()
    if (initial != null) start.timeInMillis = initial
    DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    val result = Calendar.getInstance()
                    result.set(year, month, day, hour, minute, 0)
                    result.set(Calendar.MILLISECOND, 0)
                    onPicked(result.timeInMillis)
                },
                start.get(Calendar.HOUR_OF_DAY),
                start.get(Calendar.MINUTE),
                false
            ).show()
        },
        start.get(Calendar.YEAR),
        start.get(Calendar.MONTH),
        start.get(Calendar.DAY_OF_MONTH)
    ).show()
}