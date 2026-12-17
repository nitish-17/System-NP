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
        val mealsByDate = data.mealEntries.groupBy { it.date }
        val journalByDate = data.journalEntries.groupBy { it.date }
        val writingByDate = data.writingPieces.groupBy { it.date }
        val tasksByDate = data.completedTasks.mapNotNull { task -> task.completedOnDate?.let { it to task } }.groupBy({ it.first }, { it.second })
        val routinesByDate =
            data.routineCompletions
                .mapNotNull { completion ->
                    data.routinesById[completion.routineId]?.let { routine -> completion.date to (routine to completion) }
                }.groupBy({ it.first }, { it.second })
        val balancesByDate = data.balanceSnapshots.groupBy { it.date }
        val paymentsByDate = data.billPayments.groupBy { it.paidDate }
        val catchUpsByDate = data.catchUps.groupBy { it.date }
        val nextActionLogsByDate = data.nextActionTimeLogs.groupBy { it.loggedDate }
        val nextActionsDoneByDate =
            data.nextActionsZeroMinCompleted
                .mapNotNull { item -> item.completedDate?.let { it to item } }
                .groupBy({ it.first }, { it.second })

        val distinctDates =
            buildSet {
                addAll(runningByDate.keys)
                addAll(mealsByDate.keys)
                addAll(journalByDate.keys)
                addAll(writingByDate.keys)
                addAll(tasksByDate.keys)
                addAll(routinesByDate.keys)
                addAll(balancesByDate.keys)
                addAll(paymentsByDate.keys)
                addAll(catchUpsByDate.keys)
                addAll(nextActionLogsByDate.keys)
                addAll(nextActionsDoneByDate.keys)
            }.filter { date -> !date.isBefore(windowStart) && !date.isAfter(windowEnd) }
                .sortedDescending()

        val days =
            distinctDates.mapNotNull { date ->
                val logsOnDate = nextActionLogsByDate[date].orEmpty()
                val loggedNextActionIdsOnDate = logsOnDate.mapTo(HashSet()) { it.nextActionId }
                val zeroMinDoneOnDate =
                    nextActionsDoneByDate[date].orEmpty().filter { it.id !in loggedNextActionIdsOnDate }
                val dayItems =
                    DashboardPolicies.buildTodayFeed(
                        today = date,
                        zoneId = zoneId,
                        runningSessions = runningByDate[date].orEmpty(),
                        mealEntries = mealsByDate[date].orEmpty(),
                        journalEntries = journalByDate[date].orEmpty(),
                        writingPieces = writingByDate[date].orEmpty(),
                        completedTasksToday = tasksByDate[date].orEmpty(),
                        completedRoutinesToday = routinesByDate[date].orEmpty(),
                        financeCurrency = data.financeCurrency,
                        financeAccountsById = data.financeAccountsById,
                        balanceSnapshotsToday = balancesByDate[date].orEmpty(),
                        financeBillsById = data.financeBillsById,
                        billPaymentsToday = paymentsByDate[date].orEmpty(),
                        peopleById = data.peopleById,
                        catchUpsToday = catchUpsByDate[date].orEmpty(),
                        nextActionsById = data.nextActionsById,
                        nextActionTimeLogsToday = logsOnDate,
                        nextActionsZeroMinCompletedToday = zeroMinDoneOnDate,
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
