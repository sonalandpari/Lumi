package com.example.lumi.assistant

import android.content.Context
import com.example.lumi.todo.AppDatabase
import com.example.lumi.todo.Task
import com.example.lumi.todo.scheduleTaskReminder
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.core.app.NotificationManagerCompat

// Takes what you typed, works out what it means, does it, and returns Lumi's reply
suspend fun handleMessage(context: Context, text: String): String {
    val now = System.currentTimeMillis()
    return when (val command = CommandParser.parse(text, now)) {
        is LumiCommand.AddReminder -> addReminder(context, command, now)
        is LumiCommand.NeedsInfo -> command.message
        is LumiCommand.Unknown ->
            "I can't do that yet. Right now I can set reminders. Try: " +
                    "\"Remind me to change bedsheet today\", " +
                    "\"Remind me to call mom tomorrow at 6pm\" or " +
                    "\"Remind me to take clothes out in 90 minutes\"."
    }
}

private suspend fun addReminder(
    context: Context,
    command: LumiCommand.AddReminder,
    now: Long
): String {
    val dao = AppDatabase.get(context).taskDao()
    val open = dao.observeAll().first().filter { !it.done }
    val wanted = normalize(command.title)
    if (open.any { normalize(it.title) == wanted }) {
        return "You already have \"${command.title}\" on your list."
    }
    val id = dao.insert(Task(title = command.title, reminderAt = command.atMillis))
    scheduleTaskReminder(
        context,
        Task(id = id, title = command.title, reminderAt = command.atMillis)
    )
    val whenText = describeTime(command.atMillis, now)
    val note = command.note?.let { " $it" } ?: ""
    val warning = if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
        ""
    } else {
        "\n⚠️ Notifications are turned off for Lumi, so you won't see this reminder. " +
                "Turn them on in Settings → Apps → Lumi → Notifications."
    }
    return "Done! I'll remind you to ${command.title} $whenText ✅$note$warning"
}

private fun normalize(title: String): String =
    title.trim().lowercase().replace(Regex("\\s+"), " ")

private fun startOfDay(millis: Long, plusDays: Int = 0): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    cal.add(Calendar.DAY_OF_YEAR, plusDays)
    return cal.timeInMillis
}

private fun describeTime(at: Long, now: Long): String {
    val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(at)
    return when {
        at >= startOfDay(now) && at < startOfDay(now, 1) -> "today at $time"
        at >= startOfDay(now, 1) && at < startOfDay(now, 2) -> "tomorrow at $time"
        else -> "on ${SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(at)} at $time"
    }
}