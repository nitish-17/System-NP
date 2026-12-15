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
import com.np.process.domain.growth.CertTalkItem
import com.np.process.domain.growth.GrowthCueRecommendation
import com.np.process.domain.growth.StudySession
import com.np.process.domain.growth.Venture
import com.np.process.domain.growth.VentureId
import com.np.process.domain.growth.VentureUpdate
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.movement.MobilitySession
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementWorkoutItem
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.StrengthSession
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.domain.movement.WeeklyZone2Progress
import com.np.process.domain.navigation.ScreenRegistry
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
        strengthSessions: List<StrengthSession>,
        mobilitySessions: List<MobilitySession>,
        mealEntries: List<MealEntry>,
        weightSnapshots: List<WeightSnapshot>,
        eyesightSnapshots: List<EyesightSnapshot>,
        journalEntries: List<JournalEntry> = emptyList(),
        writingPieces: List<WritingPiece> = emptyList(),
        hobbySectionsById: Map<HobbyId, HobbySection> = emptyMap(),
        hobbyPractices: List<HobbyPracticeSession> = emptyList(),
        completedTasksToday: List<ResponsibilityTask> = emptyList(),
        completedRoutinesToday: List<Pair<ResponsibilityRoutine, RoutineCompletion>> = emptyList(),
        financeCurrency: CurrencyOption = CurrencyOption.DEFAULT,
        financeAccountsById: Map<FinancialAccountId, FinancialAccount> = emptyMap(),
        balanceSnapshotsToday: List<BalanceSnapshot> = emptyList(),
        financeBillsById: Map<RecurringBillId, RecurringBill> = emptyMap(),
        billPaymentsToday: List<BillPayment> = emptyList(),
        studySessionsToday: List<StudySession> = emptyList(),
        venturesById: Map<VentureId, Venture> = emptyMap(),
        ventureUpdatesToday: List<VentureUpdate> = emptyList(),
        certTalksCompletedToday: List<CertTalkItem> = emptyList(),
        peopleById: Map<PersonId, PersonRecord> = emptyMap(),
        catchUpsToday: List<CatchUpLog> = emptyList(),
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
            strengthSessions.forEach { strength ->
                val rpePart = strength.rpe?.let { " · RPE ${it.value}" }.orEmpty()
                add(
                    DashboardActivityItem(
                        key = "strength_${strength.id.value}",
                        targetScreenId = ScreenRegistry.MOVEMENT,
                        targetSectionId = ScreenRegistry.MOVEMENT_SECTION_STRENGTH,
                        domainTag = "Strength",
                        summary = "${strength.routineLabel}$rpePart",
                        displayTime = null,
                        sortEpochMillis = strength.updatedAtEpochMillis,
                        xpEarned = XpActivityType.STRENGTH_SESSION.xp,
                    ),
                )
            }
            mobilitySessions.forEach { mobility ->
                val durPart = mobility.durationMinutes?.let { " · ${it.value} min" }.orEmpty()
                add(
                    DashboardActivityItem(
                        key = "mobility_${mobility.id.value}",
                        targetScreenId = ScreenRegistry.MOVEMENT,
                        targetSectionId = ScreenRegistry.MOVEMENT_SECTION_MOBILITY,
                        domainTag = "Mobility",
                        summary = "${mobility.activityType}$durPart",
                        displayTime = null,
                        sortEpochMillis = mobility.updatedAtEpochMillis,
                        xpEarned = XpActivityType.MOBILITY_SESSION.xp,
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
            weightSnapshots.forEach { weight ->
                add(
                    DashboardActivityItem(
                        key = "weight_${weight.id.value}",
                        targetScreenId = ScreenRegistry.ME,
                        domainTag = "Weight",
                        summary = "${formatNumber(weight.weightKg.value)} kg",
                        displayTime = null,
                        sortEpochMillis = weight.updatedAtEpochMillis,
                        xpEarned = XpActivityType.WEIGHT_SNAPSHOT.xp,
                    ),
                )
            }
            eyesightSnapshots.forEach { eyesight ->
                add(
                    DashboardActivityItem(
                        key = "eyesight_${eyesight.id.value}",
                        targetScreenId = ScreenRegistry.ME,
                        domainTag = "Eyesight",
                        summary = eyesight.note ?: "Prescription snapshot",
                        displayTime = null,
                        sortEpochMillis = eyesight.updatedAtEpochMillis,
                        xpEarned = XpActivityType.EYESIGHT_SNAPSHOT.xp,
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
            hobbyPractices.forEach { practice ->
                val section = hobbySectionsById[practice.hobbyId]
                val hobbyName = section?.name ?: "Hobby"
                val sectionId = section?.sectionId ?: HobbySection.sectionIdFor(practice.hobbyId)
                val summary =
                    listOfNotNull(
                        practice.lessonTitle,
                        practice.durationMinutes?.let { "${it.value} min" },
                        practice.notes,
                    ).joinToString(" · ").ifEmpty { "$hobbyName practice" }
                add(
                    DashboardActivityItem(
                        key = "hobby_${practice.id.value}",
                        targetScreenId = ScreenRegistry.HOBBIES,
                        targetSectionId = sectionId,
                        domainTag = hobbyName,
                        summary = summary,
                        displayTime = null,
                        sortEpochMillis = practice.updatedAtEpochMillis,
                        xpEarned = XpActivityType.HOBBY_PRACTICE.xp,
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
            studySessionsToday.forEach { session ->
                val summary =
                    listOfNotNull(
                        session.topicTitle,
                        session.durationMinutes?.let { "${it.value} min" },
                        session.notes,
                    ).joinToString(" · ").ifEmpty { "Study session" }
                add(
                    DashboardActivityItem(
                        key = "growth_study_${session.id.value}",
                        targetScreenId = ScreenRegistry.GROWTH,
                        targetSectionId = ScreenRegistry.GROWTH_SECTION_UPSKILLING,
                        domainTag = "Growth",
                        summary = summary,
                        displayTime = null,
                        sortEpochMillis = session.updatedAtEpochMillis,
                        xpEarned = XpActivityType.STUDY_SESSION.xp,
                    ),
                )
            }
            ventureUpdatesToday.forEach { update ->
                val ventureName = venturesById[update.ventureId]?.title
                val summary =
                    listOfNotNull(ventureName, update.summary).joinToString(": ")
                add(
                    DashboardActivityItem(
                        key = "growth_venture_${update.id.value}",
                        targetScreenId = ScreenRegistry.GROWTH,
                        targetSectionId = ScreenRegistry.GROWTH_SECTION_VENTURES,
                        domainTag = "Growth",
                        summary = summary,
                        displayTime = null,
                        sortEpochMillis = update.updatedAtEpochMillis,
                        xpEarned = XpActivityType.VENTURE_UPDATE.xp,
                    ),
                )
            }
            certTalksCompletedToday.forEach { item ->
                add(
                    DashboardActivityItem(
                        key = "growth_cert_${item.id.value}",
                        targetScreenId = ScreenRegistry.GROWTH,
                        targetSectionId = ScreenRegistry.GROWTH_SECTION_CERTS_TALKS,
                        domainTag = "Growth",
                        summary = "Completed ${item.kind.title}: ${item.title}",
                        displayTime = null,
                        sortEpochMillis = item.completedAtEpochMillis ?: item.updatedAtEpochMillis,
                        xpEarned = XpActivityType.CERT_TALK_COMPLETED.xp,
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
        pendingMovementWorkouts: List<MovementWorkoutItem>,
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
                val nextWorkout =
                    if (single.section != MovementSection.RUNNING) {
                        MovementQueuePolicies.currentWorkoutFor(pendingMovementWorkouts, single.section)
                    } else {
                        null
                    }
                if (nextWorkout != null) {
                    "${single.section.title} · Next: ${nextWorkout.title} (${single.completed}/${single.target} this week)"
                } else {
                    val remaining = (single.target - single.completed).coerceAtLeast(0)
                    val noun = if (remaining == 1) single.unitSingular else single.unitPlural
                    "${single.section.title} · $remaining $noun remaining (${single.completed}/${single.target} this week)"
                }
            } else {
                eligible.joinToString(" · ") { item ->
                    val nextWorkout =
                        if (item.section != MovementSection.RUNNING) {
                            MovementQueuePolicies.currentWorkoutFor(pendingMovementWorkouts, item.section)
                        } else {
                            null
                        }
                    if (nextWorkout != null) {
                        "${item.section.title}: ${nextWorkout.title} (${item.completed}/${item.target})"
                    } else {
                        "${item.section.title} (${item.completed}/${item.target})"
                    }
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
        pendingMovementWorkouts: List<MovementWorkoutItem> = emptyList(),
        todayMeals: List<MealEntry> = emptyList(),
        todayJournalCount: Int = 0,
        hasWeightSnapshot: Boolean,
        hobbySections: List<HobbySection> = emptyList(),
        todayHobbyPractices: List<HobbyPracticeSession> = emptyList(),
        pendingHobbyLessons: List<HobbyLesson> = emptyList(),
        remainingResponsibilitiesCount: Int = 0,
        dueSoonUnpaidBillsCount: Int = 0,
        growthCueRecommendation: GrowthCueRecommendation? = null,
        peopleCueRecommendation: PeopleCueRecommendation? = null,
    ): List<DashboardCue> =
        buildList {
            buildMovementCue(
                today = today,
                weeklyZone2Progress = weeklyZone2Progress,
                weeklyStrengthProgress = weeklyStrengthProgress,
                weeklyMobilityProgress = weeklyMobilityProgress,
                todayRunsCount = todayRunsCount,
                todayStrengthCount = todayStrengthCount,
                todayMobilityCount = todayMobilityCount,
                pendingMovementWorkouts = pendingMovementWorkouts,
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
            if (growthCueRecommendation != null) {
                add(
                    DashboardCue(
                        id = "cue_growth_today",
                        title = "Growth",
                        subtitle = growthCueRecommendation.subtitle,
                        targetScreenId = ScreenRegistry.GROWTH,
                        targetSectionId = growthCueRecommendation.targetSectionId,
                    ),
                )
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
                val dueHobbies = HobbiesPolicies.dueSectionsToday(hobbySections, todayHobbyPractices, today)
                if (dueHobbies.isNotEmpty()) {
                    val firstDue = dueHobbies.first()
                    val subtitle =
                        if (dueHobbies.size == 1) {
                            val nextLesson = HobbiesPolicies.currentLessonFor(pendingHobbyLessons, firstDue.id)
                            if (nextLesson != null) {
                                "${firstDue.name} · Next: ${nextLesson.title}"
                            } else {
                                "${firstDue.name} scheduled today"
                            }
                        } else {
                            "Due today: ${dueHobbies.joinToString(", ") { it.name }}"
                        }
                    add(
                        DashboardCue(
                            id = "cue_hobbies_today",
                            title = "Hobbies",
                            subtitle = subtitle,
                            targetScreenId = ScreenRegistry.HOBBIES,
                            targetSectionId = firstDue.sectionId,
                        ),
                    )
                }
            }
            if (!hasWeightSnapshot) {
                add(
                    DashboardCue(
                        id = "cue_me_weight",
                        title = "Me",
                        subtitle = "Log your first weight snapshot",
                        targetScreenId = ScreenRegistry.ME,
                    ),
                )
            }
        }

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
}
