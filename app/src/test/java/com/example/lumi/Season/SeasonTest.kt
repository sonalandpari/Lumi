package com.example.lumi.season

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SeasonTest {

    private fun at(month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long =
        Calendar.getInstance().apply {
            clear()
            set(2026, month, day, hour, minute, 0)
        }.timeInMillis

    // Thursday 26 Nov 2026, 2:00 PM
    private val now = at(Calendar.NOVEMBER, 26, 14)

    @Test
    fun dailyReminder_laterToday() {
        assertEquals(
            at(Calendar.NOVEMBER, 26, 19, 30),
            nextOccurrenceMillis(19, 30, EVERY_DAY, now)
        )
    }

    @Test
    fun dailyReminder_alreadyPassed_goesToTomorrow() {
        assertEquals(
            at(Calendar.NOVEMBER, 27, 8, 15),
            nextOccurrenceMillis(8, 15, EVERY_DAY, now)
        )
    }

    @Test
    fun aboutToFire_isNotScheduledTwice() {
        val almost = at(Calendar.NOVEMBER, 26, 19, 30) - 30_000
        assertEquals(
            at(Calendar.NOVEMBER, 27, 19, 30),
            nextOccurrenceMillis(19, 30, EVERY_DAY, almost)
        )
    }

    @Test
    fun weeklyReminder_findsTheRightDay() {
        assertEquals(
            at(Calendar.NOVEMBER, 28, 10, 0),
            nextOccurrenceMillis(10, 0, setOf(Calendar.SATURDAY), now)
        )
    }

    @Test
    fun reminders_haveUniqueIdsAndValidTimes() {
        val ids = ExamSeason.reminders.map { it.id }
        assertEquals("Reminder ids must be unique", ids.distinct().size, ids.size)
        ExamSeason.reminders.forEach {
            assertTrue("Bad hour in reminder ${it.id}", it.hour in 0..23)
            assertTrue("Bad minute in reminder ${it.id}", it.minute in 0..59)
            assertTrue("No days in reminder ${it.id}", it.days.isNotEmpty())
            assertTrue("Empty message in reminder ${it.id}", it.message.isNotBlank())
        }
    }

    @Test
    fun milestones_haveUniqueIds() {
        val ids = ExamSeason.milestones.map { it.id }
        assertEquals("Milestone ids must be unique", ids.distinct().size, ids.size)
    }

    @Test
    fun upcoming_picksTheNearestAndCountsDays() {
        val list = listOf(
            Milestone(1, "A", 2026, Calendar.DECEMBER, 11),
            Milestone(2, "B", 2026, Calendar.DECEMBER, 16)
        )
        val onDec7 = ExamSeason.upcoming(at(Calendar.DECEMBER, 7, 9), list)
        assertEquals("A", onDec7.first().milestone.title)
        assertEquals(4, onDec7.first().daysLeft)

        val onDec11 = ExamSeason.upcoming(at(Calendar.DECEMBER, 11, 20), list)
        assertEquals(0, onDec11.first().daysLeft)

        val onDec12 = ExamSeason.upcoming(at(Calendar.DECEMBER, 12, 9), list)
        assertEquals("B", onDec12.first().milestone.title)

        assertTrue(ExamSeason.upcoming(at(Calendar.DECEMBER, 17, 9), list).isEmpty())
    }
}