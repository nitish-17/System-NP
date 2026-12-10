package com.np.process.domain.hobbies

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HobbiesPoliciesTest {
    @Test
    fun defaultSchedules_assignMonWedFriToMusicAndTueThuSatToArt() {
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            HobbyKind.MUSIC.defaultDays,
        )
        assertEquals(
            setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
            HobbyKind.ART.defaultDays,
        )
    }

    @Test
    fun validateLessonAndPracticeInputs_enforceTitleAndDurationBounds() {
        val emptyTitle = HobbiesPolicies.validateLessonInput("   ", "notes")
        assertTrue(emptyTitle is LessonValidationResult.Invalid)

        val validLesson = HobbiesPolicies.validateLessonInput("  Chords  ", "  Focus on triad inversions ")
        assertEquals(
            LessonValidationResult.Valid("Chords", "Focus on triad inversions"),
            validLesson,
        )

        assertTrue(HobbiesPolicies.validatePracticeInput(LocalDate.of(2026, 12, 8), "0", "", "") is PracticeValidationResult.Invalid)
        assertTrue(HobbiesPolicies.validatePracticeInput(LocalDate.of(2026, 12, 8), "1441", "", "") is PracticeValidationResult.Invalid)
        assertTrue(HobbiesPolicies.validatePracticeInput(LocalDate.of(2026, 12, 8), "abc", "", "") is PracticeValidationResult.Invalid)

        assertEquals(
            PracticeValidationResult.Valid(
                date = LocalDate.of(2026, 12, 8),
                durationMinutes = PracticeMinutes(35),
                lessonTitle = "Scales",
                notes = null,
            ),
            HobbiesPolicies.validatePracticeInput(LocalDate.of(2026, 12, 8), " 35 ", " Scales ", "   "),
        )
        assertEquals(
            PracticeValidationResult.Valid(
                date = LocalDate.of(2026, 12, 8),
                durationMinutes = null,
                lessonTitle = null,
                notes = null,
            ),
            HobbiesPolicies.validatePracticeInput(LocalDate.of(2026, 12, 8), "", "", ""),
        )
    }

    @Test
    fun activeQueueCompletedHistoryAndReordering_followSortOrderPerHobby() {
        val lessons =
            listOf(
                HobbyLesson(HobbyLessonId(1), HobbyKind.MUSIC, "L1", null, false, 0, null, 100L),
                HobbyLesson(HobbyLessonId(2), HobbyKind.MUSIC, "L2", null, false, 1, null, 200L),
                HobbyLesson(HobbyLessonId(3), HobbyKind.MUSIC, "Done 1", null, true, 0, 300L, 300L),
                HobbyLesson(HobbyLessonId(4), HobbyKind.ART, "Gesture", null, false, 0, null, 400L),
            )

        assertEquals(listOf("L1", "L2"), HobbiesPolicies.activeQueueFor(lessons, HobbyKind.MUSIC).map { it.title })
        assertEquals("L1", HobbiesPolicies.currentLessonFor(lessons, HobbyKind.MUSIC)?.title)
        assertEquals(listOf("Done 1"), HobbiesPolicies.completedHistoryFor(lessons, HobbyKind.MUSIC).map { it.title })

        val movedUp = HobbiesPolicies.moveLessonUp(lessons, HobbyKind.MUSIC, HobbyLessonId(2))
        assertEquals(listOf("L2", "L1"), movedUp.map { it.title })
        assertEquals(listOf(0, 1), movedUp.map { it.sortOrder })

        val movedDown = HobbiesPolicies.moveLessonDown(lessons, HobbyKind.MUSIC, HobbyLessonId(1))
        assertEquals(listOf("L2", "L1"), movedDown.map { it.title })
    }

    @Test
    fun isPracticeCueDueToday_dependsOnWeekdayScheduleAndTodayLogs() {
        val monday = LocalDate.of(2026, 12, 7)
        val tuesday = LocalDate.of(2026, 12, 8)

        assertTrue(HobbiesPolicies.isPracticeCueDueToday(HobbyKind.MUSIC, HobbyKind.MUSIC.defaultDays, emptyList(), monday))
        assertFalse(HobbiesPolicies.isPracticeCueDueToday(HobbyKind.MUSIC, HobbyKind.MUSIC.defaultDays, emptyList(), tuesday))

        val loggedMonday =
            listOf(
                HobbyPracticeSession(
                    id = HobbyPracticeId(1),
                    hobby = HobbyKind.MUSIC,
                    date = monday,
                    durationMinutes = PracticeMinutes(20),
                    lessonTitle = null,
                    notes = null,
                    updatedAtEpochMillis = 100L,
                ),
            )
        assertFalse(HobbiesPolicies.isPracticeCueDueToday(HobbyKind.MUSIC, HobbyKind.MUSIC.defaultDays, loggedMonday, monday))
    }
}
