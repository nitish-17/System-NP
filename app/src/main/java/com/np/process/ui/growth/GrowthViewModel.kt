package com.np.process.ui.growth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.growth.CertTalkItem
import com.np.process.domain.growth.CertTalkKind
import com.np.process.domain.growth.CertTalkStatus
import com.np.process.domain.growth.CertTalkValidationResult
import com.np.process.domain.growth.GrowthLoadState
import com.np.process.domain.growth.GrowthRepository
import com.np.process.domain.growth.GrowthPolicies
import com.np.process.domain.growth.LearningTopic
import com.np.process.domain.growth.LearningTopicStatus
import com.np.process.domain.growth.StudySession
import com.np.process.domain.growth.StudySessionValidationResult
import com.np.process.domain.growth.TopicValidationResult
import com.np.process.domain.growth.Venture
import com.np.process.domain.growth.VentureId
import com.np.process.domain.growth.VentureStatus
import com.np.process.domain.growth.VentureUpdate
import com.np.process.domain.growth.VentureUpdateValidationResult
import com.np.process.domain.growth.VentureValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralGrowthState(
    val expandedVentureIds: Set<VentureId> = emptySet(),
    val activeEditor: ActiveGrowthEditor? = null,
    val pendingDelete: PendingGrowthDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/growth.md#3-capabilities
class GrowthViewModel(
    private val repository: GrowthRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralGrowthState())

    val uiState: StateFlow<GrowthUiState> =
        combine(repository.growthState, ephemeralState) { loadState, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                GrowthLoadState.Loading -> GrowthUiState.Loading
                is GrowthLoadState.Error -> GrowthUiState.Error(loadState.message)
                is GrowthLoadState.Loaded -> {
                    val summary = loadState.summary
                    GrowthUiState.Content(
                        topics = GrowthPolicies.sortTopics(summary.topics),
                        studySessions = GrowthPolicies.sortStudySessions(summary.studySessions),
                        ventures = GrowthPolicies.sortVentures(summary.ventures),
                        ventureUpdates = summary.ventureUpdates,
                        certTalks = GrowthPolicies.sortCertTalks(summary.certTalks),
                        expandedVentureIds = local.expandedVentureIds,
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
            initialValue = GrowthUiState.Loading,
        )

    fun onEvent(event: GrowthEvent) {
        when (event) {
            GrowthEvent.RetryLoad -> repository.retryLoad()
            GrowthEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is GrowthEvent.ToggleVentureExpanded ->
                ephemeralState.update { state ->
                    val next =
                        if (event.ventureId in state.expandedVentureIds) {
                            state.expandedVentureIds - event.ventureId
                        } else {
                            state.expandedVentureIds + event.ventureId
                        }
                    state.copy(expandedVentureIds = next)
                }
            is GrowthEvent.OpenTopicEditor -> openTopicEditor(event.topic)
            is GrowthEvent.UpdateTopicTitle ->
                updateEditor<ActiveGrowthEditor.TopicEditor> {
                    it.copy(titleInput = event.input, titleError = null, saveError = null)
                }
            is GrowthEvent.UpdateTopicStatus ->
                updateEditor<ActiveGrowthEditor.TopicEditor> { it.copy(status = event.status, saveError = null) }
            is GrowthEvent.UpdateTopicReference ->
                updateEditor<ActiveGrowthEditor.TopicEditor> { it.copy(referenceInput = event.input, saveError = null) }
            is GrowthEvent.UpdateTopicNotes ->
                updateEditor<ActiveGrowthEditor.TopicEditor> { it.copy(notesInput = event.input, saveError = null) }
            GrowthEvent.SaveTopic -> saveTopic()
            is GrowthEvent.SetTopicStatus -> launchSimple { repository.setTopicStatus(event.id, event.status) }
            is GrowthEvent.OpenStudyEditor -> openStudyEditor(event.session, event.prefillTopicTitle)
            is GrowthEvent.UpdateStudyDate ->
                updateEditor<ActiveGrowthEditor.StudySessionEditor> { it.copy(date = event.date, saveError = null) }
            is GrowthEvent.UpdateStudyDuration ->
                updateEditor<ActiveGrowthEditor.StudySessionEditor> {
                    it.copy(durationInput = event.input, durationError = null, saveError = null)
                }
            is GrowthEvent.UpdateStudyTopicTitle ->
                updateEditor<ActiveGrowthEditor.StudySessionEditor> {
                    it.copy(topicTitleInput = event.input, saveError = null)
                }
            is GrowthEvent.UpdateStudyNotes ->
                updateEditor<ActiveGrowthEditor.StudySessionEditor> { it.copy(notesInput = event.input, saveError = null) }
            GrowthEvent.SaveStudySession -> saveStudySession()
            is GrowthEvent.OpenVentureEditor -> openVentureEditor(event.venture)
            is GrowthEvent.UpdateVentureTitle ->
                updateEditor<ActiveGrowthEditor.VentureEditor> {
                    it.copy(titleInput = event.input, titleError = null, saveError = null)
                }
            is GrowthEvent.UpdateVentureStatus ->
                updateEditor<ActiveGrowthEditor.VentureEditor> { it.copy(status = event.status, saveError = null) }
            is GrowthEvent.UpdateVentureNextStep ->
                updateEditor<ActiveGrowthEditor.VentureEditor> { it.copy(nextStepInput = event.input, saveError = null) }
            is GrowthEvent.UpdateVentureNotes ->
                updateEditor<ActiveGrowthEditor.VentureEditor> { it.copy(notesInput = event.input, saveError = null) }
            GrowthEvent.SaveVenture -> saveVenture()
            is GrowthEvent.OpenVentureUpdateEditor -> openVentureUpdateEditor(event.venture, event.update)
            is GrowthEvent.UpdateVentureLogDate ->
                updateEditor<ActiveGrowthEditor.VentureUpdateEditor> { it.copy(date = event.date, saveError = null) }
            is GrowthEvent.UpdateVentureLogSummary ->
                updateEditor<ActiveGrowthEditor.VentureUpdateEditor> {
                    it.copy(summaryInput = event.input, summaryError = null, saveError = null)
                }
            is GrowthEvent.UpdateVentureLogDuration ->
                updateEditor<ActiveGrowthEditor.VentureUpdateEditor> {
                    it.copy(durationInput = event.input, durationError = null, saveError = null)
                }
            GrowthEvent.SaveVentureUpdate -> saveVentureUpdate()
            is GrowthEvent.OpenCertTalkEditor -> openCertTalkEditor(event.item)
            is GrowthEvent.UpdateCertTitle ->
                updateEditor<ActiveGrowthEditor.CertTalkEditor> {
                    it.copy(titleInput = event.input, titleError = null, saveError = null)
                }
            is GrowthEvent.UpdateCertKind ->
                updateEditor<ActiveGrowthEditor.CertTalkEditor> { it.copy(kind = event.kind, saveError = null) }
            is GrowthEvent.UpdateCertStatus ->
                updateEditor<ActiveGrowthEditor.CertTalkEditor> { it.copy(status = event.status, saveError = null) }
            is GrowthEvent.UpdateCertTargetDate ->
                updateEditor<ActiveGrowthEditor.CertTalkEditor> { it.copy(targetDate = event.date, saveError = null) }
            is GrowthEvent.UpdateCertNotes ->
                updateEditor<ActiveGrowthEditor.CertTalkEditor> { it.copy(notesInput = event.input, saveError = null) }
            GrowthEvent.SaveCertTalk -> saveCertTalk()
            is GrowthEvent.SetCertTalkDone ->
                launchSimple { repository.setCertTalkDone(event.id, event.done, timeProvider.currentDate()) }
            is GrowthEvent.RequestDeleteTopic ->
                ephemeralState.update { it.copy(pendingDelete = PendingGrowthDelete.Topic(event.topic)) }
            is GrowthEvent.RequestDeleteStudy ->
                ephemeralState.update { it.copy(pendingDelete = PendingGrowthDelete.Study(event.session)) }
            is GrowthEvent.RequestDeleteVenture ->
                ephemeralState.update { it.copy(pendingDelete = PendingGrowthDelete.VentureItem(event.venture)) }
            is GrowthEvent.RequestDeleteVentureUpdate ->
                ephemeralState.update {
                    it.copy(pendingDelete = PendingGrowthDelete.VentureLog(event.update, event.ventureTitle))
                }
            is GrowthEvent.RequestDeleteCertTalk ->
                ephemeralState.update { it.copy(pendingDelete = PendingGrowthDelete.CertTalk(event.item)) }
            GrowthEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            GrowthEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            GrowthEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openTopicEditor(topic: LearningTopic?) {
        val editor =
            if (topic == null) {
                ActiveGrowthEditor.TopicEditor(
                    topicId = null,
                    titleInput = "",
                    status = LearningTopicStatus.IN_PROGRESS,
                    referenceInput = "",
                    notesInput = "",
                )
            } else {
                ActiveGrowthEditor.TopicEditor(
                    topicId = topic.id,
                    titleInput = topic.title,
                    status = topic.status,
                    referenceInput = topic.reference.orEmpty(),
                    notesInput = topic.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun openStudyEditor(
        session: StudySession?,
        prefillTopicTitle: String?,
    ) {
        val today = timeProvider.currentDate()
        val editor =
            if (session == null) {
                ActiveGrowthEditor.StudySessionEditor(
                    sessionId = null,
                    date = today,
                    durationInput = "",
                    topicTitleInput = prefillTopicTitle.orEmpty(),
                    notesInput = "",
                )
            } else {
                ActiveGrowthEditor.StudySessionEditor(
                    sessionId = session.id,
                    date = session.date,
                    durationInput = session.durationMinutes?.value?.toString().orEmpty(),
                    topicTitleInput = session.topicTitle.orEmpty(),
                    notesInput = session.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun openVentureEditor(venture: Venture?) {
        val editor =
            if (venture == null) {
                ActiveGrowthEditor.VentureEditor(
                    ventureId = null,
                    titleInput = "",
                    status = VentureStatus.ACTIVE,
                    nextStepInput = "",
                    notesInput = "",
                )
            } else {
                ActiveGrowthEditor.VentureEditor(
                    ventureId = venture.id,
                    titleInput = venture.title,
                    status = venture.status,
                    nextStepInput = venture.nextStep.orEmpty(),
                    notesInput = venture.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun openVentureUpdateEditor(
        venture: Venture,
        update: VentureUpdate?,
    ) {
        val today = timeProvider.currentDate()
        val editor =
            if (update == null) {
                ActiveGrowthEditor.VentureUpdateEditor(
                    updateId = null,
                    ventureId = venture.id,
                    ventureTitle = venture.title,
                    date = today,
                    summaryInput = "",
                    durationInput = "",
                )
            } else {
                ActiveGrowthEditor.VentureUpdateEditor(
                    updateId = update.id,
                    ventureId = venture.id,
                    ventureTitle = venture.title,
                    date = update.date,
                    summaryInput = update.summary,
                    durationInput = update.timeSpentMinutes?.value?.toString().orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun openCertTalkEditor(item: CertTalkItem?) {
        val editor =
            if (item == null) {
                ActiveGrowthEditor.CertTalkEditor(
                    certTalkId = null,
                    titleInput = "",
                    kind = CertTalkKind.CERTIFICATION,
                    status = CertTalkStatus.PREPARING,
                    targetDate = null,
                    notesInput = "",
                )
            } else {
                ActiveGrowthEditor.CertTalkEditor(
                    certTalkId = item.id,
                    titleInput = item.title,
                    kind = item.kind,
                    status = item.status,
                    targetDate = item.targetDate,
                    notesInput = item.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun saveTopic() {
        val editor = ephemeralState.value.activeEditor as? ActiveGrowthEditor.TopicEditor ?: return
        when (
            val result =
                GrowthPolicies.validateTopicInput(
                    titleInput = editor.titleInput,
                    status = editor.status,
                    referenceInput = editor.referenceInput,
                    notesInput = editor.notesInput,
                )
        ) {
            is TopicValidationResult.Invalid -> {
                updateEditor<ActiveGrowthEditor.TopicEditor> { it.copy(titleError = result.titleError) }
            }
            is TopicValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = { repository.upsertTopic(editor.topicId, result.title, result.status, result.reference, result.notes) },
                    onFailure = {
                        updateEditor<ActiveGrowthEditor.TopicEditor> {
                            it.copy(isSaving = false, saveError = "Could not save topic.")
                        }
                    },
                )
            }
        }
    }

    private fun saveStudySession() {
        val editor = ephemeralState.value.activeEditor as? ActiveGrowthEditor.StudySessionEditor ?: return
        when (
            val result =
                GrowthPolicies.validateStudySessionInput(
                    date = editor.date,
                    durationInput = editor.durationInput,
                    topicTitleInput = editor.topicTitleInput,
                    notesInput = editor.notesInput,
                )
        ) {
            is StudySessionValidationResult.Invalid -> {
                updateEditor<ActiveGrowthEditor.StudySessionEditor> { it.copy(durationError = result.durationError) }
            }
            is StudySessionValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertStudySession(
                            id = editor.sessionId,
                            date = result.date,
                            durationMinutes = result.durationMinutes,
                            topicTitle = result.topicTitle,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveGrowthEditor.StudySessionEditor> {
                            it.copy(isSaving = false, saveError = "Could not save study session.")
                        }
                    },
                )
            }
        }
    }

    private fun saveVenture() {
        val editor = ephemeralState.value.activeEditor as? ActiveGrowthEditor.VentureEditor ?: return
        when (
            val result =
                GrowthPolicies.validateVentureInput(
                    titleInput = editor.titleInput,
                    status = editor.status,
                    nextStepInput = editor.nextStepInput,
                    notesInput = editor.notesInput,
                )
        ) {
            is VentureValidationResult.Invalid -> {
                updateEditor<ActiveGrowthEditor.VentureEditor> { it.copy(titleError = result.titleError) }
            }
            is VentureValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = { repository.upsertVenture(editor.ventureId, result.title, result.status, result.nextStep, result.notes) },
                    onFailure = {
                        updateEditor<ActiveGrowthEditor.VentureEditor> {
                            it.copy(isSaving = false, saveError = "Could not save venture.")
                        }
                    },
                )
            }
        }
    }

    private fun saveVentureUpdate() {
        val editor = ephemeralState.value.activeEditor as? ActiveGrowthEditor.VentureUpdateEditor ?: return
        when (
            val result =
                GrowthPolicies.validateVentureUpdateInput(
                    date = editor.date,
                    summaryInput = editor.summaryInput,
                    durationInput = editor.durationInput,
                )
        ) {
            is VentureUpdateValidationResult.Invalid -> {
                updateEditor<ActiveGrowthEditor.VentureUpdateEditor> {
                    it.copy(summaryError = result.summaryError, durationError = result.durationError)
                }
            }
            is VentureUpdateValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertVentureUpdate(
                            id = editor.updateId,
                            ventureId = editor.ventureId,
                            date = result.date,
                            summary = result.summary,
                            timeSpentMinutes = result.timeSpentMinutes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveGrowthEditor.VentureUpdateEditor> {
                            it.copy(isSaving = false, saveError = "Could not save progress update.")
                        }
                    },
                )
            }
        }
    }

    private fun saveCertTalk() {
        val editor = ephemeralState.value.activeEditor as? ActiveGrowthEditor.CertTalkEditor ?: return
        when (
            val result =
                GrowthPolicies.validateCertTalkInput(
                    titleInput = editor.titleInput,
                    kind = editor.kind,
                    status = editor.status,
                    targetDate = editor.targetDate,
                    notesInput = editor.notesInput,
                )
        ) {
            is CertTalkValidationResult.Invalid -> {
                updateEditor<ActiveGrowthEditor.CertTalkEditor> { it.copy(titleError = result.titleError) }
            }
            is CertTalkValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertCertTalk(
                            id = editor.certTalkId,
                            title = result.title,
                            kind = result.kind,
                            status = result.status,
                            targetDate = result.targetDate,
                            notes = result.notes,
                            today = timeProvider.currentDate(),
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveGrowthEditor.CertTalkEditor> {
                            it.copy(isSaving = false, saveError = "Could not save item.")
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
                is PendingGrowthDelete.Topic -> repository.deleteTopic(target.topic.id)
                is PendingGrowthDelete.Study -> repository.deleteStudySession(target.session.id)
                is PendingGrowthDelete.VentureItem -> repository.deleteVenture(target.venture.id)
                is PendingGrowthDelete.VentureLog -> repository.deleteVentureUpdate(target.update.id)
                is PendingGrowthDelete.CertTalk -> repository.deleteCertTalk(target.item.id)
            }
        }
    }

    private fun launchSave(
        start: (EphemeralGrowthState) -> EphemeralGrowthState,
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

    private inline fun <reified T : ActiveGrowthEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    class Factory(
        private val repository: GrowthRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GrowthViewModel(
                repository = repository,
                timeProvider = timeProvider,
            ) as T
    }
}
