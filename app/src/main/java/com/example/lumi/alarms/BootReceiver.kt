package com.example.lumi.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.lumi.todo.AppDatabase
import com.example.lumi.todo.scheduleTaskReminder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Weekly towel alarms
        scheduleAll(context)

        // Task reminders: read tasks from the database and schedule the future ones again
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tasks = AppDatabase.get(context).taskDao().observeAll().first()
                tasks.forEach { scheduleTaskReminder(context, it) }
            } finally {
                pending.finish()
            }
        }
    }
}