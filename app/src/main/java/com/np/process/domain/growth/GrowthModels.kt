package com.np.process.domain.growth

import java.time.LocalDate

@JvmInline
value class LearningTopicId(val value: Long)

@JvmInline
value class StudySessionId(val value: Long)

@JvmInline
value class VentureId(val value: Long)

@JvmInline
value class VentureUpdateId(val value: Long)

@JvmInline
value class CertTalkId(val value: Long)

@JvmInline
value class GrowthMinutes(val value: Int) {
    init {
        require(value in MIN_MINUTES..MAX_MINUTES) {
            "Duration must be between $MIN_MINUTES and $MAX_MINUTES minutes."
        }
    }

    companion object {
        const val MIN_MINUTES = 1
        const val MAX_MINUTES = 1440
    }
}

enum class LearningTopicStatus(val title: String) {
    IN_PROGRESS("In Progress"),
    QUEUED("Queued"),
    COMPLETED("Completed"),
}

enum class VentureStatus(val title: String) {
    ACTIVE("Active"),
    IDEA("Idea"),
    PAUSED("Paused"),
    SHIPPED("Shipped"),
}

enum class CertTalkKind(val title: String) {
    CERTIFICATION("Certification"),
    TALK_WORKSHOP("Talk / Workshop"),
}

enum class CertTalkStatus(val title: String) {
    PREPARING("Preparing"),
    PLANNED("Planned"),
    DONE("Done"),
}

data class LearningTopic(
    val id: LearningTopicId,
    val title: String,
    val status: LearningTopicStatus,
    val reference: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class StudySession(
    val id: StudySessionId,
    val date: LocalDate,
    val durationMinutes: GrowthMinutes?,
    val topicTitle: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class Venture(
    val id: VentureId,
    val title: String,
    val status: VentureStatus,
    val nextStep: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class VentureUpdate(
    val id: VentureUpdateId,
    val ventureId: VentureId,
    val date: LocalDate,
    val summary: String,
    val timeSpentMinutes: GrowthMinutes?,
    val updatedAtEpochMillis: Long,
)

data class CertTalkItem(
    val id: CertTalkId,
    val title: String,
    val kind: CertTalkKind,
    val status: CertTalkStatus,
    val targetDate: LocalDate?,
    val completedOnDate: LocalDate?,
    val completedAtEpochMillis: Long?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
) {
    val isDone: Boolean
        get() = status == CertTalkStatus.DONE
}

data class GrowthSummary(
    val topics: List<LearningTopic> = emptyList(),
    val studySessions: List<StudySession> = emptyList(),
    val ventures: List<Venture> = emptyList(),
    val ventureUpdates: List<VentureUpdate> = emptyList(),
    val certTalks: List<CertTalkItem> = emptyList(),
)
