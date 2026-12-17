package com.np.process.domain.dashboard

import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.BillPayment
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancesPolicies
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.RecurringBill
import com.np.process.domain.finances.RecurringBillId
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealSlot
import com.np.process.domain.growth.AdventureFocus
import com.np.process.domain.growth.AdventureFocusId
import com.np.process.domain.growth.AdventureSection
import com.np.process.domain.growth.GrowthPolicies
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbyFocus
import com.np.process.domain.hobbies.HobbyFocusId
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.domain.movement.WeeklyZone2Progress
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.nextactions.NextActionId
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionTimeLog
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.PeopleCueRecommendation
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineCompletion
import com.np.process.domain.xp.XpActivityType
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

// State: state/dashboard.md#3-capabilities
object DashboardPolicies {
    fun buildTodayFeed(
        today: LocalDate,
        zoneId: ZoneId,
        runningSessions: List<RunningSession>,
        mealEntries: List<MealEntry>,
        journalEntries: List<JournalEntry> = emptyList(),
        writingPieces: List<WritingPiece> = emptyList(),
        completedTasksToday: List<ResponsibilityTask> = emptyList(),
        completedRoutinesToday: List<Pair<ResponsibilityRoutine, RoutineCompletion>> = emptyList(),
        financeCurrency: CurrencyOption = CurrencyOption.DEFAULT,
        financeAccountsById: Map<FinancialAccountId, FinancialAccount> = emptyMap(),
        balanceSnapshotsToday: List<BalanceSnapshot> = emptyList(),
        financeBillsById: Map<RecurringBillId, RecurringBill> = emptyMap(),
        billPaymentsToday: List<BillPayment> = emptyList(),
        peopleById: Map<PersonId, PersonRecord> = emptyMap(),
        catchUpsToday: List<CatchUpLog> = emptyList(),
        nextActionsById: Map<NextActionId, NextActionItem> = emptyMap(),
        nextActionTimeLogsToday: List<NextActionTimeLog> = emptyList(),
        nextActionsZeroMinCompletedToday: List<NextActionItem> = emptyList(),
    ): List<DashboardActivityItem> {
        val items = buildList {
            runningSessions.forEach { run ->
                add(
                    DashboardActivityItem(
                        key = "run_${run.id.value}",
                        targetScreenId = ScreenRegistry.MOVEMENT,
                        targetSectionId = ScreenRegistry.MOVEMENT_SECTION_RUNNING,
                        domainTag = "Running",
                        summary = "${formatNumber(run.distanceKm.value)} km · ${run.durationMinutes.value} min · RPE ${run.rpe.value}",
                        displayTime = null,
                        sortEpochMillis = run.updatedAtEpochMillis,
                        xpEarned = XpActivityType.RUNNING_SESSION.xp,
                    ),
                )
            }
            mealEntries.forEach { meal ->
                val sortMillis =
                    meal.time?.let { time ->
                        today.atTime(time).atZone(zoneId).toInstant().toEpochMilli()
                    } ?: meal.createdAtEpochMillis
                add(
                    DashboardActivityItem(
                        key = "meal_${meal.id.value}",
                        targetScreenId = ScreenRegistry.FOOD,
                        domainTag = "Food",
                        summary = "${meal.slot.displayName}: ${meal.foodText}",
                        displayTime = meal.time,
                        sortEpochMillis = sortMillis,
                        xpEarned = XpActivityType.MEAL_ENTRY.xp,
                    ),
                )
            }
            journalEntries.forEach { journal ->
                add(
                    DashboardActivityItem(
                        key = "journal_${journal.id.value}",
                        targetScreenId = ScreenRegistry.MIND_JOURNAL,
                        targetSectionId = ScreenRegistry.MIND_SECTION_JOURNAL,
                        domainTag = "Journal",
                        summary = journal.reflectionText,
                        displayTime = null,
                        sortEpochMillis = journal.updatedAtEpochMillis,
                        xpEarned = XpActivityType.JOURNAL_ENTRY.xp,
                    ),
                )
            }
            writingPieces.forEach { writing ->
                add(
                    DashboardActivityItem(
                        key = "writing_${writing.id.value}",
                        targetScreenId = ScreenRegistry.MIND_JOURNAL,
                        targetSectionId = ScreenRegistry.MIND_SECTION_WRITING,
                        domainTag = "Writing",
                        summary = writing.title,
                        displayTime = null,
                        sortEpochMillis = writing.updatedAtEpochMillis,
                        xpEarned = XpActivityType.WRITING_PIECE.xp,
                    ),
                )
            }
            completedTasksToday.forEach { task ->
                add(
                    DashboardActivityItem(
                        key = "resp_task_${task.id.value}",
                        targetScreenId = ScreenRegistry.RESPONSIBILITIES,
                        targetSectionId = ScreenRegistry.RESPONSIBILITIES_SECTION_TODAY,
                        domainTag = "Responsibilities",
                        summary = "${task.title} (${task.category.title})",
                        displayTime = null,
                        sortEpochMillis = task.completedAtEpochMillis ?: task.updatedAtEpochMillis,
                        xpEarned = XpActivityType.TASK_COMPLETION.xp,
                    ),
                )
            }
            completedRoutinesToday.forEach { (routine, completion) ->
                add(
                    DashboardActivityItem(
                        key = "resp_routine_${completion.id.value}",
                        targetScreenId = ScreenRegistry.RESPONSIBILITIES,
                        targetSectionId = ScreenRegistry.RESPONSIBILITIES_SECTION_TODAY,
                        domainTag = "Responsibilities",
                        summary = "${routine.title} (${routine.category.title})",
                        displayTime = null,
                        sortEpochMillis = completion.completedAtEpochMillis,
                        xpEarned = XpActivityType.ROUTINE_COMPLETION.xp,
                    ),
                )
            }
            balanceSnapshotsToday.forEach { snapshot ->
                val accountName = financeAccountsById[snapshot.accountId]?.name ?: "Account"
                val formatted = FinancesPolicies.formatMoney(snapshot.amount.value, financeCurrency)
                add(
                    DashboardActivityItem(
                        key = "fin_snapshot_${snapshot.id.value}",
                        targetScreenId = ScreenRegistry.FINANCES,
                        targetSectionId = ScreenRegistry.FINANCES_SECTION_ACCOUNTS,
                        domainTag = "Finances",
                        summary = "$accountName balance: $formatted",
                        displayTime = null,
                        sortEpochMillis = snapshot.updatedAtEpochMillis,
                        xpEarned = XpActivityType.BALANCE_SNAPSHOT.xp,
                    ),
                )
            }
            billPaymentsToday.forEach { payment ->
                val bill = financeBillsById[payment.billId]
                val billName = bill?.name ?: "Bill"
                val amountPart =
                    bill?.let { " (${FinancesPolicies.formatMoney(it.amount.value, financeCurrency)})" }.orEmpty()
                add(
                    DashboardActivityItem(
                        key = "fin_bill_${payment.id.value}",
                        targetScreenId = ScreenRegistry.FINANCES,
                        targetSectionId = ScreenRegistry.FINANCES_SECTION_BILLS,
                        domainTag = "Finances",
                        summary = "Paid $billName$amountPart",
                        displayTime = null,
                        sortEpochMillis = payment.paidAtEpochMillis,
                        xpEarned = XpActivityType.BILL_PAYMENT.xp,
                    ),
                )
            }
            catchUpsToday.forEach { catchUp ->
                val personName = peopleById[catchUp.personId]?.name ?: "Contact"
                val notePart = catchUp.notes?.let { " · $it" }.orEmpty()
                add(
                    DashboardActivityItem(
                        key = "people_catchup_${catchUp.id.value}",
                        targetScreenId = ScreenRegistry.PEOPLE,
                        targetSectionId = ScreenRegistry.PEOPLE_SECTION_CATCH_UPS,
                        domainTag = "People",
                        summary = "${catchUp.kind.title}: $personName$notePart",
                        displayTime = null,
                        sortEpochMillis = catchUp.updatedAtEpochMillis,
                        xpEarned = XpActivityType.CATCH_UP_LOG.xp,
                    ),
                )
            }
            nextActionTimeLogsToday.forEach { log ->
                val parentItem = nextActionsById[log.nextActionId]
                val targetSection =
                    if (parentItem?.isCompleted == true) {
                        ScreenRegistry.NEXT_ACTIONS_SECTION_HISTORY
                    } else {
                        ScreenRegistry.NEXT_ACTIONS_SECTION_PIPELINE
                    }
                val actionLabel = parentItem?.action ?: "Next-Action"
                add(
                    DashboardActivityItem(
                        key = "next_action_log_${log.id.value}",
                        targetScreenId = ScreenRegistry.NEXT_ACTIONS,
                        targetSectionId = targetSection,
                        domainTag = "Next-Actions",
                        summary = "$actionLabel (+${log.durationMinutes}m)",
                        displayTime = null,
                        sortEpochMillis = log.loggedAtEpochMillis,
                        xpEarned = NextActionsPolicies.xpForMinutes(log.durationMinutes),
                    ),
                )
            }
            nextActionsZeroMinCompletedToday.forEach { item ->
                add(
                    DashboardActivityItem(
                        key = "next_action_done_${item.id.value}",
                        targetScreenId = ScreenRegistry.NEXT_ACTIONS,
                        targetSectionId = ScreenRegistry.NEXT_ACTIONS_SECTION_HISTORY,
                        domainTag = "Next-Actions",
                        summary = "Done: ${item.action}",
                        displayTime = null,
                        sortEpochMillis = item.completedAtEpochMillis ?: item.updatedAtEpochMillis,
                        xpEarned = 0,
                    ),
                )
            }
        }

        return items.sortedWith(
            compareBy<DashboardActivityItem> { it.sortEpochMillis }
                .thenBy { it.key },
        )
    }

