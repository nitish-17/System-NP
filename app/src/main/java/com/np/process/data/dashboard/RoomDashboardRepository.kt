package com.np.process.data.dashboard

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.np.process.data.finances.FinancesDao
import com.np.process.data.finances.FinancesPreferences
import com.np.process.data.finances.toDomain
import com.np.process.data.food.FoodDao
import com.np.process.data.food.toDomain
import com.np.process.data.growth.GrowthDao
import com.np.process.data.growth.toDomain
import com.np.process.data.hobbies.HobbiesDao
import com.np.process.data.hobbies.toDomain
import com.np.process.data.mind.MindDao
import com.np.process.data.mind.toDomain
import com.np.process.data.movement.MovementDao
import com.np.process.data.movement.MovementPreferences
import com.np.process.data.movement.toDomain
import com.np.process.data.nextactions.NextActionsDao
import com.np.process.data.people.PeopleDao
import com.np.process.data.people.toDomain
import com.np.process.data.responsibilities.ResponsibilitiesDao
import com.np.process.data.responsibilities.toDomain
import com.np.process.data.settings.DataStoreSettingsRepository
import com.np.process.domain.TimeProvider
import com.np.process.domain.dashboard.DashboardHistoryDomainFilter
import com.np.process.domain.dashboard.DashboardHistoryLoadState
import com.np.process.domain.dashboard.DashboardLoadState
import com.np.process.domain.dashboard.DashboardPolicies
import com.np.process.domain.dashboard.DashboardRepository
import com.np.process.domain.dashboard.DashboardSummary
import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.BillPayment
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancesPolicies
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.RecurringBill
import com.np.process.domain.finances.RecurringBillId
import com.np.process.domain.food.MealEntry
import com.np.process.domain.growth.AdventureFocus
import com.np.process.domain.growth.AdventureFocusId
import com.np.process.domain.growth.AdventureSection
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbyFocus
import com.np.process.domain.hobbies.HobbyFocusId
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.domain.movement.WeeklyZone2Progress
import com.np.process.domain.nextactions.NextActionId
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionTimeLog
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.PeopleCueRecommendation
import com.np.process.domain.people.PeoplePolicies
import com.np.process.domain.people.PeopleSummary
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.ResponsibilitiesSummary
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineCompletion
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.ProfilePolicies
import com.np.process.domain.xp.XpPolicies
import com.np.process.domain.xp.XpRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

