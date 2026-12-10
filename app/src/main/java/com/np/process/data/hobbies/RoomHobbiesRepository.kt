package com.np.process.data.hobbies

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.hobbies.HobbiesLoadState
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.hobbies.HobbiesSummary
import com.np.process.domain.hobbies.HobbyKind
import com.np.process.domain.hobbies.HobbyLessonId
import com.np.process.domain.hobbies.HobbyPracticeId
import com.np.process.domain.hobbies.PracticeMinutes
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
import java.time.DayOfWeek
import java.time.LocalDate

// State: state/hobbies.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomHobbiesRepository(
    private val database: ProcessDatabase,
    private val dao: HobbiesDao,
    private val dataStore: DataStore<Preferences>,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : HobbiesRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val hobbiesState: Flow<HobbiesLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                HobbiesPreferences.observeSchedules(dataStore),
                dao.observeLessons(),
                dao.observePracticeSessions(),
            ) { schedules, lessonEntities, practiceEntities ->
                val summary =
                    HobbiesSummary(
                        schedules = schedules,
                        lessons = lessonEntities.map { it.toDomain() },
                        practiceSessions = HobbiesPolicies.sortPractices(practiceEntities.map { it.toDomain() }),
                    )
                HobbiesLoadState.Loaded(summary) as HobbiesLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(HobbiesLoadState.Loading)
            }.catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(HobbiesLoadState.Error("Unable to load Hobbies records."))
                } else {
                    throw throwable
                }
            }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun togglePracticeDay(
        hobby: HobbyKind,
        day: DayOfWeek,
    ): Result<Unit> =
        runSafeWrite {
            HobbiesPreferences.toggleDay(dataStore, hobby, day)
        }

    override suspend fun upsertLesson(
        id: HobbyLessonId?,
        hobby: HobbyKind,
        title: String,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getLessonById(it.value) }
                val sortOrder =
                    existing?.sortOrder ?: ((dao.getMaxPendingSortOrder(hobby.name) ?: -1) + 1)
                dao.upsertLesson(
                    HobbyLessonEntity(
                        id = existing?.id ?: 0L,
                        hobbyName = existing?.hobbyName ?: hobby.name,
                        title = title,
                        notes = notes,
                        isCompleted = existing?.isCompleted ?: false,
                        sortOrder = sortOrder,
                        completedAtEpochMillis = existing?.completedAtEpochMillis,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteLesson(id: HobbyLessonId): Result<Unit> =
        runSafeWrite {
            dao.deleteLessonById(id.value)
        }

    override suspend fun moveLessonUp(
        hobby: HobbyKind,
        id: HobbyLessonId,
    ): Result<Unit> = reorderLesson(hobby, id, moveUp = true)

    override suspend fun moveLessonDown(
        hobby: HobbyKind,
        id: HobbyLessonId,
    ): Result<Unit> = reorderLesson(hobby, id, moveUp = false)

    private suspend fun reorderLesson(
        hobby: HobbyKind,
        id: HobbyLessonId,
        moveUp: Boolean,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getPendingLessonsOnce(hobby.name)
                val domain = existing.map { it.toDomain() }
                val reordered =
                    if (moveUp) {
                        HobbiesPolicies.moveLessonUp(domain, hobby, id)
                    } else {
                        HobbiesPolicies.moveLessonDown(domain, hobby, id)
                    }
                val byId = existing.associateBy { it.id }
                val updated =
                    reordered.mapNotNull { item ->
                        byId[item.id.value]?.copy(sortOrder = item.sortOrder)
                    }
                dao.upsertLessons(updated)
            }
        }

    override suspend fun completeAndAdvanceLesson(
        id: HobbyLessonId,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.HOBBY_PRACTICE,
                isCreate = true,
            ) {
                val lesson = dao.getLessonById(id.value) ?: error("Lesson not found")
                val now = clock.millis()
                dao.upsertLesson(
                    lesson.copy(
                        isCompleted = true,
                        completedAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                    ),
                )
                dao.upsertPracticeSession(
                    HobbyPracticeEntity(
                        id = 0L,
                        hobbyName = lesson.hobbyName,
                        dateEpochDay = today.toEpochDay(),
                        durationMinutes = null,
                        lessonTitle = lesson.title,
                        notes = null,
                        updatedAtEpochMillis = now,
                    ),
                )
            }
        }

    override suspend fun reopenLesson(id: HobbyLessonId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val lesson = dao.getLessonById(id.value) ?: return@withTransaction
                val nextSortOrder = (dao.getMaxPendingSortOrder(lesson.hobbyName) ?: -1) + 1
                dao.upsertLesson(
                    lesson.copy(
                        isCompleted = false,
                        completedAtEpochMillis = null,
                        sortOrder = nextSortOrder,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun upsertPracticeSession(
        id: HobbyPracticeId?,
        hobby: HobbyKind,
        date: LocalDate,
        durationMinutes: PracticeMinutes?,
        lessonTitle: String?,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.HOBBY_PRACTICE,
                isCreate = id == null,
            ) {
                dao.upsertPracticeSession(
                    HobbyPracticeEntity(
                        id = id?.value ?: 0L,
                        hobbyName = hobby.name,
                        dateEpochDay = date.toEpochDay(),
                        durationMinutes = durationMinutes?.value,
                        lessonTitle = lessonTitle,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deletePracticeSession(id: HobbyPracticeId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.HOBBY_PRACTICE) {
                dao.deletePracticeSessionById(id.value)
            }
        }

    private suspend fun runSafeWrite(block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }
}
