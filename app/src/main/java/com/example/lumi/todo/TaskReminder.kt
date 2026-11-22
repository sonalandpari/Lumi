package com.example.lumi.todo

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

const val ACTION_DONE = "com.example.lumi.ACTION_DONE"
const val ACTION_LATER = "com.example.lumi.ACTION_LATER"
const val SNOOZE_MILLIS = 30 * 60 * 1000L
const val FOLLOW_UP_MILLIS = 15 * 60 * 1000L

const val EXTRA_OPEN_TODO = "open_todo"

fun openAppIntent(context: Context, requestCode: Int, openTodo: Boolean): PendingIntent {
    val intent = Intent(context, _root_ide_package_.com.example.lumi.MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra(EXTRA_OPEN_TODO, openTodo)
    return PendingIntent.getActivity(
        context, requestCode, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun requestCode(taskId: Long): Int = 1000 + taskId.toInt()
private fun followUpCode(taskId: Long): Int = 100000 + taskId.toInt()
private fun notificationId(taskId: Long): Int = 5000 + taskId.toInt()

class TaskReminderReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("taskId", -1L)
        val at = intent.getLongExtra("at", -1L)
        val followUp = intent.getBooleanExtra("followUp", false)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = AppDatabase.get(context).taskDao().getById(taskId)
                // Only notify if the task still exists, is open, and this alarm is its current reminder
                if (task != null && !task.done && task.reminderAt == at) {
                    showTaskNotification(context, task, followUp)
                    if (!followUp) scheduleFollowUp(context, task)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class TaskActionReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("taskId", -1L)
        val action = intent.action
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.get(context).taskDao()
                val task = dao.getById(taskId)
                if (task != null && !task.done) {
                    val now = System.currentTimeMillis()
                    when (action) {
                        ACTION_DONE -> {
                            dao.update(task.copy(done = true, updatedAt = now, completedAt = now))
                            cancelTaskReminder(context, taskId)
                        }
                        ACTION_LATER -> {
                            val updated = task.copy(reminderAt = now + SNOOZE_MILLIS, updatedAt = now)
                            dao.update(updated)
                            cancelTaskReminder(context, taskId)
                            scheduleTaskReminder(context, updated)
                        }
                    }
                }
            } finally {
                NotificationManagerCompat.from(context).cancel(notificationId(taskId))
                pending.finish()
            }
        }
    }
}

fun showTaskNotification(context: Context, task: Task, followUp: Boolean = false) {
    fun actionIntent(code: Int, action: String): PendingIntent {
        val intent = Intent(context, TaskActionReceiver::class.java)
            .setAction(action)
            .putExtra("taskId", task.id)
        return PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    val text = if (followUp) "Still waiting: ${task.title}" else "Hey! Don't forget: ${task.title}"
    val notification = NotificationCompat.Builder(context,
        _root_ide_package_.com.example.lumi.CHANNEL_ID
    )
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Lumi")
        .setContentText(text)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(openAppIntent(context, 30000 + task.id.toInt(), true))
        .setAutoCancel(true)
        .addAction(0, "Already Done!", actionIntent(20000 + task.id.toInt() * 2, ACTION_DONE))
        .addAction(0, "Later", actionIntent(20001 + task.id.toInt() * 2, ACTION_LATER))
        .build()
    try {
        NotificationManagerCompat.from(context).notify(notificationId(task.id), notification)
    } catch (e: SecurityException) {
        // notification permission missing
    }
}

fun scheduleTaskReminder(context: Context, task: Task) {
    val at = task.reminderAt ?: return
    if (task.done || at <= System.currentTimeMillis()) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, TaskReminderReceiver::class.java)
        .putExtra("taskId", task.id)
        .putExtra("at", at)
    val pending = PendingIntent.getBroadcast(
        context, requestCode(task.id), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
}

private fun scheduleFollowUp(context: Context, task: Task) {
    val at = task.reminderAt ?: return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, TaskReminderReceiver::class.java)
        .putExtra("taskId", task.id)
        .putExtra("at", at)
        .putExtra("followUp", true)
    val pending = PendingIntent.getBroadcast(
        context, followUpCode(task.id), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.setExactAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        System.currentTimeMillis() + FOLLOW_UP_MILLIS,
        pending
    )
}

private fun cancelAlarm(context: Context, code: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, TaskReminderReceiver::class.java)
    val pending = PendingIntent.getBroadcast(
        context, code, intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
    if (pending != null) {
        alarmManager.cancel(pending)
        pending.cancel()
    }
}

fun cancelTaskReminder(context: Context, taskId: Long) {
    cancelAlarm(context, requestCode(taskId))
    cancelAlarm(context, followUpCode(taskId))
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