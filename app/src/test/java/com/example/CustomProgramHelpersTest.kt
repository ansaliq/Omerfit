package com.example

import com.example.data.model.CustomPlanDay
import com.example.data.model.CustomPlanExercise
import com.example.data.model.CustomProgramHelpers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomProgramHelpersTest {

    private fun exercise(id: String, name: String, superset: String = "") = CustomPlanExercise(
        id = id,
        exerciseId = "ex_$id",
        exerciseName = name,
        supersetGroup = superset
    )

    @Test
    fun emptyWeekDays_createsSevenRestDays() {
        val days = CustomProgramHelpers.emptyWeekDays()
        assertEquals(7, days.size)
        assertEquals((0L..6L).toList(), days.map { it.dayIndex })
        assertTrue(days.all { it.isRestDay && it.exercises.isEmpty() })
    }

    @Test
    fun normalizeWeekDays_fillsMissingDaysAndKeepsExisting() {
        val partial = listOf(
            CustomPlanDay(dayIndex = 2L, title = "İtme", isRestDay = false, exercises = listOf(exercise("1", "Bench")))
        )
        val normalized = CustomProgramHelpers.normalizeWeekDays(partial)
        assertEquals(7, normalized.size)
        assertFalse(normalized[2].isRestDay)
        assertEquals("İtme", normalized[2].title)
        assertEquals(1, normalized[2].exercises.size)
        assertTrue(normalized[0].isRestDay)
        assertTrue(normalized[6].isRestDay)
    }

    @Test
    fun moveItem_reordersWithinBoundsAndIgnoresInvalid() {
        val list = listOf("A", "B", "C", "D")
        assertEquals(listOf("B", "C", "A", "D"), CustomProgramHelpers.moveItem(list, 0, 2))
        assertEquals(listOf("A", "D", "B", "C"), CustomProgramHelpers.moveItem(list, 3, 1))
        assertEquals(list, CustomProgramHelpers.moveItem(list, 1, 1))
        assertEquals(list, CustomProgramHelpers.moveItem(list, -1, 2))
        assertEquals(list, CustomProgramHelpers.moveItem(list, 0, 99))
    }

    @Test
    fun nextSupersetLetter_picksFirstUnusedOrFallsBackToA() {
        assertEquals("A", CustomProgramHelpers.nextSupersetLetter(emptyList()))
        assertEquals("B", CustomProgramHelpers.nextSupersetLetter(listOf(exercise("1", "E1", "A"))))
        val allUsed = listOf("A", "B", "C", "D").mapIndexed { idx, letter ->
            exercise(idx.toString(), "E$idx", letter)
        }
        assertEquals("A", CustomProgramHelpers.nextSupersetLetter(allUsed))
    }

    @Test
    fun copyExerciseToDay_clonesWithNewIdClearsSupersetAndMarksNonRest() {
        val source = exercise("orig", "Incline Press", superset = "A")
        val initial = CustomProgramHelpers.emptyWeekDays()
        val updated = CustomProgramHelpers.copyExerciseToDay(initial, source, 3L, "copy_1")
        val target = updated[3]
        assertFalse(target.isRestDay)
        assertEquals("Perşembe", target.title)
        assertEquals(1, target.exercises.size)
        assertEquals("copy_1", target.exercises[0].id)
        assertEquals("Incline Press", target.exercises[0].exerciseName)
        assertEquals("", target.exercises[0].supersetGroup)
    }

    @Test
    fun copyAllExercisesToDay_clonesAllWithFreshIdsAndLeavesSourceUnchanged() {
        var counter = 0
        val days = CustomProgramHelpers.emptyWeekDays().map { day ->
            if (day.dayIndex == 0L) {
                day.copy(
                    title = "Push",
                    isRestDay = false,
                    exercises = listOf(exercise("a", "Bench", "A"), exercise("b", "Fly", "A"))
                )
            } else day
        }
        val updated = CustomProgramHelpers.copyAllExercisesToDay(days, 0L, 4L) { "new_${++counter}" }
        assertEquals(2, updated[0].exercises.size)
        assertEquals("a", updated[0].exercises[0].id)
        assertFalse(updated[4].isRestDay)
        assertEquals("Push", updated[4].title)
        assertEquals(listOf("new_1", "new_2"), updated[4].exercises.map { it.id })
        assertEquals(listOf("A", "A"), updated[4].exercises.map { it.supersetGroup })
        assertEquals(updated, CustomProgramHelpers.copyAllExercisesToDay(updated, 4L, 4L) { "unused" })
    }
}
