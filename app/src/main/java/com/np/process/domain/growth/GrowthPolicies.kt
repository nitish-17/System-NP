package com.np.process.domain.growth

import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import java.time.LocalDate

sealed interface TopicValidationResult {
    data class Valid(
        val title: String,
        val status: LearningTopicStatus,
        val reference: String?,
        val notes: String?,
    ) : TopicValidationResult

    data class Invalid(val titleError: String) : TopicValidationResult
}

sealed interface StudySessionValidationResult {
    data class Valid(
        val date: LocalDate,
        val durationMinutes: GrowthMinutes?,
        val topicTitle: String?,
        val notes: String?,
    ) : StudySessionValidationResult

    data class Invalid(val durationError: String) : StudySessionValidationResult
}

sealed interface VentureValidationResult {
    data class Valid(
        val title: String,
        val status: VentureStatus,
        val nextStep: String?,
        val notes: String?,
    ) : VentureValidationResult

    data class Invalid(val titleError: String) : VentureValidationResult
}

sealed interface VentureUpdateValidationResult {
    data class Valid(
        val date: LocalDate,
        val summary: String,
        val timeSpentMinutes: GrowthMinutes?,
    ) : VentureUpdateValidationResult

    data class Invalid(
        val summaryError: String? = null,
        val durationError: String? = null,
    ) : VentureUpdateValidationResult
}

sealed interface CertTalkValidationResult {
    data class Valid(
        val title: String,
        val kind: CertTalkKind,
        val status: CertTalkStatus,
        val targetDate: LocalDate?,
        val notes: String?,
    ) : CertTalkValidationResult

    data class Invalid(val titleError: String) : CertTalkValidationResult
}

data class GrowthCueRecommendation(
    val targetSectionId: SectionId,
    val subtitle: String,
)

// State: state/growth.md#3-capabilities
object GrowthPolicies {
    private const val CERT_LOOKAHEAD_DAYS = 7L

