package com.np.process.domain.mind

import com.np.process.domain.me.ProfileBaseline
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReflectionReportFormatterTest {
    private val today = LocalDate.of(2026, 12, 8)

    @Test
    fun formatReflectionExport_respectsWindowAndInclusionToggles() {
        val journal =
            listOf(
                JournalEntry(JournalEntryId(1), today.minusDays(10), "Old reflection", 100L),
                JournalEntry(JournalEntryId(2), today, "Today reflection", 200L),
            )
        val writing =
            listOf(
                WritingPiece(WritingPieceId(1), today.minusDays(2), "Clarity", "Keep steps small.", 150L),
            )
        val principles =
            listOf(
                PersonalPrinciple(PersonalPrincipleId(1), "Action before motivation", null, null, 0, 100L),
            )
        val baseline = ProfileBaseline(focusNote = "Health & deep work")

        val weekExport =
            ReflectionReportFormatter.formatReflectionExport(
                today = today,
                options = ReflectionExportOptions(window = ReflectionExportWindow.LAST_7_DAYS),
                journalEntries = journal,
                writingPieces = writing,
                personalPrinciples = principles,
                meBaseline = baseline,
            )

        assertTrue(weekExport.contains("Last 7 Days (2 Dec 2026 to 8 Dec 2026)"))
        assertTrue(weekExport.contains("Health & deep work"))
        assertTrue(weekExport.contains("Action before motivation"))
        assertTrue(weekExport.contains("Today reflection"))
        assertFalse(weekExport.contains("Old reflection"))
        assertTrue(weekExport.contains("## Clarity (6 Dec 2026)"))

        val emptyToggled =
            ReflectionReportFormatter.formatReflectionExport(
                today = today,
                options =
                    ReflectionExportOptions(
                        window = ReflectionExportWindow.TODAY,
                        includeJournal = false,
                        includeWriting = false,
                        includePersonalPrinciples = false,
                        includeMeFocus = false,
                    ),
                journalEntries = journal,
                writingPieces = writing,
                personalPrinciples = principles,
                meBaseline = baseline,
            )
        assertTrue(emptyToggled.contains("No reflection records match the selected window and toggles."))
    }
}
