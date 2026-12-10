package com.np.process.ui.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.me.BaselineValidationResult
import com.np.process.domain.me.EyeInputStrings
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.domain.me.EyesightValidationResult
import com.np.process.domain.me.MeLoadState
import com.np.process.domain.me.MePolicies
import com.np.process.domain.me.MeRepository
import com.np.process.domain.me.ProfileBaseline
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.me.WeightValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralMeState(
    val activeEditor: ActiveMeEditor? = null,
    val pendingDelete: PendingDeleteTarget? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/me.md#3-capabilities
class MeViewModel(
    private val meRepository: MeRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralMeState())

    val uiState: StateFlow<MeUiState> =
        combine(meRepository.meState, ephemeralState) { loadState, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                MeLoadState.Loading -> MeUiState.Loading
                is MeLoadState.Error -> MeUiState.Error(loadState.message)
                is MeLoadState.Loaded -> {
                    val summary = loadState.summary
                    if (summary.isCompletelyEmpty) {
                        MeUiState.Empty(
                            activeEditor = local.activeEditor,
                            inlineErrorMessage = local.inlineErrorMessage,
                            today = today,
                        )
                    } else {
                        MeUiState.Content(
                            baseline = summary.baseline,
                            ageYears = MePolicies.computeAgeYears(summary.baseline.dateOfBirth, today),
                            latestWeight = summary.latestWeight,
                            weightHistory = summary.weightSnapshots,
                            latestEyesight = summary.latestEyesight,
                            eyesightHistory = summary.eyesightSnapshots,
                            activeEditor = local.activeEditor,
                            pendingDelete = local.pendingDelete,
                            inlineErrorMessage = local.inlineErrorMessage,
                            today = today,
                        )
                    }
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MeUiState.Loading,
        )

    fun onEvent(event: MeEvent) {
        when (event) {
            MeEvent.RetryLoad -> meRepository.retryLoad()
            MeEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            MeEvent.OpenBaselineEditor -> openBaselineEditor()
            is MeEvent.OpenWeightEditor -> openWeightEditor(event.snapshot)
            is MeEvent.OpenEyesightEditor -> openEyesightEditor(event.snapshot)
            MeEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            is MeEvent.UpdateBaselineDob ->
                updateEditor<ActiveMeEditor.BaselineEditor> {
                    it.copy(dateOfBirth = event.dateOfBirth, dateOfBirthError = null, saveError = null)
                }
            is MeEvent.UpdateBaselineLifeExpectancy ->
                updateEditor<ActiveMeEditor.BaselineEditor> {
                    it.copy(lifeExpectancyInput = event.input, lifeExpectancyError = null, saveError = null)
                }
            is MeEvent.UpdateBaselineHeight ->
                updateEditor<ActiveMeEditor.BaselineEditor> {
                    it.copy(heightInput = event.input, heightError = null, saveError = null)
                }
            is MeEvent.UpdateBaselineFocusNote ->
                updateEditor<ActiveMeEditor.BaselineEditor> {
                    it.copy(focusNoteInput = event.input, saveError = null)
                }
            MeEvent.SaveBaseline -> saveBaseline()
            is MeEvent.UpdateWeightValue ->
                updateEditor<ActiveMeEditor.WeightEditor> {
                    it.copy(weightInput = event.input, weightError = null, saveError = null)
                }
            is MeEvent.UpdateWeightDate ->
                updateEditor<ActiveMeEditor.WeightEditor> {
                    it.copy(date = event.date, saveError = null)
                }
            is MeEvent.UpdateWeightNote ->
                updateEditor<ActiveMeEditor.WeightEditor> {
                    it.copy(noteInput = event.input, saveError = null)
                }
            MeEvent.SaveWeight -> saveWeight()
            is MeEvent.UpdateEyesightDate ->
                updateEditor<ActiveMeEditor.EyesightEditor> {
                    it.copy(date = event.date, generalError = null)
                }
            is MeEvent.UpdateLeftEye ->
                updateEditor<ActiveMeEditor.EyesightEditor> {
                    it.copy(
                        leftEye = event.input,
                        leftErrors = com.np.process.domain.me.EyeFieldErrors(),
                        generalError = null,
                    )
                }
            is MeEvent.UpdateRightEye ->
                updateEditor<ActiveMeEditor.EyesightEditor> {
                    it.copy(
                        rightEye = event.input,
                        rightErrors = com.np.process.domain.me.EyeFieldErrors(),
                        generalError = null,
                    )
                }
            is MeEvent.UpdateEyesightNote ->
                updateEditor<ActiveMeEditor.EyesightEditor> {
                    it.copy(noteInput = event.input, generalError = null)
                }
            MeEvent.SaveEyesight -> saveEyesight()
            is MeEvent.RequestDeleteWeight ->
                ephemeralState.update { it.copy(pendingDelete = PendingDeleteTarget.Weight(event.snapshot)) }
            is MeEvent.RequestDeleteEyesight ->
                ephemeralState.update { it.copy(pendingDelete = PendingDeleteTarget.Eyesight(event.snapshot)) }
            MeEvent.CancelDelete ->
                ephemeralState.update { it.copy(pendingDelete = null) }
            MeEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openBaselineEditor() {
        val currentBaseline = (uiState.value as? MeUiState.Content)?.baseline ?: ProfileBaseline()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMeEditor.BaselineEditor(
                        dateOfBirth = currentBaseline.dateOfBirth,
                        lifeExpectancyInput = currentBaseline.lifeExpectancyYears?.value?.toString().orEmpty(),
                        heightInput = currentBaseline.heightCm?.value?.let(::formatInputNumber).orEmpty(),
                        focusNoteInput = currentBaseline.focusNote.orEmpty(),
                    ),
            )
        }
    }

    private fun openWeightEditor(snapshot: WeightSnapshot?) {
        val today = timeProvider.currentDate()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMeEditor.WeightEditor(
                        snapshotId = snapshot?.id,
                        weightInput = snapshot?.weightKg?.value?.let(::formatInputNumber).orEmpty(),
                        date = snapshot?.date ?: today,
                        noteInput = snapshot?.note.orEmpty(),
                    ),
            )
        }
    }

    private fun openEyesightEditor(snapshot: EyesightSnapshot?) {
        val today = timeProvider.currentDate()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMeEditor.EyesightEditor(
                        snapshotId = snapshot?.id,
                        date = snapshot?.date ?: today,
                        leftEye = snapshot?.leftEye?.toInputStrings() ?: EyeInputStrings(),
                        rightEye = snapshot?.rightEye?.toInputStrings() ?: EyeInputStrings(),
                        noteInput = snapshot?.note.orEmpty(),
                    ),
            )
        }
    }

    private fun saveBaseline() {
        val editor = ephemeralState.value.activeEditor as? ActiveMeEditor.BaselineEditor ?: return
        when (
            val result =
                MePolicies.validateProfileBaseline(
                    dateOfBirth = editor.dateOfBirth,
                    heightInput = editor.heightInput,
                    focusNoteInput = editor.focusNoteInput,
                    today = timeProvider.currentDate(),
                    lifeExpectancyInput = editor.lifeExpectancyInput,
                )
        ) {
            is BaselineValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(
                        activeEditor =
                            editor.copy(
                                dateOfBirthError = result.dateOfBirthError,
                                lifeExpectancyError = result.lifeExpectancyError,
                                heightError = result.heightError,
                            ),
                    )
                }
            }
            is BaselineValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val saveResult = meRepository.saveProfileBaseline(result.baseline)
                    saveResult
                        .onSuccess {
                            ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                        }.onFailure {
                            updateEditor<ActiveMeEditor.BaselineEditor> {
                                it.copy(isSaving = false, saveError = "Failed to save baseline. Try again.")
                            }
                        }
                }
            }
        }
    }

    private fun saveWeight() {
        val editor = ephemeralState.value.activeEditor as? ActiveMeEditor.WeightEditor ?: return
        when (
            val result =
                MePolicies.validateWeightSnapshot(
                    weightInput = editor.weightInput,
                    date = editor.date,
                    noteInput = editor.noteInput,
                )
        ) {
            is WeightValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(activeEditor = editor.copy(weightError = result.weightError))
                }
            }
            is WeightValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val saveResult =
                        meRepository.upsertWeightSnapshot(
                            id = editor.snapshotId,
                            weightKg = result.weightKg,
                            date = result.date,
                            note = result.note,
                        )
                    saveResult
                        .onSuccess {
                            ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                        }.onFailure {
                            updateEditor<ActiveMeEditor.WeightEditor> {
                                it.copy(isSaving = false, saveError = "Failed to save weight snapshot. Try again.")
                            }
                        }
                }
            }
        }
    }

    private fun saveEyesight() {
        val editor = ephemeralState.value.activeEditor as? ActiveMeEditor.EyesightEditor ?: return
        when (
            val result =
                MePolicies.validateEyesightSnapshot(
                    date = editor.date,
                    left = editor.leftEye,
                    right = editor.rightEye,
                    noteInput = editor.noteInput,
                )
        ) {
            is EyesightValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(
                        activeEditor =
                            editor.copy(
                                leftErrors = result.leftErrors,
                                rightErrors = result.rightErrors,
                                generalError = result.generalError,
                            ),
                    )
                }
            }
            is EyesightValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, generalError = null)) }
                viewModelScope.launch {
                    val saveResult =
                        meRepository.upsertEyesightSnapshot(
                            id = editor.snapshotId,
                            date = result.date,
                            leftEye = result.leftEye,
                            rightEye = result.rightEye,
                            note = result.note,
                        )
                    saveResult
                        .onSuccess {
                            ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                        }.onFailure {
                            updateEditor<ActiveMeEditor.EyesightEditor> {
                                it.copy(isSaving = false, generalError = "Failed to save eyesight snapshot. Try again.")
                            }
                        }
                }
            }
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        viewModelScope.launch {
            val result =
                when (target) {
                    is PendingDeleteTarget.Weight -> meRepository.deleteWeightSnapshot(target.snapshot.id)
                    is PendingDeleteTarget.Eyesight -> meRepository.deleteEyesightSnapshot(target.snapshot.id)
                }
            result.onFailure {
                ephemeralState.update {
                    it.copy(inlineErrorMessage = "Failed to delete snapshot. Please try again.")
                }
            }
        }
    }

    private inline fun <reified T : ActiveMeEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    class Factory(
        private val meRepository: MeRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MeViewModel(
                meRepository = meRepository,
                timeProvider = timeProvider,
            ) as T
    }
}