    fun validateTopicInput(
        titleInput: String,
        status: LearningTopicStatus,
        referenceInput: String,
        notesInput: String,
    ): TopicValidationResult {
        val title = titleInput.trim()
        if (title.isEmpty()) return TopicValidationResult.Invalid("Enter a topic title.")
        return TopicValidationResult.Valid(
            title = title,
            status = status,
            reference = referenceInput.trim().takeIf { it.isNotEmpty() },
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateStudySessionInput(
        date: LocalDate,
        durationInput: String,
        topicTitleInput: String,
        notesInput: String,
    ): StudySessionValidationResult {
        val (duration, durationError) = parseOptionalMinutes(durationInput)
        if (durationError != null) return StudySessionValidationResult.Invalid(durationError)
        return StudySessionValidationResult.Valid(
            date = date,
            durationMinutes = duration,
            topicTitle = topicTitleInput.trim().takeIf { it.isNotEmpty() },
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateVentureInput(
        titleInput: String,
        status: VentureStatus,
        nextStepInput: String,
        notesInput: String,
    ): VentureValidationResult {
        val title = titleInput.trim()
        if (title.isEmpty()) return VentureValidationResult.Invalid("Enter a venture title.")
        return VentureValidationResult.Valid(
            title = title,
            status = status,
            nextStep = nextStepInput.trim().takeIf { it.isNotEmpty() },
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateVentureUpdateInput(
        date: LocalDate,
        summaryInput: String,
        durationInput: String,
    ): VentureUpdateValidationResult {
        val summary = summaryInput.trim()
        val summaryError = if (summary.isEmpty()) "Enter a progress summary." else null
        val (duration, durationError) = parseOptionalMinutes(durationInput)
        if (summaryError != null || durationError != null) {
            return VentureUpdateValidationResult.Invalid(
                summaryError = summaryError,
                durationError = durationError,
            )
        }
        return VentureUpdateValidationResult.Valid(
            date = date,
            summary = summary,
            timeSpentMinutes = duration,
        )
    }

    fun validateCertTalkInput(
        titleInput: String,
        kind: CertTalkKind,
        status: CertTalkStatus,
        targetDate: LocalDate?,
        notesInput: String,
    ): CertTalkValidationResult {
        val title = titleInput.trim()
        if (title.isEmpty()) return CertTalkValidationResult.Invalid("Enter a title.")
        return CertTalkValidationResult.Valid(
            title = title,
            kind = kind,
            status = status,
            targetDate = targetDate,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun sortTopics(topics: List<LearningTopic>): List<LearningTopic> =
        topics.sortedWith(
            compareBy<LearningTopic> { it.status.ordinal }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenBy { it.title.lowercase() },
        )

    fun sortStudySessions(sessions: List<StudySession>): List<StudySession> =
        sessions.sortedWith(
            compareByDescending<StudySession> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun sortVentures(ventures: List<Venture>): List<Venture> =
        ventures.sortedWith(
            compareBy<Venture> { it.status.ordinal }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenBy { it.title.lowercase() },
        )

    fun updatesForVenture(
        updates: List<VentureUpdate>,
        ventureId: VentureId,
    ): List<VentureUpdate> =
        updates
            .filter { it.ventureId == ventureId }
            .sortedWith(
                compareByDescending<VentureUpdate> { it.date }
                    .thenByDescending { it.updatedAtEpochMillis }
                    .thenByDescending { it.id.value },
            )

    fun sortCertTalks(items: List<CertTalkItem>): List<CertTalkItem> =
        items.sortedWith(
            compareBy<CertTalkItem> { it.status.ordinal }
                .thenBy { it.targetDate == null }
                .thenBy { it.targetDate ?: LocalDate.MAX }
                .thenByDescending { it.updatedAtEpochMillis },
        )

    fun hasActivityToday(
        summary: GrowthSummary,
        today: LocalDate,
    ): Boolean =
        summary.studySessions.any { it.date == today } ||
            summary.ventureUpdates.any { it.date == today } ||
            summary.certTalks.any { it.completedOnDate == today }

    fun growthCueRecommendation(
        summary: GrowthSummary,
        today: LocalDate,
    ): GrowthCueRecommendation? {
        if (hasActivityToday(summary, today)) return null

        val horizon = today.plusDays(CERT_LOOKAHEAD_DAYS)
        val imminentCert =
            sortCertTalks(summary.certTalks)
                .firstOrNull { !it.isDone && it.targetDate != null && !it.targetDate.isAfter(horizon) }
        if (imminentCert != null) {
            return GrowthCueRecommendation(
                targetSectionId = ScreenRegistry.GROWTH_SECTION_CERTS_TALKS,
                subtitle = "Upcoming: ${imminentCert.title}",
            )
        }

        val activeVenture = sortVentures(summary.ventures).firstOrNull { it.status == VentureStatus.ACTIVE }
        if (activeVenture != null) {
            val detail = activeVenture.nextStep ?: activeVenture.title
            return GrowthCueRecommendation(
                targetSectionId = ScreenRegistry.GROWTH_SECTION_VENTURES,
                subtitle = "Venture: $detail",
            )
        }

        val activeTopic = sortTopics(summary.topics).firstOrNull { it.status == LearningTopicStatus.IN_PROGRESS }
        if (activeTopic != null) {
            return GrowthCueRecommendation(
                targetSectionId = ScreenRegistry.GROWTH_SECTION_UPSKILLING,
                subtitle = "Upskilling: ${activeTopic.title}",
            )
        }

        return null
    }

    private fun parseOptionalMinutes(raw: String): Pair<GrowthMinutes?, String?> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null to null
        val minutes = trimmed.toIntOrNull()
        if (minutes == null || minutes < GrowthMinutes.MIN_MINUTES || minutes > GrowthMinutes.MAX_MINUTES) {
            return null to "Enter duration in minutes (${GrowthMinutes.MIN_MINUTES}–${GrowthMinutes.MAX_MINUTES})."
        }
        return GrowthMinutes(minutes) to null
    }
}
