package com.np.process.domain.mind

import com.np.process.domain.me.ProfileBaseline
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ReflectionExportOptions(
    val window: ReflectionExportWindow = ReflectionExportWindow.LAST_7_DAYS,
    val includeJournal: Boolean = true,
    val includeWriting: Boolean = true,
    val includePersonalPrinciples: Boolean = true,
    val includeMeFocus: Boolean = true,
)

// State: state/mind-journal.md#3-capabilities
object ReflectionReportFormatter {
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.US)

    fun formatReflectionExport(
        today: LocalDate,
        options: ReflectionExportOptions,
        journalEntries: List<JournalEntry>,
        writingPieces: List<WritingPiece>,
        personalPrinciples: List<PersonalPrinciple>,
        meBaseline: ProfileBaseline?,
    ): String {
        val startDate = MindPolicies.computeExportStartDate(today, options.window)
        val rangeLabel =
            if (startDate == today) {
                today.format(DATE_FORMATTER)
            } else {
                "${startDate.format(DATE_FORMATTER)} to ${today.format(DATE_FORMATTER)}"
            }

        val matchingJournal =
            if (options.includeJournal) {
                journalEntries
                    .filter { !it.date.isBefore(startDate) && !it.date.isAfter(today) }
                    .sortedWith(compareBy<JournalEntry> { it.date }.thenBy { it.updatedAtEpochMillis })
            } else {
                emptyList()
            }
        val matchingWriting =
            if (options.includeWriting) {
                writingPieces
                    .filter { !it.date.isBefore(startDate) && !it.date.isAfter(today) }
                    .sortedWith(compareBy<WritingPiece> { it.date }.thenBy { it.updatedAtEpochMillis })
            } else {
                emptyList()
            }
        val matchingPrinciples =
            if (options.includePersonalPrinciples) {
                MindPolicies.sortPersonalPrinciples(personalPrinciples)
            } else {
                emptyList()
            }
        val focusNote = if (options.includeMeFocus) meBaseline?.focusNote?.takeIf { it.isNotBlank() } else null

        return buildString {
            appendLine("AI Reflection Export — ${options.window.label} ($rangeLabel)")

            if (
                focusNote == null &&
                matchingPrinciples.isEmpty() &&
                matchingJournal.isEmpty() &&
                matchingWriting.isEmpty()
            ) {
                appendLine()
                append("No reflection records match the selected window and toggles.")
                return@buildString
            }

            if (focusNote != null) {
                appendLine()
                appendLine("Focus / Life Pillars (Me):")
                appendLine(focusNote)
            }

            if (matchingPrinciples.isNotEmpty()) {
                appendLine()
                appendLine("Personal Principles:")
                matchingPrinciples.forEach { principle ->
                    val cat = principle.category?.let { " [$it]" }.orEmpty()
                    appendLine("- ${principle.title}$cat")
                    principle.details?.let { details -> appendLine("  $details") }
                }
            }

            if (matchingJournal.isNotEmpty()) {
                appendLine()
                appendLine("Journal Reflections:")
                matchingJournal.forEach { entry ->
                    appendLine("- ${entry.date.format(DATE_FORMATTER)}: ${entry.reflectionText}")
                }
            }

            if (matchingWriting.isNotEmpty()) {
                appendLine()
                appendLine("Writing:")
                matchingWriting.forEach { piece ->
                    appendLine("## ${piece.title} (${piece.date.format(DATE_FORMATTER)})")
                    appendLine(piece.body)
                }
            }
        }.trimEnd()
    }
}
