package com.np.process.ui.me

import com.np.process.domain.me.EyeFieldErrors
import com.np.process.domain.me.EyeInputStrings
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.domain.me.EyesightSnapshotId
import com.np.process.domain.me.ProfileBaseline
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.me.WeightSnapshotId
import java.time.LocalDate

// State: state/me.md#4-screen-states
sealed interface MeUiState {
    data object Loading : MeUiState

    data class Empty(
        val activeEditor: ActiveMeEditor? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : MeUiState

    data class Content(
        val baseline: ProfileBaseline,
        val ageYears: Int?,
        val latestWeight: WeightSnapshot?,
        val weightHistory: List<WeightSnapshot>,
        val latestEyesight: EyesightSnapshot?,
        val eyesightHistory: List<EyesightSnapshot>,
        val activeEditor: ActiveMeEditor? = null,
        val pendingDelete: PendingDeleteTarget? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : MeUiState

    data class Error(val message: String) : MeUiState
}

sealed interface ActiveMeEditor {
    data class BaselineEditor(
        val dateOfBirth: LocalDate?,
        val lifeExpectancyInput: String = "",
        val heightInput: String,
        val focusNoteInput: String,
        val dateOfBirthError: String? = null,
        val lifeExpectancyError: String? = null,
        val heightError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMeEditor

    data class WeightEditor(
        val snapshotId: WeightSnapshotId?,
        val weightInput: String,
        val date: LocalDate,
        val noteInput: String,
        val weightError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMeEditor

    data class EyesightEditor(
        val snapshotId: EyesightSnapshotId?,
        val date: LocalDate,
        val leftEye: EyeInputStrings,
        val rightEye: EyeInputStrings,
        val noteInput: String,
        val leftErrors: EyeFieldErrors = EyeFieldErrors(),
        val rightErrors: EyeFieldErrors = EyeFieldErrors(),
        val generalError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMeEditor
}

sealed interface PendingDeleteTarget {
    data class Weight(val snapshot: WeightSnapshot) : PendingDeleteTarget

    data class Eyesight(val snapshot: EyesightSnapshot) : PendingDeleteTarget
}

sealed interface MeEvent {
    data object RetryLoad : MeEvent

    data object DismissInlineError : MeEvent

    data object OpenBaselineEditor : MeEvent

    data class OpenWeightEditor(val snapshot: WeightSnapshot? = null) : MeEvent

    data class OpenEyesightEditor(val snapshot: EyesightSnapshot? = null) : MeEvent

    data object CloseEditor : MeEvent

    data class UpdateBaselineDob(val dateOfBirth: LocalDate?) : MeEvent

    data class UpdateBaselineLifeExpectancy(val input: String) : MeEvent

    data class UpdateBaselineHeight(val input: String) : MeEvent

    data class UpdateBaselineFocusNote(val input: String) : MeEvent

    data object SaveBaseline : MeEvent

    data class UpdateWeightValue(val input: String) : MeEvent

    data class UpdateWeightDate(val date: LocalDate) : MeEvent

    data class UpdateWeightNote(val input: String) : MeEvent

    data object SaveWeight : MeEvent

    data class UpdateEyesightDate(val date: LocalDate) : MeEvent

    data class UpdateLeftEye(val input: EyeInputStrings) : MeEvent

    data class UpdateRightEye(val input: EyeInputStrings) : MeEvent

    data class UpdateEyesightNote(val input: String) : MeEvent

    data object SaveEyesight : MeEvent

    data class RequestDeleteWeight(val snapshot: WeightSnapshot) : MeEvent

    data class RequestDeleteEyesight(val snapshot: EyesightSnapshot) : MeEvent

    data object CancelDelete : MeEvent

    data object ConfirmDelete : MeEvent
}
