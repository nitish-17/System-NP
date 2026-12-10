package com.np.process.domain.growth

import com.np.process.domain.navigation.ScreenRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GrowthPoliciesTest {
    @Test
    fun validation_enforcesRequiredFieldsAndDurationBounds() {
        assertTrue(GrowthPolicies.validateTopicInput("   ", LearningTopicStatus.QUEUED, "", "") is TopicValidationResult.Invalid)
        assertEquals(
            TopicValidationResult.Valid("Compilers", LearningTopicStatus.IN_PROGRESS, "Crafting Interpreters", null),
            GrowthPolicies.validateTopicInput("  Compilers ", LearningTopicStatus.IN_PROGRESS, " Crafting Interpreters ", "  "),
        )

        assertTrue(GrowthPolicies.validateStudySessionInput(LocalDate.of(2026, 12, 8), "0", "", "") is StudySessionValidationResult.Invalid)
        assertTrue(GrowthPolicies.validateStudySessionInput(LocalDate.of(2026, 12, 8), "1441", "", "") is StudySessionValidationResult.Invalid)
        assertEquals(
            StudySessionValidationResult.Valid(LocalDate.of(2026, 12, 8), GrowthMinutes(45), "Kotlin Coroutines", null),
            GrowthPolicies.validateStudySessionInput(LocalDate.of(2026, 12, 8), " 45 ", " Kotlin Coroutines ", ""),
        )

        assertTrue(GrowthPolicies.validateVentureInput("", VentureStatus.ACTIVE, "", "") is VentureValidationResult.Invalid)
        assertTrue(GrowthPolicies.validateVentureUpdateInput(LocalDate.of(2026, 12, 8), "", "30") is VentureUpdateValidationResult.Invalid)
        assertTrue(GrowthPolicies.validateCertTalkInput("  ", CertTalkKind.CERTIFICATION, CertTalkStatus.PLANNED, null, "") is CertTalkValidationResult.Invalid)
    }

    @Test
    fun growthCueRecommendation_prioritizesCertWithin7DaysThenVentureThenTopicAndClearsToday() {
        val today = LocalDate.of(2026, 12, 8)
        val topic = LearningTopic(LearningTopicId(1), "System Design", LearningTopicStatus.IN_PROGRESS, null, null, 1L)
        val venture = Venture(VentureId(1), "Process SaaS", VentureStatus.ACTIVE, "Ship MVP", null, 1L)
        val imminentCert =
            CertTalkItem(
                id = CertTalkId(1),
                title = "CKA",
                kind = CertTalkKind.CERTIFICATION,
                status = CertTalkStatus.PREPARING,
                targetDate = today.plusDays(3),
                completedOnDate = null,
                completedAtEpochMillis = null,
                notes = null,
                updatedAtEpochMillis = 1L,
            )

        assertEquals(
            ScreenRegistry.GROWTH_SECTION_UPSKILLING,
            GrowthPolicies.growthCueRecommendation(GrowthSummary(topics = listOf(topic)), today)?.targetSectionId,
        )
        assertEquals(
            ScreenRegistry.GROWTH_SECTION_VENTURES,
            GrowthPolicies.growthCueRecommendation(GrowthSummary(topics = listOf(topic), ventures = listOf(venture)), today)?.targetSectionId,
        )
        assertEquals(
            ScreenRegistry.GROWTH_SECTION_CERTS_TALKS,
            GrowthPolicies.growthCueRecommendation(
                GrowthSummary(topics = listOf(topic), ventures = listOf(venture), certTalks = listOf(imminentCert)),
                today,
            )?.targetSectionId,
        )

        val loggedToday =
            GrowthSummary(
                topics = listOf(topic),
                studySessions = listOf(StudySession(StudySessionId(1), today, GrowthMinutes(30), "System Design", null, 10L)),
            )
        assertNull(GrowthPolicies.growthCueRecommendation(loggedToday, today))
    }
}
