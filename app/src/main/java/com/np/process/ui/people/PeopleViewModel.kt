package com.np.process.ui.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.people.CatchUpKind
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.CatchUpValidationResult
import com.np.process.domain.people.OccasionItem
import com.np.process.domain.people.OccasionValidationResult
import com.np.process.domain.people.PeopleLoadState
import com.np.process.domain.people.PeoplePolicies
import com.np.process.domain.people.PeopleRepository
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.people.PersonValidationResult
import com.np.process.domain.people.SocialCircle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralPeopleState(
    val activeEditor: ActivePeopleEditor? = null,
    val pendingDelete: PendingPeopleDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/people.md#3-capabilities
class PeopleViewModel(
    private val repository: PeopleRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralPeopleState())

    val uiState: StateFlow<PeopleUiState> =
        combine(repository.peopleState, ephemeralState) { loadState, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                PeopleLoadState.Loading -> PeopleUiState.Loading
                is PeopleLoadState.Error -> PeopleUiState.Error(loadState.message)
                is PeopleLoadState.Loaded -> {
                    val summary = loadState.summary
                    PeopleUiState.Content(
                        people = PeoplePolicies.sortPeople(summary.people, summary.catchUps, today),
                        catchUps = PeoplePolicies.sortCatchUps(summary.catchUps),
                        occasions = PeoplePolicies.sortOccasions(summary.occasions, today),
                        activeEditor = local.activeEditor,
                        pendingDelete = local.pendingDelete,
                        inlineErrorMessage = local.inlineErrorMessage,
                        today = today,
                    )
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PeopleUiState.Loading,
        )

    fun onEvent(event: PeopleEvent) {
        when (event) {
            PeopleEvent.RetryLoad -> repository.retryLoad()
            PeopleEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is PeopleEvent.OpenPersonEditor -> openPersonEditor(event.person)
            is PeopleEvent.UpdatePersonName ->
                updateEditor<ActivePeopleEditor.PersonEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            is PeopleEvent.UpdatePersonCircle ->
                updateEditor<ActivePeopleEditor.PersonEditor> { it.copy(circle = event.circle, saveError = null) }
            is PeopleEvent.UpdatePersonRelationship ->
                updateEditor<ActivePeopleEditor.PersonEditor> { it.copy(relationshipInput = event.input, saveError = null) }
            is PeopleEvent.UpdatePersonCadence ->
                updateEditor<ActivePeopleEditor.PersonEditor> {
                    it.copy(cadenceDaysInput = event.input, cadenceError = null, saveError = null)
                }
            is PeopleEvent.UpdatePersonNotes ->
                updateEditor<ActivePeopleEditor.PersonEditor> { it.copy(notesInput = event.input, saveError = null) }
            PeopleEvent.SavePerson -> savePerson()
            is PeopleEvent.OpenCatchUpEditor -> openCatchUpEditor(event.log, event.prefillPersonId)
            is PeopleEvent.SelectCatchUpPerson ->
                updateEditor<ActivePeopleEditor.CatchUpEditor> {
                    it.copy(selectedPersonId = event.personId, personError = null, saveError = null)
                }
            is PeopleEvent.UpdateCatchUpDate ->
                updateEditor<ActivePeopleEditor.CatchUpEditor> { it.copy(date = event.date, saveError = null) }
            is PeopleEvent.UpdateCatchUpKind ->
                updateEditor<ActivePeopleEditor.CatchUpEditor> { it.copy(kind = event.kind, saveError = null) }
            is PeopleEvent.UpdateCatchUpNotes ->
                updateEditor<ActivePeopleEditor.CatchUpEditor> { it.copy(notesInput = event.input, saveError = null) }
            PeopleEvent.SaveCatchUp -> saveCatchUp()
            is PeopleEvent.OpenOccasionEditor -> openOccasionEditor(event.item)
            is PeopleEvent.UpdateOccasionTitle ->
                updateEditor<ActivePeopleEditor.OccasionEditor> {
                    it.copy(titleInput = event.input, titleError = null, saveError = null)
                }
            is PeopleEvent.UpdateOccasionCircle ->
                updateEditor<ActivePeopleEditor.OccasionEditor> { it.copy(circle = event.circle, saveError = null) }
            is PeopleEvent.UpdateOccasionDate ->
                updateEditor<ActivePeopleEditor.OccasionEditor> { it.copy(date = event.date, saveError = null) }
            is PeopleEvent.UpdateOccasionRecurring ->
                updateEditor<ActivePeopleEditor.OccasionEditor> { it.copy(recurringYearly = event.recurring, saveError = null) }
            is PeopleEvent.UpdateOccasionNotes ->
                updateEditor<ActivePeopleEditor.OccasionEditor> { it.copy(notesInput = event.input, saveError = null) }
            PeopleEvent.SaveOccasion -> saveOccasion()
            is PeopleEvent.RequestDeletePerson ->
                ephemeralState.update { it.copy(pendingDelete = PendingPeopleDelete.Person(event.person)) }
            is PeopleEvent.RequestDeleteCatchUp ->
                ephemeralState.update {
                    it.copy(pendingDelete = PendingPeopleDelete.CatchUp(event.log, event.personName))
                }
            is PeopleEvent.RequestDeleteOccasion ->
                ephemeralState.update { it.copy(pendingDelete = PendingPeopleDelete.Occasion(event.item)) }
            PeopleEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            PeopleEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            PeopleEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openPersonEditor(person: PersonRecord?) {
        val editor =
            if (person == null) {
                ActivePeopleEditor.PersonEditor(
                    personId = null,
                    nameInput = "",
                    circle = SocialCircle.FAMILY,
                    relationshipInput = "",
                    cadenceDaysInput = "",
                    notesInput = "",
                )
            } else {
                ActivePeopleEditor.PersonEditor(
                    personId = person.id,
                    nameInput = person.name,
                    circle = person.circle,
                    relationshipInput = person.relationship.orEmpty(),
                    cadenceDaysInput = person.cadenceDays?.value?.toString().orEmpty(),
                    notesInput = person.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun openCatchUpEditor(
        log: CatchUpLog?,
        prefillPersonId: PersonId?,
    ) {
        val today = timeProvider.currentDate()
        val firstPersonId = (uiState.value as? PeopleUiState.Content)?.people?.firstOrNull()?.id
        val editor =
            if (log == null) {
                ActivePeopleEditor.CatchUpEditor(
                    catchUpId = null,
                    selectedPersonId = prefillPersonId ?: firstPersonId,
                    date = today,
                    kind = CatchUpKind.CALL,
                    notesInput = "",
                )
            } else {
                ActivePeopleEditor.CatchUpEditor(
                    catchUpId = log.id,
                    selectedPersonId = log.personId,
                    date = log.date,
                    kind = log.kind,
                    notesInput = log.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun openOccasionEditor(item: OccasionItem?) {
        val today = timeProvider.currentDate()
        val editor =
            if (item == null) {
                ActivePeopleEditor.OccasionEditor(
                    occasionId = null,
                    titleInput = "",
                    circle = SocialCircle.FAMILY,
                    date = today,
                    recurringYearly = true,
                    notesInput = "",
                )
            } else {
                ActivePeopleEditor.OccasionEditor(
                    occasionId = item.id,
                    titleInput = item.title,
                    circle = item.circle,
                    date = item.date,
                    recurringYearly = item.recurringYearly,
                    notesInput = item.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun savePerson() {
        val editor = ephemeralState.value.activeEditor as? ActivePeopleEditor.PersonEditor ?: return
        when (
            val result =
                PeoplePolicies.validatePersonInput(
                    nameInput = editor.nameInput,
                    circle = editor.circle,
                    relationshipInput = editor.relationshipInput,
                    cadenceDaysInput = editor.cadenceDaysInput,
                    notesInput = editor.notesInput,
                )
        ) {
            is PersonValidationResult.Invalid -> {
                updateEditor<ActivePeopleEditor.PersonEditor> {
                    it.copy(nameError = result.nameError, cadenceError = result.cadenceError)
                }
            }
            is PersonValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertPerson(
                            id = editor.personId,
                            name = result.name,
                            circle = result.circle,
                            relationship = result.relationship,
                            cadenceDays = result.cadenceDays,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActivePeopleEditor.PersonEditor> {
                            it.copy(isSaving = false, saveError = "Could not save contact.")
                        }
                    },
                )
            }
        }
    }

    private fun saveCatchUp() {
        val editor = ephemeralState.value.activeEditor as? ActivePeopleEditor.CatchUpEditor ?: return
        when (
            val result =
                PeoplePolicies.validateCatchUpInput(
                    personId = editor.selectedPersonId,
                    date = editor.date,
                    kind = editor.kind,
                    notesInput = editor.notesInput,
                )
        ) {
            is CatchUpValidationResult.Invalid -> {
                updateEditor<ActivePeopleEditor.CatchUpEditor> { it.copy(personError = result.personError) }
            }
            is CatchUpValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertCatchUp(
                            id = editor.catchUpId,
                            personId = result.personId,
                            date = result.date,
                            kind = result.kind,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActivePeopleEditor.CatchUpEditor> {
                            it.copy(isSaving = false, saveError = "Could not save catch-up log.")
                        }
                    },
                )
            }
        }
    }

    private fun saveOccasion() {
        val editor = ephemeralState.value.activeEditor as? ActivePeopleEditor.OccasionEditor ?: return
        when (
            val result =
                PeoplePolicies.validateOccasionInput(
                    titleInput = editor.titleInput,
                    circle = editor.circle,
                    date = editor.date,
                    recurringYearly = editor.recurringYearly,
                    notesInput = editor.notesInput,
                )
        ) {
            is OccasionValidationResult.Invalid -> {
                updateEditor<ActivePeopleEditor.OccasionEditor> { it.copy(titleError = result.titleError) }
            }
            is OccasionValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertOccasion(
                            id = editor.occasionId,
                            title = result.title,
                            circle = result.circle,
                            date = result.date,
                            recurringYearly = result.recurringYearly,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActivePeopleEditor.OccasionEditor> {
                            it.copy(isSaving = false, saveError = "Could not save occasion.")
                        }
                    },
                )
            }
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        launchSimple {
            when (target) {
                is PendingPeopleDelete.Person -> repository.deletePerson(target.person.id)
                is PendingPeopleDelete.CatchUp -> repository.deleteCatchUp(target.log.id)
                is PendingPeopleDelete.Occasion -> repository.deleteOccasion(target.item.id)
            }
        }
    }

    private fun launchSave(
        start: (EphemeralPeopleState) -> EphemeralPeopleState,
        action: suspend () -> Result<Unit>,
        onFailure: () -> Unit,
    ) {
        ephemeralState.update(start)
        viewModelScope.launch {
            action()
                .onSuccess { ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) } }
                .onFailure { onFailure() }
        }
    }

    private fun launchSimple(action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            action().onFailure {
                ephemeralState.update { it.copy(inlineErrorMessage = "Operation failed. Please try again.") }
            }
        }
    }

    private inline fun <reified T : ActivePeopleEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    class Factory(
        private val repository: PeopleRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PeopleViewModel(
                repository = repository,
                timeProvider = timeProvider,
            ) as T
    }
}
