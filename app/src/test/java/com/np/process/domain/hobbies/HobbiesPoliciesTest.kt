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
    fun defaultSchedules_assignMonThuToMusicTueFriToArtAndWedSatToGame() {
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
            HobbySection.DEFAULT_MUSIC_DAYS,
        )
        assertEquals(
            setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
            HobbySection.DEFAULT_ART_DAYS,
        )
        assertEquals(
            setOf(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY),
            HobbySection.DEFAULT_GAME_DAYS,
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
    fun validateFocusName_enforcesBlankLengthAndPerHobbyCaseInsensitiveUniqueness() {
        val guitarFocus = HobbyFocus(HobbyFocusId(1), music.id, "Guitar", 0, 100L)
        val artColorFocus = HobbyFocus(HobbyFocusId(2), art.id, "Color", 0, 100L)
        val existing = listOf(guitarFocus, artColorFocus)

        assertTrue(HobbiesPolicies.validateFocusName("   ", music.id, "Music", existing) is HobbyFocusValidationResult.Invalid)
        assertTrue(
            HobbiesPolicies.validateFocusName("x".repeat(41), music.id, "Music", existing) is HobbyFocusValidationResult.Invalid,
        )
        assertTrue(
            HobbiesPolicies.validateFocusName(" guitar ", music.id, "Music", existing) is HobbyFocusValidationResult.Invalid,
        )
        // Same name is allowed in a different hobby section
        assertEquals(
            HobbyFocusValidationResult.Valid("Guitar"),
            HobbiesPolicies.validateFocusName(" Guitar ", art.id, "Art", existing),
        )
        // Renaming to same name with different casing on the same focus is allowed
        assertEquals(
            HobbyFocusValidationResult.Valid("GUITAR"),
            HobbiesPolicies.validateFocusName("GUITAR", music.id, "Music", existing, excludingId = guitarFocus.id),
        )
    }

    @Test
    fun focusesForHobby_filtersAndSortsByOrderAndId() {
        val focuses =
            listOf(
                HobbyFocus(HobbyFocusId(3), music.id, "Theory", 1, 100L),
                HobbyFocus(HobbyFocusId(2), music.id, "Scales", 0, 100L),
                HobbyFocus(HobbyFocusId(4), art.id, "Gesture", 0, 100L),
            )
        assertEquals(listOf("Scales", "Theory"), HobbiesPolicies.focusesForHobby(focuses, music.id).map { it.name })
        assertEquals(listOf("Gesture"), HobbiesPolicies.focusesForHobby(focuses, art.id).map { it.name })
    }

    @Test
    fun isPracticeCueDueTodayAndDueSectionsToday_clearWhenAnyFocusNextActionCompletesToday() {
        val monday = LocalDate.of(2026, 12, 7)
        val tuesday = LocalDate.of(2026, 12, 8)
        val unscheduledGame = HobbySection(HobbyId(3), "Game", emptySet(), 2, 100L)
        val musicGuitar = HobbyFocus(HobbyFocusId(10), music.id, "Guitar", 0, 100L)
        val musicTheory = HobbyFocus(HobbyFocusId(11), music.id, "Theory", 1, 100L)
        val focuses = listOf(musicGuitar, musicTheory)

        assertTrue(HobbiesPolicies.isPracticeCueDueToday(music, focuses, emptySet(), monday))
        assertFalse(HobbiesPolicies.isPracticeCueDueToday(music, focuses, emptySet(), tuesday))
        assertFalse(HobbiesPolicies.isPracticeCueDueToday(unscheduledGame, emptyList(), emptySet(), monday))
        assertEquals(
            listOf(music),
            HobbiesPolicies.dueSectionsToday(listOf(music, art, unscheduledGame), focuses, emptySet(), monday),
        )

        // Completing a Next-Action on any focus in Music clears Music for Today
        val completedIds = setOf(musicGuitar.id)
        assertFalse(HobbiesPolicies.isPracticeCueDueToday(music, focuses, completedIds, monday))
        assertTrue(HobbiesPolicies.dueSectionsToday(listOf(music, art), focuses, completedIds, monday).isEmpty())
    }

    @Test
    fun defaultHobbySchedules_coverMonThroughSatWithTwoNonConsecutiveDaysEachAndExcludeSunday() {
        val defaults =
            listOf(
                HobbySection.DEFAULT_MUSIC_DAYS,
                HobbySection.DEFAULT_ART_DAYS,
                HobbySection.DEFAULT_GAME_DAYS,
            )
        defaults.forEach { days ->
            assertEquals(2, days.size)
            assertFalse(DayOfWeek.SUNDAY in days)
            val sortedValues = days.map { it.value }.sorted()
            assertTrue(sortedValues[1] - sortedValues[0] > 1)
        }
        assertEquals(
            setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
            ),
            defaults.flatten().toSet(),
        )
    }
}
