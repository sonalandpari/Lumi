package com.example.lumi.routine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineCatalogTest {

    private fun stepIds(steps: List<ChecklistStep>): List<String> =
        steps.flatMap { listOf(it.id) + stepIds(it.children) }

    @Test
    fun routineIdsAreUnique() {
        val ids = RoutineCatalog.all.map { it.id }
        assertEquals(ids.distinct().size, ids.size)
    }

    @Test
    fun everyRoutineHasActivities() {
        RoutineCatalog.all.forEach {
            assertTrue("${it.name} has no activities", it.activities.isNotEmpty())
        }
    }

    @Test
    fun activityIdsAreUniqueInsideEachRoutine() {
        RoutineCatalog.all.forEach { routine ->
            val ids = routine.activities.map { it.id }
            assertEquals("${routine.name} has duplicate activity ids", ids.distinct().size, ids.size)
        }
    }

    @Test
    fun checklistStepIdsAreUniqueInsideEachChecklist() {
        RoutineCatalog.all.forEach { routine ->
            routine.activities.forEach { activity ->
                val kind = activity.kind
                if (kind is ActivityKind.Checklist) {
                    val ids = stepIds(kind.steps)
                    assertEquals(
                        "${activity.title} has duplicate step ids",
                        ids.distinct().size, ids.size
                    )
                }
            }
        }
    }

    // Your history refers to these ids, so they must never change
    @Test
    fun morningRoutineKeepsItsOriginalActivityIds() {
        val ids = RoutineCatalog.morning.activities.map { it.id }
        listOf("get_out_of_bed", "brush_teeth", "dressing", "shower", "skincare_makeup")
            .forEach { assertTrue("Missing $it", it in ids) }
    }
}