package com.np.process.domain.dashboard

import java.time.LocalDate
import java.time.ZoneId

// State: state/dashboard.md#3-capabilities
object DashboardHistoryPolicies {
    const val HISTORY_CHUNK_DAYS: Long = 7L

    fun historyWindowBounds(
        today: LocalDate,
        chunkCount: Int,
    ): Pair<LocalDate, LocalDate> {
        val clampedChunks = chunkCount.coerceAtLeast(1)
        val startDate = today.minusDays(clampedChunks * HISTORY_CHUNK_DAYS - 1L)
        return startDate to today
    }

    fun buildHistoryPage(
        today: LocalDate,
        chunkCount: Int,
        zoneId: ZoneId,
        filter: DashboardHistoryDomainFilter,
        data: DashboardHistoryData,
        hasEarlierEntries: Boolean,
    ): DashboardHistoryPage {
        val (windowStart, windowEnd) = historyWindowBounds(today, chunkCount)

        val runningByDate = data.runningSessions.groupBy { it.date }
        val strengthByDate = data.strengthSessions.groupBy { it.date }
        val mobilityByDate = data.mobilitySessions.groupBy { it.date }
        val mealsByDate = data.mealEntries.groupBy { it.date }
        val weightsByDate = data.weightSnapshots.groupBy { it.date }
        val eyesightsByDate = data.eyesightSnapshots.groupBy { it.date }
        val journalByDate = data.journalEntries.groupBy { it.date }
        val writingByDate = data.writingPieces.groupBy { it.date }
        val hobbiesByDate = data.hobbyPractices.groupBy { it.date }
        val tasksByDate = data.completedTasks.mapNotNull { task -> task.completedOnDate?.let { it to task } }.groupBy({ it.first }, { it.second })
        val routinesByDate =
            data.routineCompletions
                .mapNotNull { completion ->
                    data.routinesById[completion.routineId]?.let { routine -> completion.date to (routine to completion) }
                }.groupBy({ it.first }, { it.second })
        val balancesByDate = data.balanceSnapshots.groupBy { it.date }
        val paymentsByDate = data.billPayments.groupBy { it.paidDate }
        val studyByDate = data.studySessions.groupBy { it.date }
        val ventureByDate = data.ventureUpdates.groupBy { it.date }
        val certsByDate = data.certTalksCompleted.mapNotNull { item -> item.completedOnDate?.let { it to item } }.groupBy({ it.first }, { it.second })
        val catchUpsByDate = data.catchUps.groupBy { it.date }

        val distinctDates =
            buildSet {
                addAll(runningByDate.keys)
                addAll(strengthByDate.keys)
                addAll(mobilityByDate.keys)
                addAll(mealsByDate.keys)
                addAll(weightsByDate.keys)
                addAll(eyesightsByDate.keys)
                addAll(journalByDate.keys)
                addAll(writingByDate.keys)
                addAll(hobbiesByDate.keys)
                addAll(tasksByDate.keys)
                addAll(routinesByDate.keys)
                addAll(balancesByDate.keys)
                addAll(paymentsByDate.keys)
                addAll(studyByDate.keys)
                addAll(ventureByDate.keys)
                addAll(certsByDate.keys)
                addAll(catchUpsByDate.keys)
            }.filter { date -> !date.isBefore(windowStart) && !date.isAfter(windowEnd) }
                .sortedDescending()

        val days =
            distinctDates.mapNotNull { date ->
                val dayItems =
                    DashboardPolicies.buildTodayFeed(
                        today = date,
                        zoneId = zoneId,
                        runningSessions = runningByDate[date].orEmpty(),
                        strengthSessions = strengthByDate[date].orEmpty(),
                        mobilitySessions = mobilityByDate[date].orEmpty(),
                        mealEntries = mealsByDate[date].orEmpty(),
                        weightSnapshots = weightsByDate[date].orEmpty(),
                        eyesightSnapshots = eyesightsByDate[date].orEmpty(),
                        journalEntries = journalByDate[date].orEmpty(),
                        writingPieces = writingByDate[date].orEmpty(),
                        hobbySectionsById = data.hobbySectionsById,
                        hobbyPractices = hobbiesByDate[date].orEmpty(),
                        completedTasksToday = tasksByDate[date].orEmpty(),
                        completedRoutinesToday = routinesByDate[date].orEmpty(),
                        financeCurrency = data.financeCurrency,
                        financeAccountsById = data.financeAccountsById,
                        balanceSnapshotsToday = balancesByDate[date].orEmpty(),
                        financeBillsById = data.financeBillsById,
                        billPaymentsToday = paymentsByDate[date].orEmpty(),
                        studySessionsToday = studyByDate[date].orEmpty(),
                        venturesById = data.venturesById,
                        ventureUpdatesToday = ventureByDate[date].orEmpty(),
                        certTalksCompletedToday = certsByDate[date].orEmpty(),
                        peopleById = data.peopleById,
                        catchUpsToday = catchUpsByDate[date].orEmpty(),
                    )
                val filteredItems =
                    filter.targetScreenId?.let { target ->
                        dayItems.filter { it.targetScreenId == target }
                    } ?: dayItems
                if (filteredItems.isEmpty()) null else DashboardHistoryDay(date = date, items = filteredItems)
            }

        return DashboardHistoryPage(
            days = days,
            windowStartDate = windowStart,
            windowEndDate = windowEnd,
            hasEarlierEntries = hasEarlierEntries,
        )
    }
}