    private fun buildMovementCue(
        today: LocalDate,
        weeklyZone2Progress: WeeklyZone2Progress,
        weeklyStrengthProgress: WeeklyRhythmProgress?,
        weeklyMobilityProgress: WeeklyRhythmProgress?,
        todayRunsCount: Int,
        todayStrengthCount: Int,
        todayMobilityCount: Int,
    ): DashboardCue? {
        data class EligibleMovement(
            val section: MovementSection,
            val completed: Int,
            val target: Int,
            val unitSingular: String,
            val unitPlural: String,
        )

        fun isEligible(
            completed: Int,
            target: Int,
            todayCount: Int,
            nextOnDate: LocalDate?,
        ): Boolean =
            target > 0 &&
                completed < target &&
                todayCount == 0 &&
                !MovementQueuePolicies.isDeferredByNextOnDate(nextOnDate, today)

        val eligible =
            buildList {
                if (isEligible(
                        completed = weeklyZone2Progress.runsThisWeek,
                        target = weeklyZone2Progress.targetRunsPerWeek,
                        todayCount = todayRunsCount,
                        nextOnDate = weeklyZone2Progress.nextOnDate,
                    )
                ) {
                    add(
                        EligibleMovement(
                            section = MovementSection.RUNNING,
                            completed = weeklyZone2Progress.runsThisWeek,
                            target = weeklyZone2Progress.targetRunsPerWeek,
                            unitSingular = "run",
                            unitPlural = "runs",
                        ),
                    )
                }
                if (weeklyStrengthProgress != null &&
                    isEligible(
                        completed = weeklyStrengthProgress.completedThisWeek,
                        target = weeklyStrengthProgress.targetPerWeek,
                        todayCount = todayStrengthCount,
                        nextOnDate = weeklyStrengthProgress.nextOnDate,
                    )
                ) {
                    add(
                        EligibleMovement(
                            section = MovementSection.STRENGTH,
                            completed = weeklyStrengthProgress.completedThisWeek,
                            target = weeklyStrengthProgress.targetPerWeek,
                            unitSingular = "session",
                            unitPlural = "sessions",
                        ),
                    )
                }
                if (weeklyMobilityProgress != null &&
                    isEligible(
                        completed = weeklyMobilityProgress.completedThisWeek,
                        target = weeklyMobilityProgress.targetPerWeek,
                        todayCount = todayMobilityCount,
                        nextOnDate = weeklyMobilityProgress.nextOnDate,
                    )
                ) {
                    add(
                        EligibleMovement(
                            section = MovementSection.MOBILITY,
                            completed = weeklyMobilityProgress.completedThisWeek,
                            target = weeklyMobilityProgress.targetPerWeek,
                            unitSingular = "session",
                            unitPlural = "sessions",
                        ),
                    )
                }
            }
        if (eligible.isEmpty()) return null

        val subtitle =
            if (eligible.size == 1) {
                val single = eligible.first()
                val remaining = (single.target - single.completed).coerceAtLeast(0)
                val noun = if (remaining == 1) single.unitSingular else single.unitPlural
                "${single.section.title} · $remaining $noun remaining (${single.completed}/${single.target} this week)"
            } else {
                eligible.joinToString(" · ") { item ->
                    "${item.section.title} (${item.completed}/${item.target})"
                }
            }

        return DashboardCue(
            id = "cue_movement_today",
            title = "Movement",
            subtitle = subtitle,
            targetScreenId = ScreenRegistry.MOVEMENT,
            targetSectionId = eligible.first().section.sectionId,
        )
    }

