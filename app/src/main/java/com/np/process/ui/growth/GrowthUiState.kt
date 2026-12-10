package com.np.process.ui.growth

import com.np.process.domain.growth.CertTalkId
import com.np.process.domain.growth.CertTalkItem
import com.np.process.domain.growth.CertTalkKind
import com.np.process.domain.growth.CertTalkStatus
import com.np.process.domain.growth.LearningTopic
import com.np.process.domain.growth.LearningTopicId
import com.np.process.domain.growth.LearningTopicStatus
import com.np.process.domain.growth.StudySession
import com.np.process.domain.growth.StudySessionId
import com.np.process.domain.growth.Venture
import com.np.process.domain.growth.VentureId
import com.np.process.domain.growth.VentureStatus
import com.np.process.domain.growth.VentureUpdate
import com.np.process.domain.growth.VentureUpdateId
import java.time.LocalDate

// State: state/growth.md#4-screen-states
sealed interface GrowthUiState {
    data object Loading : GrowthUiState

    data class Content(
        val topics: List<LearningTopic>,
        val studySessions: List<StudySession>,
        val ventures: List<Venture>,
        val ventureUpdates: List<VentureUpdate>,
        val certTalks: List<CertTalkItem>,
        val expandedVentureIds: Set<VentureId> = emptySet(),
        val activeEditor: ActiveGrowthEditor? = null,
        val pendingDelete: PendingGrowthDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : GrowthUiState

    data class Error(val message: String) : GrowthUiState
}

sealed interface ActiveGrowthEditor {
    data class TopicEditor(
        val topicId: LearningTopicId?,
        val titleInput: String,
        val status: LearningTopicStatus,
        val referenceInput: String,
        val notesInput: String,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveGrowthEditor

    data class StudySessionEditor(
        val sessionId: StudySessionId?,
        val date: LocalDate,
        val durationInput: String,
        val topicTitleInput: String,
        val notesInput: String,
        val durationError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveGrowthEditor

    data class VentureEditor(
        val ventureId: VentureId?,
        val titleInput: String,
        val status: VentureStatus,
        val nextStepInput: String,
        val notesInput: String,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveGrowthEditor

    data class VentureUpdateEditor(
        val updateId: VentureUpdateId?,
        val ventureId: VentureId,
        val ventureTitle: String,
        val date: LocalDate,
        val summaryInput: String,
        val durationInput: String,
        val summaryError: String? = null,
        val durationError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveGrowthEditor

    data class CertTalkEditor(
        val certTalkId: CertTalkId?,
        val titleInput: String,
        val kind: CertTalkKind,
        val status: CertTalkStatus,
        val targetDate: LocalDate?,
        val notesInput: String,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveGrowthEditor
}

sealed interface PendingGrowthDelete {
    data class Topic(val topic: LearningTopic) : PendingGrowthDelete

    data class Study(val session: StudySession) : PendingGrowthDelete

    data class VentureItem(val venture: Venture) : PendingGrowthDelete

    data class VentureLog(
        val update: VentureUpdate,
        val ventureTitle: String,
    ) : PendingGrowthDelete

    data class CertTalk(val item: CertTalkItem) : PendingGrowthDelete
}

sealed interface GrowthEvent {
    data object RetryLoad : GrowthEvent

    data object DismissInlineError : GrowthEvent

    data class ToggleVentureExpanded(val ventureId: VentureId) : GrowthEvent

    data class OpenTopicEditor(val topic: LearningTopic? = null) : GrowthEvent

    data class UpdateTopicTitle(val input: String) : GrowthEvent

    data class UpdateTopicStatus(val status: LearningTopicStatus) : GrowthEvent

    data class UpdateTopicReference(val input: String) : GrowthEvent

    data class UpdateTopicNotes(val input: String) : GrowthEvent

    data object SaveTopic : GrowthEvent

    data class SetTopicStatus(
        val id: LearningTopicId,
        val status: LearningTopicStatus,
    ) : GrowthEvent

    data class OpenStudyEditor(
        val session: StudySession? = null,
        val prefillTopicTitle: String? = null,
    ) : GrowthEvent

    data class UpdateStudyDate(val date: LocalDate) : GrowthEvent

    data class UpdateStudyDuration(val input: String) : GrowthEvent

    data class UpdateStudyTopicTitle(val input: String) : GrowthEvent

    data class UpdateStudyNotes(val input: String) : GrowthEvent

    data object SaveStudySession : GrowthEvent

    data class OpenVentureEditor(val venture: Venture? = null) : GrowthEvent

    data class UpdateVentureTitle(val input: String) : GrowthEvent

    data class UpdateVentureStatus(val status: VentureStatus) : GrowthEvent

    data class UpdateVentureNextStep(val input: String) : GrowthEvent

    data class UpdateVentureNotes(val input: String) : GrowthEvent

    data object SaveVenture : GrowthEvent

    data class OpenVentureUpdateEditor(
        val venture: Venture,
        val update: VentureUpdate? = null,
    ) : GrowthEvent

    data class UpdateVentureLogDate(val date: LocalDate) : GrowthEvent

    data class UpdateVentureLogSummary(val input: String) : GrowthEvent

    data class UpdateVentureLogDuration(val input: String) : GrowthEvent

    data object SaveVentureUpdate : GrowthEvent

    data class OpenCertTalkEditor(val item: CertTalkItem? = null) : GrowthEvent

    data class UpdateCertTitle(val input: String) : GrowthEvent

    data class UpdateCertKind(val kind: CertTalkKind) : GrowthEvent

    data class UpdateCertStatus(val status: CertTalkStatus) : GrowthEvent

    data class UpdateCertTargetDate(val date: LocalDate?) : GrowthEvent

    data class UpdateCertNotes(val input: String) : GrowthEvent

    data object SaveCertTalk : GrowthEvent

    data class SetCertTalkDone(
        val id: CertTalkId,
        val done: Boolean,
    ) : GrowthEvent

    data class RequestDeleteTopic(val topic: LearningTopic) : GrowthEvent

    data class RequestDeleteStudy(val session: StudySession) : GrowthEvent

    data class RequestDeleteVenture(val venture: Venture) : GrowthEvent

    data class RequestDeleteVentureUpdate(
        val update: VentureUpdate,
        val ventureTitle: String,
    ) : GrowthEvent

    data class RequestDeleteCertTalk(val item: CertTalkItem) : GrowthEvent

    data object CloseEditor : GrowthEvent

    data object CancelDelete : GrowthEvent

    data object ConfirmDelete : GrowthEvent
}
