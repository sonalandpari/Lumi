package com.example.lumi.alarms

import android.content.Context
import com.example.lumi.todo.AppDatabase
import com.example.lumi.todo.scheduleTaskReminder
import kotlinx.coroutines.flow.first

// Puts every alarm back: the weekly towel alarms, the exam-season reminders
// and all future task reminders. Safe to call any time.
suspend fun rearmAll(context: Context) {
    scheduleAll(context)
    scheduleSeasonReminders(context)
    val tasks = AppDatabase.get(context).taskDao().observeAll().first()
    tasks.forEach { scheduleTaskReminder(context, it) }
}