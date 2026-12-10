package com.np.process.ui.people

import com.np.process.domain.people.CatchUpKind
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.CatchUpLogId
import com.np.process.domain.people.OccasionId
import com.np.process.domain.people.OccasionItem
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.people.SocialCircle
import java.time.LocalDate

// State: state/people.md#4-screen-states
sealed interface PeopleUiState {
    data object Loading : PeopleUiState

    data class Content(
        val people: List<PersonRecord>,
        val catchUps: List<CatchUpLog>,
        val occasions: List<OccasionItem>,
        val activeEditor: ActivePeopleEditor? = null,
        val pendingDelete: PendingPeopleDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : PeopleUiState

    data class Error(val message: String) : PeopleUiState
}

sealed interface ActivePeopleEditor {
    data class PersonEditor(
        val personId: PersonId?,
        val nameInput: String,
        val circle: SocialCircle,
        val relationshipInput: String,
        val cadenceDaysInput: String,
        val notesInput: String,
        val nameError: String? = null,
        val cadenceError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActivePeopleEditor

    data class CatchUpEditor(
        val catchUpId: CatchUpLogId?,
        val selectedPersonId: PersonId?,
        val date: LocalDate,
        val kind: CatchUpKind,
        val notesInput: String,
        val personError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActivePeopleEditor

    data class OccasionEditor(
        val occasionId: OccasionId?,
        val titleInput: String,
        val circle: SocialCircle,
        val date: LocalDate,
        val recurringYearly: Boolean,
        val notesInput: String,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActivePeopleEditor
}

sealed interface PendingPeopleDelete {
    data class Person(val person: PersonRecord) : PendingPeopleDelete

    data class CatchUp(
        val log: CatchUpLog,
        val personName: String,
    ) : PendingPeopleDelete

    data class Occasion(val item: OccasionItem) : PendingPeopleDelete
}

sealed interface PeopleEvent {
    data object RetryLoad : PeopleEvent

    data object DismissInlineError : PeopleEvent

    data class OpenPersonEditor(val person: PersonRecord? = null) : PeopleEvent

    data class UpdatePersonName(val input: String) : PeopleEvent

    data class UpdatePersonCircle(val circle: SocialCircle) : PeopleEvent

    data class UpdatePersonRelationship(val input: String) : PeopleEvent

    data class UpdatePersonCadence(val input: String) : PeopleEvent

    data class UpdatePersonNotes(val input: String) : PeopleEvent

    data object SavePerson : PeopleEvent

    data class OpenCatchUpEditor(
        val log: CatchUpLog? = null,
        val prefillPersonId: PersonId? = null,
    ) : PeopleEvent

    data class SelectCatchUpPerson(val personId: PersonId) : PeopleEvent

    data class UpdateCatchUpDate(val date: LocalDate) : PeopleEvent

    data class UpdateCatchUpKind(val kind: CatchUpKind) : PeopleEvent

    data class UpdateCatchUpNotes(val input: String) : PeopleEvent

    data object SaveCatchUp : PeopleEvent

    data class OpenOccasionEditor(val item: OccasionItem? = null) : PeopleEvent

    data class UpdateOccasionTitle(val input: String) : PeopleEvent

    data class UpdateOccasionCircle(val circle: SocialCircle) : PeopleEvent

    data class UpdateOccasionDate(val date: LocalDate) : PeopleEvent

    data class UpdateOccasionRecurring(val recurring: Boolean) : PeopleEvent

    data class UpdateOccasionNotes(val input: String) : PeopleEvent

    data object SaveOccasion : PeopleEvent

    data class RequestDeletePerson(val person: PersonRecord) : PeopleEvent

    data class RequestDeleteCatchUp(
        val log: CatchUpLog,
        val personName: String,
    ) : PeopleEvent

    data class RequestDeleteOccasion(val item: OccasionItem) : PeopleEvent

    data object CloseEditor : PeopleEvent

    data object CancelDelete : PeopleEvent

    data object ConfirmDelete : PeopleEvent
}
