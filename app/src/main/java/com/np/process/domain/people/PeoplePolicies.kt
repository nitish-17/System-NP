package com.np.process.domain.people

import com.np.process.domain.navigation.ScreenRegistry
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

sealed interface PersonValidationResult {
    data class Valid(
        val name: String,
        val circle: SocialCircle,
        val relationship: String?,
        val cadenceDays: CatchUpCadenceDays?,
        val notes: String?,
    ) : PersonValidationResult

    data class Invalid(
        val nameError: String? = null,
        val cadenceError: String? = null,
    ) : PersonValidationResult
}

sealed interface CatchUpValidationResult {
    data class Valid(
        val personId: PersonId,
        val date: LocalDate,
        val kind: CatchUpKind,
        val notes: String?,
    ) : CatchUpValidationResult

    data class Invalid(val personError: String) : CatchUpValidationResult
}

sealed interface OccasionValidationResult {
    data class Valid(
        val title: String,
        val circle: SocialCircle,
        val date: LocalDate,
        val recurringYearly: Boolean,
        val notes: String?,
    ) : OccasionValidationResult

    data class Invalid(val titleError: String) : OccasionValidationResult
}

// State: state/people.md#3-capabilities
object PeoplePolicies {
    private const val OCCASION_LOOKAHEAD_DAYS = 7L

