package com.np.process.data.people

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.people.CatchUpCadenceDays
import com.np.process.domain.people.CatchUpKind
import com.np.process.domain.people.CatchUpLogId
import com.np.process.domain.people.OccasionId
import com.np.process.domain.people.PeopleLoadState
import com.np.process.domain.people.PeopleRepository
import com.np.process.domain.people.PeopleSummary
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.SocialCircle
import com.np.process.domain.xp.XpActivityType
import kotlinx.coroutines.CancellationException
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

// State: state/people.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomPeopleRepository(
    private val database: ProcessDatabase,
    private val dao: PeopleDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : PeopleRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val peopleState: Flow<PeopleLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observePeople(),
                dao.observeCatchUps(),
                dao.observeOccasions(),
            ) { people, catchUps, occasions ->
                val summary =
                    PeopleSummary(
                        people = people.map { it.toDomain() },
                        catchUps = catchUps.map { it.toDomain() },
                        occasions = occasions.map { it.toDomain() },
                    )
                PeopleLoadState.Loaded(summary) as PeopleLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(PeopleLoadState.Loading)
            }.catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(PeopleLoadState.Error("Unable to load People records."))
                } else {
                    throw throwable
                }
            }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun upsertPerson(
        id: PersonId?,
        name: String,
        circle: SocialCircle,
        relationship: String?,
        cadenceDays: CatchUpCadenceDays?,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getPersonById(it.value) }
                dao.upsertPerson(
                    PersonEntity(
                        id = existing?.id ?: 0L,
                        name = name,
                        circleName = circle.name,
                        relationship = relationship,
                        cadenceDays = cadenceDays?.value,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deletePerson(id: PersonId): Result<Unit> =
        runSafeWrite {
            xpRepository.deductCount(XpActivityType.CATCH_UP_LOG) {
                val logCount = dao.countCatchUpsForPerson(id.value).toInt()
                val deleted = dao.deletePersonById(id.value)
                if (deleted > 0) logCount else 0
            }
        }

    override suspend fun upsertCatchUp(
        id: CatchUpLogId?,
        personId: PersonId,
        date: LocalDate,
        kind: CatchUpKind,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.CATCH_UP_LOG,
                isCreate = id == null,
            ) {
                val existing = id?.let { dao.getCatchUpById(it.value) }
                dao.upsertCatchUp(
                    CatchUpLogEntity(
                        id = existing?.id ?: 0L,
                        personId = personId.value,
                        dateEpochDay = date.toEpochDay(),
                        kindName = kind.name,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteCatchUp(id: CatchUpLogId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.CATCH_UP_LOG) {
                dao.deleteCatchUpById(id.value)
            }
        }

    override suspend fun upsertOccasion(
        id: OccasionId?,
        title: String,
        circle: SocialCircle,
        date: LocalDate,
        recurringYearly: Boolean,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getOccasionById(it.value) }
                dao.upsertOccasion(
                    OccasionEntity(
                        id = existing?.id ?: 0L,
                        title = title,
                        circleName = circle.name,
                        dateEpochDay = date.toEpochDay(),
                        recurringYearly = recurringYearly,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteOccasion(id: OccasionId): Result<Unit> =
        runSafeWrite {
            dao.deleteOccasionById(id.value)
        }

    private suspend inline fun runSafeWrite(crossinline action: suspend () -> Unit): Result<Unit> =
        try {
            action()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: SQLiteException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        }
}
