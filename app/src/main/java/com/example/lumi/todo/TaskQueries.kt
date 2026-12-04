package com.example.lumi.todo

import android.content.Context
import kotlinx.coroutines.flow.first

// What the To-Do offers to other features: open tasks whose reminder falls in a time window
suspend fun openTasksDueBetween(context: Context, from: Long, to: Long): List<Task> =
    AppDatabase.get(context).taskDao().observeAll().first()
        .filter { task ->
            val at = task.reminderAt
            !task.done && at != null && at >= from && at < to
        }
        .sortedBy { it.reminderAt }