    fun validatePersonInput(
        nameInput: String,
        circle: SocialCircle,
        relationshipInput: String,
        cadenceDaysInput: String,
        notesInput: String,
    ): PersonValidationResult {
        val name = nameInput.trim()
        val nameError = if (name.isEmpty()) "Enter a name." else null

        val trimmedCadence = cadenceDaysInput.trim()
        var cadenceError: String? = null
        val cadenceDays: CatchUpCadenceDays? =
            if (trimmedCadence.isEmpty()) {
                null
            } else {
                val parsed = trimmedCadence.toIntOrNull()
                if (parsed == null || parsed !in CatchUpCadenceDays.MIN_DAYS..CatchUpCadenceDays.MAX_DAYS) {
                    cadenceError = "Enter cadence in days (${CatchUpCadenceDays.MIN_DAYS}–${CatchUpCadenceDays.MAX_DAYS})."
                    null
                } else {
                    CatchUpCadenceDays(parsed)
                }
            }

        if (nameError != null || cadenceError != null) {
            return PersonValidationResult.Invalid(nameError = nameError, cadenceError = cadenceError)
        }

        return PersonValidationResult.Valid(
            name = name,
            circle = circle,
            relationship = relationshipInput.trim().takeIf { it.isNotEmpty() },
            cadenceDays = cadenceDays,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateCatchUpInput(
        personId: PersonId?,
        date: LocalDate,
        kind: CatchUpKind,
        notesInput: String,
    ): CatchUpValidationResult {
        if (personId == null) {
            return CatchUpValidationResult.Invalid("Select a person first.")
        }
        return CatchUpValidationResult.Valid(
            personId = personId,
            date = date,
            kind = kind,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateOccasionInput(
        titleInput: String,
        circle: SocialCircle,
        date: LocalDate,
        recurringYearly: Boolean,
        notesInput: String,
    ): OccasionValidationResult {
        val title = titleInput.trim()
        if (title.isEmpty()) {
            return OccasionValidationResult.Invalid("Enter an occasion title.")
        }
        return OccasionValidationResult.Valid(
            title = title,
            circle = circle,
            date = date,
            recurringYearly = recurringYearly,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun latestCatchUpDate(
        personId: PersonId,
        catchUps: List<CatchUpLog>,
    ): LocalDate? =
        catchUps
            .asSequence()
            .filter { it.personId == personId }
            .maxOfOrNull { it.date }

    fun latestCatchUpDateByPerson(catchUps: List<CatchUpLog>): Map<PersonId, LocalDate> {
        val latest = HashMap<PersonId, LocalDate>()
        for (log in catchUps) {
            val existing = latest[log.personId]
            if (existing == null || log.date > existing) {
                latest[log.personId] = log.date
            }
        }
        return latest
    }

    fun isCatchUpOverdue(
        person: PersonRecord,
        latestDate: LocalDate?,
        today: LocalDate,
    ): Boolean {
        val cadence = person.cadenceDays ?: return false
        latestDate ?: return true
        return ChronoUnit.DAYS.between(latestDate, today) >= cadence.value
    }

    fun isCatchUpOverdue(
        person: PersonRecord,
        catchUps: List<CatchUpLog>,
        today: LocalDate,
    ): Boolean = isCatchUpOverdue(person, latestCatchUpDate(person.id, catchUps), today)

    fun nextOccurrenceOnOrAfter(
        occasion: OccasionItem,
        today: LocalDate,
    ): LocalDate {
        if (!occasion.recurringYearly) return occasion.date
        val thisYearMonth = YearMonth.of(today.year, occasion.date.month)
        val thisYearDate =
            thisYearMonth.atDay(minOf(occasion.date.dayOfMonth, thisYearMonth.lengthOfMonth()))
        if (!thisYearDate.isBefore(today)) return thisYearDate

        val nextYearMonth = YearMonth.of(today.year + 1, occasion.date.month)
        return nextYearMonth.atDay(minOf(occasion.date.dayOfMonth, nextYearMonth.lengthOfMonth()))
    }

    fun sortPeople(
        people: List<PersonRecord>,
        catchUps: List<CatchUpLog>,
        today: LocalDate,
    ): List<PersonRecord> {
        val latestByPerson = latestCatchUpDateByPerson(catchUps)
        return people.sortedWith(
            compareByDescending<PersonRecord> { isCatchUpOverdue(it, latestByPerson[it.id], today) }
                .thenBy { it.circle.ordinal }
                .thenBy { it.name.lowercase() },
        )
    }

    fun sortCatchUps(catchUps: List<CatchUpLog>): List<CatchUpLog> =
        catchUps.sortedWith(
            compareByDescending<CatchUpLog> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun sortOccasions(
        occasions: List<OccasionItem>,
        today: LocalDate,
    ): List<OccasionItem> =
        occasions.sortedWith(
            compareBy<OccasionItem> { nextOccurrenceOnOrAfter(it, today).isBefore(today) }
                .thenBy { nextOccurrenceOnOrAfter(it, today) }
                .thenBy { it.title.lowercase() },
        )

    fun upcomingOccasionsWithin(
        occasions: List<OccasionItem>,
        today: LocalDate,
        days: Long = OCCASION_LOOKAHEAD_DAYS,
    ): List<Pair<OccasionItem, LocalDate>> {
        val horizon = today.plusDays(days)
        return sortOccasions(occasions, today)
            .map { it to nextOccurrenceOnOrAfter(it, today) }
            .filter { (_, nextDate) -> !nextDate.isBefore(today) && !nextDate.isAfter(horizon) }
    }

    fun peopleCueRecommendation(
        summary: PeopleSummary,
        today: LocalDate,
    ): PeopleCueRecommendation? {
        val upcoming = upcomingOccasionsWithin(summary.occasions, today)
        if (upcoming.isNotEmpty()) {
            val first = upcoming.first().first
            val subtitle =
                if (upcoming.size == 1) {
                    "Occasion: ${first.title}"
                } else {
                    "${upcoming.size} upcoming occasions"
                }
            return PeopleCueRecommendation(
                targetSectionId = ScreenRegistry.PEOPLE_SECTION_OCCASIONS,
                subtitle = subtitle,
            )
        }

        val overdue = summary.people.filter { isCatchUpOverdue(it, summary.catchUps, today) }
        if (overdue.isNotEmpty()) {
            val subtitle =
                if (overdue.size == 1) {
                    "Catch up with ${overdue.first().name}"
                } else {
                    "${overdue.size} catch-ups overdue"
                }
            return PeopleCueRecommendation(
                targetSectionId = ScreenRegistry.PEOPLE_SECTION_CIRCLES,
                subtitle = subtitle,
            )
        }

        return null
    }
}
