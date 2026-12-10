package com.np.process.domain.mind

import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import java.time.LocalDate

@JvmInline
value class JournalEntryId(val value: Long)

@JvmInline
value class PersonalPrincipleId(val value: Long)

@JvmInline
value class WritingPieceId(val value: Long)

// State: state/mind-journal.md#2-screen-placement--structure
enum class MindSection(
    val sectionId: SectionId,
    val title: String,
) {
    JOURNAL(ScreenRegistry.MIND_SECTION_JOURNAL, "Journal"),
    PRINCIPLES(ScreenRegistry.MIND_SECTION_PRINCIPLES, "Principles"),
    WRITING(ScreenRegistry.MIND_SECTION_WRITING, "Writing"),
    ;

    companion object {
        fun fromSectionId(sectionId: SectionId?): MindSection =
            entries.firstOrNull { it.sectionId == sectionId } ?: JOURNAL
    }
}

enum class ReflectionExportWindow(
    val days: Long,
    val label: String,
) {
    TODAY(days = 1L, label = "Today"),
    LAST_7_DAYS(days = 7L, label = "Last 7 Days"),
    LAST_30_DAYS(days = 30L, label = "Last 30 Days"),
}

// State: state/mind-journal.md#3-capabilities
data class JournalEntry(
    val id: JournalEntryId,
    val date: LocalDate,
    val reflectionText: String,
    val updatedAtEpochMillis: Long,
)

data class PersonalPrinciple(
    val id: PersonalPrincipleId,
    val title: String,
    val details: String?,
    val category: String?,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

data class WritingPiece(
    val id: WritingPieceId,
    val date: LocalDate,
    val title: String,
    val body: String,
    val updatedAtEpochMillis: Long,
)

data class PhilosophyPreset(
    val id: String,
    val theme: String,
    val title: String,
    val points: List<String>,
)

data class MindSummary(
    val journalEntries: List<JournalEntry> = emptyList(),
    val personalPrinciples: List<PersonalPrinciple> = emptyList(),
    val writingPieces: List<WritingPiece> = emptyList(),
)
