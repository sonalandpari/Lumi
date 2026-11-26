package com.example.lumi.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CommandParserTest {

    // Thursday 26 Nov 2026 at the given time (the same clock the parser uses)
    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
        }.timeInMillis

    private val now14 = at(26, 14)
    private val now20 = at(26, 20)

    @Test
    fun yourExample_defaultsToSevenThirtyToday() {
        val result = CommandParser.parse("Hey Lumi! Remind me to Change Bedsheet Today", now14)
        assertEquals(LumiCommand.AddReminder("Change Bedsheet", at(26, 19, 30)), result)
    }

    @Test
    fun noGreetingNoDay_defaultsToSevenThirtyToday() {
        val result = CommandParser.parse("remind me to buy shampoo", now14)
        assertEquals(LumiCommand.AddReminder("Buy shampoo", at(26, 19, 30)), result)
    }

    @Test
    fun tomorrow_defaultsToSevenThirtyTomorrow() {
        val result = CommandParser.parse("remind me to submit the assignment tomorrow", now14)
        assertEquals(LumiCommand.AddReminder("Submit the assignment", at(27, 19, 30)), result)
    }

    @Test
    fun explicitTime_withAmPm() {
        val result = CommandParser.parse("remind me to call mom at 6:15pm", now14)
        assertEquals(LumiCommand.AddReminder("Call mom", at(26, 18, 15)), result)
    }

    @Test
    fun explicitTime_24hour() {
        val result = CommandParser.parse("remind me to leave at 18:30", now14)
        assertEquals(LumiCommand.AddReminder("Leave", at(26, 18, 30)), result)
    }

    @Test
    fun tomorrowWithTime() {
        val result = CommandParser.parse("remind me to pay rent tomorrow at 9am", now14)
        assertEquals(LumiCommand.AddReminder("Pay rent", at(27, 9, 0)), result)
    }

    @Test
    fun relativeMinutes() {
        val result = CommandParser.parse("remind me to take clothes out in 75 minutes", now14)
        assertEquals(
            LumiCommand.AddReminder("Take clothes out", now14 + 75 * 60_000L),
            result
        )
    }

    @Test
    fun ambiguousHour_asksForAmOrPm() {
        val result = CommandParser.parse("remind me to call mom at 6", now14)
        assertTrue(result is LumiCommand.NeedsInfo)
    }

    @Test
    fun defaultTimeAlreadyPassed_setsThirtyMinutesFromNow() {
        val result = CommandParser.parse("remind me to change bedsheet today", now20)
        assertTrue(result is LumiCommand.AddReminder)
        val reminder = result as LumiCommand.AddReminder
        assertEquals(now20 + CommandParser.LATER_MILLIS, reminder.atMillis)
        assertNotNull(reminder.note)
    }

    @Test
    fun explicitTimeAlreadyPassed_asksInstead() {
        val result = CommandParser.parse("remind me to call mom at 6pm", now20)
        assertTrue(result is LumiCommand.NeedsInfo)
    }

    @Test
    fun missingTitle_asksWhatToRemind() {
        val result = CommandParser.parse("remind me to today", now14)
        assertTrue(result is LumiCommand.NeedsInfo)
    }

    @Test
    fun somethingElse_isUnknown() {
        val result = CommandParser.parse("what's the weather", now14)
        assertTrue(result is LumiCommand.Unknown)
    }
}