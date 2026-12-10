package com.np.process.domain.people

import com.np.process.domain.navigation.SectionId
import java.time.LocalDate

@JvmInline
value class PersonId(val value: Long)

@JvmInline
value class CatchUpLogId(val value: Long)

@JvmInline
value class OccasionId(val value: Long)

@JvmInline
value class CatchUpCadenceDays(val value: Int) {
    init {
        require(value in MIN_DAYS..MAX_DAYS) {
            "Cadence must be between $MIN_DAYS and $MAX_DAYS days."
        }
    }

    companion object {
        const val MIN_DAYS = 1
        const val MAX_DAYS = 365
    }
}

enum class SocialCircle(val title: String) {
    FAMILY("Family"),
    RELATIVES("Relatives"),
    FRIENDS("Friends"),
    OTHER("Other"),
}

enum class CatchUpKind(val title: String) {
    CALL("Call"),
    VISIT_MEET("Visit / Meet"),
    MESSAGE("Message"),
    EVENT("Event"),
}

data class PersonRecord(
    val id: PersonId,
    val name: String,
    val circle: SocialCircle,
    val relationship: String?,
    val cadenceDays: CatchUpCadenceDays?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class CatchUpLog(
    val id: CatchUpLogId,
    val personId: PersonId,
    val date: LocalDate,
    val kind: CatchUpKind,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class OccasionItem(
    val id: OccasionId,
    val title: String,
    val circle: SocialCircle,
    val date: LocalDate,
    val recurringYearly: Boolean,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class PeopleCueRecommendation(
    val targetSectionId: SectionId,
    val subtitle: String,
)

data class PeopleSummary(
    val people: List<PersonRecord> = emptyList(),
    val catchUps: List<CatchUpLog> = emptyList(),
    val occasions: List<OccasionItem> = emptyList(),
)
