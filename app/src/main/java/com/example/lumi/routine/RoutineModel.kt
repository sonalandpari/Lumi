package com.example.lumi.routine

// Routine DEFINITIONS: fixed configuration. Using the app never changes these.
// Every id is a stable text id; history stored later refers to these ids.

data class RoutineDefinition(
    val id: String,
    val name: String,
    val schedule: RoutineSchedule,
    val activities: List<ActivityDefinition>,
    val departureCheckpoint: List<String> = emptyList(),
    val emoji: String = "🗓️"
)

data class RoutineSchedule(
    val hour: Int,
    val minute: Int,
    val daysOfWeek: Set<Int>  // java.util.Calendar constants, e.g. Calendar.MONDAY
)

data class ActivityDefinition(
    val id: String,
    val title: String,
    val kind: ActivityKind,
    val required: Boolean = true,
    // If set, completing this is also recorded in long-term history under this key
    val trackedKey: String? = null,
    // A gentle line shown under the activity while it is still pending
    val hint: String? = null
)

sealed interface ActivityKind {
    data object SimpleAction : ActivityKind
    data class GuidedTimed(
        val countdownSeconds: Int,
        val sections: List<TimedSection>
    ) : ActivityKind
    data class Checklist(val steps: List<ChecklistStep>) : ActivityKind
    data class InventorySelection(val category: String) : ActivityKind
}

data class TimedSection(val id: String, val label: String, val seconds: Int)

data class ChecklistStep(
    val id: String,
    val label: String,
    val required: Boolean = true,
    val trackedKey: String? = null,
    val children: List<ChecklistStep> = emptyList()
)