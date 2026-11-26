package com.example.lumi.assistant

import java.util.Calendar

object CommandParser {
    const val DEFAULT_HOUR = 19
    const val DEFAULT_MINUTE = 30
    const val LATER_MILLIS = 30 * 60 * 1000L

    private val greeting = Regex(
        "^(?:(?:hey|hi|hello)[\\s,]+)?lumi[\\s,!:.\\-]*",
        RegexOption.IGNORE_CASE
    )
    private val remind = Regex(
        "^remind me (?:to |about |that )?(.+)$",
        RegexOption.IGNORE_CASE
    )
    private val relative = Regex(
        "\\bin (\\d+)\\s*(minutes?|mins?|hours?|hrs?)\\b",
        RegexOption.IGNORE_CASE
    )
    private val clock = Regex(
        "\\bat (\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b",
        RegexOption.IGNORE_CASE
    )
    private val dayWord = Regex("\\b(today|tonight|tomorrow)\\b", RegexOption.IGNORE_CASE)

    fun parse(input: String, now: Long = System.currentTimeMillis()): LumiCommand {
        val text = greeting.replace(input.trim(), "").trim()
        val match = remind.find(text) ?: return LumiCommand.Unknown(input)
        var rest = match.groupValues[1]

        // Pull the time phrases out of the sentence, so what remains is the task title
        val relMatch = relative.find(rest)
        if (relMatch != null) rest = rest.removeRange(relMatch.range)

        val dayMatch = dayWord.find(rest)
        val tomorrow = dayMatch != null && dayMatch.value.equals("tomorrow", ignoreCase = true)
        if (dayMatch != null) rest = rest.removeRange(dayMatch.range)

        val clockMatch = clock.find(rest)
        if (clockMatch != null) rest = rest.removeRange(clockMatch.range)

        val title = rest.replace(Regex("\\s+"), " ")
            .trim().trim(',', '.', '!', '-').trim()
            .replaceFirstChar { it.uppercase() }
        if (title.isEmpty()) return LumiCommand.NeedsInfo("What should I remind you about?")

        // "in 2 hours", "in 90 minutes"
        if (relMatch != null) {
            val amount = relMatch.groupValues[1].toLong()
            val perUnit = if (relMatch.groupValues[2].startsWith("h", ignoreCase = true)) {
                3_600_000L
            } else {
                60_000L
            }
            return LumiCommand.AddReminder(title, now + amount * perUnit)
        }

        val cal = Calendar.getInstance()
        cal.timeInMillis = now
        if (tomorrow) cal.add(Calendar.DAY_OF_YEAR, 1)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        // "at 6pm", "at 18:30"
        if (clockMatch != null) {
            var hour = clockMatch.groupValues[1].toInt()
            val minute = clockMatch.groupValues[2].ifEmpty { "0" }.toInt()
            val suffix = clockMatch.groupValues[3].lowercase()
            val valid = minute in 0..59 && when (suffix) {
                "am", "pm" -> hour in 1..12
                else -> hour in 0..23
            }
            if (!valid) {
                return LumiCommand.NeedsInfo("I didn't understand that time. Try 'at 6pm' or 'at 18:30'.")
            }
            if (suffix.isEmpty() && hour in 1..12) {
                return LumiCommand.NeedsInfo("Did you mean $hour AM or $hour PM? Try 'at ${hour}pm'.")
            }
            if (suffix == "am" && hour == 12) hour = 0
            if (suffix == "pm" && hour < 12) hour += 12
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            if (cal.timeInMillis <= now) {
                return LumiCommand.NeedsInfo(
                    "That time has already passed today. Try 'tomorrow at ...' or pick another time."
                )
            }
            return LumiCommand.AddReminder(title, cal.timeInMillis)
        }

        // No time given: default to 7:30 PM
        cal.set(Calendar.HOUR_OF_DAY, DEFAULT_HOUR)
        cal.set(Calendar.MINUTE, DEFAULT_MINUTE)
        if (cal.timeInMillis <= now) {
            return LumiCommand.AddReminder(
                title,
                now + LATER_MILLIS,
                note = "7:30 PM has already passed, so I set it for 30 minutes from now."
            )
        }
        return LumiCommand.AddReminder(title, cal.timeInMillis)
    }
}