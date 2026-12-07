package com.example.lumi.season

import java.util.Calendar

val EVERY_DAY: Set<Int> = setOf(
    Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
    Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
)

// One repeating reminder. Never change an id: it links the reminder to its alarm.
data class SeasonReminder(
    val id: Int,
    val message: String,
    val hour: Int,
    val minute: Int = 0,
    val days: Set<Int> = EVERY_DAY,
    // Gentle reminders use a quieter notification channel (no pop-up)
    val gentle: Boolean = false
)

data class Milestone(
    val id: Int,
    val title: String,
    val year: Int,
    val month: Int, // Calendar.DECEMBER etc.
    val day: Int
) {
    fun startMillis(): Long {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month, day, 0, 0, 0)
        return cal.timeInMillis
    }
}

data class MilestoneStatus(val milestone: Milestone, val daysLeft: Int)

// The next time a reminder should fire: the first matching day and time more than a minute away
fun nextOccurrenceMillis(hour: Int, minute: Int, days: Set<Int>, now: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = now
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    var guard = 0
    while ((cal.get(Calendar.DAY_OF_WEEK) !in days || cal.timeInMillis <= now + 60_000) &&
        guard < 14
    ) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
        guard++
    }
    return cal.timeInMillis
}

private fun startOfDay(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

object ExamSeason {

    // When the milestone reminders arrive (evening before, and the morning itself)
    const val MILESTONE_EVE_HOUR = 18
    const val MILESTONE_EVE_MINUTE = 0
    const val MILESTONE_MORNING_HOUR = 7
    const val MILESTONE_MORNING_MINUTE = 30

    // ----- REMINDERS -----
    // ALL TIMES ARE PLACEHOLDERS. Change the hour and minute to fit your day.
    // To remove a reminder, delete its line. To stop the whole season, delete them all.
    // Your Wednesday and Saturday towel reminders live elsewhere and are not repeated here.
    val reminders: List<SeasonReminder> = listOf(
        SeasonReminder(1, "Breakfast time 🍳 The PG breakfast is the easy choice today.", 8, 15),
        SeasonReminder(2, "Lunch time 🍛 Head back and eat. The chat can wait ten minutes.", 13, 30),
        SeasonReminder(3, "Dinner time 🍲 Try the PG dinner first.", 20, 30),
        SeasonReminder(4, "A sip of water? 💧", 10, 30, gentle = true),
        SeasonReminder(5, "A sip of water? 💧", 15, 0, gentle = true),
        SeasonReminder(6, "A sip of water? 💧", 18, 30, gentle = true),
        SeasonReminder(7, "Ready to study? Pick one small topic and begin 📚", 17, 30),
        SeasonReminder(8, "Wrapping up for the day? Time to head back and reset 🌤️", 16, 30),
        SeasonReminder(9, "Project time is up 💻 Note what's unfinished and stop for today.", 20, 15),
        SeasonReminder(
            10, "Night check-in 🌙 Glance at tomorrow and at what's left from today.",
            23, 15, gentle = true
        ),
        SeasonReminder(
            11, "Laundry day 🧺 Gather your laundry and start a load.",
            10, 0, days = setOf(Calendar.SATURDAY)
        ),
        SeasonReminder(
            12, "Bedding check 🛏️ Change or air your bedsheets if they're due.",
            11, 0, days = setOf(Calendar.SUNDAY), gentle = true
        )
    )

    // ----- MILESTONES -----
    // Add a milestone as soon as you know its date. Never change an id.
    val milestones: List<Milestone> = listOf(
        Milestone(1, "Data Structures Final Lab", 2026, Calendar.DECEMBER, 11),
        Milestone(2, "Data Science Final Lab", 2026, Calendar.DECEMBER, 16)
    )

    // Things without a date yet, shown as plain lines on the Dashboard
    val undated: List<String> = listOf(
        "Theory examinations · first week of January 2027 (date to be announced)"
    )

    // Upcoming milestones from today on, nearest first
    fun upcoming(now: Long, list: List<Milestone> = milestones): List<MilestoneStatus> {
        val today = startOfDay(now)
        return list
            .map {
                MilestoneStatus(
                    it,
                    Math.round((it.startMillis() - today) / 86_400_000.0).toInt()
                )
            }
            .filter { it.daysLeft >= 0 }
            .sortedBy { it.milestone.startMillis() }
    }
}