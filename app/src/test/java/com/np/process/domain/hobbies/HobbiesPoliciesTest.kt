package com.np.process.domain.hobbies

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HobbiesPoliciesTest {
    private val music =
        HobbySection(
            id = HobbyId(1),
            name = "Music",
            scheduleDays = HobbySection.DEFAULT_MUSIC_DAYS,
            sortOrder = 0,
            updatedAtEpochMillis = 100L,
        )
    private val art =
        HobbySection(
            id = HobbyId(2),
            name = "Art",
            scheduleDays = HobbySection.DEFAULT_ART_DAYS,
            sortOrder = 1,
            updatedAtEpochMillis = 100L,
        )

    @Test
    fun defaultSchedules_assignMonWedFriToMusicAndTueThuSatToArt() {
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            HobbySection.DEFAULT_MUSIC_DAYS,
        )
        assertEquals(
            setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
            HobbySection.DEFAULT_ART_DAYS,
        )
    }

    @Test
    fun validateHobbyName_enforcesNonBlankAndCaseInsensitiveUniqueness() {
        val existing = listOf(music, art)

        assertTrue(HobbiesPolicies.validateHobbyName("   ", existing) is HobbySectionValidationResult.Invalid)
        assertTrue(HobbiesPolicies.validateHobbyName(" music ", existing) is HobbySectionValidationResult.Invalid)
        assertEquals(
            HobbySectionValidationResult.Valid("Music"),
            HobbiesPolicies.validateHobbyName(" Music ", existing, editingId = music.id),
        )
        assertEquals(
            HobbySectionValidationResult.Valid("Game Dev"),
            HobbiesPolicies.validateHobbyName("  Game Dev  ", existing),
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
                HobbyLesson(HobbyLessonId(1), music.id, "L1", null, false, 0, null, 100L),
                HobbyLesson(HobbyLessonId(2), music.id, "L2", null, false, 1, null, 200L),
                HobbyLesson(HobbyLessonId(3), music.id, "Done 1", null, true, 0, 300L, 300L),
                HobbyLesson(HobbyLessonId(4), art.id, "Gesture", null, false, 0, null, 400L),
            )

        assertEquals(listOf("L1", "L2"), HobbiesPolicies.activeQueueFor(lessons, music.id).map { it.title })
        assertEquals("L1", HobbiesPolicies.currentLessonFor(lessons, music.id)?.title)
        assertEquals(listOf("Done 1"), HobbiesPolicies.completedHistoryFor(lessons, music.id).map { it.title })

        val movedUp = HobbiesPolicies.moveLessonUp(lessons, music.id, HobbyLessonId(2))
        assertEquals(listOf("L2", "L1"), movedUp.map { it.title })
        assertEquals(listOf(0, 1), movedUp.map { it.sortOrder })

        val movedDown = HobbiesPolicies.moveLessonDown(lessons, music.id, HobbyLessonId(1))
        assertEquals(listOf("L2", "L1"), movedDown.map { it.title })
    }

    @Test
    fun isPracticeCueDueTodayAndDueSectionsToday_dependOnWeekdayScheduleAndTodayLogs() {
        val monday = LocalDate.of(2026, 12, 7)
        val tuesday = LocalDate.of(2026, 12, 8)
        val unscheduledGame = HobbySection(HobbyId(3), "Game", emptySet(), 2, 100L)

        assertTrue(HobbiesPolicies.isPracticeCueDueToday(music, emptyList(), monday))
        assertFalse(HobbiesPolicies.isPracticeCueDueToday(music, emptyList(), tuesday))
        assertFalse(HobbiesPolicies.isPracticeCueDueToday(unscheduledGame, emptyList(), monday))
        assertEquals(listOf(music), HobbiesPolicies.dueSectionsToday(listOf(music, art, unscheduledGame), emptyList(), monday))

        val loggedMonday =
            listOf(
                HobbyPracticeSession(
                    id = HobbyPracticeId(1),
                    hobbyId = music.id,
                    date = monday,
                    durationMinutes = PracticeMinutes(20),
                    lessonTitle = null,
                    notes = null,
                    updatedAtEpochMillis = 100L,
                ),
            )
        assertFalse(HobbiesPolicies.isPracticeCueDueToday(music, loggedMonday, monday))
        assertTrue(HobbiesPolicies.dueSectionsToday(listOf(music, art), loggedMonday, monday).isEmpty())
    }
}
