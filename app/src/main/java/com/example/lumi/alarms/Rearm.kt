package com.example.lumi.alarms

import android.content.Context
import com.example.lumi.todo.AppDatabase
import com.example.lumi.todo.scheduleTaskReminder
import kotlinx.coroutines.flow.first

// Puts every alarm back: the weekly towel alarms and all future task reminders.
// Safe to call any time: scheduling the same alarm again replaces it and never duplicates it.
suspend fun rearmAll(context: Context) {
    scheduleAll(context)
    val tasks = AppDatabase.get(context).taskDao().observeAll().first()
    tasks.forEach { scheduleTaskReminder(context, it) }
}