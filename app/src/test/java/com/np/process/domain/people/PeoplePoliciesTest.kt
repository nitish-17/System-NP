package com.np.process.domain.people

import com.np.process.domain.navigation.ScreenRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeoplePoliciesTest {
    @Test
    fun validation_enforcesNameCadenceSelectionAndOccasionTitle() {
        assertTrue(
            PeoplePolicies.validatePersonInput("   ", SocialCircle.FAMILY, "", "", "") is PersonValidationResult.Invalid,
        )
        assertTrue(
            PeoplePolicies.validatePersonInput("Mom", SocialCircle.FAMILY, "", "0", "") is PersonValidationResult.Invalid,
        )
        assertEquals(
            PersonValidationResult.Valid("Mom", SocialCircle.FAMILY, "Parent", CatchUpCadenceDays(7), null),
            PeoplePolicies.validatePersonInput(" Mom ", SocialCircle.FAMILY, " Parent ", "7", "  "),
        )

        assertTrue(
            PeoplePolicies.validateCatchUpInput(null, LocalDate.of(2026, 12, 8), CatchUpKind.CALL, "") is CatchUpValidationResult.Invalid,
        )
        assertTrue(
            PeoplePolicies.validateOccasionInput("", SocialCircle.FRIENDS, LocalDate.of(2026, 12, 12), false, "") is OccasionValidationResult.Invalid,
        )
    }

    @Test
    fun overdueCadenceYearlyLeapOccurrenceAndCuePrioritization_workAccurately() {
        val today = LocalDate.of(2026, 12, 8)
        val mom = PersonRecord(PersonId(1), "Mom", SocialCircle.FAMILY, "Parent", CatchUpCadenceDays(7), null, 1L)
        val friend = PersonRecord(PersonId(2), "Arjun", SocialCircle.FRIENDS, null, CatchUpCadenceDays(30), null, 1L)

        // Mom caught up 8 days ago -> overdue; Friend caught up 5 days ago -> not overdue
        val catchUps =
            listOf(
                CatchUpLog(CatchUpLogId(1), mom.id, today.minusDays(8), CatchUpKind.CALL, null, 1L),
                CatchUpLog(CatchUpLogId(2), friend.id, today.minusDays(5), CatchUpKind.MESSAGE, null, 1L),
            )
        assertTrue(PeoplePolicies.isCatchUpOverdue(mom, catchUps, today))
        assertFalse(PeoplePolicies.isCatchUpOverdue(friend, catchUps, today))

        // Leap day birthday projects safely to Feb 28 in non-leap year 2026
        val leapBirthday =
            OccasionItem(OccasionId(1), "Sister Birthday", SocialCircle.FAMILY, LocalDate.of(2000, 2, 29), true, null, 1L)
        assertEquals(LocalDate.of(2027, 2, 28), PeoplePolicies.nextOccurrenceOnOrAfter(leapBirthday, today))

        // Overdue catch-up cue appears when no occasion within 7 days
        val catchUpCue = PeoplePolicies.peopleCueRecommendation(PeopleSummary(listOf(mom, friend), catchUps, emptyList()), today)
        assertEquals(ScreenRegistry.PEOPLE_SECTION_CIRCLES, catchUpCue?.targetSectionId)

        // Imminent occasion within 7 days takes priority
        val wedding = OccasionItem(OccasionId(2), "Cousin Wedding", SocialCircle.RELATIVES, today.plusDays(2), false, null, 1L)
        val occasionCue =
            PeoplePolicies.peopleCueRecommendation(PeopleSummary(listOf(mom), catchUps, listOf(wedding)), today)
        assertEquals(ScreenRegistry.PEOPLE_SECTION_OCCASIONS, occasionCue?.targetSectionId)

        // All caught up & no imminent occasion -> null cue
        val recentMom = listOf(CatchUpLog(CatchUpLogId(3), mom.id, today, CatchUpKind.CALL, null, 2L))
        assertNull(PeoplePolicies.peopleCueRecommendation(PeopleSummary(listOf(mom), recentMom, emptyList()), today))
    }

    @Test
    fun latestCatchUpDateByPersonAndSortPeople_prioritizeOverdueContactsDeterministically() {
        val today = LocalDate.of(2026, 12, 8)
        val mom = PersonRecord(PersonId(1), "Mom", SocialCircle.FAMILY, null, CatchUpCadenceDays(7), null, 1L)
        val friendOverdue = PersonRecord(PersonId(2), "Arjun", SocialCircle.FRIENDS, null, CatchUpCadenceDays(7), null, 1L)
        val uncleNoCadence = PersonRecord(PersonId(3), "Uncle", SocialCircle.RELATIVES, null, null, null, 1L)

        val catchUps =
            listOf(
                CatchUpLog(CatchUpLogId(1), mom.id, today.minusDays(20), CatchUpKind.CALL, null, 1L),
                CatchUpLog(CatchUpLogId(2), mom.id, today.minusDays(2), CatchUpKind.MESSAGE, null, 2L),
                CatchUpLog(CatchUpLogId(3), friendOverdue.id, today.minusDays(10), CatchUpKind.CALL, null, 3L),
            )

        val latestMap = PeoplePolicies.latestCatchUpDateByPerson(catchUps)
        assertEquals(today.minusDays(2), latestMap[mom.id])
        assertEquals(today.minusDays(10), latestMap[friendOverdue.id])
        assertNull(latestMap[uncleNoCadence.id])

        val sorted = PeoplePolicies.sortPeople(listOf(mom, uncleNoCadence, friendOverdue), catchUps, today)
        assertEquals(listOf(friendOverdue, mom, uncleNoCadence), sorted)
    }
}