// State: state/dashboard.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomDashboardRepository(
    private val xpRepository: XpRepository,
    private val foodDao: FoodDao,
    private val movementDao: MovementDao,
    private val mindDao: MindDao,
    private val hobbiesDao: HobbiesDao,
    private val responsibilitiesDao: ResponsibilitiesDao,
    private val financesDao: FinancesDao,
    private val growthDao: GrowthDao,
    private val peopleDao: PeopleDao,
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
    private val nextActionsDao: NextActionsDao? = null,
) : DashboardRepository {
    private val timeProvider = TimeProvider(clock)
    private val retryTrigger = MutableStateFlow(0)
    private val historyRetryTrigger = MutableStateFlow(0)
    private val historySource =
        DashboardHistorySource(
            foodDao = foodDao,
            movementDao = movementDao,
            mindDao = mindDao,
            responsibilitiesDao = responsibilitiesDao,
            financesDao = financesDao,
            peopleDao = peopleDao,
            dataStore = dataStore,
            nextActionsDao = nextActionsDao,
        )

    override val dashboardState: Flow<DashboardLoadState> =
        combine(retryTrigger, timeProvider.observeCurrentDate()) { _, today ->
            today
        }.flatMapLatest { today ->
            val todayEpochDay = today.toEpochDay()
            val (weekStart, weekEnd) = MovementPolicies.weekBoundsMondayToSunday(today)

            val todayMovementFlow =
                movementDao
                    .observeRunningSessionsForDate(todayEpochDay)
                    .map { runs -> runs.map { it.toDomain() } }

            val todayFoodAndProfileFlow =
                combine(
                    foodDao.observeMealsForDate(todayEpochDay),
                    dataStore.data.map(DataStoreSettingsRepository::readProfileBaseline),
                ) { meals, baseline ->
                    FoodAndProfileSnapshot(
                        meals = meals.map { it.toDomain() },
                        baseline = baseline,
                    )
                }

            val todayMindAndHobbiesFlow =
                combine(
                    mindDao.observeJournalForDate(todayEpochDay),
                    mindDao.observeWritingForDate(todayEpochDay),
                    hobbiesDao.observeSections(),
                    hobbiesDao.observeFocuses(),
                ) { journal, writing, sectionEntities, focusEntities ->
                    MindAndHobbiesSnapshot(
                        journals = journal.map { it.toDomain() },
                        writings = writing.map { it.toDomain() },
                        hobbySections = sectionEntities.map { it.toDomain() },
                        hobbyFocuses = focusEntities.map { it.toDomain() },
                    )
                }

            val completedMovementWeekFlow =
                nextActionsDao?.observeCompletedEntitiesInRange(weekStart.toEpochDay(), weekEnd.toEpochDay())
                    ?: flowOf(emptyList())

            val movementWeeklyFlow =
                combine(
                    movementDao.observeRunCountInRange(weekStart.toEpochDay(), weekEnd.toEpochDay()),
                    movementDao.observeFocuses(),
                    completedMovementWeekFlow,
                    MovementPreferences.observeSettings(dataStore),
                ) { runsThisWeek, focusEntities, completedInWeek, settings ->
                    val focusSectionById = focusEntities.associate { it.id to it.sectionName }
                    fun completedDatesFor(section: MovementSection): List<LocalDate> =
                        completedInWeek
                            .filter {
                                it.parentTypeName == NextActionParentType.MOVEMENT_FOCUS.name &&
                                    focusSectionById[it.parentId] == section.name
                            }
                            .mapNotNull { it.completedDateEpochDay?.let(LocalDate::ofEpochDay) }
                    val strengthDates = completedDatesFor(MovementSection.STRENGTH)
                    val mobilityDates = completedDatesFor(MovementSection.MOBILITY)
                    MovementWeeklySnapshot(
                        weeklyZone2Progress =
                            WeeklyZone2Progress(
                                runsThisWeek = runsThisWeek,
                                targetRunsPerWeek = MovementPolicies.clampWeeklyTarget(settings.runTarget),
                                weekStart = weekStart,
                                weekEnd = weekEnd,
                                nextOnDate = MovementQueuePolicies.activeNextOnDate(settings.runningNextOnDate, today),
                            ),
                        weeklyStrengthProgress =
                            MovementQueuePolicies.computeWeeklyRhythmProgress(
                                sessionDates = strengthDates,
                                today = today,
                                targetPerWeek = settings.strengthTarget,
                                nextOnDate = settings.strengthNextOnDate,
                            ),
                        weeklyMobilityProgress =
                            MovementQueuePolicies.computeWeeklyRhythmProgress(
                                sessionDates = mobilityDates,
                                today = today,
                                targetPerWeek = settings.mobilityTarget,
                                nextOnDate = settings.mobilityNextOnDate,
                            ),
                        hasStrengthToday = strengthDates.any { it == today },
                        hasMobilityToday = mobilityDates.any { it == today },
                    )
                }

            val weeklyAndResponsibilitiesFlow =
                combine(
                    movementWeeklyFlow,
                    responsibilitiesDao.observeTasks(),
                    responsibilitiesDao.observeRoutines(),
                    responsibilitiesDao.observeCompletions(),
                ) { movementWeekly, taskEntities, routineEntities, completionEntities ->
                    val summary =
                        ResponsibilitiesSummary(
                            tasks = taskEntities.map { it.toDomain() },
                            routines = routineEntities.map { it.toDomain() },
                            routineCompletions = completionEntities.map { it.toDomain() },
                        )
                    WeeklyAndResponsibilitiesSnapshot(
                        movementWeekly = movementWeekly,
                        completedTasksToday = ResponsibilitiesPolicies.todayCompletedTasks(summary.tasks, today),
                        completedRoutinesToday =
                            ResponsibilitiesPolicies.todayCompletedRoutines(
                                summary.routines,
                                summary.routineCompletions,
                                today,
                            ),
                        remainingResponsibilitiesCount =
                            ResponsibilitiesPolicies.remainingTodayCount(summary, today),
                    )
                }

            val financesFlow =
                combine(
                    FinancesPreferences.observeSettings(dataStore),
                    financesDao.observeAccounts(),
                    financesDao.observeSnapshots(),
                    financesDao.observeBills(),
                    financesDao.observePayments(),
                ) { settings, accountEntities, snapshotEntities, billEntities, paymentEntities ->
                    val accounts = accountEntities.map { it.toDomain() }
                    val snapshots = snapshotEntities.map { it.toDomain() }
                    val bills = billEntities.map { it.toDomain() }
                    val payments = paymentEntities.map { it.toDomain() }
                    FinancesTodaySnapshot(
                        currency = settings.currency,
                        accountsById = accounts.associateBy { it.id },
                        snapshotsToday = snapshots.filter { it.date == today },
                        billsById = bills.associateBy { it.id },
                        paymentsToday = payments.filter { it.paidDate == today },
                        dueSoonUnpaidBillsCount = FinancesPolicies.unpaidDueSoonBills(bills, payments, today).size,
                    )
                }

            val growthFlow =
                combine(
                    growthDao.observeSections(),
                    growthDao.observeFocuses(),
                ) { sectionEntities, focusEntities ->
                    GrowthTodaySnapshot(
                        adventureSections = sectionEntities.map { it.toDomain() },
                        adventureFocuses = focusEntities.map { it.toDomain() },
                    )
                }

            val peopleFlow =
                combine(
                    peopleDao.observePeople(),
                    peopleDao.observeCatchUps(),
                    peopleDao.observeOccasions(),
                ) { peopleEntities, catchUpEntities, occasionEntities ->
                    val summary =
                        PeopleSummary(
                            people = peopleEntities.map { it.toDomain() },
                            catchUps = catchUpEntities.map { it.toDomain() },
                            occasions = occasionEntities.map { it.toDomain() },
                        )
                    PeopleTodaySnapshot(
                        peopleById = summary.people.associateBy { it.id },
                        catchUpsToday = summary.catchUps.filter { it.date == today },
                        cueRecommendation = PeoplePolicies.peopleCueRecommendation(summary, today),
                    )
                }

            val nextActionsFlow =
                if (nextActionsDao == null) {
                    kotlinx.coroutines.flow.flowOf(NextActionsTodaySnapshot())
                } else {
                    combine(
                        nextActionsDao.observeActiveQueue(),
                        nextActionsDao.observeAllEntities(),
                        nextActionsDao.observeTimeLogsForDate(todayEpochDay),
                        nextActionsDao.observeCompletedEntitiesForDate(todayEpochDay),
                    ) { activeQueue, allEntities, logsToday, completedToday ->
                        val itemsById = allEntities.map { it.toDomain() }.associateBy { it.id }
                        val domainLogs = logsToday.map { it.toDomain() }
                        val loggedIdsToday = domainLogs.mapTo(HashSet()) { it.nextActionId }
                        val zeroMinDone =
                            completedToday
                                .map { it.toDomain() }
                                .filter { it.id !in loggedIdsToday }
                        val completedHobbyFocusIds =
                            completedToday
                                .filter { it.parentTypeName == NextActionParentType.HOBBY_FOCUS.name }
                                .mapNotNull { it.parentId?.let(::HobbyFocusId) }
                                .toSet()
                        val completedAdventureFocusIds =
                            completedToday
                                .filter { it.parentTypeName == NextActionParentType.ADVENTURE_FOCUS.name }
                                .mapNotNull { it.parentId?.let(::AdventureFocusId) }
                                .toSet()
                        NextActionsTodaySnapshot(
                            activeQueue = activeQueue.map { it.toDomain() },
                            itemsById = itemsById,
                            timeLogsToday = domainLogs,
                            zeroMinCompletedToday = zeroMinDone,
                            completedHobbyFocusIdsToday = completedHobbyFocusIds,
                            completedAdventureFocusIdsToday = completedAdventureFocusIds,
                        )
                    }
                }

            val weeklyRespAndPeopleFlow =
                combine(weeklyAndResponsibilitiesFlow, peopleFlow, nextActionsFlow) { weeklyAndResp, peopleToday, nextActionsToday ->
                    Triple(weeklyAndResp, peopleToday, nextActionsToday)
                }

            val movementAndFinancesAndGrowthFlow =
                combine(todayMovementFlow, financesFlow, growthFlow) { movementToday, financesToday, growthToday ->
                    Triple(movementToday, financesToday, growthToday)
                }

            combine(
                xpRepository.totalXpFlow,
                movementAndFinancesAndGrowthFlow,
                todayFoodAndProfileFlow,
                todayMindAndHobbiesFlow,
                weeklyRespAndPeopleFlow,
            ) { totalXp, (movementToday, financesToday, growthToday), foodAndProfileToday, mindHobbies, (weeklyAndResp, peopleToday, nextActionsToday) ->
                val feed =
                    DashboardPolicies.buildTodayFeed(
                        today = today,
                        zoneId = clock.zone,
                        runningSessions = movementToday,
                        mealEntries = foodAndProfileToday.meals,
                        journalEntries = mindHobbies.journals,
                        writingPieces = mindHobbies.writings,
                        completedTasksToday = weeklyAndResp.completedTasksToday,
                        completedRoutinesToday = weeklyAndResp.completedRoutinesToday,
                        financeCurrency = financesToday.currency,
                        financeAccountsById = financesToday.accountsById,
                        balanceSnapshotsToday = financesToday.snapshotsToday,
                        financeBillsById = financesToday.billsById,
                        billPaymentsToday = financesToday.paymentsToday,
                        peopleById = peopleToday.peopleById,
                        catchUpsToday = peopleToday.catchUpsToday,
                        nextActionsById = nextActionsToday.itemsById,
                        nextActionTimeLogsToday = nextActionsToday.timeLogsToday,
                        nextActionsZeroMinCompletedToday = nextActionsToday.zeroMinCompletedToday,
                    )
                val cues =
                    DashboardPolicies.buildUpNextCues(
                        today = today,
                        nowTime = timeProvider.currentTime(),
                        weeklyZone2Progress = weeklyAndResp.movementWeekly.weeklyZone2Progress,
                        weeklyStrengthProgress = weeklyAndResp.movementWeekly.weeklyStrengthProgress,
                        weeklyMobilityProgress = weeklyAndResp.movementWeekly.weeklyMobilityProgress,
                        todayRunsCount = movementToday.size,
                        todayStrengthCount = if (weeklyAndResp.movementWeekly.hasStrengthToday) 1 else 0,
                        todayMobilityCount = if (weeklyAndResp.movementWeekly.hasMobilityToday) 1 else 0,
                        todayMeals = foodAndProfileToday.meals,
                        todayJournalCount = mindHobbies.journals.size,
                        hobbySections = mindHobbies.hobbySections,
                        hobbyFocuses = mindHobbies.hobbyFocuses,
                        completedHobbyFocusIdsToday = nextActionsToday.completedHobbyFocusIdsToday,
                        remainingResponsibilitiesCount = weeklyAndResp.remainingResponsibilitiesCount,
                        dueSoonUnpaidBillsCount = financesToday.dueSoonUnpaidBillsCount,
                        adventureSections = growthToday.adventureSections,
                        adventureFocuses = growthToday.adventureFocuses,
                        completedAdventureFocusIdsToday = nextActionsToday.completedAdventureFocusIdsToday,
                        peopleCueRecommendation = peopleToday.cueRecommendation,
                        activeNextActions = nextActionsToday.activeQueue,
                    )
                val lifeProgress =
                    ProfilePolicies.computeLifeProgress(
                        dateOfBirth = foodAndProfileToday.baseline.dateOfBirth,
                        lifeExpectancyYears = foodAndProfileToday.baseline.lifeExpectancyYears,
                        today = today,
                    )
                DashboardLoadState.Loaded(
                    DashboardSummary(
                        levelProgress = XpPolicies.computeLevelProgress(totalXp),
                        todayFeed = feed,
                        upNextCues = cues,
                        lifeProgress = lifeProgress,
                    ),
                ) as DashboardLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(DashboardLoadState.Loading)
            }.catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(DashboardLoadState.Error("Unable to load Dashboard summary."))
                } else {
                    throw throwable
                }
            }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override fun observeHistory(
        chunkCount: Int,
        filter: DashboardHistoryDomainFilter,
    ): Flow<DashboardHistoryLoadState> =
        combine(historyRetryTrigger, timeProvider.observeCurrentDate()) { _, today ->
            today
        }.flatMapLatest { today ->
            historySource.observeHistoryWindow(
                today = today,
                chunkCount = chunkCount,
                filter = filter,
                zoneId = clock.zone,
            )
        }

    override fun retryHistory() {
        historyRetryTrigger.value += 1
    }

    private data class FoodAndProfileSnapshot(
        val meals: List<MealEntry>,
        val baseline: ProfileBaseline,
    )

    private data class MindAndHobbiesSnapshot(
        val journals: List<JournalEntry>,
        val writings: List<WritingPiece>,
        val hobbySections: List<HobbySection>,
        val hobbyFocuses: List<HobbyFocus>,
    )

    private data class MovementWeeklySnapshot(
        val weeklyZone2Progress: WeeklyZone2Progress,
        val weeklyStrengthProgress: WeeklyRhythmProgress,
        val weeklyMobilityProgress: WeeklyRhythmProgress,
        val hasStrengthToday: Boolean,
        val hasMobilityToday: Boolean,
    )

    private data class WeeklyAndResponsibilitiesSnapshot(
        val movementWeekly: MovementWeeklySnapshot,
        val completedTasksToday: List<ResponsibilityTask>,
        val completedRoutinesToday: List<Pair<ResponsibilityRoutine, RoutineCompletion>>,
        val remainingResponsibilitiesCount: Int,
    )

    private data class FinancesTodaySnapshot(
        val currency: CurrencyOption,
        val accountsById: Map<FinancialAccountId, FinancialAccount>,
        val snapshotsToday: List<BalanceSnapshot>,
        val billsById: Map<RecurringBillId, RecurringBill>,
        val paymentsToday: List<BillPayment>,
        val dueSoonUnpaidBillsCount: Int,
    )

    private data class GrowthTodaySnapshot(
        val adventureSections: List<AdventureSection>,
        val adventureFocuses: List<AdventureFocus>,
    )

    private data class PeopleTodaySnapshot(
        val peopleById: Map<PersonId, PersonRecord>,
        val catchUpsToday: List<CatchUpLog>,
        val cueRecommendation: PeopleCueRecommendation?,
    )

    private data class NextActionsTodaySnapshot(
        val activeQueue: List<NextActionItem> = emptyList(),
        val itemsById: Map<NextActionId, NextActionItem> = emptyMap(),
        val timeLogsToday: List<NextActionTimeLog> = emptyList(),
        val zeroMinCompletedToday: List<NextActionItem> = emptyList(),
        val completedHobbyFocusIdsToday: Set<HobbyFocusId> = emptySet(),
        val completedAdventureFocusIdsToday: Set<AdventureFocusId> = emptySet(),
    )
}