    fun activeFoodSlotFor(time: LocalTime): MealSlot =
        when {
            time.isBefore(LocalTime.of(11, 0)) -> MealSlot.BREAKFAST
            time.isBefore(LocalTime.of(16, 0)) -> MealSlot.LUNCH
            time.isBefore(LocalTime.of(20, 0)) -> MealSlot.DINNER
            else -> MealSlot.SNACK
        }

    fun buildUpNextCues(
        today: LocalDate = LocalDate.MIN,
        nowTime: LocalTime = LocalTime.of(9, 0),
        weeklyZone2Progress: WeeklyZone2Progress,
        weeklyStrengthProgress: WeeklyRhythmProgress? = null,
        weeklyMobilityProgress: WeeklyRhythmProgress? = null,
        todayRunsCount: Int = 0,
        todayStrengthCount: Int = 0,
        todayMobilityCount: Int = 0,
        todayMeals: List<MealEntry> = emptyList(),
        todayJournalCount: Int = 0,
        hobbySections: List<HobbySection> = emptyList(),
        hobbyFocuses: List<HobbyFocus> = emptyList(),
        completedHobbyFocusIdsToday: Set<HobbyFocusId> = emptySet(),
        remainingResponsibilitiesCount: Int = 0,
        dueSoonUnpaidBillsCount: Int = 0,
        adventureSections: List<AdventureSection> = emptyList(),
        adventureFocuses: List<AdventureFocus> = emptyList(),
        completedAdventureFocusIdsToday: Set<AdventureFocusId> = emptySet(),
        peopleCueRecommendation: PeopleCueRecommendation? = null,
        activeNextActions: List<NextActionItem> = emptyList(),
    ): List<DashboardCue> =
        buildList {
            if (activeNextActions.isNotEmpty()) {
                val sortedQueue = NextActionsPolicies.sortActiveQueue(activeNextActions)
                val head = sortedQueue.first()
                val subtitle =
                    if (sortedQueue.size == 1) {
                        "#1: ${head.action} (${head.estimate.label})"
                    } else {
                        "#1: ${head.action} (${head.estimate.label} · ${sortedQueue.size} in queue)"
                    }
                add(
                    DashboardCue(
                        id = "cue_next_actions_today",
                        title = "Next-Actions",
                        subtitle = subtitle,
                        targetScreenId = ScreenRegistry.NEXT_ACTIONS,
                        targetSectionId = ScreenRegistry.NEXT_ACTIONS_SECTION_PIPELINE,
                    ),
                )
            }
            buildMovementCue(
                today = today,
                weeklyZone2Progress = weeklyZone2Progress,
                weeklyStrengthProgress = weeklyStrengthProgress,
                weeklyMobilityProgress = weeklyMobilityProgress,
                todayRunsCount = todayRunsCount,
                todayStrengthCount = todayStrengthCount,
                todayMobilityCount = todayMobilityCount,
            )?.let(::add)
            if (remainingResponsibilitiesCount > 0) {
                val noun = if (remainingResponsibilitiesCount == 1) "item" else "items"
                add(
                    DashboardCue(
                        id = "cue_responsibilities_today",
                        title = "Responsibilities",
                        subtitle = "$remainingResponsibilitiesCount $noun remaining today",
                        targetScreenId = ScreenRegistry.RESPONSIBILITIES,
                        targetSectionId = ScreenRegistry.RESPONSIBILITIES_SECTION_TODAY,
                    ),
                )
            }
            if (dueSoonUnpaidBillsCount > 0) {
                val noun = if (dueSoonUnpaidBillsCount == 1) "bill" else "bills"
                add(
                    DashboardCue(
                        id = "cue_finances_bills",
                        title = "Finances",
                        subtitle = "$dueSoonUnpaidBillsCount unpaid $noun due soon",
                        targetScreenId = ScreenRegistry.FINANCES,
                        targetSectionId = ScreenRegistry.FINANCES_SECTION_BILLS,
                    ),
                )
            }
            if (today != LocalDate.MIN) {
                val dueAdventures =
                    GrowthPolicies.dueSectionsToday(
                        sections = adventureSections,
                        focuses = adventureFocuses,
                        completedFocusIdsToday = completedAdventureFocusIdsToday,
                        today = today,
                    )
                if (dueAdventures.isNotEmpty()) {
                    val firstDue = dueAdventures.first()
                    add(
                        DashboardCue(
                            id = "cue_growth_today",
                            title = "Growth",
                            subtitle = dueAdventures.joinToString(", ") { it.name },
                            targetScreenId = ScreenRegistry.GROWTH,
                            targetSectionId = firstDue.sectionId,
                        ),
                    )
                }
            }
            if (peopleCueRecommendation != null) {
                add(
                    DashboardCue(
                        id = "cue_people_today",
                        title = "People",
                        subtitle = peopleCueRecommendation.subtitle,
                        targetScreenId = ScreenRegistry.PEOPLE,
                        targetSectionId = peopleCueRecommendation.targetSectionId,
                    ),
                )
            }
            val activeFoodSlot = activeFoodSlotFor(nowTime)
            if (todayMeals.none { it.slot == activeFoodSlot }) {
                add(
                    DashboardCue(
                        id = "cue_food_today",
                        title = "Food",
                        subtitle = "${activeFoodSlot.displayName} not logged today yet",
                        targetScreenId = ScreenRegistry.FOOD,
                    ),
                )
            }
            if (todayJournalCount == 0) {
                add(
                    DashboardCue(
                        id = "cue_mind_journal_today",
                        title = "Mind & Journal",
                        subtitle = "No reflection logged today yet",
                        targetScreenId = ScreenRegistry.MIND_JOURNAL,
                        targetSectionId = ScreenRegistry.MIND_SECTION_JOURNAL,
                    ),
                )
            }
            if (today != LocalDate.MIN) {
                val dueHobbies =
                    HobbiesPolicies.dueSectionsToday(
                        sections = hobbySections,
                        focuses = hobbyFocuses,
                        completedFocusIdsToday = completedHobbyFocusIdsToday,
                        today = today,
                    )
                if (dueHobbies.isNotEmpty()) {
                    val firstDue = dueHobbies.first()
                    add(
                        DashboardCue(
                            id = "cue_hobbies_today",
                            title = "Hobbies",
                            subtitle = dueHobbies.joinToString(", ") { it.name },
                            targetScreenId = ScreenRegistry.HOBBIES,
                            targetSectionId = firstDue.sectionId,
                        ),
                    )
                }
            }
        }

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
}
