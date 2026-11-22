package com.example.lumi.routine

import java.util.Calendar

object RoutineCatalog {

    val morning = RoutineDefinition(
        id = "morning",
        name = "Morning Routine",
        schedule = RoutineSchedule(
            hour = 8,
            minute = 0,
            daysOfWeek = setOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
            )
        ),
        activities = listOf(
            ActivityDefinition(
                id = "get_out_of_bed",
                title = "Get Out of Bed",
                kind = ActivityKind.SimpleAction
            ),
            ActivityDefinition(
                id = "brush_teeth",
                title = "Brush Teeth",
                kind = ActivityKind.GuidedTimed(
                    countdownSeconds = 5,
                    sections = listOf(
                        TimedSection("top_left", "Top Left", 15),
                        TimedSection("lower_left", "Lower Left", 15),
                        TimedSection("lower_right", "Lower Right", 15),
                        TimedSection("top_right", "Top Right", 15),
                        TimedSection("top_middle", "Top Middle", 15),
                        TimedSection("lower_middle", "Lower Middle", 15),
                        TimedSection("front", "Front", 15),
                        TimedSection("overall_round", "Overall Round", 15)
                    )
                )
            ),
            ActivityDefinition(
                id = "dressing",
                title = "Dressing",
                kind = ActivityKind.InventorySelection(category = "outfit")
            ),
            ActivityDefinition(
                id = "shower",
                title = "Shower",
                kind = ActivityKind.Checklist(
                    listOf(
                        ChecklistStep("take_clothes", "Take Clothes"),
                        ChecklistStep("take_towel", "Take Towel"),
                        ChecklistStep("body_wash", "Body Wash"),
                        ChecklistStep(
                            "hair_wash", "Hair Wash",
                            required = false, trackedKey = "hair_wash"
                        ),
                        ChecklistStep("dry_up", "Dry Up"),
                        ChecklistStep(
                            "dress_up", "Dress Up",
                            // Placeholder children until Inventory exists
                            children = listOf(
                                ChecklistStep("dress_top", "Top"),
                                ChecklistStep("dress_bottom", "Bottom"),
                                ChecklistStep("dress_accessories", "Accessories", required = false)
                            )
                        )
                    )
                )
            ),
            ActivityDefinition(
                id = "skincare_makeup",
                title = "Skincare and Makeup",
                kind = ActivityKind.Checklist(
                    listOf(
                        ChecklistStep("face_wash", "Face Wash"),
                        ChecklistStep("moisturization", "Moisturization"),
                        ChecklistStep("sunscreen", "Sunscreen"),
                        ChecklistStep("lip_balm", "Lip Balm"),
                        ChecklistStep("eyeliner", "Eyeliner", required = false),
                        ChecklistStep("kajal", "Kajal", required = false),
                        ChecklistStep("lipstick", "Lipstick", required = false),
                        ChecklistStep("blush", "Blush", required = false)
                    )
                )
            )
        ),
        departureCheckpoint = listOf("Bag", "ID", "Handkerchief")
    )
}