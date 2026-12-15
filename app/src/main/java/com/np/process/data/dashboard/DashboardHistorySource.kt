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
import com.np.process.data.movement.toDomain
import com.np.process.data.people.PeopleDao
import com.np.process.data.people.toDomain
import com.np.process.data.responsibilities.ResponsibilitiesDao
import com.np.process.data.responsibilities.toDomain
import com.np.process.domain.dashboard.DashboardHistoryData
import com.np.process.domain.dashboard.DashboardHistoryDomainFilter
import com.np.process.domain.dashboard.DashboardHistoryLoadState
import com.np.process.domain.dashboard.DashboardHistoryPolicies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId

// State: state/dashboard.md#3-capabilities
internal class DashboardHistorySource(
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
) {
    fun observeHistoryWindow(
        today: LocalDate,
        chunkCount: Int,
        filter: DashboardHistoryDomainFilter,
        zoneId: ZoneId,
    ): Flow<DashboardHistoryLoadState> {
        val (startDate, endDate) = DashboardHistoryPolicies.historyWindowBounds(today, chunkCount)
        val startEpoch = startDate.toEpochDay()
        val endEpoch = endDate.toEpochDay()

        val rawFlow: Flow<Pair<DashboardHistoryData, Boolean>> =
            when (filter) {
                DashboardHistoryDomainFilter.ALL -> observeAll(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.FOOD -> observeFood(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.MOVEMENT -> observeMovement(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.RESPONSIBILITIES -> observeResponsibilities(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.MIND -> observeMind(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.HOBBIES -> observeHobbies(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.ME -> observeMe(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.FINANCES -> observeFinances(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.GROWTH -> observeGrowth(startEpoch, endEpoch)
                DashboardHistoryDomainFilter.PEOPLE -> observePeople(startEpoch, endEpoch)
            }

        return rawFlow
            .map { (data, hasEarlier) ->
                DashboardHistoryLoadState.Loaded(
                    DashboardHistoryPolicies.buildHistoryPage(
                        today = today,
                        chunkCount = chunkCount,
                        zoneId = zoneId,
                        filter = filter,
                        data = data,
                        hasEarlierEntries = hasEarlier,
                    ),
                ) as DashboardHistoryLoadState
            }.flowOn(Dispatchers.Default)
            .onStart { emit(DashboardHistoryLoadState.Loading) }
            .catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(DashboardHistoryLoadState.Error("Unable to load Activity History."))
                } else {
                    throw throwable
                }
            }
    }

    private fun observeFood(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            foodDao.observeMealsInRange(startEpoch, endEpoch),
            foodDao.observeHasMealsBefore(startEpoch),
        ) { meals, hasEarlier ->
            DashboardHistoryData(mealEntries = meals.map { it.toDomain() }) to hasEarlier
        }

    private fun observeMovement(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            movementDao.observeRunningSessionsInRange(startEpoch, endEpoch),
            movementDao.observeStrengthSessionsInRange(startEpoch, endEpoch),
            movementDao.observeMobilitySessionsInRange(startEpoch, endEpoch),
            movementDao.observeHasMovementBefore(startEpoch),
        ) { runs, strength, mobility, hasEarlier ->
            DashboardHistoryData(
                runningSessions = runs.map { it.toDomain() },
                strengthSessions = strength.map { it.toDomain() },
                mobilitySessions = mobility.map { it.toDomain() },
            ) to hasEarlier
        }

    private fun observeMe(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            meDao.observeWeightSnapshotsInRange(startEpoch, endEpoch),
            meDao.observeEyesightSnapshotsInRange(startEpoch, endEpoch),
            meDao.observeHasMeEntriesBefore(startEpoch),
        ) { weights, eyesights, hasEarlier ->
            DashboardHistoryData(
                weightSnapshots = weights.map { it.toDomain() },
                eyesightSnapshots = eyesights.map { it.toDomain() },
            ) to hasEarlier
        }

    private fun observeMind(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            mindDao.observeJournalInRange(startEpoch, endEpoch),
            mindDao.observeWritingInRange(startEpoch, endEpoch),
            mindDao.observeHasMindEntriesBefore(startEpoch),
        ) { journals, writings, hasEarlier ->
            DashboardHistoryData(
                journalEntries = journals.map { it.toDomain() },
                writingPieces = writings.map { it.toDomain() },
            ) to hasEarlier
        }

    private fun observeHobbies(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            hobbiesDao.observeSections(),
            hobbiesDao.observePracticesInRange(startEpoch, endEpoch),
            hobbiesDao.observeHasPracticesBefore(startEpoch),
        ) { sections, practices, hasEarlier ->
            val domainSections = sections.map { it.toDomain() }
            DashboardHistoryData(
                hobbySectionsById = domainSections.associateBy { it.id },
                hobbyPractices = practices.map { it.toDomain() },
            ) to hasEarlier
        }

    private fun observeResponsibilities(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            responsibilitiesDao.observeCompletedTasksInRange(startEpoch, endEpoch),
            responsibilitiesDao.observeRoutines(),
            responsibilitiesDao.observeCompletionsInRange(startEpoch, endEpoch),
            responsibilitiesDao.observeHasCompletedResponsibilitiesBefore(startEpoch),
        ) { tasks, routines, completions, hasEarlier ->
            DashboardHistoryData(
                completedTasks = tasks.map { it.toDomain() },
                routinesById = routines.map { it.toDomain() }.associateBy { it.id },
                routineCompletions = completions.map { it.toDomain() },
            ) to hasEarlier
        }

    private fun observeFinances(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            combine(
                FinancesPreferences.observeSettings(dataStore),
                financesDao.observeAccounts(),
                financesDao.observeSnapshotsInRange(startEpoch, endEpoch),
            ) { settings, accounts, snapshots ->
                Triple(settings.currency, accounts.map { it.toDomain() }.associateBy { it.id }, snapshots.map { it.toDomain() })
            },
            financesDao.observeBills(),
            financesDao.observePaymentsInRange(startEpoch, endEpoch),
            financesDao.observeHasFinancesActivityBefore(startEpoch),
        ) { (currency, accountsById, snapshots), bills, payments, hasEarlier ->
            DashboardHistoryData(
                financeCurrency = currency,
                financeAccountsById = accountsById,
                balanceSnapshots = snapshots,
                financeBillsById = bills.map { it.toDomain() }.associateBy { it.id },
                billPayments = payments.map { it.toDomain() },
            ) to hasEarlier
        }

    private fun observeGrowth(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            growthDao.observeStudySessionsInRange(startEpoch, endEpoch),
            growthDao.observeVentures(),
            growthDao.observeVentureUpdatesInRange(startEpoch, endEpoch),
            growthDao.observeCompletedCertTalksInRange(startEpoch, endEpoch),
            growthDao.observeHasGrowthActivityBefore(startEpoch),
        ) { studies, ventures, updates, certs, hasEarlier ->
            DashboardHistoryData(
                studySessions = studies.map { it.toDomain() },
                venturesById = ventures.map { it.toDomain() }.associateBy { it.id },
                ventureUpdates = updates.map { it.toDomain() },
                certTalksCompleted = certs.map { it.toDomain() },
            ) to hasEarlier
        }

    private fun observePeople(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> =
        combine(
            peopleDao.observePeople(),
            peopleDao.observeCatchUpsInRange(startEpoch, endEpoch),
            peopleDao.observeHasCatchUpsBefore(startEpoch),
        ) { people, catchUps, hasEarlier ->
            DashboardHistoryData(
                peopleById = people.map { it.toDomain() }.associateBy { it.id },
                catchUps = catchUps.map { it.toDomain() },
            ) to hasEarlier
        }

    private fun observeAll(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<Pair<DashboardHistoryData, Boolean>> {
        val partA =
            combine(
                observeFood(startEpoch, endEpoch),
                observeMovement(startEpoch, endEpoch),
                observeMe(startEpoch, endEpoch),
                observeMind(startEpoch, endEpoch),
                observeHobbies(startEpoch, endEpoch),
            ) { food, movement, me, mind, hobbies ->
                DashboardHistoryData(
                    mealEntries = food.first.mealEntries,
                    runningSessions = movement.first.runningSessions,
                    strengthSessions = movement.first.strengthSessions,
                    mobilitySessions = movement.first.mobilitySessions,
                    weightSnapshots = me.first.weightSnapshots,
                    eyesightSnapshots = me.first.eyesightSnapshots,
                    journalEntries = mind.first.journalEntries,
                    writingPieces = mind.first.writingPieces,
                    hobbySectionsById = hobbies.first.hobbySectionsById,
                    hobbyPractices = hobbies.first.hobbyPractices,
                ) to (food.second || movement.second || me.second || mind.second || hobbies.second)
            }
        val partB =
            combine(
                observeResponsibilities(startEpoch, endEpoch),
                observeFinances(startEpoch, endEpoch),
                observeGrowth(startEpoch, endEpoch),
                observePeople(startEpoch, endEpoch),
            ) { resp, fin, growth, people ->
                DashboardHistoryData(
                    completedTasks = resp.first.completedTasks,
                    routinesById = resp.first.routinesById,
                    routineCompletions = resp.first.routineCompletions,
                    financeCurrency = fin.first.financeCurrency,
                    financeAccountsById = fin.first.financeAccountsById,
                    balanceSnapshots = fin.first.balanceSnapshots,
                    financeBillsById = fin.first.financeBillsById,
                    billPayments = fin.first.billPayments,
                    studySessions = growth.first.studySessions,
                    venturesById = growth.first.venturesById,
                    ventureUpdates = growth.first.ventureUpdates,
                    certTalksCompleted = growth.first.certTalksCompleted,
                    peopleById = people.first.peopleById,
                    catchUps = people.first.catchUps,
                ) to (resp.second || fin.second || growth.second || people.second)
            }
        return combine(partA, partB) { (dataA, earlierA), (dataB, earlierB) ->
            dataA.copy(
                completedTasks = dataB.completedTasks,
                routinesById = dataB.routinesById,
                routineCompletions = dataB.routineCompletions,
                financeCurrency = dataB.financeCurrency,
                financeAccountsById = dataB.financeAccountsById,
                balanceSnapshots = dataB.balanceSnapshots,
                financeBillsById = dataB.financeBillsById,
                billPayments = dataB.billPayments,
                studySessions = dataB.studySessions,
                venturesById = dataB.venturesById,
                ventureUpdates = dataB.ventureUpdates,
                certTalksCompleted = dataB.certTalksCompleted,
                peopleById = dataB.peopleById,
                catchUps = dataB.catchUps,
            ) to (earlierA || earlierB)
        }
    }
}
