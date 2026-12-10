package com.np.process.domain.food

import com.np.process.domain.me.MePolicies
import com.np.process.domain.me.MeSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// State: state/food.md#3-capabilities
object FoodReportFormatter {
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.US)
    private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun formatAiReport(
        anchorDate: LocalDate,
        window: ExportWindow,
        entries: List<MealEntry>,
        meSummary: MeSummary?,
        today: LocalDate,
    ): String {
        val (startDate, endDate) = FoodPolicies.computeWindowBounds(anchorDate, window)
        val rangeLabel =
            if (startDate == endDate) {
                startDate.format(DATE_FORMATTER)
            } else {
                "${startDate.format(DATE_FORMATTER)} to ${endDate.format(DATE_FORMATTER)}"
            }

        return buildString {
            appendLine("Food Log Report — ${window.label} ($rangeLabel)")

            val contextLines = buildMeContextLines(meSummary, today)
            if (contextLines.isNotEmpty()) {
                appendLine()
                appendLine("Me Context:")
                contextLines.forEach { appendLine("- $it") }
            }

            appendLine()
            val windowEntries = entries.filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
            if (windowEntries.isEmpty()) {
                append("No meals logged in this window.")
                return@buildString
            }

            val byDate = windowEntries.groupBy { it.date }.toSortedMap()
            byDate.entries.forEachIndexed { index, (date, dayEntries) ->
                if (index > 0) appendLine()
                appendLine(date.format(DATE_FORMATTER))
                val groupedBySlot = FoodPolicies.groupBySlot(dayEntries)
                MealSlot.entries.forEach { slot ->
                    val slotEntries = groupedBySlot[slot].orEmpty()
                    if (slotEntries.isNotEmpty()) {
                        appendLine("  ${slot.displayName}:")
                        slotEntries.forEach { entry ->
                            appendLine("    - ${formatEntryLine(entry)}")
                        }
                    }
                }
            }
        }.trimEnd()
    }

    private fun buildMeContextLines(
        meSummary: MeSummary?,
        today: LocalDate,
    ): List<String> {
        if (meSummary == null) return emptyList()
        return buildList {
            MePolicies.computeAgeYears(meSummary.baseline.dateOfBirth, today)?.let { age ->
                add("Age: $age yrs")
            }
            meSummary.baseline.heightCm?.let { height ->
                add("Height: ${formatMetric(height.value)} cm")
            }
            meSummary.latestWeight?.let { weight ->
                add("Latest Weight: ${formatMetric(weight.weightKg.value)} kg (${weight.date.format(DATE_FORMATTER)})")
            }
        }
    }

    private fun formatEntryLine(entry: MealEntry): String =
        buildString {
            entry.time?.let { time ->
                append("[${time.format(TIME_FORMATTER)}] ")
            }
            append(entry.foodText)
            entry.portionNote?.let { note ->
                append(" ($note)")
            }
        }

    private fun formatMetric(value: Double): String =
        if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
}
