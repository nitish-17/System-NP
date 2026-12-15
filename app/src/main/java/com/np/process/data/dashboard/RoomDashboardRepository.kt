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
import com.np.process.data.me.MeDao
import com.np.process.data.me.toDomain
import com.np.process.data.mind.MindDao
import com.np.process.data.mind.toDomain
import com.np.process.data.movement.MovementDao
import com.np.process.data.movement.MovementPreferences
import com.np.process.data.movement.toDomain
import com.np.process.data.people.PeopleDao
import com.np.process.data.people.toDomain
import com.np.process.data.responsibilities.ResponsibilitiesDao
import com.np.process.data.responsibilities.toDomain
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
import com.np.process.domain.growth.CertTalkItem
import com.np.process.domain.growth.GrowthCueRecommendation
import com.np.process.domain.growth.GrowthPolicies
import com.np.process.domain.growth.GrowthSummary
import com.np.process.domain.growth.StudySession
import com.np.process.domain.growth.Venture
import com.np.process.domain.growth.VentureId
import com.np.process.domain.growth.VentureUpdate
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.domain.me.MePolicies
import com.np.process.domain.me.ProfileBaseline
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementWorkoutItem
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.domain.movement.WeeklyZone2Progress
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
import java.time.DayOfWeek

// State: state/dashboard.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomDashboardRepository(
    private val xpRepository: XpRepository,
    private val meDao: MeDao,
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
) : DashboardRepository {
    private val timeProvider = TimeProvider(clock)
    private val retryTrigger = MutableStateFlow(0)
    private val historyRetryTrigger = MutableStateFlow(0)
    private val historySource =
        DashboardHistorySource(
            meDao = meDao,
            foodDao = foodDao,
            movementDao = movementDao,
            mindDao = mindDao,
            hobbiesDao = hobbiesDao,
            responsibilitiesDao = responsibilitiesDao,
            financesDao = financesDao,
            growthDao = growthDao,
            peopleDao = peopleDao,
            dataStore = dataStore,
        )

    override val dashboardState: Flow<DashboardLoadState> =
        combine(retryTrigger, timeProvider.observeCurrentDate()) { _, today ->
            today
        }.flatMapLatest { today ->
            val todayEpochDay = today.toEpochDay()
            val (weekStart, weekEnd) = MovementPolicies.weekBoundsMondayToSunday(today)

            val todayMovementFlow =
                combine(
                    movementDao.observeRunningSessionsForDate(todayEpochDay),
                    movementDao.observeStrengthSessionsForDate(todayEpochDay),
                    movementDao.observeMobilitySessionsForDate(todayEpochDay),
                ) { runs, strength, mobility ->
                    Triple(
                        runs.map { it.toDomain() },
                        strength.map { it.toDomain() },
                        mobility.map { it.toDomain() },
                    )
                }

            val todayMeAndFoodFlow =
                combine(
                    foodDao.observeMealsForDate(todayEpochDay),
                    meDao.observeWeightSnapshotsForDate(todayEpochDay),
                    meDao.observeEyesightSnapshotsForDate(todayEpochDay),
                    meDao.observeLatestWeightSnapshot(),
                    meDao.observeProfileBaseline(),
                ) { meals, weights, eyesights, latestWeight, baselineEntity ->
                    MeAndFoodSnapshot(
                        meals = meals.map { it.toDomain() },
                        weights = weights.map { it.toDomain() },
                        eyesights = eyesights.map { it.toDomain() },
                        hasWeightSnapshot = latestWeight != null,
                        baseline = baselineEntity?.toDomain() ?: ProfileBaseline(),
                    )
                }

            val todayMindAndHobbiesFlow =
                combine(
                    mindDao.observeJournalForDate(todayEpochDay),
                    mindDao.observeWritingForDate(todayEpochDay),
                    hobbiesDao.observeSections(),
                    hobbiesDao.observePracticesForDate(todayEpochDay),
                    hobbiesDao.observePendingLessons(),
                ) { journal, writing, sectionEntities, practices, pendingLessons ->
                    MindAndHobbiesSnapshot(
                        journals = journal.map { it.toDomain() },
                        writings = writing.map { it.toDomain() },
                        hobbySections = sectionEntities.map { it.toDomain() },
                        hobbyPractices = practices.map { it.toDomain() },
                        pendingHobbyLessons = pendingLessons.map { it.toDomain() },
                    )
                }

            val movementWeeklyFlow =
                combine(
                    movementDao.observeRunCountInRange(weekStart.toEpochDay(), weekEnd.toEpochDay()),
                    movementDao.observeStrengthCountInRange(weekStart.toEpochDay(), weekEnd.toEpochDay()),
                    movementDao.observeMobilityCountInRange(weekStart.toEpochDay(), weekEnd.toEpochDay()),
                    movementDao.observePendingWorkoutQueueItems(),
                    MovementPreferences.observeSettings(dataStore),
                ) { runsThisWeek, strengthThisWeek, mobilityThisWeek, pendingWorkouts, settings ->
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
                            WeeklyRhythmProgress(
                                completedThisWeek = strengthThisWeek,
                                targetPerWeek = MovementQueuePolicies.clampOptionalWeeklyTarget(settings.strengthTarget),
                                weekStart = weekStart,
                                weekEnd = weekEnd,
                                nextOnDate = MovementQueuePolicies.activeNextOnDate(settings.strengthNextOnDate, today),
                            ),
                        weeklyMobilityProgress =
                            WeeklyRhythmProgress(
                                completedThisWeek = mobilityThisWeek,
                                targetPerWeek = MovementQueuePolicies.clampOptionalWeeklyTarget(settings.mobilityTarget),
                                weekStart = weekStart,
                                weekEnd = weekEnd,
                                nextOnDate = MovementQueuePolicies.activeNextOnDate(settings.mobilityNextOnDate, today),
                            ),
                        pendingWorkouts = pendingWorkouts.map { it.toDomain() },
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
                    growthDao.observeTopics(),
                    growthDao.observeStudySessions(),
                    growthDao.observeVentures(),
                    growthDao.observeVentureUpdates(),
                    growthDao.observeCertTalks(),
                ) { topicEntities, sessionEntities, ventureEntities, updateEntities, certEntities ->
                    val summary =
                        GrowthSummary(
                            topics = topicEntities.map { it.toDomain() },
                            studySessions = sessionEntities.map { it.toDomain() },
                            ventures = ventureEntities.map { it.toDomain() },
                            ventureUpdates = updateEntities.map { it.toDomain() },
                            certTalks = certEntities.map { it.toDomain() },
                        )
                    GrowthTodaySnapshot(
                        studySessionsToday = summary.studySessions.filter { it.date == today },
                        venturesById = summary.ventures.associateBy { it.id },
                        ventureUpdatesToday = summary.ventureUpdates.filter { it.date == today },
                        certTalksCompletedToday = summary.certTalks.filter { it.completedOnDate == today },
                        cueRecommendation = GrowthPolicies.growthCueRecommendation(summary, today),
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

            val weeklyRespAndPeopleFlow =
                combine(weeklyAndResponsibilitiesFlow, peopleFlow) { weeklyAndResp, peopleToday ->
                    weeklyAndResp to peopleToday
                }

            val movementAndFinancesAndGrowthFlow =
                combine(todayMovementFlow, financesFlow, growthFlow) { movementToday, financesToday, growthToday ->
                    Triple(movementToday, financesToday, growthToday)
                }

            combine(
                xpRepository.totalXpFlow,
                movementAndFinancesAndGrowthFlow,
                todayMeAndFoodFlow,
                todayMindAndHobbiesFlow,
                weeklyRespAndPeopleFlow,
            ) { totalXp, (movementToday, financesToday, growthToday), meAndFoodToday, mindHobbies, (weeklyAndResp, peopleToday) ->
                val feed =
                    DashboardPolicies.buildTodayFeed(
                        today = today,
                        zoneId = clock.zone,
                        runningSessions = movementToday.first,
                        strengthSessions = movementToday.second,
                        mobilitySessions = movementToday.third,
                        mealEntries = meAndFoodToday.meals,
                        weightSnapshots = meAndFoodToday.weights,
                        eyesightSnapshots = meAndFoodToday.eyesights,
                        journalEntries = mindHobbies.journals,
                        writingPieces = mindHobbies.writings,
                        hobbySectionsById = mindHobbies.hobbySections.associateBy { it.id },
                        hobbyPractices = mindHobbies.hobbyPractices,
                        completedTasksToday = weeklyAndResp.completedTasksToday,
                        completedRoutinesToday = weeklyAndResp.completedRoutinesToday,
                        financeCurrency = financesToday.currency,
                        financeAccountsById = financesToday.accountsById,
                        balanceSnapshotsToday = financesToday.snapshotsToday,
                        financeBillsById = financesToday.billsById,
                        billPaymentsToday = financesToday.paymentsToday,
                        studySessionsToday = growthToday.studySessionsToday,
                        venturesById = growthToday.venturesById,
                        ventureUpdatesToday = growthToday.ventureUpdatesToday,
                        certTalksCompletedToday = growthToday.certTalksCompletedToday,
                        peopleById = peopleToday.peopleById,
                        catchUpsToday = peopleToday.catchUpsToday,
                    )
                val cues =
                    DashboardPolicies.buildUpNextCues(
                        today = today,
                        nowTime = timeProvider.currentTime(),
                        weeklyZone2Progress = weeklyAndResp.movementWeekly.weeklyZone2Progress,
                        weeklyStrengthProgress = weeklyAndResp.movementWeekly.weeklyStrengthProgress,
                        weeklyMobilityProgress = weeklyAndResp.movementWeekly.weeklyMobilityProgress,
                        todayRunsCount = movementToday.first.size,
                        todayStrengthCount = movementToday.second.size,
                        todayMobilityCount = movementToday.third.size,
                        pendingMovementWorkouts = weeklyAndResp.movementWeekly.pendingWorkouts,
                        todayMeals = meAndFoodToday.meals,
                        todayJournalCount = mindHobbies.journals.size,
                        hasWeightSnapshot = meAndFoodToday.hasWeightSnapshot,
                        hobbySections = mindHobbies.hobbySections,
                        todayHobbyPractices = mindHobbies.hobbyPractices,
                        pendingHobbyLessons = mindHobbies.pendingHobbyLessons,
                        remainingResponsibilitiesCount = weeklyAndResp.remainingResponsibilitiesCount,
                        dueSoonUnpaidBillsCount = financesToday.dueSoonUnpaidBillsCount,
                        growthCueRecommendation = growthToday.cueRecommendation,
                        peopleCueRecommendation = peopleToday.cueRecommendation,
                    )
                val lifeProgress =
                    MePolicies.computeLifeProgress(
                        dateOfBirth = meAndFoodToday.baseline.dateOfBirth,
                        lifeExpectancyYears = meAndFoodToday.baseline.lifeExpectancyYears,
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

    private data class MeAndFoodSnapshot(
        val meals: List<MealEntry>,
        val weights: List<WeightSnapshot>,
        val eyesights: List<EyesightSnapshot>,
        val hasWeightSnapshot: Boolean,
        val baseline: ProfileBaseline,
    )

    private data class MindAndHobbiesSnapshot(
        val journals: List<JournalEntry>,
        val writings: List<WritingPiece>,
        val hobbySections: List<HobbySection>,
        val hobbyPractices: List<HobbyPracticeSession>,
        val pendingHobbyLessons: List<HobbyLesson>,
    )

    private data class MovementWeeklySnapshot(
        val weeklyZone2Progress: WeeklyZone2Progress,
        val weeklyStrengthProgress: WeeklyRhythmProgress,
        val weeklyMobilityProgress: WeeklyRhythmProgress,
        val pendingWorkouts: List<MovementWorkoutItem>,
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
        val studySessionsToday: List<StudySession>,
        val venturesById: Map<VentureId, Venture>,
        val ventureUpdatesToday: List<VentureUpdate>,
        val certTalksCompletedToday: List<CertTalkItem>,
        val cueRecommendation: GrowthCueRecommendation?,
    )

    private data class PeopleTodaySnapshot(
        val peopleById: Map<PersonId, PersonRecord>,
        val catchUpsToday: List<CatchUpLog>,
        val cueRecommendation: PeopleCueRecommendation?,
    )
}
